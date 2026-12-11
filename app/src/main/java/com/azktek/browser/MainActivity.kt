package com.azktek.browser

import android.app.*
import android.os.Bundle
import android.content.*
import android.graphics.Color
import android.net.Uri
import android.speech.RecognizerIntent
import android.view.*
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import java.net.URLEncoder
import java.util.Locale

class MainActivity : Activity() {
    private val gold = Color.rgb(218, 183, 94)
    private val bg = Color.rgb(12, 12, 13)
    private val panel = Color.rgb(27, 27, 29)
    private lateinit var root: LinearLayout
    private lateinit var address: EditText
    private lateinit var web: WebView
    private lateinit var status: TextView
    private val prefs by lazy { getSharedPreferences("azktek", MODE_PRIVATE) }
    private val history = mutableListOf<String>()
    private val bookmarks = mutableListOf<String>()
    private var home = true
    private val tabs = mutableListOf<String>()
    private var currentTab = 0
    private val VOICE = 401

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        history.addAll(prefs.getStringSet("history", emptySet()) ?: emptySet())
        bookmarks.addAll(prefs.getStringSet("bookmarks", emptySet()) ?: emptySet())
        tabs.add("")
        buildUi()
        showHome()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun button(label: String, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = label; textSize = 17f; gravity = Gravity.CENTER
            setTextColor(gold); setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { action() }
        }
    }
    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun buildUi() {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8), dp(5), dp(5), dp(5)) }
        top.addView(TextView(this).apply {
            text = "♛ AZKTEK"; textSize = 20f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(gold); gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        top.addView(button("＋") { newTab() })
        top.addView(button("⋮") { showMenu() })
        root.addView(top)

        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(4), dp(10), dp(8))
        }
        address = EditText(this).apply {
            hint = "Search or enter website"; setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE); textSize = 15f; setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            background = rounded(panel, 24); setPadding(dp(16), 0, dp(12), 0)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE) {
                    navigate(text.toString()); true
                } else false
            }
        }
        searchRow.addView(address, LinearLayout.LayoutParams(0, dp(46), 1f))
        searchRow.addView(button("🎙") { voiceSearch() })
        root.addView(searchRow)

        web = WebView(this).apply {
            setBackgroundColor(bg)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.javaScriptCanOpenWindowsAutomatically = true
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    home = url?.startsWith("about:blank") == true
                    status.text = "Loading…"
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    status.text = "Ready"
                    if (url != null && !url.startsWith("about:")) {
                        address.setText(url)
                        history.remove(url); history.add(0, url)
                        if (history.size > 100) history.removeAt(history.lastIndex)
                        prefs.edit().putStringSet("history", history.toSet()).apply()
                        tabs[currentTab] = url
                    }
                }
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val u = request?.url?.toString() ?: return false
                    if (u.startsWith("http://") || u.startsWith("https://")) return false
                    return true
                }
            }
            webChromeClient = WebChromeClient()
            setDownloadListener { url, _, contentDisposition, mime, _ ->
                try {
                    val req = DownloadManager.Request(Uri.parse(url))
                    req.setMimeType(mime)
                    req.addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url) ?: "")
                    req.setTitle(URLUtil.guessFileName(url, contentDisposition, mime))
                    req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    getSystemService(DOWNLOAD_SERVICE).let { (it as DownloadManager).enqueue(req) }
                    Toast.makeText(this@MainActivity, "Download started", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) { Toast.makeText(this@MainActivity, "Download unavailable", Toast.LENGTH_SHORT).show() }
            }
        }
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))

        status = TextView(this).apply { text = "Ready"; textSize = 11f; setTextColor(Color.GRAY); setPadding(dp(12), dp(2), dp(12), dp(2)) }
        root.addView(status)
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(3), 0, dp(3)) }
        bottom.addView(button("⌂\nHome") { showHome() }, LinearLayout.LayoutParams(0, dp(54), 1f))
        bottom.addView(button("←") { if (web.canGoBack()) web.goBack() })
        bottom.addView(button("→") { if (web.canGoForward()) web.goForward() })
        bottom.addView(button("↓\nDownloads") { openDownloads() }, LinearLayout.LayoutParams(0, dp(54), 1f))
        bottom.addView(button("▢ ${tabs.size}") { showTabs() })
        root.addView(bottom)
        setContentView(root)
    }

    private fun homeHtml() = """
      <html><meta name="viewport" content="width=device-width,initial-scale=1">
      <style>
      body{margin:0;background:#0c0c0d;color:#fff;font-family:Arial;padding:24px}
      .brand{text-align:center;color:#dab75e;font-size:30px;font-weight:bold;margin:28px 0 8px}
      .sub{text-align:center;color:#aaa;margin-bottom:30px}
      .grid{display:grid;grid-template-columns:repeat(3,1fr);gap:14px}
      a{background:#1b1b1d;border:1px solid #66542b;border-radius:16px;padding:22px 4px;text-align:center;color:#e3c46d;text-decoration:none;font-size:15px}
      .ai{margin-top:26px;padding:22px;border-radius:18px;background:#1b1b1d;border:1px solid #b18b38;color:#e3c46d}
      h3{margin:0 0 8px} .hint{color:#aaa;font-size:13px}
      </style><div class="brand">♛ AZKTEK</div><div class="sub">Browse beyond limits</div>
      <div class="grid">
      <a href="https://www.google.com">🔎<br>Google</a><a href="https://www.youtube.com">▶<br>YouTube</a><a href="https://www.facebook.com">f<br>Facebook</a>
      <a href="https://www.binance.com">₿<br>Binance</a><a href="https://www.wikipedia.org">W<br>Wikipedia</a><a href="https://www.chatgpt.com">✦<br>ChatGPT</a>
      </div><div class="ai"><h3>✦ AI Assistant</h3><div class="hint">Search the web or ask a question using the address bar.</div></div>
      </html>
    """.trimIndent()

    private fun showHome() {
        home = true; address.setText("")
        web.loadDataWithBaseURL("https://azktek.local/", homeHtml(), "text/html", "UTF-8", null)
        status.text = "Home"
    }
    private fun navigate(raw: String) {
        val s = raw.trim()
        if (s.isEmpty()) return
        val url = if (s.contains(" ") || (!s.contains(".") && !s.startsWith("http"))) {
            "https://www.google.com/search?q=" + URLEncoder.encode(s, "UTF-8")
        } else if (s.startsWith("http://") || s.startsWith("https://")) s else "https://$s"
        home = false; address.setText(url); web.loadUrl(url)
    }
    private fun newTab() {
        tabs.add(""); currentTab = tabs.lastIndex
        web.animate().alpha(0.35f).setDuration(90).withEndAction {
            web.alpha = 1f; showHome()
        }.start()
        Toast.makeText(this, "New tab", Toast.LENGTH_SHORT).show()
    }
    private fun showTabs() {
        val names = tabs.mapIndexed { i, u -> "Tab ${i + 1}: " + (u.ifBlank { "Home" }.take(48)) }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Recent Tabs").setItems(names) { _, which ->
            currentTab = which
            val u = tabs[which]
            if (u.isBlank()) showHome() else { address.setText(u); web.loadUrl(u) }
        }.setPositiveButton("New tab") { _, _ -> newTab() }.setNegativeButton("Close", null).show()
    }
    private fun showMenu() {
        val items = arrayOf("History", "Bookmarks", "Downloads", "Recent Tabs", "Settings", "Add bookmark", "New tab")
        AlertDialog.Builder(this).setTitle("AZKTEK Browser").setItems(items) { _, which ->
            when (which) {
                0 -> showList("History", history)
                1 -> showList("Bookmarks", bookmarks)
                2 -> openDownloads()
                3 -> showTabs()
                4 -> showSettings()
                5 -> { val u = web.url; if (u != null && !u.startsWith("about:")) { bookmarks.remove(u); bookmarks.add(0, u); prefs.edit().putStringSet("bookmarks", bookmarks.toSet()).apply(); Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show() } }
                6 -> newTab()
            }
        }.show()
    }
    private fun showList(title: String, list: List<String>) {
        if (list.isEmpty()) { AlertDialog.Builder(this).setTitle(title).setMessage("Nothing here yet").setPositiveButton("OK", null).show(); return }
        AlertDialog.Builder(this).setTitle(title).setItems(list.toTypedArray()) { _, i -> navigate(list[i]) }
            .setNeutralButton("Clear") { _, _ -> if (title == "History") { history.clear(); prefs.edit().remove("history").apply() } else { bookmarks.clear(); prefs.edit().remove("bookmarks").apply() } }.show()
    }
    private fun openDownloads() {
        try { startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
        catch (_: Exception) { Toast.makeText(this, "Open Downloads from Android notification or Files app", Toast.LENGTH_LONG).show() }
    }
    private fun showSettings() {
        val opts = arrayOf("Search engine: Google", "JavaScript: enabled", "Clear browsing data", "About AZKTEK")
        AlertDialog.Builder(this).setTitle("Settings").setItems(opts) { _, i ->
            when (i) {
                0 -> AlertDialog.Builder(this).setTitle("Search engine").setItems(arrayOf("Google", "Bing", "DuckDuckGo")) { _, n -> prefs.edit().putString("engine", arrayOf("google","bing","duck")[n]).apply() }.show()
                1 -> Toast.makeText(this, "JavaScript is enabled for modern websites", Toast.LENGTH_SHORT).show()
                2 -> { web.clearCache(true); web.clearHistory(); history.clear(); prefs.edit().remove("history").apply(); Toast.makeText(this, "Browsing history and cache cleared", Toast.LENGTH_SHORT).show() }
                3 -> AlertDialog.Builder(this).setTitle("AZKTEK Browser").setMessage("Version 1.0\nA fast Android web browser.").setPositiveButton("OK", null).show()
            }
        }.show()
    }
    private fun voiceSearch() {
        try {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            startActivityForResult(i, VOICE)
        } catch (_: Exception) { Toast.makeText(this, "Voice search is not available on this device", Toast.LENGTH_SHORT).show() }
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE && resultCode == RESULT_OK) {
            val phrase = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (phrase != null) { address.setText(phrase); navigate(phrase) }
        }
    }
    override fun onBackPressed() {
        if (web.canGoBack() && !home) web.goBack() else showHome()
    }
    override fun onDestroy() { super.onDestroy(); web.destroy() }
}