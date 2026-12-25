package org.sih26168.idrlogger.ui

import android.app.Activity
import android.app.Dialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A full-screen launch celebration. Navigation state is never read or changed. */
internal object HolidayMoment {
    private var activeDialog: Dialog? = null

    fun dismissFor(activity: Activity) {
        if (activeDialog?.ownerActivity == activity) activeDialog?.dismiss()
    }

    fun showOnLaunch(activity: Activity) {
        val now = Calendar.getInstance()
        val mode = HolidaySchedule.scene(now) ?: return
        if (activity.isFinishing || activity.isDestroyed) return
        val density = activity.resources.displayMetrics.density
        fun dp(n: Int) = (n * density).toInt()
        val motionOff = runCatching {
            Settings.Global.getFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false) ||
            (activity.getSystemService(Activity.ACCESSIBILITY_SERVICE) as? AccessibilityManager)?.isTouchExplorationEnabled == true
        val dialog = Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setOwnerActivity(activity)
        activeDialog?.dismiss()
        activeDialog = dialog
        val root = FrameLayout(activity).apply { setBackgroundColor(0xFF071721.toInt()) }
        val art = HolidaySceneView(activity, mode, !motionOff)
        root.addView(art, FrameLayout.LayoutParams(-1, -1))
        fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        root.addView(label("SKIP  ↗", 13f, Color.WHITE, true).apply {
            contentDescription = "Skip celebration and open NavGhost"
            setPadding(dp(17), dp(11), dp(17), dp(11))
            setBackgroundColor(0x77314750)
            setOnClickListener { dialog.dismiss() }
        }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
            setMargins(dp(16), dp(26), dp(18), 0)
        })
        val copy = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(15), dp(12), dp(15), dp(12))
        }
        val title = when (mode) {
            HolidaySchedule.Scene.CHRISTMAS -> if (HolidaySchedule.isChristmas(now)) "Merry Christmas" else "A little winter magic"
            HolidaySchedule.Scene.NEW_YEAR_EVE -> "A new year is near"
            HolidaySchedule.Scene.NEW_YEAR -> "Happy New Year"
        }
        val subtitle = when (mode) {
            HolidaySchedule.Scene.CHRISTMAS -> "May every road lead you home."
            HolidaySchedule.Scene.NEW_YEAR_EVE -> "Here's to the journeys still ahead."
            HolidaySchedule.Scene.NEW_YEAR -> "New roads. New moments. Same spirit."
        }
        copy.addView(label("NAVGHOST  /  HOLIDAY EDITION", 11f, 0xFF94F4DD.toInt(), true))
        copy.addView(label(title, 35f, Color.WHITE, true), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9) })
        copy.addView(label(subtitle, 16f, 0xFFD9EBEB.toInt()), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
        val timer = label("", 15f, 0xFFF8DBA0.toInt(), true)
        copy.addView(timer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })
        copy.addView(label("ENTER NAVGHOST  →", 14f, 0xFF09242B.toInt(), true).apply {
            setPadding(dp(28), dp(15), dp(28), dp(15))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(30).toFloat()
                setColor(0xFF98F1DB.toInt())
            }
            setOnClickListener { dialog.dismiss() }
        }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(22) })
        root.addView(copy, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
            setMargins(dp(14), 0, dp(14), dp(38))
        })
        if (!motionOff) {
            copy.alpha = 0f
            copy.translationY = dp(25).toFloat()
            copy.animate().alpha(1f).translationY(0f).setDuration(700L).start()
        }
        val handler = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                val local = Calendar.getInstance()
                if (HolidaySchedule.scene(local) != mode) {
                    dialog.dismiss()
                    showOnLaunch(activity)
                    return
                }
                timer.text = if (mode == HolidaySchedule.Scene.NEW_YEAR) {
                    "WELCOME TO " + local.get(Calendar.YEAR) + "  ✦"
                } else {
                    val remaining = (HolidaySchedule.nextNewYear(local).timeInMillis - local.timeInMillis).coerceAtLeast(0L)
                    "NEW YEAR IN  " + TimeUnit.MILLISECONDS.toDays(remaining) + "d  " +
                        (TimeUnit.MILLISECONDS.toHours(remaining) % 24) + "h  " +
                        (TimeUnit.MILLISECONDS.toMinutes(remaining) % 60) + "m  " +
                        (TimeUnit.MILLISECONDS.toSeconds(remaining) % 60) + "s"
                }
                handler.postDelayed(this, 1_000L)
            }
        }
        dialog.setContentView(root)
        dialog.setOnDismissListener {
            handler.removeCallbacks(tick)
            art.stop()
            if (activeDialog === dialog) activeDialog = null
        }
        dialog.show()
        dialog.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        tick.run()
    }

    private class HolidaySceneView(
        context: android.content.Context,
        private val mode: HolidaySchedule.Scene,
        private val animated: Boolean,
    ) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val shape = Path()
        private val began = SystemClock.uptimeMillis()
        private var running = true
        private var sky: LinearGradient? = null
        private val cream = 0xFFF4FAF3.toInt()
        private val gold = 0xFFF5D592.toInt()

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            sky = LinearGradient(0f, 0f, 0f, h.toFloat(),
                if (mode == HolidaySchedule.Scene.CHRISTMAS)
                    intArrayOf(0xFF071624.toInt(), 0xFF16404C.toInt(), 0xFF386C71.toInt())
                else intArrayOf(0xFF0E1129.toInt(), 0xFF29224B.toInt(), 0xFF50395E.toInt()),
                null, Shader.TileMode.CLAMP)
        }

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val t = if (animated) (SystemClock.uptimeMillis() - began) / 1000f else 2.5f
            p.style = Paint.Style.FILL
            p.alpha = 255
            p.shader = sky
            c.drawRect(0f, 0f, w, h, p)
            p.shader = null
            if (mode == HolidaySchedule.Scene.CHRISTMAS) winter(c, w, h, t) else newYear(c, w, h, t)
            if (running && animated) postInvalidateDelayed(33L)
        }

        private fun fill(color: Int, alpha: Int = 255) {
            p.style = Paint.Style.FILL
            p.color = color
            p.alpha = alpha.coerceIn(0, 255)
        }

        private fun triangle(c: Canvas, x: Float, top: Float, half: Float, bottom: Float, color: Int) {
            shape.reset()
            shape.moveTo(x, top)
            shape.lineTo(x - half, bottom)
            shape.lineTo(x + half, bottom)
            shape.close()
            fill(color)
            c.drawPath(shape, p)
        }

        private fun winter(c: Canvas, w: Float, h: Float, t: Float) {
            fill(cream, 25)
            c.drawCircle(w * .79f, h * .18f, w * .14f, p)
            fill(cream, 190)
            c.drawCircle(w * .79f, h * .18f, w * .075f, p)
            for (i in 0 until 10) {
                val x = w * (i + .3f) / 10f
                triangle(c, x, h * (.52f + i % 3 * .027f), w * .055f, h * .68f, 0xFF153D47.toInt())
            }
            fill(0xFFB8DBD8.toInt(), 100)
            c.drawOval(-w * .15f, h * .62f, w * 1.15f, h * .79f, p)
            fill(0xFF0D3540.toInt())
            c.drawRect(0f, h * .73f, w, h, p)
            val cx = w * .5f
            val base = h * .655f
            p.style = Paint.Style.STROKE
            p.strokeWidth = resources.displayMetrics.density * 1.5f
            p.color = 0xFFAFE7DE.toInt()
            p.alpha = 90
            c.drawCircle(cx, h * .43f, min(w * .43f, h * .29f), p)
            fill(0xFF654539.toInt())
            c.drawRoundRect(cx - w * .028f, base - h * .09f, cx + w * .028f, base + h * .015f, 6f, 6f, p)
            triangle(c, cx, h * .32f, w * .31f, base, 0xFF0F4D4A.toInt())
            triangle(c, cx, h * .27f, w * .25f, h * .56f, 0xFF16625A.toInt())
            triangle(c, cx, h * .22f, w * .19f, h * .47f, 0xFF247569.toInt())
            p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = resources.displayMetrics.density * 3f
            p.color = cream
            p.alpha = 190
            for (j in 0 until 3) {
                val y = h * (.4f + j * .078f)
                val span = w * (.13f + j * .055f)
                c.drawArc(cx - span, y - h * .016f, cx + span, y + h * .016f, 8f, 164f, false, p)
            }
            for (i in 0 until 25) {
                val row = i / 5
                val col = i % 5
                val y = h * (.33f + row * .056f)
                val spread = w * (.075f + row * .033f)
                val x = cx + (col - 2) * spread / 2.3f
                val glow = (125 + 115 * abs(sin(t * 2.4f + i))).toInt()
                fill(if (i % 3 == 0) gold else if (i % 3 == 1) 0xFFE37D73.toInt() else 0xFFA2EFE1.toInt(), glow)
                c.drawCircle(x, y, w * .006f + i % 3, p)
            }
            star(c, cx, h * .216f, w * .037f, t)
            for (i in 0 until 3) {
                val x = cx + (i - 1) * w * .12f
                val y = base - h * .02f
                fill(if (i == 1) 0xFFB54949.toInt() else 0xFF387477.toInt())
                c.drawRoundRect(x - w * .045f, y, x + w * .045f, y + h * .043f, 5f, 5f, p)
                fill(gold)
                c.drawRect(x - w * .006f, y, x + w * .006f, y + h * .043f, p)
            }
            for (i in 0 until 66) {
                val r = w * (.002f + i % 4 * .0017f)
                val x = ((i * 79.4f + t * w * .009f + sin(t * .7f + i) * w * .018f) % (w + r * 2)).toFloat()
                val y = ((i * 129.7f + t * h * (.025f + i % 5 * .009f)) % (h * .75f)).toFloat()
                fill(Color.WHITE, 90 + i % 4 * 35)
                c.drawCircle(x, y, r, p)
            }
            // Large foreground snowballs roll and bounce across the snow.
            for (i in 0 until 3) {
                val r = w * (.018f + i * .007f)
                val x = ((t * w * (.16f + i * .03f) + i * w * .4f) % (w + r * 2)) - r
                val y = h * .705f - abs(sin(t * 3.2f + i)) * r * .55f
                fill(0xFFB6D8DA.toInt(), 120)
                c.drawCircle(x + r * .2f, y + r * .22f, r, p)
                fill(cream)
                c.drawCircle(x, y, r, p)
                fill(Color.WHITE, 190)
                c.drawCircle(x - r * .27f, y - r * .3f, r * .23f, p)
            }
        }

        private fun star(c: Canvas, x: Float, y: Float, r: Float, t: Float) {
            shape.reset()
            for (i in 0 until 10) {
                val a = -PI / 2 + i * PI / 5
                val q = if (i % 2 == 0) r else r * .45f
                val px = x + (cos(a) * q).toFloat()
                val py = y + (sin(a) * q).toFloat()
                if (i == 0) shape.moveTo(px, py) else shape.lineTo(px, py)
            }
            shape.close()
            fill(gold, (195 + 55 * abs(sin(t * 2f))).toInt())
            c.drawPath(shape, p)
            fill(gold, 28)
            c.drawCircle(x, y, r * 2.3f, p)
        }

        private fun newYear(c: Canvas, w: Float, h: Float, t: Float) {
            val cx = w * .5f
            val cy = h * .42f
            val r = w * .25f
            fill(gold, 19)
            c.drawCircle(cx, cy, r * 1.3f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = resources.displayMetrics.density * 2.3f
            p.color = gold
            p.alpha = 165
            c.drawCircle(cx, cy, r, p)
            for (i in 0 until 12) {
                val a = i * PI / 6
                c.drawLine(cx + (sin(a) * r * .83).toFloat(), cy - (cos(a) * r * .83).toFloat(),
                    cx + (sin(a) * r * .94).toFloat(), cy - (cos(a) * r * .94).toFloat(), p)
            }
            if (mode == HolidaySchedule.Scene.NEW_YEAR_EVE) {
                p.strokeCap = Paint.Cap.ROUND
                p.strokeWidth = resources.displayMetrics.density * 5f
                c.drawLine(cx, cy, cx - r * .055f, cy - r * .66f, p)
                c.drawLine(cx, cy, cx + r * .04f, cy - r * .47f, p)
            } else {
                fill(gold)
                p.typeface = android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.BOLD)
                p.textAlign = Paint.Align.CENTER
                p.textSize = w * .17f
                c.drawText(Calendar.getInstance().get(Calendar.YEAR).toString(), cx, cy + w * .06f, p)
            }
            for (i in 0 until 6) {
                val x = w * (.13f + (i % 3) * .36f)
                val y = h * (.18f + (i / 3) * .3f)
                val phase = ((t + i * .73f) % 2.8f) / 2.8f
                val reach = w * (.035f + min(1f, phase * 2.3f) * .1f)
                p.style = Paint.Style.STROKE
                p.strokeWidth = resources.displayMetrics.density * 2.2f
                p.color = if (i % 2 == 0) gold else 0xFF8EE9DF.toInt()
                p.alpha = ((1f - phase) * 210).toInt()
                for (ray in 0 until 12) {
                    val a = ray * PI / 6
                    c.drawLine(x + (cos(a) * reach * .45).toFloat(), y + (sin(a) * reach * .45).toFloat(),
                        x + (cos(a) * reach).toFloat(), y + (sin(a) * reach).toFloat(), p)
                }
            }
            for (i in 0 until 56) {
                val x = (i * 89.1f + sin(i + t) * 20f) % w
                val y = (i * 71.8f + t * (29f + i % 5 * 11f)) % (h * .76f)
                fill(if (i % 3 == 0) gold else if (i % 3 == 1) 0xFF91EADD.toInt() else 0xFFEA9EAB.toInt(), 175)
                c.drawRoundRect(x, y, x + w * .008f, y + w * .019f, 2f, 2f, p)
            }
        }

        fun stop() { running = false }
        override fun onDetachedFromWindow() { running = false; super.onDetachedFromWindow() }
    }
}
