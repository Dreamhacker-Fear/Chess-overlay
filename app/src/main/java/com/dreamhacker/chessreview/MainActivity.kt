package com.dreamhacker.chessreview

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.pgn.PgnHolder
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var boardView: ChessBoardView
    private lateinit var status: TextView
    private lateinit var evalText: TextView
    private lateinit var movesText: TextView
    private lateinit var summaryText: TextView
    private lateinit var analyzeButton: Button
    private val positions = mutableListOf<String>()
    private var currentPosition = 0
    private var lastBestMove: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(16), dp(12), dp(16))
            setBackgroundColor(0xFF0F0F11.toInt())
        }
        page.addView(TextView(this).apply {
            text = "move assist"
            textSize = 18f
            typeface = Typeface.MONOSPACE
            setTextColor(0xFFC8C8C8.toInt())
        })
        page.addView(Button(this).apply {
            text = "ENABLE FLOATING STUDY OVERLAY"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    startService(Intent(this@MainActivity, StudyOverlayService::class.java))
                    status.text = "Floating study overlay started."
                } else {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                    status.text = "Allow overlay permission, return here, and tap again."
                }
            }
        }, fullWidth())

        page.addView(TextView(this).apply {
            text = "Import a finished game or paste a practice position."
            textSize = 14f
            setTextColor(0xFFB8C7D1.toInt())
            setPadding(0, 5, 0, 16)
        })

        boardView = ChessBoardView(this)
        page.addView(boardView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(330)
        ).apply { bottomMargin = dp(12) })

        evalText = TextView(this).apply {
            text = "Engine evaluation: not analysed"
            textSize = 14f
            setTextColor(0xFFFFD27D.toInt())
            setPadding(0, 4, 0, 12)
        }
        page.addView(evalText)

        input = EditText(this).apply {
            hint = "Paste a FEN position or PGN game here…"
            textSize = 13f
            minLines = 5
            gravity = Gravity.TOP
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF82939E.toInt())
            setBackgroundColor(0xFF263642.toInt())
            setPadding(12, 12, 12, 12)
        }
        page.addView(input, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        page.addView(Button(this).apply {
            text = "LOAD FEN POSITION"
            setOnClickListener { loadFenPosition() }
        }, fullWidth())
        page.addView(Button(this).apply {
            text = "OPEN SCREEN CAPTURE (BOARD RECORDER)"
            setOnClickListener { startActivity(Intent(this@MainActivity, ScreenCaptureActivity::class.java)) }
        }, fullWidth())

        page.addView(Button(this).apply {
            text = "IMPORT COMPLETED PGN GAME"
            setOnClickListener { loadPgnGame() }
        }, fullWidth())

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        navigation.addView(Button(this).apply {
            text = "← PREVIOUS"
            setOnClickListener { showPosition(currentPosition - 1) }
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        navigation.addView(Button(this).apply {
            text = "NEXT →"
            setOnClickListener { showPosition(currentPosition + 1) }
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        page.addView(navigation)

        analyzeButton = Button(this).apply {
            text = "ANALYSE THIS POSITION"
            setOnClickListener { analyzePosition() }
        }
        page.addView(analyzeButton, fullWidth())

        movesText = TextView(this).apply {
            text = "Move list will appear here after importing a PGN."
            textSize = 13f
            setTextColor(0xFFD4DEE5.toInt())
            setPadding(0, 12, 0, 8)
        }
        page.addView(movesText)

        summaryText = TextView(this).apply {
            text = "GAME SUMMARY\nImport a completed PGN to see the result and game statistics."
            textSize = 14f
            setTextColor(0xFFFFD27D.toInt())
            setPadding(0, 12, 0, 8)
        }
        page.addView(summaryText)

        status = TextView(this).apply {
            text = "Ready. Load a FEN or import a completed PGN game."
            textSize = 12f
            setTextColor(0xFF9BE7B0.toInt())
            setPadding(0, 8, 0, 0)
        }
        page.addView(status)
        page.addView(TextView(this).apply {
            text = "Study and post-game analysis only. Engine hints are disabled for active online matches."
            textSize = 11f
            setTextColor(0xFF91A2AD.toInt())
            setPadding(0, 18, 0, 0)
        })

        styleScreen(page)
        setContentView(ScrollView(this).apply { setBackgroundColor(0xFF0F0F11.toInt()); addView(page) })
        loadStartingPosition()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun fullWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
    )


    private fun styleScreen(view: View) {
        if (view is TextView) {
            view.typeface = Typeface.MONOSPACE
        }
        if (view is Button) {
            view.isAllCaps = false
            view.textSize = 12f
            view.setTextColor(0xFFC8C8C8.toInt())
            view.background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1C1C20.toInt())
                setStroke(dp(1), 0xFF37373C.toInt())
                cornerRadius = dp(2).toFloat()
            }
            view.stateListAnimator = null
        }
        if (view is EditText) {
            view.setTextColor(0xFFFFFFFF.toInt())
            view.setHintTextColor(0xFF88888F.toInt())
            view.setBackgroundColor(0xFF1C1C20.toInt())
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) styleScreen(view.getChildAt(i))
        }
    }

    private fun loadStartingPosition() {
        val start = Board().fen
        positions.clear()
        positions.add(start)
        currentPosition = 0
        renderCurrent()
    }

    private fun loadFenPosition() {
        try {
            val chess = Board()
            chess.loadFromFen(input.text.toString().trim())
            positions.clear()
            positions.add(chess.fen)
            currentPosition = 0
            movesText.text = "Single position loaded. No game moves imported."
            lastBestMove = null
            evalText.text = "Engine evaluation: not analysed"
            renderCurrent()
            status.text = "FEN loaded and validated."
            status.setTextColor(0xFF9BE7B0.toInt())
        } catch (error: Exception) {
            status.text = "Could not load that FEN. Check the position text and try again."
            status.setTextColor(0xFFFF8A80.toInt())
        }
    }

    private fun loadPgnGame() {
        try {
            val holder = PgnHolder()
            holder.loadPgn(input.text.toString())
            val game = holder.games.firstOrNull()
                ?: throw IllegalArgumentException("No PGN game found")
            game.loadMoveText()
            val chess = Board()
            val imported = mutableListOf(chess.fen)
            val moveLabels = mutableListOf<String>()
            for ((index, move) in game.halfMoves.withIndex()) {
                chess.doMove(move)
                imported.add(chess.fen)
                val moveNumber = index / 2 + 1
                val prefix = if (index % 2 == 0) "$moveNumber." else ""
                moveLabels.add("$prefix$move")
            }
            positions.clear()
            positions.addAll(imported)
            currentPosition = positions.lastIndex
            lastBestMove = null
            evalText.text = "Engine evaluation: not analysed"
            movesText.text = "Imported ${game.halfMoves.size} half-moves:\n" +
                moveLabels.chunked(8).joinToString("\n") { it.joinToString("  ") }
            val result = Regex("(1-0|0-1|1/2-1/2|\\*)\\s*$").find(input.text.toString())?.groupValues?.get(1) ?: "Unknown"
            val outcome = when (result) {
                "1-0" -> "White won"
                "0-1" -> "Black won"
                "1/2-1/2" -> "Draw"
                else -> "Result not recorded"
            }
            summaryText.text = "GAME SUMMARY\n$outcome ($result)\nMoves: ${(game.halfMoves.size + 1) / 2}\nPlies: ${game.halfMoves.size}\nFinal position loaded. Select ANALYSE THIS POSITION for a post-game engine review."
            renderCurrent()
            status.text = "PGN imported. Review the finished game and its summary below."
            status.setTextColor(0xFF9BE7B0.toInt())
        } catch (error: Exception) {
            status.text = "PGN import failed. Paste a standard PGN game and try again."
            status.setTextColor(0xFFFF8A80.toInt())
        }
    }

    private fun showPosition(index: Int) {
        if (positions.isEmpty()) return
        if (index !in positions.indices) {
            status.text = "You are at the beginning or end of this game."
            return
        }
        currentPosition = index
        lastBestMove = null
        evalText.text = "Engine evaluation: not analysed"
        renderCurrent()
    }

    private fun renderCurrent() {
        val fen = positions.getOrNull(currentPosition) ?: return
        boardView.setFen(fen)
        boardView.setBestMove(lastBestMove)
        status.text = "Position ${currentPosition + 1} of ${positions.size}"
    }

    private fun analyzePosition() {
        val fen = positions.getOrNull(currentPosition) ?: return
        analyzeButton.isEnabled = false
        evalText.text = "Stockfish is analysing…"
        status.text = "Running local analysis. This may take a few seconds."
        thread(name = "stockfish-analysis") {
            try {
                val engineFile = File(applicationInfo.nativeLibraryDir, "libstockfish.so")
                if (!engineFile.exists()) throw IllegalStateException("Engine binary is not in this APK")
                val process = ProcessBuilder(engineFile.absolutePath)
                    .redirectErrorStream(true)
                    .start()
                val writer = OutputStreamWriter(process.outputStream)
                val reader = BufferedReader(InputStreamReader(process.inputStream))
                fun send(command: String) {
                    writer.write(command + "\n")
                    writer.flush()
                }
                fun waitFor(token: String): String {
                    val lines = StringBuilder()
                    while (true) {
                        val line = reader.readLine() ?: break
                        lines.append(line).append('\n')
                        if (line.startsWith(token)) break
                    }
                    return lines.toString()
                }
                send("uci")
                waitFor("uciok")
                send("isready")
                waitFor("readyok")
                send("position fen $fen")
                send("go depth 13")
                val output = waitFor("bestmove")
                send("quit")
                process.waitFor()
                val best = Regex("bestmove\\s+(\\S+)").find(output)?.groupValues?.get(1)
                    ?: throw IllegalStateException("Engine did not return a move")
                val scoreLine = output.lineSequence().lastOrNull { it.contains(" score ") }
                val score = scoreLine?.let { parseScore(it) } ?: "Score unavailable"
                val pv = scoreLine?.let {
                    Regex("\\spv\\s+(.+)$").find(it)?.groupValues?.get(1)
                }
                runOnUiThread {
                    lastBestMove = best
                    boardView.setBestMove(best)
                    evalText.text = "Stockfish: $score   Best move: $best" +
                        if (pv.isNullOrBlank()) "" else "\nLine: $pv"
                    evalText.setTextColor(0xFF9BE7B0.toInt())
                    status.text = "Analysis complete. Evaluation is from the side-to-move perspective."
                    analyzeButton.isEnabled = true
                }
            } catch (error: Exception) {
                runOnUiThread {
                    evalText.text = "Stockfish engine unavailable"
                    status.text = error.message ?: "Could not start the chess engine."
                    status.setTextColor(0xFFFF8A80.toInt())
                    analyzeButton.isEnabled = true
                }
            }
        }
    }

    private fun parseScore(line: String): String {
        val cp = Regex("\\sscore cp (-?\\d+)").find(line)?.groupValues?.get(1)
        if (cp != null) {
            val value = cp.toInt() / 100.0
            return String.format(Locale.US, "%+.2f pawns", value)
        }
        val mate = Regex("\\sscore mate (-?\\d+)").find(line)?.groupValues?.get(1)
        return if (mate != null) "Mate in ${mate}" else "Score unavailable"
    }
}

