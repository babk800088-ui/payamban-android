package ir.payamban.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private var filter = "همه"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 24, 40)
        window.navigationBarColor = Color.rgb(16, 24, 40)
        buildUi()
    }

    override fun onResume() { super.onResume(); if (::list.isInitialized) render() }

    private fun buildUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 10)
            setBackgroundColor(Color.rgb(245, 247, 251))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
            setBackgroundColor(Color.rgb(16, 24, 40))
        }
        header.addView(label("پیام‌نگهدار", 27, Color.WHITE, true))
        header.addView(label("بایگانی اعلان‌های پیام‌رسان‌ها", 14, Color.rgb(203, 213, 225)))
        root.addView(header, LinearLayout.LayoutParams(-1, -2))
        val access = Button(this).apply {
            text = "فعال‌سازی دسترسی اعلان‌ها"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        root.addView(access, LinearLayout.LayoutParams(-1, -2))
        root.addView(label("فقط اعلان‌هایی ذخیره می‌شوند که متن پیام در اعلان گوشی نمایش داده شود.", 13, Color.DKGRAY))
        search = EditText(this).apply {
            hint = "جست‌وجو در پیام‌های ذخیره‌شده"
            textSize = 14f
            isSingleLine = true
        }
        root.addView(search, LinearLayout.LayoutParams(-1, -2))
        search.addTextChangedListener(SimpleWatcher { render() })
        val filters = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf("همه", "واتساپ", "تلگرام").forEach { name ->
            filters.addView(Button(this).apply {
                text = name
                setOnClickListener { filter = name; render() }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(filters)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 8, 0, 8) }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "حذف همه پیام‌های ذخیره‌شده"
            setOnClickListener {
                android.app.AlertDialog.Builder(this@MainActivity)
                    .setMessage("همه پیام‌های ذخیره‌شده پاک شوند؟")
                    .setNegativeButton("انصراف", null)
                    .setPositiveButton("حذف") { _, _ ->
                        getSharedPreferences("payamban_store", MODE_PRIVATE).edit().remove("messages").apply()
                        render()
                    }.show()
            }
        })
        setContentView(root)
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size.toFloat(); setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            gravity = Gravity.RIGHT
            setPadding(0, 5, 0, 5)
        }

    private fun render() {
        list.removeAllViews()
        val raw = getSharedPreferences("payamban_store", MODE_PRIVATE).getString("messages", "[]") ?: "[]"
        val data = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val q = search.text.toString().trim().lowercase(Locale.ROOT)
        val items = (0 until data.length()).mapNotNull { data.optJSONObject(it) }
            .filter { (filter == "همه" || it.optString("app") == filter) &&
                (q.isBlank() || it.optString("body").lowercase(Locale.ROOT).contains(q) ||
                    it.optString("sender").lowercase(Locale.ROOT).contains(q)) }
        if (items.isEmpty()) {
            list.addView(label(if (data.length() == 0) "هنوز پیامی ذخیره نشده است. ابتدا دسترسی اعلان‌ها را فعال کنید." else "موردی پیدا نشد.", 15, Color.GRAY))
            return
        }
        items.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 12, 16, 12)
                setBackgroundColor(Color.WHITE)
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            top.addView(label(item.optString("sender"), 15, Color.rgb(25, 45, 75), true), LinearLayout.LayoutParams(0, -2, 1f))
            top.addView(label(item.optString("app"), 12, Color.rgb(20, 130, 110), true))
            card.addView(top)
            card.addView(label(item.optString("body"), 15, Color.DKGRAY))
            val date = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale("fa")).format(Date(item.optLong("time")))
            card.addView(label(date, 11, Color.GRAY))
            val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = 10
            list.addView(card, lp)
        }
    }

    private class SimpleWatcher(val changed: () -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed() }
        override fun afterTextChanged(s: android.text.Editable?) {}
    }
}
