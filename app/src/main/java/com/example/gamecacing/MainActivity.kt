package com.example.gamecacing

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var snakeView: SnakeView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(24, 36, 24, 36)
        }

        // Bar atas: Skor & Skor Tertinggi
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 8, 12, 16)
        }

        val tvScore = TextView(this).apply {
            text = "Skor: 0"
            setTextColor(Color.WHITE)
            textSize = 20f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tvHigh = TextView(this).apply {
            text = "Terbaik: 0"
            setTextColor(Color.parseColor("#FBBF24"))
            textSize = 20f
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        topBar.addView(tvScore)
        topBar.addView(tvHigh)
        root.addView(topBar)

        // Area Game
        snakeView = SnakeView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        root.addView(snakeView)

        // Tombol Main Lagi
        val btnRestart = Button(this).apply {
            text = "MAIN LAGI"
            setBackgroundColor(Color.parseColor("#10B981"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 16, 0, 12)
            }
            setOnClickListener { snakeView.resetGame() }
        }
        root.addView(btnRestart)

        // Kontrol D-Pad (opsional selain swipe)
        val dpad = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        fun makeDirBtn(label: String, dir: SnakeView.Direction): Button {
            return Button(this).apply {
                text = label
                textSize = 20f
                setBackgroundColor(Color.parseColor("#334155"))
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(160, 120).apply {
                    setMargins(8, 4, 8, 4)
                }
                setOnClickListener { snakeView.setDirection(dir) }
            }
        }

        val rowTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        rowTop.addView(makeDirBtn("▲", SnakeView.Direction.UP))

        val rowMid = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        rowMid.addView(makeDirBtn("◀", SnakeView.Direction.LEFT))
        rowMid.addView(makeDirBtn("▼", SnakeView.Direction.DOWN))
        rowMid.addView(makeDirBtn("▶", SnakeView.Direction.RIGHT))

        dpad.addView(rowTop)
        dpad.addView(rowMid)
        root.addView(dpad)

        snakeView.onScoreChanged = { score, high, _ ->
            tvScore.text = "Skor: $score"
            tvHigh.text = "Terbaik: $high"
        }

        setContentView(root)
    }

    override fun onPause() {
        super.onPause()
        snakeView.pauseGame()
    }

    override fun onResume() {
        super.onResume()
        snakeView.resumeGame()
    }
}
