package com.azktek.browser

import android.app.*
import android.os.Bundle
import android.os.Build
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
        window.statusBarColor = bg
        window.navigationBarColor = bg
        // Draw the app background behind system bars, then inset the entire browser UI.
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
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
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(5), dp(8), dp(5))
        }
        top.addView(TextView(this).apply {
            text = "♛"; textSize = 27f; setTextColor(gold); gravity = Gravity.CENTER
            background = rounded(panel, 50)
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        top.addView(TextView(this).apply {
            text = "AZKTEK"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(gold); gravity = Gravity.CENTER_VERTICAL; setPadding(dp(9), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        top.addView(TextView(this).apply {
            text = "Browse freely"; textSize = 12f; setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER; background = rounded(panel, 28)
            setPadding(dp(14), dp(11), dp(14), dp(11))
        })
        top.addView(button("●") { showSettings() })
        top.addView(button("⋮") { showMenu() })
        root.addView(top)

        web = WebView(this).apply {
            setBackgroundColor(bg)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.javaScriptCanOpenWindowsAutomatically = true
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    home = url?.startsWith("https://www.google.com/") == true
                    status.text = "Loading…"
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    status.text = "Ready"
                    if (url != null && !url.startsWith("about:") && !home) {
                        address.setText(url)
                        history.remove(url); history.add(0, url)
                        if (history.size > 100) history.removeAt(history.lastIndex)
                        prefs.edit().putStringSet("history", history.toSet()).apply()
                        tabs[currentTab] = url
                    }
                }
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val u = request?.url?.toString() ?: return false
                    return !(u.startsWith("http://") || u.startsWith("https://"))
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
                    (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                    Toast.makeText(this@MainActivity, "Download started", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Download unavailable", Toast.LENGTH_SHORT).show()
                }
            }
        }
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        status = TextView(this).apply {
            text = "Ready"; textSize = 10f; setTextColor(Color.GRAY)
            setPadding(dp(12), dp(1), dp(12), dp(1))
        }

        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(5), dp(12), dp(5))
        }
        searchRow.addView(button("＋") { newTab() })
        address = EditText(this).apply {
            hint = "Search or site"; setHintTextColor(Color.GRAY); setTextColor(Color.BLACK)
            textSize = 15f; setSingleLine(true); imeOptions = EditorInfo.IME_ACTION_GO
            gravity = Gravity.CENTER; background = rounded(Color.WHITE, 32)
            setPadding(dp(18), 0, dp(18), 0)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE) {
                    navigate(text.toString()); true
                } else false
            }
        }
        searchRow.addView(address, LinearLayout.LayoutParams(0, dp(50), 1f))
        searchRow.addView(button("🎙") { voiceSearch() })
        root.addView(searchRow)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(dp(5), dp(2), dp(5), dp(3))
        }
        bottom.addView(button("♧") { shareCurrentPage() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(button("＋") { newTab() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(button("⌂") { showHome() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(button("▢ " + tabs.size) { showTabs() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(button("☰") { showMenu() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        root.addView(bottom)
        setContentView(root)
        root.setOnApplyWindowInsetsListener { view, insets ->
            val left: Int
            val topInset: Int
            val right: Int
            val bottomInset: Int
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                left = bars.left; topInset = bars.top; right = bars.right; bottomInset = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                run {
                    left = insets.systemWindowInsetLeft
                    topInset = insets.systemWindowInsetTop
                    right = insets.systemWindowInsetRight
                    bottomInset = insets.systemWindowInsetBottom
                }
            }
            view.setPadding(left, topInset, right, bottomInset)
            insets
        }
        root.requestApplyInsets()
    }

    private fun homeHtml() = """
      <html><meta name="viewport" content="width=device-width,initial-scale=1">
      <style>
      body{margin:0;background:#0c0c0d;color:#fff;font-family:Arial;padding:24px}
      .brand{text-align:center;color:#dab75e;font-size:30px;font-weight:bold;margin:28px 0 8px}
      .sub{text-align:center;color:#aaa;margin-bottom:30px}
      .grid{display:grid;grid-template-columns:repeat(3,1fr);gap:14px}
      a{background:#1b1b1d;border:1px solid #66542b;border-radius:16px;min-height:116px;display:flex;align-items:center;justify-content:center;text-decoration:none}
      .logo{width:54px;height:54px;display:block}
      .ai{margin-top:26px;padding:22px;border-radius:18px;background:#1b1b1d;border:1px solid #b18b38;color:#e3c46d}
      h3{margin:0 0 8px} .hint{color:#aaa;font-size:13px}
      </style><div class="brand">♛ AZKTEK</div><div class="sub">Browse beyond limits</div>
      <div class="grid">
      <a href="https://www.google.com" aria-label="Google"><svg class="logo" viewBox="0 0 48 48"><path fill="#4285F4" d="M43.6 24.5c0-1.4-.1-2.8-.4-4.1H24v7.8h11a9.4 9.4 0 0 1-4.1 6.2v5.1h6.6c3.9-3.6 6.1-8.8 6.1-15z"/><path fill="#34A853" d="M24 44c5.5 0 10.1-1.8 13.5-4.8l-6.6-5.1c-1.8 1.2-4.1 2-6.9 2-5.3 0-9.8-3.6-11.4-8.4H5.8v5.3A20 20 0 0 0 24 44z"/><path fill="#FBBC05" d="M12.6 27.7a12 12 0 0 1 0-7.4V15H5.8a20 20 0 0 0 0 18z"/><path fill="#EA4335" d="M24 12.1c3 0 5.7 1 7.8 3.1l5.8-5.8C34.1 6.1 29.5 4 24 4A20 20 0 0 0 5.8 15l6.8 5.3c1.6-4.8 6.1-8.2 11.4-8.2z"/></svg></a>
      <a href="https://www.youtube.com" aria-label="YouTube"><svg class="logo" viewBox="0 0 48 48"><rect x="3" y="9" width="42" height="30" rx="9" fill="#FF0033"/><path d="M20 17v14l12-7z" fill="#fff"/></svg></a>
      <a href="https://www.facebook.com" aria-label="Facebook"><svg class="logo" viewBox="0 0 48 48"><circle cx="24" cy="24" r="21" fill="#1877F2"/><path fill="#fff" d="M27 42V26h5.4l.8-6.2H27v-4c0-1.8.5-3 3.1-3H33V7.3c-1.2-.2-2.8-.3-4.8-.3-4.8 0-8.1 2.9-8.1 8.3v4.5h-5.4V26h5.4v16z"/></svg></a>
      <a href="https://www.binance.com" aria-label="Binance"><svg class="logo" viewBox="0 0 48 48" fill="#F3BA2F"><path d="M24 3 32 11 24 19 16 11zM11 16l5.5 5.5L11 27l-5.5-5.5zM37 16l5.5 5.5L37 27l-5.5-5.5zM24 29l8 8-8 8-8-8zM24 16l8 8-8 8-8-8z"/></svg></a>
      <a href="https://www.wikipedia.org" aria-label="Wikipedia"><svg class="logo" viewBox="0 0 48 48"><circle cx="24" cy="24" r="21" fill="#f4f4f4"/><path d="m8 15 5 2 5 14 5-14 4 0 5 14 5-14 4-2" fill="none" stroke="#222" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/><path d="M20 15h8" stroke="#222" stroke-width="2"/></svg></a>
      <a href="https://www.chatgpt.com" aria-label="ChatGPT"><svg class="logo" viewBox="0 0 48 48" fill="none" stroke="#E8E8E8" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"><path d="M24 7a9 9 0 0 1 8.5 6 9 9 0 0 1 7.8 12.5 9 9 0 0 1-4.5 11.7A9 9 0 0 1 24 43a9 9 0 0 1-8.5-6 9 9 0 0 1-7.8-12.5A9 9 0 0 1 12.2 12 9 9 0 0 1 24 7Z"/><path d="m24 7 0 10 8.5 5M40.3 13 31.5 18l.5 10M40.3 34l-8.8-5-8.5 5M24 43V33l-8.5-5M7.7 35l8.8-5-.5-10M7.7 14l8.8 5 8.5-5"/></svg></a>
      </div><div class="ai"><h3>✦ AI Assistant</h3><div class="hint">Search the web or ask a question using the address bar.</div></div>
      </html>
    """.trimIndent()

    private fun showHome() {
        home = false
        address.setText("https://www.google.com")
        web.loadUrl("https://www.google.com")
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