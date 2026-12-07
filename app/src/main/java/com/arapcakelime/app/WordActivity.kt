package com.arapcakelime.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Kilit açılınca gelen kelime kartı: ekranın ortasında, içeriği kadar büyük buzlu cam kart.
 * Ortada kelime (Arapça / İngilizce), altında okunuş ve Türkçe anlam.
 */
class WordActivity : Activity() {

    private lateinit var tvNo: TextView
    private lateinit var tvAr: TextView
    private lateinit var tvOk: TextView
    private lateinit var tvTr: TextView
    private var current = -1
    private lateinit var cbLearned: LinearLayout
    private lateinit var cbMore: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        val saved = savedInstanceState?.getInt(KEY_CURRENT, -1) ?: -1
        if (saved in Words.all.indices) render(saved) else show(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        show(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_CURRENT, current)
    }

    private fun show(i: Intent?) {
        val idx = i?.getIntExtra(EXTRA_INDEX, -1) ?: -1
        render(if (idx in Words.all.indices) idx else Prefs.nextIndex(this))
    }

    private fun render(index: Int) {
        current = index
        val w = Words.all[index]
        val list = if (w.arapcaMi) Words.arapca else Words.ingilizce
        val no = if (w.arapcaMi) index + 1 else index - Words.arapca.size + 1
        tvNo.text = "${if (w.arapcaMi) "Arapça" else "İngilizce"} kelime  •  $no / ${list.size}"
        tvAr.textDirection = if (w.arapcaMi) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        tvAr.text = w.kelime
        tvOk.text = w.okunus
        tvTr.text = w.turkce
        styleCheck(cbLearned, Prefs.isLearned(this, w), "#5FD3A6", "#2FB68A")
        styleCheck(cbMore, Prefs.isMore(this, w), "#8E7BFF", "#6C63FF")
    }

