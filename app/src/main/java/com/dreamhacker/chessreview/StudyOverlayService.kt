package com.dreamhacker.chessreview

import android.app.Service
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.Build
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class StudyOverlayService : Service() {
    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var content: LinearLayout
    private lateinit var minimize: TextView
    private lateinit var lastMoveView: TextView
    private var receiverRegistered = false
    private val moveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val move = intent?.getStringExtra(BoardCaptureService.EXTRA_LAST_MOVE) ?: return
            lastMoveView.text = "Last move: $move"
        }
    }
    private var minimized = false
    private val code = Typeface.MONOSPACE
    private val mutedTextColor = Color.rgb(200, 200, 200)

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        params = WindowManager.LayoutParams(
            dp(190), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(68)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = shape(Color.rgb(15, 15, 17), dp(1), Color.rgb(55, 55, 60))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, 0, 0)
            background = shape(Color.rgb(28, 28, 32), 0)
        }
        val title = TextView(this).apply {
            text = "move assist"
            textSize = 13f
            typeface = code
            setTextColor(mutedTextColor)
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(22), 1f))

        minimize = TextView(this).apply {
            text = "–"
            textSize = 17f
            typeface = code
            gravity = Gravity.CENTER
            setTextColor(mutedTextColor)
            contentDescription = "Minimize or restore panel"
            setOnClickListener { toggleMinimized() }
        }
        header.addView(minimize, LinearLayout.LayoutParams(dp(22), dp(22)))

        val close = TextView(this).apply {
            text = "X"
            textSize = 14f
            typeface = code
            gravity = Gravity.CENTER
            setTextColor(mutedTextColor)
            contentDescription = "Close panel"
            setOnClickListener { stopSelf() }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(22), dp(22)))
        root.addView(header)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(5), dp(8), dp(7))
        }
        content.addView(TextView(this).apply {
            text = "Study mode"
            textSize = 15f
            typeface = code
            setTextColor(Color.WHITE)
        })
        lastMoveView = TextView(this).apply {
            text = "Last move: —"
            textSize = 12f
            typeface = code
            setTextColor(mutedTextColor)
            setPadding(0, dp(3), 0, 0)
        }
        content.addView(lastMoveView)
        content.addView(TextView(this).apply {
            text = "Review completed games or offline positions."
            textSize = 10f
            typeface = code
            setTextColor(Color.rgb(155, 155, 160))
            setPadding(0, dp(3), 0, 0)
        })
        root.addView(content)

        header.setOnTouchListener(object : View.OnTouchListener {
            private var downX = 0f
            private var downY = 0f
            private var startX = 0
            private var startY = 0
            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX; downY = event.rawY
                        startX = params.x; startY = params.y
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX + (event.rawX - downX).toInt()
                        params.y = startY + (event.rawY - downY).toInt()
                        panel?.let { wm.updateViewLayout(it, params) }
                        return true
                    }
                    MotionEvent.ACTION_UP -> return true
                }
                return false
            }
        })

        panel = root
        wm.addView(root, params)
        val filter = IntentFilter(BoardCaptureService.ACTION_LAST_MOVE)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(moveReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else {
            @Suppress("DEPRECATION")
            registerReceiver(moveReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun toggleMinimized() {
        minimized = !minimized
        content.visibility = if (minimized) View.GONE else View.VISIBLE
        minimize.text = if (minimized) "+" else "–"
        panel?.let { wm.updateViewLayout(it, params) }
    }

    private fun shape(color: Int, strokeWidth: Int, strokeColor: Int? = null) =
        GradientDrawable().apply {
            setColor(color)
            if (strokeWidth > 0 && strokeColor != null) setStroke(dp(strokeWidth), strokeColor)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        if (receiverRegistered) {
            unregisterReceiver(moveReceiver)
            receiverRegistered = false
        }
        panel?.let { if (it.isAttachedToWindow) wm.removeView(it) }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
