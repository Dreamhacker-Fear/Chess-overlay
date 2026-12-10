package com.dreamhacker.chessreview

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class ScreenCaptureActivity : Activity() {
    private val requestCode = 701

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
        }
        page.addView(TextView(this).apply {
            text = "BOARD RECORDING\n\nAndroid will ask you to share your screen. Start recording, switch to your chessboard, and play normally. This records screen frames locally; it does not show engine moves. Stop recording from the notification when the game ends."
            textSize = 17f
        })
        page.addView(Button(this).apply {
            text = "START SCREEN RECORDING"
            setOnClickListener {
                val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                @Suppress("DEPRECATION")
                startActivityForResult(manager.createScreenCaptureIntent(), requestCode)
            }
        })
        page.addView(Button(this).apply {
            text = "STOP RECORDING"
            setOnClickListener {
                startService(Intent(this@ScreenCaptureActivity, BoardCaptureService::class.java).setAction(BoardCaptureService.ACTION_STOP))
            }
        })
        setContentView(page)
    }

    @Deprecated("Deprecated by Android; retained for compatibility with the current app scaffold")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != this.requestCode || resultCode != RESULT_OK || data == null) return
        val service = Intent(this, BoardCaptureService::class.java).apply {
            putExtra(BoardCaptureService.EXTRA_RESULT_CODE, resultCode)
            putExtra(BoardCaptureService.EXTRA_DATA, data)
        }
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
        finish()
    }
}
