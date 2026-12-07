package com.arapcakelime.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar
import java.util.Locale

/** Ana ekran: Ana sayfa / Kelimeler / Ayarlar sekmeleri ve alt gezinme çubuğu. */
class MainActivity : Activity() {

    private enum class Tab { HOME, WORDS, SETTINGS }

    private var tab = Tab.HOME
    private lateinit var content: FrameLayout
    private val navItems = HashMap<Tab, Pair<ImageView, TextView>>()
    private val navBgs = HashMap<Tab, FrameLayout>()

    private fun d(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this).apply { background = Ui.bg() }
        content = FrameLayout(this)
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        root.addView(bottomNav(), FrameLayout.LayoutParams(-1, d(96), Gravity.BOTTOM))
        setContentView(root)
        Ui.applyInsets(root)
    }

    override fun onResume() {
        super.onResume()
        if (Prefs.isEnabled(this)) WordService.start(this)
        show(tab)
    }

    // ---------- İzinler ve kart ----------

    private fun canOverlay() = Settings.canDrawOverlays(this)

    private fun hasNotif() = Build.VERSION.SDK_INT < 33 ||
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun batteryFree() =
        getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

    private fun missingCount() = listOf(canOverlay(), hasNotif()).count { !it }

    private fun toggleCard() {
        if (Prefs.isEnabled(this)) {
            Prefs.setEnabled(this, false)
            WordService.stop(this)
        } else {
            if (!canOverlay()) {
                Toast.makeText(this, "Önce \"Diğer uygulamaların üzerinde göster\" iznini ver", Toast.LENGTH_LONG).show()
                openOverlaySettings(); return
            }
            Prefs.setEnabled(this, true)
            WordService.start(this)
            Toast.makeText(this, "Hazır! Ekranı kilitleyip açınca kelime gelecek.", Toast.LENGTH_LONG).show()
        }
        show(tab)
    }

    private fun openOverlaySettings() =
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))

    private fun askNotif() {
        if (Build.VERSION.SDK_INT >= 33 && !hasNotif()) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    private fun askBattery() {
        if (batteryFree()) return
        try {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        show(tab)
    }

    // ---------- Sekmeler ----------

    private fun show(t: Tab) {
        tab = t
        content.removeAllViews()
        when (t) {
            Tab.HOME -> content.addView(scrollPage(homePage()))
            Tab.WORDS -> content.addView(wordsPage())
            Tab.SETTINGS -> content.addView(scrollPage(settingsPage()))
        }
        navItems.forEach { (k, p) ->
            val sel = k == t
            p.first.imageTintList = ColorStateList.valueOf(Color.parseColor(if (sel) Ui.ACCENT else "#9A9CB0"))
            p.second.setTextColor(Color.parseColor(if (sel) Ui.ACCENT else "#9A9CB0"))
            navBgs[k]?.background = if (sel) GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(Color.parseColor("#1F6C63FF"))
            } else null
        }
    }

    private fun scrollPage(v: View) = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        clipToPadding = false
        addView(v)
    }

    private fun column() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(d(20), d(16), d(20), d(120))
    }

    private fun LinearLayout.add(v: View, top: Int = 12, w: Int = -1, h: Int = -2) {
        addView(v, LinearLayout.LayoutParams(w, h).apply { topMargin = d(top) })
    }

    private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Günaydın"
        in 12..17 -> "İyi günler"
        in 18..22 -> "İyi akşamlar"
        else -> "İyi geceler"
    }

    private fun userAvatar() = if (userFemale()) R.drawable.avatar_kadin else R.drawable.avatar_erkek

    private fun userFemale() = getSharedPreferences("ayarlar", MODE_PRIVATE).getBoolean("kullanici_kadin", false)
    private fun setUserFemale(v: Boolean) = getSharedPreferences("ayarlar", MODE_PRIVATE).edit().putBoolean("kullanici_kadin", v).apply()

    // ---------- Ana sayfa ----------

    private fun homePage(): View {
        val col = column()

        // Selamlama + arama/zil
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(Ui.text(this, greeting(), 17f, Ui.SUB))
        val name = Prefs.userName(this)
        texts.addView(Ui.text(this, if (name.isBlank()) "Merhaba 👋" else "Merhaba, $name 👋", 30f, bold = true))
        top.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(Ui.iconCircle(this, R.drawable.ic_search, 46) {
            startActivity(Intent(this, DictionaryActivity::class.java))
        }, LinearLayout.LayoutParams(d(46), d(46)))
        val bellBox = FrameLayout(this)
        bellBox.addView(Ui.iconCircle(this, R.drawable.ic_bell, 46) { show(Tab.SETTINGS) }, FrameLayout.LayoutParams(d(46), d(46)))
        if (missingCount() > 0) {
            bellBox.addView(View(this).apply { background = Ui.circle(this@MainActivity, "#6C63FF") },
                FrameLayout.LayoutParams(d(10), d(10), Gravity.TOP or Gravity.END).apply { topMargin = d(2); marginEnd = d(2) })
        }
        top.addView(bellBox, LinearLayout.LayoutParams(d(46), d(46)).apply { marginStart = d(10) })
        col.add(top, 0)

        // Bugünün hedefi
        col.add(goalCard(), 22)

        // Kurulum uyarısı
        if (missingCount() > 0 || !Prefs.isEnabled(this)) {
            val msg = if (missingCount() > 0) "${missingCount()} izin eksik. Dokun ve tamamla."
                else "Kelime kartı kapalı. Açmak için dokun."
            col.add(listRow(R.drawable.ic_shield, "Kurulumu tamamla", msg, "#FFB86B", "#F58A4E") {
                if (missingCount() > 0) show(Tab.SETTINGS) else toggleCard()
            }, 18)
        }

        // Hızlı erişim
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM }
        head.addView(Ui.text(this, "Hızlı erişim", 22f, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(Ui.text(this, "Kelimeler ›", 15f, Ui.SUB).apply { isClickable = true; setOnClickListener { show(Tab.WORDS) } })
        col.add(head, 24)
        col.add(listRow(R.drawable.ic_chat, "Konuşma pratiği", "Emma, Adam, Leyla ve Kerim ile sesli konuş", "#8E7BFF", "#6C63FF") {
            startActivity(Intent(this, PracticeActivity::class.java))
        }, 12)
        col.add(listRow(R.drawable.ic_book, "Sözlük", "Türkçe ↔ İngilizce, Türkçe ↔ Arapça", "#6FA3FF", "#4E7DF5") {
            startActivity(Intent(this, DictionaryActivity::class.java))
        }, 10)
        col.add(listRow(R.drawable.ic_bolt, "Kelime kartı",
            if (Prefs.isEnabled(this)) "Açık • kilit açılınca yeni kelime gelir" else "Kapalı • açmak için dokun",
            "#5FD3A6", "#2FB68A") { toggleCard() }, 10)
        col.add(listRow(R.drawable.ic_eye, "Örnek kartı göster", "Kartın nasıl göründüğüne bak", "#FF9ACB", "#F06BA8") {
            startActivity(Intent(this, WordActivity::class.java))
        }, 10)
        return col
    }

    private fun goalCard(): View {
        val goal = Prefs.dailyGoal(this)
        val today = Prefs.todayCount(this)
        val pct = (today * 100 / goal.coerceAtLeast(1)).coerceAtMost(100)
        val card = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#5B8CFF"), Color.parseColor("#6E6BF5"), Color.parseColor("#9F72EE"))
            ).apply { cornerRadius = d(26).toFloat() }
            elevation = d(6).toFloat()
            clipToOutline = true
        }
        card.addView(ImageView(this).apply { setImageResource(R.drawable.deco_dag); alpha = 0.55f },
            FrameLayout.LayoutParams(d(200), d(110), Gravity.END or Gravity.BOTTOM))
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(d(20), d(18), d(20), d(20)) }
        val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        r1.addView(FrameLayout(this).apply {
            background = Ui.circle(this@MainActivity, "#FFFFFF")
            addView(ImageView(this@MainActivity).apply { setImageResource(R.drawable.ic_target) },
                FrameLayout.LayoutParams(d(18), d(18), Gravity.CENTER))
        }, LinearLayout.LayoutParams(d(30), d(30)))
        r1.addView(Ui.text(this, "Bugünün hedefi • $goal kelime", 15f, "#E6EEF0FF").apply { setTextColor(Color.parseColor("#E6FFFFFF")) },
            LinearLayout.LayoutParams(-2, -2).apply { marginStart = d(10) })
        inner.addView(r1)

        val r2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val tcol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tcol.addView(TextView(this).apply {
            text = if (pct >= 100) "Hedef tamam! 🎉" else if (today == 0) "Hadi başlayalım!" else "Devam et!"
            setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 27f)
            setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
        })
        tcol.addView(TextView(this).apply {
            text = if (pct >= 100) "Bugün $today kelime gördün." else "Hedefinin %$pct kadarına ulaştın."
            setTextColor(Color.parseColor("#E6FFFFFF")); setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        })
        r2.addView(tcol, LinearLayout.LayoutParams(0, -2, 1f))
        r2.addView(Ui.iconCircle(this, R.drawable.ic_chevron, 50, Ui.ACCENT) {
            startActivity(Intent(this, WordActivity::class.java))
        }, LinearLayout.LayoutParams(d(50), d(50)))
        inner.addView(r2, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })

        val r3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val track = FrameLayout(this).apply {
            background = GradientDrawable().apply { cornerRadius = d(8).toFloat(); setColor(Color.parseColor("#4DFFFFFF")) }
        }
        val fill = View(this).apply {
            background = GradientDrawable().apply { cornerRadius = d(8).toFloat(); setColor(Color.WHITE) }
        }
        track.addView(fill, FrameLayout.LayoutParams(0, -1))
        track.post { fill.layoutParams = FrameLayout.LayoutParams(track.width * pct / 100, -1) }
        r3.addView(track, LinearLayout.LayoutParams(0, d(12), 1f))
        r3.addView(TextView(this).apply {
            text = "%$pct"; setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = d(12) })
        inner.addView(r3, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(16) })

        card.addView(inner, FrameLayout.LayoutParams(-1, -2))
        return card
    }

    private fun listRow(icon: Int, title: String, sub: String, c1: String, c2: String, onClick: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(16), d(16), d(14), d(16))
            isClickable = true
            setOnClickListener { onClick() }
        }
        Ui.card(this, row, 22)
        row.addView(Ui.badge(this, icon, c1, c2, 44).also { b ->
            (b.getChildAt(0) as ImageView).imageTintList = ColorStateList.valueOf(Color.WHITE)
        }, LinearLayout.LayoutParams(d(44), d(44)))
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        t.addView(Ui.text(this, title, 17f, bold = true))
        t.addView(Ui.text(this, sub, 14f, Ui.SUB))
        row.addView(t, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = d(14) })
        row.addView(Ui.icon(this, R.drawable.ic_chevron, "#A3A5B8"), LinearLayout.LayoutParams(d(20), d(20)))
        return row
    }

    // ---------- Kelimeler ----------

    private fun wordsPage(): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(d(20), d(28), d(20), 0)
        }
        page.addView(Ui.text(this, "Kelimeler", 30f, bold = true))
        page.addView(Ui.text(this, "Kilit ekranında hangi dilin kelimeleri gelsin?", 15f, Ui.SUB),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(4) })

        val mode = Prefs.mode(this)
        val pills = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(Prefs.MOD_AR to "Arapça", Prefs.MOD_EN to "İngilizce", Prefs.MOD_IKISI to "İkisi").forEachIndexed { i, (code, label) ->
            pills.addView(Ui.pill(this, label, code == mode) { Prefs.setMode(this, code); show(Tab.WORDS) },
                LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) marginStart = d(8) })
        }
        page.addView(pills, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(14) })

        val search = EditText(this).apply {
            hint = "Kelimelerde ara…"
            setHintTextColor(Color.parseColor("#9A9CB0"))
            setTextColor(Color.parseColor(Ui.TEXT))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            inputType = InputType.TYPE_CLASS_TEXT
            maxLines = 1
            setPadding(d(18), d(12), d(18), d(12))
            background = Ui.glass(this@MainActivity, 24, "#F2FFFFFF", "#FFFFFFFF")
            elevation = d(1).toFloat()
        }
        page.addView(search, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(12) })

        val all = when (mode) {
            Prefs.MOD_EN -> Words.ingilizce
            Prefs.MOD_IKISI -> Words.all
            else -> Words.arapca
        }
        val adapter = WordAdapter(all)
        val list = ListView(this).apply {
            divider = null
            dividerHeight = d(8)
            clipToPadding = false
            setPadding(0, d(12), 0, d(120))
            isVerticalScrollBarEnabled = false
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            this.adapter = adapter
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { adapter.filter(s?.toString() ?: "") }
        })
        page.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        return page
    }

    private inner class WordAdapter(private val source: List<Word>) : BaseAdapter() {
        private var items: List<Word> = source
        private val harakat = Regex("[\\u064B-\\u0652\\u0670\\u0640]")

        fun filter(q: String) {
            val n = q.trim().lowercase(Locale("tr"))
            items = if (n.isEmpty()) source else source.filter {
                it.kelime.replace(harakat, "").lowercase(Locale("tr")).contains(n.replace(harakat, "")) ||
                    it.turkce.lowercase(Locale("tr")).contains(n) || it.okunus.lowercase(Locale("tr")).contains(n)
            }
            notifyDataSetChanged()
        }

        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val w = items[position]
            val row = (convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(d(16), d(12), d(14), d(12))
                Ui.card(this@MainActivity, this, 18)
                val left = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
                left.addView(Ui.text(this@MainActivity, "", 20f, bold = true).apply { tag = "k" })
                left.addView(Ui.text(this@MainActivity, "", 13f, Ui.ACCENT).apply { tag = "o" })
                addView(left, LinearLayout.LayoutParams(0, -2, 1f))
                addView(Ui.text(this@MainActivity, "", 15f, Ui.SUB).apply {
                    tag = "t"; gravity = Gravity.END; maxWidth = d(170)
                }, LinearLayout.LayoutParams(-2, -2))
            }
            row.findViewWithTag<TextView>("k").apply {
                text = w.kelime
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (w.arapcaMi) 24f else 19f)
                textDirection = View.TEXT_DIRECTION_LTR
            }
            row.findViewWithTag<TextView>("o").text = when {
                Prefs.isLearned(this@MainActivity, w) -> "${w.okunus}  •  ✓ Öğrendim"
                Prefs.isMore(this@MainActivity, w) -> "${w.okunus}  •  ★ Daha fazla"
                else -> w.okunus
            }
            row.findViewWithTag<TextView>("t").text = w.turkce
            return row
        }
    }

    // ---------- Ayarlar ----------

    private fun settingsPage(): View {
        val col = column()
        col.add(Ui.text(this, "Ayarlar", 30f, bold = true), 0)

        // Profil kartı
        val prof = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(d(16), d(16), d(16), d(16))
            isClickable = true
            setOnClickListener { askName() }
        }
        Ui.card(this, prof, 26)
        prof.addView(ImageView(this).apply {
            setImageResource(userAvatar()); scaleType = ImageView.ScaleType.CENTER_CROP; Ui.clipCircle(this)
        }, LinearLayout.LayoutParams(d(60), d(60)))
        val pt = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val nm = Prefs.userName(this)
        pt.addView(Ui.text(this, if (nm.isBlank()) "Adını ekle" else nm, 20f, bold = true))
        pt.addView(Ui.text(this, "Selamlamada kullanılır • değiştirmek için dokun", 13f, Ui.SUB))
        prof.addView(pt, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = d(14) })
        col.add(prof, 16)

        val modeLabel = when (Prefs.mode(this)) { Prefs.MOD_EN -> "İngilizce"; Prefs.MOD_IKISI -> "İkisi"; else -> "Arapça" }
        col.add(menuCard(listOf(
            menuRow(R.drawable.ic_bolt, "Kelime kartı", value = if (Prefs.isEnabled(this)) "Açık" else "Kapalı",
                badge = !Prefs.isEnabled(this)) { toggleCard() },
            menuRow(R.drawable.ic_globe, "Kelime dili", value = modeLabel) {
                val next = when (Prefs.mode(this)) { Prefs.MOD_AR -> Prefs.MOD_EN; Prefs.MOD_EN -> Prefs.MOD_IKISI; else -> Prefs.MOD_AR }
                Prefs.setMode(this, next); show(Tab.SETTINGS)
            },
            menuRow(R.drawable.ic_target, "Günlük hedef", value = "${Prefs.dailyGoal(this)} kelime") {
                val goals = listOf(10, 20, 30, 50)
                val i = goals.indexOf(Prefs.dailyGoal(this))
                Prefs.setDailyGoal(this, goals[(i + 1) % goals.size]); show(Tab.SETTINGS)
            },
            menuRow(R.drawable.ic_user, "Avatarım", value = if (userFemale()) "Kadın" else "Erkek") {
                setUserFemale(!userFemale()); show(Tab.SETTINGS)
            }
        )), 16)

        col.add(Ui.text(this, "İzinler", 15f, Ui.SUB, bold = true).apply { setPadding(d(6), 0, 0, 0) }, 22)
        col.add(menuCard(listOf(
            menuRow(R.drawable.ic_layers, "Üstte gösterme izni", value = if (canOverlay()) "✓" else null,
                badge = !canOverlay(), badgeText = "Gerekli") { openOverlaySettings() },
            menuRow(R.drawable.ic_bell, "Bildirim izni", value = if (hasNotif()) "✓" else null,
                badge = !hasNotif(), badgeText = "Gerekli") { askNotif() },
            menuRow(R.drawable.ic_battery, "Pil kısıtlamasını kaldır", value = if (batteryFree()) "✓" else null,
                badge = !batteryFree(), badgeText = "Önerilir") { askBattery() }
        )), 8)

        col.add(menuCard(listOf(
            menuRow(R.drawable.ic_chat, "Konuşma pratiği") { startActivity(Intent(this, PracticeActivity::class.java)) },
            menuRow(R.drawable.ic_book, "Sözlük") { startActivity(Intent(this, DictionaryActivity::class.java)) },
            menuRow(R.drawable.ic_info, "Yardım") { showHelp() }
        )), 16)

        col.add(Ui.text(this, "Arapça Kelime • sürüm ${packageManager.getPackageInfo(packageName, 0).versionName}", 12f, "#A3A5B8").apply {
            gravity = Gravity.CENTER
        }, 22)
        return col
    }

    private fun menuCard(rows: List<View>): View {
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(d(8), d(8), d(8), d(8)) }
        Ui.card(this, card, 28)
        rows.forEach { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        return card
    }

    private fun menuRow(icon: Int, title: String, value: String? = null, badge: Boolean = false,
                        badgeText: String = "Kapalı", onClick: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(d(14), d(16), d(14), d(16))
            isClickable = true
            background = android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#14000000")), null,
                GradientDrawable().apply { cornerRadius = d(20).toFloat(); setColor(Color.WHITE) })
            setOnClickListener { onClick() }
        }
        row.addView(Ui.icon(this, icon), LinearLayout.LayoutParams(d(26), d(26)))
        row.addView(Ui.text(this, title, 18f), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = d(18) })
        if (badge) {
            row.addView(TextView(this).apply {
                text = "⚡ $badgeText"
                setTextColor(Color.parseColor("#3A0F3A"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
                setPadding(d(10), d(4), d(10), d(4))
                background = GradientDrawable().apply {
                    cornerRadius = d(10).toFloat(); setColor(Color.parseColor("#F6C9F7"))
                    setStroke(d(1), Color.parseColor("#E9A8EC"))
                }
            })
        } else if (value != null) {
            row.addView(Ui.text(this, value, 15f, if (value == "✓") "#2FB68A" else Ui.SUB, bold = value == "✓"))
        }
        return row
    }

    private fun askName() {
        val input = EditText(this).apply {
            setText(Prefs.userName(this@MainActivity))
            hint = "Adın"
            setPadding(d(20), d(14), d(20), d(14))
        }
        AlertDialog.Builder(this)
            .setTitle("Adın")
            .setView(input)
            .setPositiveButton("Kaydet") { _, _ -> Prefs.setUserName(this, input.text.toString()); show(tab) }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun showHelp() {
        AlertDialog.Builder(this)
            .setTitle("Yardım")
            .setMessage(
                "• Kelime kartı: Ayarlardan \"Üstte gösterme\" ve \"Bildirim\" izinlerini ver, sonra Kelime kartını aç.\n\n" +
                    "• Xiaomi, Huawei, Oppo gibi telefonlarda uygulama ayarlarından \"Otomatik başlatma\" iznini de açman gerekebilir.\n\n" +
                    "• Konuşma pratiği: İngilizce sesler telefonun içinde üretilir. Arapça için telefonun Google Arapça sesi gerekir.\n\n" +
                    "• Sözlük: Her dil paketi ilk kullanımda bir kez indirilir (yaklaşık 30 MB), sonra internetsiz çalışır."
            )
            .setPositiveButton("Tamam", null)
            .show()
    }

    // ---------- Alt gezinme çubuğu ----------

    private fun bottomNav(): View {
        val wrap = FrameLayout(this)
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(6), 0, d(6), 0)
            background = Ui.glass(this@MainActivity, 30, "#F7FFFFFF", "#FFFFFFFF")
            elevation = d(8).toFloat()
        }
        fun item(t: Tab?, icon: Int, label: String, onClick: () -> Unit): View {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                isClickable = true; setOnClickListener { onClick() }
            }
            val ibg = FrameLayout(this)
            val iv = Ui.icon(this, icon, "#9A9CB0")
            ibg.addView(iv, FrameLayout.LayoutParams(d(24), d(24), Gravity.CENTER))
            box.addView(ibg, LinearLayout.LayoutParams(d(42), d(34)))
            val tv = Ui.text(this, label, 11f, "#9A9CB0")
            box.addView(tv)
            if (t != null) { navItems[t] = iv to tv; navBgs[t] = ibg }
            return box
        }
        bar.addView(item(Tab.HOME, R.drawable.ic_home, "Ana sayfa") { show(Tab.HOME) }, LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(item(null, R.drawable.ic_book, "Sözlük") {
            startActivity(Intent(this, DictionaryActivity::class.java))
        }, LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(View(this), LinearLayout.LayoutParams(d(70), -1))
        bar.addView(item(Tab.WORDS, R.drawable.ic_list, "Kelimeler") { show(Tab.WORDS) }, LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(item(Tab.SETTINGS, R.drawable.ic_toggle, "Ayarlar") { show(Tab.SETTINGS) }, LinearLayout.LayoutParams(0, -1, 1f))
        wrap.addView(bar, FrameLayout.LayoutParams(-1, d(70), Gravity.BOTTOM).apply {
            setMargins(d(14), 0, d(14), d(14))
        })
        // Ortadaki yuvarlak düğme: konuşma pratiği
        val fab = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#6F8BFF"), Color.parseColor("#7466FF"))).apply { shape = GradientDrawable.OVAL }
            elevation = d(12).toFloat()
            isClickable = true
            setOnClickListener { startActivity(Intent(this@MainActivity, PracticeActivity::class.java)) }
            addView(ImageView(this@MainActivity).apply { setImageResource(R.drawable.ic_mic) },
                FrameLayout.LayoutParams(d(28), d(28), Gravity.CENTER))
        }
        wrap.addView(fab, FrameLayout.LayoutParams(d(68), d(68), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        return wrap
    }
}
