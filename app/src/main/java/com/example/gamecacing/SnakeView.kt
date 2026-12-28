package com.example.gamecacing

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Point
import android.graphics.RectF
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

    private val gridCols = 20
    private val gridRows = 26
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
    private var moveDelay = 160L

    private val prefs = context.getSharedPreferences("game_cacing_prefs", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())

    private val paintBg = Paint().apply { color = Color.parseColor("#111827") }
    private val paintBoard = Paint().apply { color = Color.parseColor("#1F2937") }
    private val paintGrid = Paint().apply {
        color = Color.parseColor("#283548")
        strokeWidth = 2f
    }
    private val paintHead = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#10B981")
    }
    private val paintBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#34D399")
    }
    private val paintFood = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EF4444")
    }
    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = 52f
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
        resetGame()
    }

    fun resetGame() {
        handler.removeCallbacks(gameLoop)
        snake.clear()
        snake.add(Point(10, 12))
        snake.add(Point(9, 12))
        snake.add(Point(8, 12))
        direction = Direction.RIGHT
        nextDirection = Direction.RIGHT
        score = 0
        moveDelay = 160L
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
            // Percepat cacing sedikit setiap makan
            if (moveDelay > 75L) {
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

        val maxCellW = width.toFloat() / gridCols
        val maxCellH = height.toFloat() / gridRows
        cellSize = minOf(maxCellW, maxCellH)
        val boardW = cellSize * gridCols
        val boardH = cellSize * gridRows
        boardLeft = (width - boardW) / 2f
        boardTop = (height - boardH) / 2f

        // Gambar papan arena
        canvas.drawRect(boardLeft, boardTop, boardLeft + boardW, boardTop + boardH, paintBoard)

        // Gambar garis kotak tipis
        for (i in 0..gridCols) {
            val x = boardLeft + i * cellSize
            canvas.drawLine(x, boardTop, x, boardTop + boardH, paintGrid)
        }
        for (j in 0..gridRows) {
            val y = boardTop + j * cellSize
            canvas.drawLine(boardLeft, y, boardLeft + boardW, y, paintGrid)
        }

        // Gambar makanan
        val fx = boardLeft + food.x * cellSize + cellSize / 2f
        val fy = boardTop + food.y * cellSize + cellSize / 2f
        canvas.drawCircle(fx, fy, cellSize * 0.4f, paintFood)

        // Gambar cacing
        val pad = cellSize * 0.08f
        snake.forEachIndexed { index, point ->
            val left = boardLeft + point.x * cellSize + pad
            val top = boardTop + point.y * cellSize + pad
            val rect = RectF(left, top, left + cellSize - 2 * pad, top + cellSize - 2 * pad)
            canvas.drawRoundRect(
                rect,
                cellSize * 0.25f,
                cellSize * 0.25f,
                if (index == 0) paintHead else paintBody
            )
        }

        // Pesan Game Over di tengah layar
        if (isGameOver) {
            canvas.drawColor(Color.parseColor("#AA000000"))
            paintText.textSize = cellSize * 1.4f
            canvas.drawText("GAME OVER", width / 2f, height / 2f - 20f, paintText)
            paintText.textSize = cellSize * 0.75f
            canvas.drawText("Tekan Main Lagi", width / 2f, height / 2f + cellSize * 1.1f, paintText)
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
