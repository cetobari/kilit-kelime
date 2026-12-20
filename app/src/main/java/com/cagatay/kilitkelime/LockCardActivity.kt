package com.cagatay.kilitkelime

import android.app.Activity
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView

class LockCardActivity : Activity() {

    private val offReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        registerReceiver(offReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
        render()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        render()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(offReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun d(x: Int): Int = (x * resources.displayMetrics.density).toInt()

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        t.gravity = Gravity.CENTER
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        return t
    }

    private fun button(label: String, bg: Int, onClick: () -> Unit): TextView {
        val t = text(label, 17f, Color.WHITE, true)
        t.setPadding(d(20), d(14), d(20), d(14))
        val g = GradientDrawable()
        g.cornerRadius = d(28).toFloat()
        g.setColor(bg)
        t.background = g
        t.setOnClickListener { onClick() }
        return t
    }

    private fun render() {
        val card = Engine.current(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL
        root.setPadding(d(24), d(72), d(24), d(40))
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#2A1651"), Color.parseColor("#05030A"))
        )

        val clock = TextClock(this)
        clock.format12Hour = "HH:mm"
        clock.format24Hour = "HH:mm"
        clock.textSize = 64f
        clock.setTextColor(Color.WHITE)
        clock.gravity = Gravity.CENTER
        root.addView(clock)

        val topSpace = View(this)
        root.addView(topSpace, LinearLayout.LayoutParams(1, 0, 1f))

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER_HORIZONTAL
        box.setPadding(d(22), d(28), d(22), d(28))
        val bg = GradientDrawable()
        bg.cornerRadius = d(28).toFloat()
        bg.setColor(Color.parseColor("#E61C1433"))
        bg.setStroke(d(1), Color.parseColor("#55A66BFF"))
        box.background = bg

        box.addView(text(card.langLabel, 13f, Color.parseColor("#A66BFF"), true))
        val sp1 = View(this)
        box.addView(sp1, LinearLayout.LayoutParams(1, d(14)))

        val title = text(card.title, if (card.isTip) 28f else 40f, Color.WHITE, true)
        box.addView(title)

        if (card.sub.isNotEmpty()) {
            val sp2 = View(this)
            box.addView(sp2, LinearLayout.LayoutParams(1, d(6)))
            box.addView(text(card.sub, 22f, Color.parseColor("#D0B3FF")))
        }

        val sp3 = View(this)
        box.addView(sp3, LinearLayout.LayoutParams(1, d(18)))
        box.addView(text(card.body, 18f, Color.parseColor("#EEE8FF")))

        if (card.body2.isNotEmpty()) {
            val sp4 = View(this)
            box.addView(sp4, LinearLayout.LayoutParams(1, d(6)))
            val tr = text(card.body2, 15f, Color.parseColor("#9C93B5"))
            tr.setTypeface(Typeface.DEFAULT, Typeface.ITALIC)
            box.addView(tr)
        }
        box.setOnClickListener { finish() }
        root.addView(box, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val bottomSpace = View(this)
        root.addView(bottomSpace, LinearLayout.LayoutParams(1, 0, 1f))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        val unlock = button("🔓  Kilidi aç", Color.parseColor("#7C3AED")) { unlockNow() }
        val close = button("Kapat", Color.parseColor("#33FFFFFF")) { finish() }
        val lp1 = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        lp1.rightMargin = d(8)
        val lp2 = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        lp2.leftMargin = d(8)
        row.addView(unlock, lp1)
        row.addView(close, lp2)
        root.addView(row, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        setContentView(root)
    }

    private fun unlockNow() {
        val km = getSystemService(KeyguardManager::class.java)
        km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() {
                finish()
            }

            override fun onDismissCancelled() {
                // kilit ekranında kal
            }
        })
    }
}
