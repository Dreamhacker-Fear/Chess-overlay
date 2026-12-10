package com.dreamhacker.chessreview

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.HandlerThread
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.File
import java.io.FileOutputStream

class BoardCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var worker: HandlerThread? = null
    private var handler: Handler? = null
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private var ocrBusy = false
    private var lastMoveSent: String? = null
    private var ocrInitialized = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopCapture()
            stopSelf()
            return START_NOT_STICKY
        }
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification())
        }
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_DATA)
        } ?: run { stopSelf(); return START_NOT_STICKY }
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = manager.getMediaProjection(resultCode, data)
        startCapture()
        return START_NOT_STICKY
    }

    private fun startCapture() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi
        worker = HandlerThread("board-capture").also { it.start() }
        handler = Handler(worker!!.looper)
        reader = ImageReader.newInstance(width, height, android.graphics.PixelFormat.RGBA_8888, 2)
        val frameDirectory = File(filesDir, "capture_frames").apply { mkdirs() }
        var lastSavedAt = 0L
        reader!!.setOnImageAvailableListener({ source ->
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val now = System.currentTimeMillis()
                if (now - lastSavedAt < 1000L) return@setOnImageAvailableListener
                lastSavedAt = now
                val plane = image.planes[0]
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val padding = rowStride - pixelStride * width
                val padded = Bitmap.createBitmap(width + padding / pixelStride, height, Bitmap.Config.ARGB_8888)
                padded.copyPixelsFromBuffer(plane.buffer)
                val frame = Bitmap.createBitmap(padded, 0, 0, width, height)
                padded.recycle()
                val output = File(frameDirectory, "frame_${now}.jpg")
                FileOutputStream(output).use { frame.compress(Bitmap.CompressFormat.JPEG, 82, it) }
                frameDirectory.listFiles()?.sortedBy { it.lastModified() }?.takeIf { it.size > 900 }?.take(100)?.forEach { it.delete() }
                if (!ocrBusy) {
                    ocrBusy = true
                    ocrInitialized = true
                    recognizer.process(InputImage.fromBitmap(frame, 0))
                        .addOnSuccessListener { result ->
                            val move = extractLastDisplayedMove(result.text)
                            if (!move.isNullOrBlank() && move != lastMoveSent) {
                                lastMoveSent = move
                                sendBroadcast(Intent(ACTION_LAST_MOVE).setPackage(packageName).putExtra(EXTRA_LAST_MOVE, move))
                            }
                        }
                        .addOnCompleteListener {
                            ocrBusy = false
                            if (!frame.isRecycled) frame.recycle()
                        }
                } else {
                    frame.recycle()
                }
            } catch (_: Exception) {
                // A failed frame is skipped; the capture session remains active.
            } finally {
                image.close()
            }
        }, handler)
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { stopCapture(); stopSelf() }
        }, handler)
        display = projection?.createVirtualDisplay(
            "ChessBoardRecorder", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface, null, handler
        )
    }


    private fun extractLastDisplayedMove(text: String): String? {
        val pieceGlyphs = mapOf('♔' to "K", '♕' to "Q", '♖' to "R", '♗' to "B", '♘' to "N", '♙' to "", '♚' to "K", '♛' to "Q", '♜' to "R", '♝' to "B", '♞' to "N", '♟' to "")
        val sanPattern = Regex("""(?<![A-Za-z0-9])(?:O-O-O|O-O|[KQRBN]?[a-h]?[1-8]?x?[a-h][1-8](?:=[QRBN])?[+#]?)(?![A-Za-z0-9])""")
        val candidates = text.lines().mapNotNull { raw ->
            val line = pieceGlyphs.entries.fold(raw) { acc, entry -> acc.replace(entry.key.toString(), entry.value) }
            if (!Regex("""\b\d+\.""").containsMatchIn(line)) return@mapNotNull null
            sanPattern.findAll(line.substringAfter('.', "")).map { it.value }.toList().lastOrNull()
        }
        return candidates.lastOrNull()
    }

    private fun notification(): Notification {
        val channelId = "board_capture"
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Board recording", NotificationManager.IMPORTANCE_LOW))
        }
        val stop = Intent(this, BoardCaptureService::class.java).setAction(ACTION_STOP)
        val pending = android.app.PendingIntent.getService(
            this, 4, stop,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 23) android.app.PendingIntent.FLAG_IMMUTABLE else 0)
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId) else Notification.Builder(this)
        return builder.setContentTitle("Chess board recording is on")
            .setContentText("Screen frames are saved locally for post-game review.")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .addAction(android.R.drawable.ic_media_pause, "Stop", pending)
            .build()
    }

    private fun stopCapture() {
        display?.release(); display = null
        reader?.close(); reader = null
        val activeProjection = projection
        projection = null
        activeProjection?.stop()
        worker?.quitSafely(); worker = null; handler = null
        if (ocrInitialized) recognizer.close()
    }

    override fun onDestroy() { stopCapture(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.dreamhacker.chessreview.STOP_CAPTURE"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
        const val NOTIFICATION_ID = 42
        const val ACTION_LAST_MOVE = "com.dreamhacker.chessreview.LAST_MOVE"
        const val EXTRA_LAST_MOVE = "last_move"
    }
}
