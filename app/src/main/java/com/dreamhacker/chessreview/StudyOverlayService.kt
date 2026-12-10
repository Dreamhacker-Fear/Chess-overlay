package com.dreamhacker.chessreview

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class StudyOverlayService : Service() {
    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams

    private val white = Color.rgb(245, 247, 250)
    private val muted = Color.rgb(174, 188, 201)
    private val accent = Color.rgb(116, 190, 151)

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        params = WindowManager.LayoutParams(
            dp(272), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(14)
            y = dp(150)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(14))
            background = rounded(Color.rgb(20, 30, 39), dp(18), Color.rgb(61, 81, 94))
            elevation = dp(12).toFloat()
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(9))
        }
        val brand = TextView(this).apply {
            text = "♞  CHESS REVIEW"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            letterSpacing = 0.04f
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(34), 1f))
        val close = TextView(this).apply {
            text = "×"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = rounded(Color.rgb(47, 62, 73), dp(12))
            contentDescription = "Close overlay"
            setOnClickListener { stopSelf() }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(34), dp(34)))
        card.addView(header)

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.rgb(31, 57, 48), dp(10))
            setPadding(dp(9), dp(7), dp(9), dp(7))
        }
        val dot = TextView(this).apply {
            text = "●"
            textSize = 10f
            setTextColor(accent)
        }
        statusRow.addView(dot)
        statusRow.addView(TextView(this).apply {
            text = "  STUDY MODE"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setTextColor(accent)
        })
        card.addView(statusRow)

        card.addView(TextView(this).apply {
            text = "Floating tools for reviewing positions and recording a game for later."
            textSize = 12f
            setTextColor(muted)
            setLineSpacing(dp(2).toFloat(), 1f)
            setPadding(0, dp(10), 0, dp(12))
        })

        val openReview = makeButton("OPEN CHESS REVIEW", true)
        openReview.setOnClickListener {
            val launch = packageManager.getLaunchIntentForPackage(packageName)
            launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (launch != null) startActivity(launch)
        }
        card.addView(openReview, matchWrap())

        val record = makeButton("RECORD BOARD FOR LATER", false)
        record.setOnClickListener {
            startActivity(Intent(this, ScreenCaptureActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        card.addView(record, matchWrap().apply { topMargin = dp(7) })

        card.addView(View(this).apply {
            setBackgroundColor(Color.rgb(54, 70, 81))
        }, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(12)
            bottomMargin = dp(9)
        })

        card.addView(TextView(this).apply {
            text = "Drag this header to move the panel. Engine analysis is for completed games and offline practice."
            textSize = 10f
            setTextColor(Color.rgb(143, 160, 173))
            setLineSpacing(dp(2).toFloat(), 1f)
        })

        // Only the header moves the window, so the buttons remain easy to tap.
        header.setOnTouchListener(object : View.OnTouchListener {
            private var downX = 0f
            private var downY = 0f
            private var startX = 0
            private var startY = 0

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        startX = params.x
                        startY = params.y
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX - (event.rawX - downX).toInt()
                        params.y = startY + (event.rawY - downY).toInt()
                        panel?.let { wm.updateViewLayout(it, params) }
                        return true
                    }
                    MotionEvent.ACTION_UP -> return true
                }
                return false
            }
        })

        panel = card
        wm.addView(card, params)
    }

    private fun makeButton(label: String, primary: Boolean) = Button(this).apply {
        text = label
        textSize = 11f
        isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (primary) Color.rgb(17, 35, 28) else white)
        background = rounded(
            if (primary) accent else Color.rgb(43, 59, 71),
            dp(11)
        )
        minHeight = dp(44)
        stateListAnimator = null
        setPadding(dp(8), 0, dp(8), 0)
    }

    private fun rounded(color: Int, radius: Int, stroke: Int? = null) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, dp(46))
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        panel?.let { if (it.isAttachedToWindow) wm.removeView(it) }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
