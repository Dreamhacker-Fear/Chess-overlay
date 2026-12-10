package com.dreamhacker.chessreview

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var fenInput: EditText
    private lateinit var status: TextView
    private lateinit var board: ChessBoardView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 26, 20, 24)
            setBackgroundColor(0xFF101820.toInt())
        }

        page.addView(TextView(this).apply {
            text = "CHESS REVIEW"
            textSize = 26f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = Typeface.DEFAULT_BOLD
        })
        page.addView(TextView(this).apply {
            text = "Study positions and review completed games."
            textSize = 14f
            setTextColor(0xFFB8C7D1.toInt())
            setPadding(0, 6, 0, 18)
        })

        board = ChessBoardView(this)
        page.addView(board, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply {
            height = resources.displayMetrics.widthPixels - 40
            bottomMargin = 18
        })

        page.addView(TextView(this).apply {
            text = "FEN position"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
        })

        fenInput = EditText(this).apply {
            setText(START_FEN)
            textSize = 12f
            minLines = 2
            gravity = Gravity.TOP
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF82939E.toInt())
            setBackgroundColor(0xFF263642.toInt())
            setPadding(12, 12, 12, 12)
        }
        page.addView(fenInput, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 8 })

        page.addView(Button(this).apply {
            text = "LOAD POSITION"
            setOnClickListener {
                val parsed = parseFen(fenInput.text.toString().trim())
                if (parsed == null) {
                    status.text = "That FEN doesn't look valid. Check that it has 8 ranks."
                    status.setTextColor(0xFFFF8A80.toInt())
                } else {
                    board.setPosition(parsed)
                    status.text = "Position loaded. Next: game moves and engine analysis."
                    status.setTextColor(0xFF9BE7B0.toInt())
                }
            }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 10 })

        status = TextView(this).apply {
            text = "Ready — starting chess position loaded."
            textSize = 13f
            setTextColor(0xFF9BE7B0.toInt())
            setPadding(0, 10, 0, 0)
        }
        page.addView(status)

        page.addView(TextView(this).apply {
            text = "For completed games and practice positions only. No live move assistance during online matches."
            textSize = 11f
            setTextColor(0xFF91A2AD.toInt())
            setPadding(0, 18, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun parseFen(fen: String): Array<CharArray>? {
        val placement = fen.substringBefore(' ')
        val ranks = placement.split("/")
        if (ranks.size != 8) return null
        val result = Array(8) { CharArray(8) { ' ' } }
        for (row in 0..7) {
            var col = 0
            for (symbol in ranks[row]) {
                if (symbol.isDigit()) {
                    val count = symbol.digitToIntOrNull() ?: return null
                    if (count !in 1..8) return null
                    col += count
                } else {
                    if (symbol !in "prnbqkPRNBQK" || col !in 0..7) return null
                    result[row][col] = symbol
                    col++
                }
                if (col > 8) return null
            }
            if (col != 8) return null
        }
        return result
    }

    companion object {
        private const val START_FEN =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    }
}

private class ChessBoardView(context: android.content.Context) : View(context) {
    private val light = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE8DCC4.toInt() }
    private val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF78917B.toInt() }
    private val piecePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("serif", Typeface.NORMAL)
    }
    private var position = arrayOf(
        "rnbqkbnr".toCharArray(), "pppppppp".toCharArray(),
        "        ".toCharArray(), "        ".toCharArray(),
        "        ".toCharArray(), "        ".toCharArray(),
        "PPPPPPPP".toCharArray(), "RNBQKBNR".toCharArray()
    )
    private val glyphs = mapOf(
        'K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙",
        'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟"
    )

    fun setPosition(value: Array<CharArray>) {
        position = value
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cell = minOf(width, height).toFloat() / 8f
        val left = (width - cell * 8) / 2f
        val top = (height - cell * 8) / 2f
        for (row in 0..7) for (col in 0..7) {
            val x = left + col * cell
            val y = top + row * cell
            canvas.drawRect(x, y, x + cell, y + cell,
                if ((row + col) % 2 == 0) light else dark)
            val piece = position[row][col]
            if (piece != ' ') {
                piecePaint.textSize = cell * 0.76f
                piecePaint.color = if (piece.isUpperCase()) 0xFF17212B.toInt() else 0xFFF9F7F1.toInt()
                canvas.drawText(glyphs[piece] ?: "", x + cell / 2f,
                    y + cell * 0.80f, piecePaint)
            }
        }
    }
}
