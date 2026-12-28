package com.example.gamecacing

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var snakeView: SnakeView

    private fun makeBox(bgColor: Int, strokeColor: Int, strokeWidth: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(bgColor)
            setStroke(strokeWidth, strokeColor)
            cornerRadius = radius
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Bodi utama ala kalkulator plastik abu-abu gelap
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#2B2F36"))
            setPadding(28, 36, 28, 28)
        }

        // Label merek kalkulator kecil di atas
        val tvBrand = TextView(this).apply {
            text = "SNAKE-CALC 3000"
            setTextColor(Color.parseColor("#B0B7C3"))
            textSize = 13f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.15f
            setPadding(8, 0, 8, 12)
        }
        root.addView(tvBrand)

        // Bingkai layar LCD Kalkulator
        val screenFrame = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = makeBox(
                Color.parseColor("#9EAD86"),
                Color.parseColor("#181A1E"),
                10,
                18f
            )
            setPadding(16, 12, 16, 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        // Bar skor di dalam layar LCD
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 4, 8, 8)
        }

        val tvScore = TextView(this).apply {
            text = "SKOR: 0"
            setTextColor(Color.parseColor("#1E2418"))
            textSize = 17f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tvHigh = TextView(this).apply {
            text = "MAX: 0"
            setTextColor(Color.parseColor("#1E2418"))
            textSize = 17f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        topBar.addView(tvScore)
        topBar.addView(tvHigh)
        screenFrame.addView(topBar)

        // Area permainan LCD
        snakeView = SnakeView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        screenFrame.addView(snakeView)
        root.addView(screenFrame)

        // Baris tombol fungsi kalkulator (ULANG, KECEPATAN, RIWAYAT)
        val funcRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 22, 0, 14)
            }
        }

        fun makeFuncBtn(label: String, bgHex: String, weight: Float = 1f): Button {
            return Button(this).apply {
                text = label
                textSize = 12f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                setTextColor(Color.WHITE)
                isAllCaps = false
                background = makeBox(
                    Color.parseColor(bgHex),
                    Color.parseColor("#181A1E"),
                    4,
                    12f
                )
                layoutParams = LinearLayout.LayoutParams(0, 100, weight).apply {
                    setMargins(6, 0, 6, 0)
                }
            }
        }

        val btnRestart = makeFuncBtn("ULANG", "#C85A32") // Oranye tombol AC/C kalkulator
        val btnSpeed = makeFuncBtn("KEC: ${snakeView.getSpeed().label}", "#4A515E")
        val btnHistory = makeFuncBtn("RIWAYAT", "#4A515E")

        btnRestart.setOnClickListener { snakeView.resetGame() }

        btnSpeed.setOnClickListener {
            val speeds = SnakeView.Speed.values()
            val labels = speeds.map { "${it.label}" }.toTypedArray()
            val currentIdx = speeds.indexOf(snakeView.getSpeed())
            snakeView.pauseGame()
            AlertDialog.Builder(this)
                .setTitle("Pilih Kecepatan Ular")
                .setSingleChoiceItems(labels, currentIdx) { dialog, which ->
                    val chosen = speeds[which]
                    snakeView.setSpeed(chosen)
                    btnSpeed.text = "KEC: ${chosen.label}"
                    dialog.dismiss()
                    snakeView.resumeGame()
                }
                .setOnCancelListener { snakeView.resumeGame() }
                .show()
        }

        btnHistory.setOnClickListener {
            snakeView.pauseGame()
            val history = snakeView.getScoreHistory()
            val message = if (history.isEmpty()) {
                "Belum ada riwayat skor.\nMainkan game terlebih dahulu!"
            } else {
                history.mapIndexed { i, item -> "${i + 1}. $item" }.joinToString("\n")
            }
            AlertDialog.Builder(this)
                .setTitle("Riwayat 10 Skor Terakhir")
                .setMessage(message)
                .setPositiveButton("Tutup") { _, _ -> snakeView.resumeGame() }
                .setNeutralButton("Hapus") { _, _ ->
                    snakeView.clearScoreHistory()
                    snakeView.resumeGame()
                }
                .setOnCancelListener { snakeView.resumeGame() }
                .show()
        }

        funcRow.addView(btnRestart)
        funcRow.addView(btnSpeed)
        funcRow.addView(btnHistory)
        root.addView(funcRow)

        // Tombol D-Pad bergaya tombol fisik kalkulator
        val dpad = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 8)
        }

        fun makeDirBtn(label: String, dir: SnakeView.Direction): Button {
            return Button(this).apply {
                text = label
                textSize = 20f
                setTextColor(Color.parseColor("#E5E7EB"))
                background = makeBox(
                    Color.parseColor("#3E444F"),
                    Color.parseColor("#181A1E"),
                    4,
                    14f
                )
                layoutParams = LinearLayout.LayoutParams(175, 118).apply {
                    setMargins(10, 6, 10, 6)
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
            tvScore.text = "SKOR: $score"
            tvHigh.text = "MAX: $high"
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