    // ---------- Arayüz ----------

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private fun shadow(tv: TextView) = tv.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)

    private fun buildUi() {
        // Pencere: arkada kendi ekranın görünür, Android 12+ bulanıklaşır
        if (Build.VERSION.SDK_INT >= 31) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = 50.dp() }
        }
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#4D1C1C28"))
            // Kartın dışına dokununca kapat
            setOnClickListener { finish() }
        }

        // Buzlu cam kart
        val card = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#F2FFFFFF"), Color.parseColor("#E6F1EFFD"))
            ).apply {
                cornerRadius = 30.dp().toFloat()
                setStroke(3, Color.parseColor("#FFFFFFFF"))
            }
            clipToOutline = true
            elevation = 16.dp().toFloat()
            isClickable = true // kartın içine dokunmak kapatmasın
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22.dp(), 26.dp(), 22.dp(), 14.dp())
        }

        // Başlık: kelimenin kendisi
        tvAr = TextView(this).apply {
            setTextColor(Color.parseColor("#1C1C28"))
            gravity = Gravity.CENTER
            maxLines = 1
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setAutoSizeTextTypeUniformWithConfiguration(26, 76, 2, TypedValue.COMPLEX_UNIT_SP)
        }
        shadow(tvAr)

        // Alt başlık: dil ve sıra
        tvNo = TextView(this).apply {
            setTextColor(Color.parseColor("#7B7D92"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
        }
        shadow(tvNo)

        tvOk = TextView(this)
        tvTr = TextView(this)

        val mw = -1
        val wc = -2
        content.addView(tvAr, LinearLayout.LayoutParams(mw, 96.dp()))
        content.addView(tvNo, LinearLayout.LayoutParams(mw, wc).apply { topMargin = 2.dp() })
        content.addView(field(R.drawable.ic_ses, "Okunuşu", tvOk, 18f, bold = false),
            LinearLayout.LayoutParams(mw, wc).apply { topMargin = 22.dp() })
        content.addView(field(R.drawable.ic_ceviri, "Türkçe anlamı", tvTr, 20f, bold = true),
            LinearLayout.LayoutParams(mw, wc).apply { topMargin = 14.dp() })

        // Yeşil degrade düğme
        val ok = TextView(this).apply {
            text = "Tamam"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#5B8CFF"), Color.parseColor("#7466FF"), Color.parseColor("#9A6BF0"))
            ).apply { cornerRadius = 16.dp().toFloat() }
            elevation = 4.dp().toFloat()
            isClickable = true
            isFocusable = true
            setOnClickListener { finish() }
        }
        // Öğrendim / Daha fazla göster
        val checks = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        cbLearned = checkBox("Öğrendim") {
            if (current < 0) return@checkBox
            val w = Words.all[current]
            Prefs.setLearned(this, w, !Prefs.isLearned(this, w))
            render(current)
            if (Prefs.isLearned(this, w)) android.widget.Toast.makeText(this, "Bu kelime bir daha gösterilmeyecek", android.widget.Toast.LENGTH_SHORT).show()
        }
        cbMore = checkBox("Daha fazla göster") {
            if (current < 0) return@checkBox
            val w = Words.all[current]
            Prefs.setMore(this, w, !Prefs.isMore(this, w))
            render(current)
        }
        checks.addView(cbLearned, LinearLayout.LayoutParams(0, wc, 1f))
        checks.addView(cbMore, LinearLayout.LayoutParams(0, wc, 1f).apply { marginStart = 10.dp() })
        content.addView(checks, LinearLayout.LayoutParams(mw, wc).apply { topMargin = 14.dp() })

        content.addView(ok, LinearLayout.LayoutParams(mw, 54.dp()).apply { topMargin = 18.dp() })

        // "Başka kelime? Sonraki"
        val next = TextView(this).apply {
            val s = "Başka bir kelime?  Sonraki"
            val start = s.indexOf("Sonraki")
            text = SpannableString(s).apply {
                setSpan(ForegroundColorSpan(Color.parseColor("#6C63FF")), start, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(StyleSpan(Typeface.BOLD), start, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            setTextColor(Color.parseColor("#7B7D92"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            setPadding(0, 12.dp(), 0, 12.dp())
            isClickable = true
            setOnClickListener { render(Prefs.nextIndex(this@WordActivity)) }
        }
        shadow(next)
        content.addView(next, LinearLayout.LayoutParams(mw, wc).apply { topMargin = 4.dp() })

        card.addView(content, FrameLayout.LayoutParams(-1, -2))
        root.addView(card, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply {
            setMargins(24.dp(), 0, 24.dp(), 0)
        })

        setContentView(root)
    }

    /** Cam kutu: solda simge, üstte küçük etiket, altında değer. */
    private fun field(icon: Int, label: String, value: TextView, size: Float, bold: Boolean): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(18.dp(), 12.dp(), 18.dp(), 12.dp())
            minimumHeight = 64.dp()
            background = GradientDrawable().apply {
                cornerRadius = 16.dp().toFloat()
                setColor(Color.parseColor("#B3FFFFFF"))
                setStroke(2, Color.parseColor("#E6E3F6"))
            }
        }
        val iv = ImageView(this).apply { setImageResource(icon); imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#6C63FF")) }
        box.addView(iv, LinearLayout.LayoutParams(22.dp(), 22.dp()))

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val lb = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#7B7D92"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        }
        value.apply {
            setTextColor(Color.parseColor("#1C1C28"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        }
        shadow(lb); shadow(value)
        col.addView(lb)
        col.addView(value)
        box.addView(col, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = 18.dp() })
        return box
    }

    /** Tik kutusu: solda kare işaret, sağda yazı. */
    private fun checkBox(label: String, onClick: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12.dp(), 12.dp(), 10.dp(), 12.dp())
            background = GradientDrawable().apply {
                cornerRadius = 16.dp().toFloat()
                setColor(Color.parseColor("#B3FFFFFF"))
                setStroke(2, Color.parseColor("#E6E3F6"))
            }
            isClickable = true
            setOnClickListener { onClick() }
            val box = FrameLayout(this@WordActivity).apply { tag = "box" }
            box.addView(TextView(this@WordActivity).apply {
                tag = "tick"; text = "✓"; gravity = Gravity.CENTER
                setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            }, FrameLayout.LayoutParams(-1, -1))
            addView(box, LinearLayout.LayoutParams(24.dp(), 24.dp()))
            addView(TextView(this@WordActivity).apply {
                text = label
                setTextColor(Color.parseColor("#1C1C28"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                maxLines = 2
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = 10.dp() })
        }

    private fun styleCheck(cb: LinearLayout, checked: Boolean, c1: String, c2: String) {
        val box = cb.findViewWithTag<FrameLayout>("box")
        box.background = if (checked) GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor(c1), Color.parseColor(c2))).apply { cornerRadius = 7.dp().toFloat() }
        else GradientDrawable().apply {
            cornerRadius = 7.dp().toFloat(); setColor(Color.WHITE); setStroke(2.dp(), Color.parseColor("#C9C6E4"))
        }
        box.findViewWithTag<TextView>("tick").visibility = if (checked) View.VISIBLE else View.INVISIBLE
        (cb.background as? GradientDrawable)?.setStroke(2, Color.parseColor(if (checked) c2 else "#E6E3F6"))
    }

    companion object {
        const val EXTRA_INDEX = "index"
        private const val KEY_CURRENT = "current"
    }
}
