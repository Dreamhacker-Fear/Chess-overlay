package com.dreamhacker.chessreview
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class StudyOverlayService : Service() {
    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = 24; y = 180 }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.rgb(24, 36, 46))
        }
        root.addView(TextView(this).apply {
            text = "CHESS STUDY"
            textSize = 16f
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Practice overlay\nLoad a FEN in Chess Review, then analyse it there.\nNot for live competitive games."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 8)
        })
        root.addView(Button(this).apply { text = "CLOSE"; setOnClickListener { stopSelf() } })
        root.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { root.tag = floatArrayOf(e.rawX, e.rawY, params.x.toFloat(), params.y.toFloat()); true }
                MotionEvent.ACTION_MOVE -> {
                    val p = root.tag as? FloatArray
                    if (p != null) {
                        params.x = (p[2] - (e.rawX-p[0])).toInt()
                        params.y = (p[3] + (e.rawY-p[1])).toInt()
                        wm.updateViewLayout(root, params)
                    }; true
                }
                else -> false
            }
        }
        panel = root
        wm.addView(root, params)
    }
    override fun onDestroy() {
        panel?.let { if (it.isAttachedToWindow) wm.removeView(it) }
        panel = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
