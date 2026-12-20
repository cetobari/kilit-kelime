package com.cagatay.kilitkelime

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var statusNotif: TextView
    private lateinit var statusOverlay: TextView
    private lateinit var statusBattery: TextView
    private lateinit var preview: TextView

    private fun d(x: Int): Int = (x * resources.displayMetrics.density).toInt()

    private fun label(s: String, size: Float, color: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        return t
    }

    private fun button(s: String, bg: Int, onClick: () -> Unit): TextView {
        val t = label(s, 15f, Color.WHITE, true)
        t.gravity = Gravity.CENTER
        t.setPadding(d(16), d(12), d(16), d(12))
        val g = GradientDrawable()
        g.cornerRadius = d(22).toFloat()
        g.setColor(bg)
        t.background = g
        t.setOnClickListener { onClick() }
        return t
    }

    private fun card(): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.VERTICAL
        l.setPadding(d(18), d(16), d(18), d(16))
        val g = GradientDrawable()
        g.cornerRadius = d(20).toFloat()
        g.setColor(Color.parseColor("#1C1433"))
        l.background = g
        return l
    }

    private fun addGap(parent: LinearLayout, h: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, d(h)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val white = Color.WHITE
        val soft = Color.parseColor("#B9AFD6")
        val purple = Color.parseColor("#7C3AED")
        val dim = Color.parseColor("#2B2147")

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(d(18), d(48), d(18), d(32))

        root.addView(label("Kilit Kelime", 30f, white, true))
        root.addView(label("Telefonu her açtığında kilit ekranında yeni bir kelime ya da ipucu.", 14f, soft))
        addGap(root, 16)

        // Dil
        val langCard = card()
        langCard.addView(label("Dil", 16f, white, true))
        val group = RadioGroup(this)
        val rb1 = RadioButton(this)
        rb1.text = "İngilizce"
        rb1.setTextColor(white)
        rb1.id = 101
        val rb2 = RadioButton(this)
        rb2.text = "Almanca"
        rb2.setTextColor(white)
        rb2.id = 102
        val rb3 = RadioButton(this)
        rb3.text = "İkisi karışık (sırayla)"
        rb3.setTextColor(white)
        rb3.id = 103
        group.addView(rb1)
        group.addView(rb2)
        group.addView(rb3)
        when (Engine.mode(this)) {
            "en" -> group.check(101)
            "de" -> group.check(102)
            else -> group.check(103)
        }
        group.setOnCheckedChangeListener { _, id ->
            Engine.setMode(this, when (id) {
                101 -> "en"
                102 -> "de"
                else -> "both"
            })
            if (Engine.serviceOn(this)) LockService.refresh(this)
        }
        langCard.addView(group)
        root.addView(langCard)
        addGap(root, 12)

        // Anahtarlar
        val swCard = card()
        swCard.addView(label("Ayarlar", 16f, white, true))
        fun sw(text: String, checked: Boolean, l: (CompoundButton, Boolean) -> Unit): Switch {
            val s = Switch(this)
            s.text = text
            s.setTextColor(white)
            s.isChecked = checked
            s.setPadding(0, d(8), 0, d(8))
            s.setOnCheckedChangeListener { b, v -> l(b, v) }
            return s
        }
        swCard.addView(sw("Servis açık (ekran açılınca yenile)", Engine.serviceOn(this)) { _, v ->
            Engine.setServiceOn(this, v)
            if (v) LockService.start(this) else LockService.stop(this)
        })
        swCard.addView(sw("Kilit ekranında tam ekran kart", Engine.overlayOn(this)) { _, v ->
            Engine.setOverlay(this, v)
        })
        swCard.addView(sw("Kilit ekranı bildirimi", Engine.notifOn(this)) { _, v ->
            Engine.setNotif(this, v)
            if (Engine.serviceOn(this)) LockService.refresh(this)
        })
        root.addView(swCard)
        addGap(root, 12)

        // İzinler
        val permCard = card()
        permCard.addView(label("İzinler (Redmi / HyperOS için gerekli)", 16f, white, true))
        addGap(permCard, 8)

        statusNotif = label("", 14f, soft)
        permCard.addView(statusNotif)
        permCard.addView(button("Bildirim iznini ver", dim) { askNotif() })
        addGap(permCard, 10)

        statusOverlay = label("", 14f, soft)
        permCard.addView(statusOverlay)
        permCard.addView(button("Diğer uygulamaların üzerinde göster", dim) { askOverlay() })
        addGap(permCard, 10)

        statusBattery = label("", 14f, soft)
        permCard.addView(statusBattery)
        permCard.addView(button("Pil kısıtlamasını kaldır", dim) { askBattery() })
        addGap(permCard, 10)

        permCard.addView(label(
            "Xiaomi ek adımlar: Uygulama bilgisi > Diğer izinler bölümünde “Kilit ekranında göster” ve " +
                "“Arka planda açılır pencere göster” izinlerini aç. Ayrıca Otomatik başlatma'yı aç ve " +
                "Pil tasarrufunu “Kısıtlama yok” yap.", 13f, soft))
        addGap(permCard, 8)
        permCard.addView(button("Uygulama ayarlarını aç", dim) { openAppSettings() })
        addGap(permCard, 8)
        permCard.addView(button("Otomatik başlatma ekranı (Xiaomi)", dim) { openAutostart() })
        root.addView(permCard)
        addGap(root, 12)

        // Test
        preview = button("Kartı şimdi göster (önizleme)", purple) {
            startActivity(Intent(this, LockCardActivity::class.java))
        }
        root.addView(preview)
        addGap(root, 8)
        root.addView(button("Sonraki kart", dim) {
            Engine.advance(this)
            if (Engine.serviceOn(this)) LockService.refresh(this)
            startActivity(Intent(this, LockCardActivity::class.java))
        })

        val sv = ScrollView(this)
        sv.setBackgroundColor(Color.parseColor("#0E0A1A"))
        sv.addView(root)
        setContentView(sv)

        if (Engine.serviceOn(this)) LockService.start(this)
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
        if (Engine.serviceOn(this)) LockService.start(this)
    }

    private fun updateStatus() {
        val notifOk = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        statusNotif.text = (if (notifOk) "✓ " else "✗ ") + "Bildirim izni"
        statusOverlay.text = (if (Settings.canDrawOverlays(this)) "✓ " else "✗ ") +
            "Diğer uygulamaların üzerinde göster"
        val pm = getSystemService(PowerManager::class.java)
        statusBattery.text = (if (pm.isIgnoringBatteryOptimizations(packageName)) "✓ " else "✗ ") +
            "Pil kısıtlaması kaldırıldı"
    }

    private fun askNotif() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        } else {
            openAppSettings()
        }
    }

    private fun askOverlay() {
        startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
        )
    }

    private fun askBattery() {
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
            )
        } catch (_: Exception) {
            openAppSettings()
        }
    }

    private fun openAppSettings() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
    }

    private fun openAutostart() {
        try {
            val i = Intent()
            i.component = ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            )
            startActivity(i)
        } catch (_: Exception) {
            openAppSettings()
        }
    }
}
