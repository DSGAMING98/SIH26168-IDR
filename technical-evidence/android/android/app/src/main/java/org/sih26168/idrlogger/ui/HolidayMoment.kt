package org.sih26168.idrlogger.ui

import android.app.Activity
import android.app.Dialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.sin

/** A seasonal presentation only; it never reads or changes navigation state. */
internal object HolidayMoment {
    fun countdownBanner(activity: Activity): View {
        val density = activity.resources.displayMetrics.density
        val banner = TextView(activity).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, (7 * density).toInt(), 8, (7 * density).toInt())
            setBackgroundColor(0xFF15525A.toInt())
            contentDescription = "Local New Year countdown"
        }
        val handler = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                val now = Calendar.getInstance()
                val inSeason = HolidaySchedule.isCountdownWeek(now)
                banner.visibility = if (inSeason) View.VISIBLE else View.GONE
                if (inSeason) {
                    val newYear = HolidaySchedule.nextNewYear(now)
                    val greeting = if (now.get(Calendar.DAY_OF_MONTH) == 25) "Merry Christmas" else "The New Year is almost here"
                    banner.text = "✦  $greeting  ·  New Year in ${countdownText(newYear.timeInMillis - now.timeInMillis)}  ✦"
                }
                handler.postDelayed(this, 30_000L)
            }
        }
        banner.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) { tick.run() }
            override fun onViewDetachedFromWindow(v: View) { handler.removeCallbacks(tick) }
        })
        return banner
    }

    private fun countdownText(remainingMillis: Long): String {
        val remaining = remainingMillis.coerceAtLeast(0L)
        return "${TimeUnit.MILLISECONDS.toDays(remaining)}d ${TimeUnit.MILLISECONDS.toHours(remaining) % 24}h ${TimeUnit.MILLISECONDS.toMinutes(remaining) % 60}m"
    }

    fun showIfChristmas(activity: Activity) {
        val now = Calendar.getInstance()
        if (!HolidaySchedule.isChristmas(now)) return
        val key = "christmas_${now.get(Calendar.YEAR)}"
        val prefs = activity.getSharedPreferences("holiday_moments", Activity.MODE_PRIVATE)
        if (prefs.getBoolean(key, false)) return
        prefs.edit().putBoolean(key, true).apply()

        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val dialog = Dialog(activity)
        val scene = FrameLayout(activity).apply { setBackgroundColor(0xFF071827.toInt()) }
        val snowfall = Snowfall(activity)
        scene.addView(snowfall, FrameLayout.LayoutParams(-1, -1))
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(30), dp(28), dp(30))
        }
        fun line(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        content.addView(line("✦  NAVGHOST  ✦", 14f, 0xFF78F5E1.toInt(), true))
        content.addView(line("Merry Christmas", 35f, Color.WHITE, true), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })
        content.addView(line("May every road lead you home.", 17f, 0xFFD8E8F1.toInt()), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        content.addView(line("A little light for the longest journeys.", 13f, 0xFF91B5C3.toInt()), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val countdown = line("", 16f, 0xFF78F5E1.toInt(), true)
        content.addView(countdown, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(35) })
        val continueButton = line("CONTINUE TO THE MAP  →", 14f, Color.WHITE, true).apply {
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setBackgroundColor(0xFF177E83.toInt())
            setOnClickListener { dialog.dismiss() }
        }
        content.addView(continueButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(30) })
        scene.addView(content, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        val handler = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                val current = Calendar.getInstance()
                val newYear = HolidaySchedule.nextNewYear(current)
                countdown.text = "NEW YEAR IN  ${countdownText(newYear.timeInMillis - current.timeInMillis)}"
                handler.postDelayed(this, 30_000L)
            }
        }
        dialog.setContentView(scene)
        dialog.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        dialog.setOnDismissListener { handler.removeCallbacks(tick); snowfall.stop() }
        dialog.show()
        dialog.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        tick.run()
    }

    private class Snowfall(context: android.content.Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAAE5FAFF.toInt() }
        private var running = true
        private var frame = 0L
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            for (i in 0 until 65) {
                val x = ((i * 71.37 + sin(frame / 42.0 + i) * 16.0) % width).toFloat()
                val y = ((i * 113.91 + frame * (0.7 + i % 4 * 0.3)) % height).toFloat()
                paint.alpha = 65 + i % 4 * 35
                canvas.drawCircle(x, y, (1.2 + i % 3).toFloat(), paint)
            }
            frame++
            if (running) postInvalidateDelayed(32)
        }
        fun stop() { running = false }
    }
}