private class ChessBoardView(context: android.content.Context) : View(context) {
    private val light = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE8DCC4.toInt() }
    private val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF78917B.toInt() }
    private val piecePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("serif", Typeface.NORMAL)
    }
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFDB6B38.toInt()
        strokeWidth = 7f
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    private var position = Array(8) { CharArray(8) { ' ' } }
    private var bestMove: String? = null
    private val glyphs = mapOf(
        'K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙",
        'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟"
    )

    fun setFen(fen: String) {
        val placement = fen.substringBefore(' ')
        val ranks = placement.split("/")
        if (ranks.size != 8) return
        val parsed = Array(8) { CharArray(8) { ' ' } }
        for (row in 0..7) {
            var col = 0
            for (symbol in ranks[row]) {
                if (symbol.isDigit()) col += symbol.digitToInt()
                else if (col < 8) parsed[row][col++] = symbol
            }
            if (col != 8) return
        }
        position = parsed
        invalidate()
    }

    fun setBestMove(move: String?) {
        bestMove = move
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
                canvas.drawText(glyphs[piece] ?: "", x + cell / 2f, y + cell * 0.80f, piecePaint)
            }
        }
        drawBestMove(canvas, left, top, cell)
    }

    private fun drawBestMove(canvas: Canvas, left: Float, top: Float, cell: Float) {
        val move = bestMove ?: return
        if (move.length < 4 || move == "(none)") return
        fun col(file: Char) = file - 'a'
        fun row(rank: Char) = 8 - rank.digitToInt()
        val fromCol = col(move[0])
        val fromRow = row(move[1])
        val toCol = col(move[2])
        val toRow = row(move[3])
        if (fromCol !in 0..7 || toCol !in 0..7 || fromRow !in 0..7 || toRow !in 0..7) return
        val sx = left + (fromCol + 0.5f) * cell
        val sy = top + (fromRow + 0.5f) * cell
        val ex = left + (toCol + 0.5f) * cell
        val ey = top + (toRow + 0.5f) * cell
        canvas.drawLine(sx, sy, ex, ey, arrowPaint)
        val angle = kotlin.math.atan2((ey - sy).toDouble(), (ex - sx).toDouble())
        val head = cell * 0.22f
        val path = Path().apply {
            moveTo(ex, ey)
            lineTo((ex - head * kotlin.math.cos(angle - 0.55)).toFloat(),
                (ey - head * kotlin.math.sin(angle - 0.55)).toFloat())
            moveTo(ex, ey)
            lineTo((ex - head * kotlin.math.cos(angle + 0.55)).toFloat(),
                (ey - head * kotlin.math.sin(angle + 0.55)).toFloat())
        }
        canvas.drawPath(path, arrowPaint)
    }
}
