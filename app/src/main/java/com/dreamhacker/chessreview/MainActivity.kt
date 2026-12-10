package com.dreamhacker.chessreview

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFF101820.toInt())
        }

        val title = TextView(this).apply {
            text = "CHESS REVIEW"
            textSize = 26f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = Typeface.DEFAULT_BOLD
        }
        page.addView(title)

        val intro = TextView(this).apply {
            text = "Review completed games and practice positions."
            textSize = 15f
            setTextColor(0xFFB8C7D1.toInt())
            setPadding(0, 8, 0, 20)
        }
        page.addView(intro)

        val label = TextView(this).apply {
            text = "Paste a FEN position or a PGN game"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
        }
        page.addView(label)

        input = EditText(this).apply {
            hint = "FEN or PGN goes here…"
            textSize = 14f
            minLines = 5
            gravity = Gravity.TOP
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF82939E.toInt())
            setBackgroundColor(0xFF263642.toInt())
            setPadding(14, 14, 14, 14)
        }
        page.addView(input, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 12 })

        val analyze = Button(this).apply {
            text = "CHECK POSITION"
            setOnClickListener {
                val value = input.text.toString().trim()
                status.text = when {
                    value.isEmpty() -> "Paste a FEN or PGN first."
                    value.startsWith("[Event") || value.contains("1.") ->
                        "PGN received. Game parsing and Stockfish analysis are the next build step."
                    else ->
                        "Position received. FEN validation and Stockfish analysis are the next build step."
                }
            }
        }
        page.addView(analyze, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 14 })

        status = TextView(this).apply {
            text = "Ready. This starter version does not yet include the chess engine."
            textSize = 14f
            setTextColor(0xFFFFD27D.toInt())
            setPadding(0, 18, 0, 0)
        }
        page.addView(status)

        val note = TextView(this).apply {
            text = "Analysis is intended for completed games and study positions, not live assistance during online matches."
            textSize = 12f
            setTextColor(0xFF91A2AD.toInt())
            setPadding(0, 24, 0, 0)
        }
        page.addView(note)

        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(scroll)
    }
}
