package com.example.gamecacing

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Point
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.random.Random

class SnakeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    enum class Direction { UP, DOWN, LEFT, RIGHT }

    enum class Speed(val label: String, val baseDelayMs: Long, val minDelayMs: Long) {
        SLOW("Lambat", 320L, 180L),
        NORMAL("Sedang", 220L, 120L),
        FAST("Cepat", 140L, 75L)
    }

    private val gridCols = 18
    private val gridRows = 22
    private var cellSize = 0f
    private var boardLeft = 0f
    private var boardTop = 0f

    private val snake = mutableListOf<Point>()
    private var food = Point(10, 10)
    private var direction = Direction.RIGHT
    private var nextDirection = Direction.RIGHT

    private var isRunning = false
    private var isGameOver = false
    private var score = 0
    private var highScore = 0
    private var currentSpeed = Speed.SLOW
    private var moveDelay = currentSpeed.baseDelayMs

    private val prefs = context.getSharedPreferences("game_cacing_prefs", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())

    // Palet warna layar LCD Kalkulator klasik
    private val colorLcdBg = Color.parseColor("#9EAD86")       // Hijau-abu LCD
    private val colorLcdGrid = Color.parseColor("#8E9D76")     // Bayangan kotak LCD tipis
    private val colorLcdPixel = Color.parseColor("#1E2418")    // Piksel gelap aktif
    private val colorLcdPixelMid = Color.parseColor("#3B4730") // Badan/detail piksel
    private val colorLcdBorder = Color.parseColor("#2A3024")   // Bingkai dalam layar

    private val paintBg = Paint().apply { color = colorLcdBg }
    private val paintBorder = Paint().apply {
        color = colorLcdBorder
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val paintGrid = Paint().apply {
        color = colorLcdGrid
        strokeWidth = 2f
    }
    private val paintHead = Paint().apply {
        color = colorLcdPixel
        style = Paint.Style.FILL
    }
    private val paintBody = Paint().apply {
        color = colorLcdPixelMid
        style = Paint.Style.FILL
    }
    private val paintBodyBorder = Paint().apply {
        color = colorLcdPixel
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val paintFood = Paint().apply {
        color = colorLcdPixel
        style = Paint.Style.FILL
    }
    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorLcdPixel
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }
    private val paintOverlay = Paint().apply {
        color = Color.parseColor("#D99EAD86") // Semi transparan senada LCD
    }

    var onScoreChanged: ((score: Int, highScore: Int, gameOver: Boolean) -> Unit)? = null

    private var touchStartX = 0f
    private var touchStartY = 0f

    private val gameLoop = object : Runnable {
        override fun run() {
            if (isRunning && !isGameOver) {
                step()
                invalidate()
                handler.postDelayed(this, moveDelay)
            }
        }
    }

    init {
        highScore = prefs.getInt("high_score", 0)
        val savedSpeed = prefs.getString("speed_mode", Speed.SLOW.name)
        currentSpeed = try {
            Speed.valueOf(savedSpeed ?: Speed.SLOW.name)
        } catch (_: Exception) {
            Speed.SLOW
        }
        resetGame()
    }

    fun getSpeed(): Speed = currentSpeed

    fun setSpeed(speed: Speed) {
        currentSpeed = speed
        prefs.edit().putString("speed_mode", speed.name).apply()
        val speedUpSteps = score / 10
        moveDelay = (currentSpeed.baseDelayMs - (speedUpSteps * 3L)).coerceAtLeast(currentSpeed.minDelayMs)
    }

    fun getScoreHistory(): List<String> {
        val raw = prefs.getString("score_history", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("|").filter { it.isNotBlank() }
    }

    fun clearScoreHistory() {
        prefs.edit().remove("score_history").apply()
    }

    private fun saveScoreToHistory(finalScore: Int) {
        if (finalScore <= 0) return
        val currentList = getScoreHistory().toMutableList()
        val entry = "Skor $finalScore (${currentSpeed.label})"
        currentList.add(0, entry)
        val trimmed = currentList.take(10) // Simpan 10 riwayat terakhir
        prefs.edit().putString("score_history", trimmed.joinToString("|")).apply()
    }

    fun resetGame() {
        handler.removeCallbacks(gameLoop)
        snake.clear()
        snake.add(Point(9, 10))
        snake.add(Point(8, 10))
        snake.add(Point(7, 10))
        direction = Direction.RIGHT
        nextDirection = Direction.RIGHT
        score = 0
        moveDelay = currentSpeed.baseDelayMs
        isGameOver = false
        isRunning = true
        spawnFood()
        onScoreChanged?.invoke(score, highScore, false)
        handler.postDelayed(gameLoop, moveDelay)
        invalidate()
    }

    fun pauseGame() {
        isRunning = false
        handler.removeCallbacks(gameLoop)
    }

    fun resumeGame() {
        if (!isGameOver && !isRunning) {
            isRunning = true
            handler.postDelayed(gameLoop, moveDelay)
        }
    }

    fun setDirection(newDir: Direction) {
        if (isGameOver) return
        val invalid = (direction == Direction.UP && newDir == Direction.DOWN) ||
                (direction == Direction.DOWN && newDir == Direction.UP) ||
                (direction == Direction.LEFT && newDir == Direction.RIGHT) ||
                (direction == Direction.RIGHT && newDir == Direction.LEFT)
        if (!invalid) {
            nextDirection = newDir
        }
    }

    private fun spawnFood() {
        while (true) {
            val p = Point(Random.nextInt(gridCols), Random.nextInt(gridRows))
            if (!snake.contains(p)) {
                food = p
                break
            }
        }
    }

    private fun step() {
        direction = nextDirection
        val head = snake.first()
        val newHead = when (direction) {
            Direction.UP -> Point(head.x, head.y - 1)
            Direction.DOWN -> Point(head.x, head.y + 1)
            Direction.LEFT -> Point(head.x - 1, head.y)
            Direction.RIGHT -> Point(head.x + 1, head.y)
        }

        // Cek tabrak dinding atau badan sendiri
        if (newHead.x < 0 || newHead.x >= gridCols ||
            newHead.y < 0 || newHead.y >= gridRows ||
            snake.contains(newHead)
        ) {
            isGameOver = true
            isRunning = false
            saveScoreToHistory(score)
            onScoreChanged?.invoke(score, highScore, true)
            return
        }

        snake.add(0, newHead)
        if (newHead == food) {
            score += 10
            if (score > highScore) {
                highScore = score
                prefs.edit().putInt("high_score", highScore).apply()
            }
            // Percepat sedikit tiap makan, sesuai batas kecepatan pilihan
            if (moveDelay > currentSpeed.minDelayMs) {
                moveDelay -= 3L
            }
            spawnFood()
            onScoreChanged?.invoke(score, highScore, false)
        } else {
            snake.removeAt(snake.lastIndex)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paintBg)

        val paddingScreen = 16f
        val availW = width.toFloat() - (paddingScreen * 2)
        val availH = height.toFloat() - (paddingScreen * 2)
        val maxCellW = availW / gridCols
        val maxCellH = availH / gridRows
        cellSize = minOf(maxCellW, maxCellH)
        val boardW = cellSize * gridCols
        val boardH = cellSize * gridRows
        boardLeft = (width - boardW) / 2f
        boardTop = (height - boardH) / 2f

        // Garis grid tipis ala LCD
        for (i in 0..gridCols) {
            val x = boardLeft + i * cellSize
            canvas.drawLine(x, boardTop, x, boardTop + boardH, paintGrid)
        }
        for (j in 0..gridRows) {
            val y = boardTop + j * cellSize
            canvas.drawLine(boardLeft, y, boardLeft + boardW, y, paintGrid)
        }

        // Bingkai dalam arena
        canvas.drawRect(boardLeft, boardTop, boardLeft + boardW, boardTop + boardH, paintBorder)

        // Gambar makanan (model piksel LCD berbentuk belah ketupat/kotak kecil)
        val fPad = cellSize * 0.18f
        val fLeft = boardLeft + food.x * cellSize + fPad
        val fTop = boardTop + food.y * cellSize + fPad
        val fRight = boardLeft + (food.x + 1) * cellSize - fPad
        val fBottom = boardTop + (food.y + 1) * cellSize - fPad
        val fMidX = (fLeft + fRight) / 2f
        val fMidY = (fTop + fBottom) / 2f
        val pSize = cellSize * 0.14f
        canvas.drawRect(fMidX - pSize, fTop, fMidX + pSize, fTop + pSize * 2, paintFood)
        canvas.drawRect(fMidX - pSize, fBottom - pSize * 2, fMidX + pSize, fBottom, paintFood)
        canvas.drawRect(fLeft, fMidY - pSize, fLeft + pSize * 2, fMidY + pSize, paintFood)
        canvas.drawRect(fRight - pSize * 2, fMidY - pSize, fRight, fMidY + pSize, paintFood)

        // Gambar cacing (kotak piksel monokrom klasik)
        val pad = cellSize * 0.08f
        snake.forEachIndexed { index, point ->
            val left = boardLeft + point.x * cellSize + pad
            val top = boardTop + point.y * cellSize + pad
            val rect = RectF(left, top, left + cellSize - 2 * pad, top + cellSize - 2 * pad)
            if (index == 0) {
                canvas.drawRect(rect, paintHead)
            } else {
                canvas.drawRect(rect, paintBody)
                canvas.drawRect(rect, paintBodyBorder)
            }
        }

        // Layar Game Over ala LCD
        if (isGameOver) {
            canvas.drawRect(boardLeft, boardTop, boardLeft + boardW, boardTop + boardH, paintOverlay)
            paintText.textSize = cellSize * 1.35f
            paintText.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            canvas.drawText("GAME OVER", width / 2f, height / 2f - cellSize * 0.4f, paintText)
            paintText.textSize = cellSize * 0.72f
            paintText.typeface = Typeface.MONOSPACE
            canvas.drawText("SKOR: $score", width / 2f, height / 2f + cellSize * 0.9f, paintText)
            canvas.drawText("[ TEKAN ULANG ]", width / 2f, height / 2f + cellSize * 2.0f, paintText)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchStartX = event.x
                touchStartY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - touchStartX
                val dy = event.y - touchStartY
                val threshold = 40f
                if (abs(dx) > abs(dy) && abs(dx) > threshold) {
                    setDirection(if (dx > 0) Direction.RIGHT else Direction.LEFT)
                } else if (abs(dy) > threshold) {
                    setDirection(if (dy > 0) Direction.DOWN else Direction.UP)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
