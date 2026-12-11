package com.azktek.browser

import android.app.*
import android.os.Bundle
import android.os.Build
import android.content.*
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.Canvas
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
    private var incognitoMode = false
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
            addJavascriptInterface(ImageTapBridge(), "AztekImageActions")
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            // Force dark rendering for web pages (YouTube, Google Search and other sites).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                settings.forceDark = WebSettings.FORCE_DARK_ON
            }
            if (Build.VERSION.SDK_INT >= 33) {
                settings.isAlgorithmicDarkeningAllowed = true
            }
            settings.loadsImagesAutomatically = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.javaScriptCanOpenWindowsAutomatically = true
            settings.setSupportMultipleWindows(true)
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    home = url?.startsWith("https://www.google.com/") == true
                    status.text = "Loading…"
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    status.text = "Ready"
                    // Tapping an image opens AZKTEK image actions, including direct download.
                    view?.evaluateJavascript("""(function(){
  if(window.__azktekImageTapInstalled)return;window.__azktekImageTapInstalled=true;
  document.addEventListener('click',function(e){
    var img=e.target&&e.target.closest?e.target.closest('img'):null;
    if(!img)return;
    var src=img.currentSrc||img.src||img.getAttribute('src');
    if(!src)return;
    e.preventDefault();e.stopPropagation();if(e.stopImmediatePropagation)e.stopImmediatePropagation();
    try{window.AztekImageActions.showImageMenu(String(src));}catch(err){}
  },true);
})();""", null)
                    // Keep Google search text readable on matte-black pages, including dynamic result updates.
                    view?.evaluateJavascript("""(function(){var css=":root{color-scheme:dark!important;--yt-spec-base-background:#0b0b0c!important;--yt-spec-raised-background:#151517!important;--yt-spec-menu-background:#171719!important;--yt-spec-general-background-a:#0b0b0c!important;--yt-spec-general-background-b:#101012!important;--yt-spec-text-primary:#f2f0eb!important;--yt-spec-text-secondary:#b7b2a8!important;--yt-spec-10-percent-layer:rgba(218,183,94,.12)!important}\nhtml,body{background:#0b0b0c!important;color:#f2f0eb!important}\nbody *:not(svg):not(path):not(img):not(video):not(canvas):not(picture){color:#e9e5dc!important}\na{color:#e3c477!important}\nbutton,[role=button]{color:#e7d6a6!important}\ninput,textarea,[role=searchbox],[role=combobox]{background:#171719!important;color:#f2f0eb!important;border:1px solid rgba(218,183,94,.45)!important}\n#searchform,.RNNXgb,.A8SBwf,#APjFqb,.a4bIc,.gLFyf{background:#171719!important;color:#f2f0eb!important}\n#searchform input,.RNNXgb input,#APjFqb,.gLFyf{background:transparent!important;color:#f2f0eb!important}\n#rcnt,#main,#center_col,#rhs,#rso,#topstuff,.MjjYud,.g,.s,.VwiC3b,.LC20lb,.DKV0Md,.aajZCb,.G43f7e,.wM6W7d,.sbct,.OBMEnb,.o3j99,.ayzqOc,.F9PbJd,.q0v0Q,.eIPGRd{background-color:#0b0b0c!important;color:#e9e5dc!important}\n#rcnt *:not(svg):not(path):not(img),#rso *:not(svg):not(path):not(img),#center_col *:not(svg):not(path):not(img){color:#e9e5dc!important}\n#rso a,#center_col a{color:#e3c477!important}\nytd-app,#content,#page-manager,ytd-browse,ytd-search,ytd-watch-flexy,ytd-masthead,#masthead-container,#chips-wrapper,ytd-mini-guide-renderer,ytd-guide-renderer,ytd-rich-grid-renderer,ytd-rich-item-renderer,ytd-video-renderer,ytd-compact-video-renderer,ytd-menu-popup-renderer,ytd-popup-container,tp-yt-paper-dialog,#container.ytd-searchbox{background-color:#0b0b0c!important;color:#f2f0eb!important}\nytd-thumbnail,#thumbnail,.tile{background-color:#151517!important}\n::selection{background:rgba(218,183,94,.35)!important}";function apply(){var root=document.documentElement;if(!root)return;var style=document.getElementById('azktek-matte-dark');if(!style){style=document.createElement('style');style.id='azktek-matte-dark';root.appendChild(style);}if(style.textContent!==css)style.textContent=css;root.style.setProperty('color-scheme','dark','important');}apply();if(!window.__azktekDarkObserver){window.__azktekDarkObserver=new MutationObserver(function(){apply();});window.__azktekDarkObserver.observe(document.documentElement,{childList:true,subtree:true});}})();""", null)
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
            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message?
                ): Boolean {
                    if (resultMsg == null) return false
                    val popup = WebView(this@MainActivity).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(true)
                        webChromeClient = WebChromeClient()
                    }
                    var captured = false
                    fun openInAzktekTab(target: String) {
                        if (captured || target.isBlank() || target == "about:blank") return
                        captured = true
                        runOnUiThread {
                            tabs.add(target)
                            currentTab = tabs.lastIndex
                            setContentView(root)
                            home = false
                            address.setText(target)
                            web.loadUrl(target)
                            Toast.makeText(this@MainActivity, "Opened in new tab", Toast.LENGTH_SHORT).show()
                            popup.stopLoading()
                            popup.destroy()
                        }
                    }
                    popup.webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (url != null) openInAzktekTab(url)
                        }
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val target = request?.url?.toString() ?: return false
                            if (target == "about:blank") return false
                            openInAzktekTab(target)
                            return true
                        }
                    }
                    val transport = resultMsg.obj as? WebView.WebViewTransport ?: run {
                        popup.destroy()
                        return false
                    }
                    transport.webView = popup
                    resultMsg.sendToTarget()
                    return true
                }

                override fun onCloseWindow(window: WebView?) {
                    window?.stopLoading()
                    window?.destroy()
                }
            }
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
        web.setOnLongClickListener {
            val hit = web.hitTestResult
            val target = hit.extra?.trim()
            val linkType = hit.type == WebView.HitTestResult.ANCHOR_TYPE ||
                hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
            val mediaType = hit.type == WebView.HitTestResult.IMAGE_TYPE ||
                hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
            if (target.isNullOrBlank() || !(linkType || mediaType)) {
                Toast.makeText(this, "Long-press a link or image", Toast.LENGTH_SHORT).show()
                true
            } else {
                showYandexContextMenu(target, linkType, mediaType)
                true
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
            hint = "Search or site"; setHintTextColor(Color.LTGRAY); setTextColor(Color.WHITE)
            textSize = 15f; setSingleLine(true); imeOptions = EditorInfo.IME_ACTION_GO
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.rgb(24, 24, 26))
                cornerRadius = dp(32).toFloat()
                setStroke(dp(1), Color.argb(110, 218, 183, 94))
            }
            elevation = dp(5).toFloat()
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
      *{box-sizing:border-box}
      body{margin:0;background:#111113;color:#f5f5f5;font-family:Arial,sans-serif;padding:18px 16px 30px}
      .grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:22px 10px;margin:20px 0 28px}
      .item{text-align:center;color:#c9c9ce;text-decoration:none;font-size:12px;min-width:0}
      .tile{height:68px;width:68px;max-width:100%;margin:0 auto 8px;border-radius:22px;background:#252529;display:flex;align-items:center;justify-content:center;box-shadow:0 5px 14px #0008}
      svg{width:48px;height:48px}
      .label{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
      .welcome{margin-top:26px;border-radius:20px;background:linear-gradient(135deg,#262629,#19191c);padding:18px;border:1px solid #39393d;color:#d6d6da}
      .welcome strong{display:block;color:#dfbd70;font-size:17px;margin-bottom:7px}
      .welcome span{font-size:13px;line-height:1.5;color:#aaa}
      .glow{height:75px;margin-top:100px;background:radial-gradient(ellipse at center,#5b245f66,transparent 70%);filter:blur(16px)}
      </style>
      <div class="grid">
        <a class="item" href="https://www.google.com"><div class="tile"><svg viewBox="0 0 48 48"><path fill="#4285F4" d="M43.6 24.5c0-1.4-.1-2.8-.4-4.1H24v7.8h11a9.4 9.4 0 0 1-4.1 6.2v5.1h6.6c3.9-3.6 6.1-8.8 6.1-15z"/><path fill="#34A853" d="M24 44c5.5 0 10.1-1.8 13.5-4.8l-6.6-5.1c-1.8 1.2-4.1 2-6.9 2-5.3 0-9.8-3.6-11.4-8.4H5.8v5.3A20 20 0 0 0 24 44z"/><path fill="#FBBC05" d="M12.6 27.7a12 12 0 0 1 0-7.4V15H5.8a20 20 0 0 0 0 18z"/><path fill="#EA4335" d="M24 12.1c3 0 5.7 1 7.8 3.1l5.8-5.8C34.1 6.1 29.5 4 24 4A20 20 0 0 0 5.8 15l6.8 5.3c1.6-4.8 6.1-8.2 11.4-8.2z"/></svg></div><div class="label">Google</div></a>
        <a class="item" href="https://www.youtube.com"><div class="tile"><svg viewBox="0 0 48 48"><rect x="3" y="9" width="42" height="30" rx="9" fill="#ff0033"/><path d="M20 17v14l12-7z" fill="#fff"/></svg></div><div class="label">YouTube</div></a>
        <a class="item" href="https://www.facebook.com"><div class="tile"><svg viewBox="0 0 48 48"><circle cx="24" cy="24" r="21" fill="#1877F2"/><path fill="#fff" d="M27 42V26h5.4l.8-6.2H27v-4c0-1.8.5-3 3.1-3H33V7.3c-1.2-.2-2.8-.3-4.8-.3-4.8 0-8.1 2.9-8.1 8.3v4.5h-5.4V26h5.4v16z"/></svg></div><div class="label">Facebook</div></a>
        <a class="item" href="https://www.binance.com"><div class="tile"><svg viewBox="0 0 48 48" fill="#F3BA2F"><path d="M24 3 32 11 24 19 16 11zM11 16l5.5 5.5L11 27l-5.5-5.5zM37 16l5.5 5.5L37 27l-5.5-5.5zM24 29l8 8-8 8-8-8zM24 16l8 8-8 8-8-8z"/></svg></div><div class="label">Binance</div></a>
        <a class="item" href="https://www.wikipedia.org"><div class="tile"><svg viewBox="0 0 48 48"><circle cx="24" cy="24" r="21" fill="#eee"/><path d="m8 15 5 2 5 14 5-14 4 0 5 14 5-14 4-2" fill="none" stroke="#222" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/></svg></div><div class="label">Wikipedia</div></a>
        <a class="item" href="https://chatgpt.com"><div class="tile"><svg viewBox="0 0 48 48" fill="none" stroke="#eee" stroke-width="3.2" stroke-linecap="round"><path d="M24 7a9 9 0 0 1 8.5 6 9 9 0 0 1 7.8 12.5 9 9 0 0 1-4.5 11.7A9 9 0 0 1 24 43a9 9 0 0 1-8.5-6 9 9 0 0 1-7.8-12.5A9 9 0 0 1 12.2 12 9 9 0 0 1 24 7Z"/></svg></div><div class="label">ChatGPT</div></a>
        <a class="item" href="https://mail.google.com"><div class="tile"><svg viewBox="0 0 48 48"><rect x="5" y="10" width="38" height="28" rx="5" fill="#fff"/><path d="M7 14 24 27 41 14" fill="none" stroke="#EA4335" stroke-width="5"/></svg></div><div class="label">Gmail</div></a>
        <a class="item" href="https://maps.google.com"><div class="tile"><svg viewBox="0 0 48 48"><path fill="#34A853" d="M24 4c-9 0-16 7-16 16 0 11 16 25 16 25s16-14 16-25C40 11 33 4 24 4z"/><circle cx="24" cy="20" r="7" fill="#fff"/></svg></div><div class="label">Maps</div></a>
      </div>
      <div class="welcome"><strong>Welcome to AZKTEK</strong><span>Your favorite websites, one tap away. Search the web with Google or open a shortcut above.</span></div>
      <div class="glow"></div>
      </html>
    """.trimIndent()

    private fun shareCurrentPage() {
        val url = web.url ?: "https://www.google.com"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
        }
        startActivity(Intent.createChooser(intent, "Share page"))
    }

    private fun showHome() {
        home = true
        address.setText("")
        web.loadDataWithBaseURL("https://www.google.com/", homeHtml(), "text/html", "UTF-8", null)
        status.text = "Ready"
    }
    private fun navigate(raw: String) {
        val s = raw.trim()
        if (s.isEmpty()) return
        val url = if (s.contains(" ") || (!s.contains(".") && !s.startsWith("http"))) {
            "https://www.google.com/search?q=" + URLEncoder.encode(s, "UTF-8")
        } else if (s.startsWith("http://") || s.startsWith("https://")) s else "https://$s"
        home = false; address.setText(url); web.loadUrl(url)
    }
    private fun openUrlInNewTab(url: String) {
        tabs.add(url)
        currentTab = tabs.lastIndex
        home = false
        address.setText(url)
        web.loadUrl(url)
        Toast.makeText(this, "Opened in new tab", Toast.LENGTH_SHORT).show()
    }

    private fun newTab() {
        tabs.add(""); currentTab = tabs.lastIndex
        web.animate().alpha(0.35f).setDuration(90).withEndAction {
            web.alpha = 1f; showHome()
        }.start()
        Toast.makeText(this, "New tab", Toast.LENGTH_SHORT).show()
    }
    private fun showTabs() {
        val tabScreen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(18, 18, 20))
        }

        // Yandex-inspired tab overview header.
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(Color.rgb(39, 39, 42))
        }
        header.addView(button("⌕") {
            val field = EditText(this).apply { hint = "Search open tabs"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY) }
            AlertDialog.Builder(this).setTitle("Search tabs").setView(field)
                .setPositiveButton("Search") { _, _ ->
                    val q = field.text.toString().trim().lowercase()
                    val match = tabs.indexOfFirst { it.lowercase().contains(q) }
                    if (match >= 0) selectTab(match)
                    else Toast.makeText(this, "No matching tab", Toast.LENGTH_SHORT).show()
                }.setNegativeButton("Cancel", null).show()
        })
        header.addView(TextView(this).apply {
            text = "AZKTEK  ▾"; textSize = 19f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, dp(52), 1f))
        header.addView(button("▤") { showMenu() })
        header.addView(button("▤̸") {
            AlertDialog.Builder(this).setTitle("Close all tabs?")
                .setMessage("This will close all open tabs.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Close all") { _, _ ->
                    tabs.clear(); tabs.add(""); currentTab = 0
                    setContentView(root); showHome()
                }.show()
        })
        tabScreen.addView(header)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(12), dp(10), dp(16))
        }
        var row: LinearLayout? = null
        tabs.forEachIndexed { index, url ->
            if (index % 2 == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.TOP
                }
                list.addView(row, LinearLayout.LayoutParams(-1, -2))
            }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(5), dp(5), dp(5), dp(14))
                setOnClickListener { selectTab(index) }
            }
            val preview = FrameLayout(this).apply {
                background = rounded(Color.rgb(43, 43, 46), 18)
                clipToOutline = true
            }
            val previewImage = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(if (index == currentTab) Color.WHITE else Color.rgb(30, 30, 33))
            }
            if (index == currentTab && web.width > 0 && web.height > 0) {
                try {
                    val bitmap = Bitmap.createBitmap(web.width, web.height, Bitmap.Config.ARGB_8888)
                    web.draw(Canvas(bitmap))
                    previewImage.setImageBitmap(bitmap)
                } catch (_: Exception) { }
            } else {
                val host = url.removePrefix("https://").removePrefix("http://").substringBefore("/")
                preview.addView(TextView(this).apply {
                    text = if (url.isBlank()) "AZKTEK\nNew tab" else host
                    textSize = 16f; gravity = Gravity.CENTER
                    setTextColor(Color.LTGRAY); setPadding(dp(8), dp(8), dp(8), dp(8))
                }, FrameLayout.LayoutParams(-1, -1))
            }
            preview.addView(previewImage, FrameLayout.LayoutParams(-1, dp(205)))
            val close = TextView(this).apply {
                text = "×"; textSize = 25f; gravity = Gravity.CENTER
                setTextColor(Color.WHITE); background = rounded(Color.rgb(125, 125, 130), 30)
                elevation = dp(4).toFloat()
                setOnClickListener { closeTab(index) }
            }
            val closeParams = FrameLayout.LayoutParams(dp(34), dp(34), Gravity.TOP or Gravity.END)
            closeParams.setMargins(0, dp(8), dp(8), 0)
            preview.addView(close, closeParams)
            card.addView(preview, LinearLayout.LayoutParams(-1, dp(205)))
            val label = if (url.isBlank()) "New tab" else url.removePrefix("https://").removePrefix("http://").take(42)
            card.addView(TextView(this).apply {
                text = label; textSize = 14f; maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(Color.WHITE); setPadding(dp(3), dp(8), dp(3), 0)
            })
            row?.addView(card, LinearLayout.LayoutParams(0, -2, 1f))
        }
        if (tabs.size % 2 == 1) {
            row?.addView(View(this), LinearLayout.LayoutParams(0, dp(10), 1f))
        }
        scroll.addView(list)
        tabScreen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        // Yandex-like bottom navigation for saved pages, history, tabs, new tab and menu.
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(5), dp(4), dp(5))
            setBackgroundColor(Color.rgb(39, 39, 42))
        }
        bottom.addView(button("♧") { showList("Bookmarks", bookmarks) }, LinearLayout.LayoutParams(0, dp(52), 1f))
        bottom.addView(button("◷") { showList("History", history) }, LinearLayout.LayoutParams(0, dp(52), 1f))
        bottom.addView(TextView(this).apply {
            text = "▢"; textSize = 27f; gravity = Gravity.CENTER
            setTextColor(gold); setOnClickListener { setContentView(root) }
        }, LinearLayout.LayoutParams(0, dp(52), 1f))
        bottom.addView(button("＋") { newTab(); setContentView(root) }, LinearLayout.LayoutParams(0, dp(52), 1f))
        bottom.addView(button("☰") { showMenu() }, LinearLayout.LayoutParams(0, dp(52), 1f))
        tabScreen.addView(bottom)
        setContentView(tabScreen)
    }

    private fun selectTab(index: Int) {
        if (index !in tabs.indices) return
        currentTab = index
        val url = tabs[index]
        setContentView(root)
        if (url.isBlank()) showHome() else {
            home = false
            address.setText(url)
            web.loadUrl(url)
        }
    }

    private fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        tabs.removeAt(index)
        if (tabs.isEmpty()) tabs.add("")
        if (currentTab >= tabs.size) currentTab = tabs.lastIndex
        else if (index < currentTab) currentTab--
        if (index == currentTab || tabs.size == 1 && tabs[0].isBlank()) {
            val url = tabs[currentTab]
            setContentView(root)
            if (url.isBlank()) showHome() else {
                home = false
                address.setText(url)
                web.loadUrl(url)
            }
        } else {
            showTabs()
        }
    }


    private fun showYandexContextMenu(target: String, isLink: Boolean, isImage: Boolean) {
        val entries = mutableListOf<Triple<String, String, Int>>()
        if (isLink) {
            entries.add(Triple("⊞", "Open in new tab", 0))
            entries.add(Triple("▣", "Open in background", 1))
            entries.add(Triple("◉", "Open in Incognito mode", 2))
            entries.add(Triple("", "", -1))
            entries.add(Triple("☆", "Add to bookmarks", 3))
            entries.add(Triple("↗", "Copy link", 4))
            entries.add(Triple("↓", "Save object from link", 5))
            entries.add(Triple("♧", "Share link", 6))
        }
        if (isImage) {
            if (isLink) entries.add(Triple("", "", -1))
            entries.add(Triple("↓", "Save image", 7))
            entries.add(Triple("◇", "Ask AI", 8))
            entries.add(Triple("⌕", "Image search", 9))
            entries.add(Triple("文", "Translate image", 10))
            entries.add(Triple("▧", "Open image", 11))
            entries.add(Triple("↗", "Copy image link", 12))
            entries.add(Triple("♧", "Share image", 13))
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(33, 33, 35))
            setPadding(0, dp(8), 0, dp(8))
        }
        entries.forEach { (glyph, label, action) ->
            if (action == -1) {
                content.addView(View(this).apply { setBackgroundColor(Color.rgb(65, 65, 68)) },
                    LinearLayout.LayoutParams(-1, dp(1)).apply {
                        topMargin = dp(5); bottomMargin = dp(5)
                    })
            } else {
                val item = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(20), 0, dp(16), 0)
                    isClickable = true
                    isFocusable = true
                    setBackgroundResource(android.R.drawable.list_selector_background)
                    setOnClickListener {
                        contextPopup?.dismiss()
                        performYandexContextAction(action, target)
                    }
                }
                item.addView(TextView(this).apply {
                    text = glyph
                    textSize = 24f
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                }, LinearLayout.LayoutParams(dp(48), dp(56)))
                item.addView(TextView(this).apply {
                    text = label
                    textSize = 16f
                    gravity = Gravity.CENTER_VERTICAL
                    setTextColor(Color.WHITE)
                    setPadding(dp(8), 0, 0, 0)
                }, LinearLayout.LayoutParams(0, dp(56), 1f))
                content.addView(item)
            }
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
            background = rounded(Color.rgb(33, 33, 35), 18)
            clipToOutline = true
        }
        contextPopup = PopupWindow(scroll, resources.displayMetrics.widthPixels - dp(56),
            minOf(dp(entries.count { it.third != -1 } * 56 + 26), (resources.displayMetrics.heightPixels * 0.78f).toInt()), true).apply {
            elevation = dp(12).toFloat()
            isOutsideTouchable = true
            setBackgroundDrawable(rounded(Color.rgb(33, 33, 35), 18))
            showAtLocation(root, Gravity.CENTER, 0, 0)
        }
    }

    private var contextPopup: PopupWindow? = null

    private fun performYandexContextAction(action: Int, target: String) {
        when (action) {
            0 -> openUrlInNewTab(target)
            1 -> {
                tabs.add(target)
                Toast.makeText(this, "Opened in background", Toast.LENGTH_SHORT).show()
            }
            2 -> {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                CookieManager.getInstance().setAcceptCookie(false)
                web.settings.domStorageEnabled = false
                incognitoMode = true
                web.clearCache(true)
                web.clearHistory()
                tabs.add(target)
                currentTab = tabs.lastIndex
                home = false
                address.setText(target)
                web.loadUrl(target)
                Toast.makeText(this, "Incognito session started", Toast.LENGTH_SHORT).show()
            }
            3 -> {
                bookmarks.remove(target); bookmarks.add(0, target)
                prefs.edit().putStringSet("bookmarks", bookmarks.toSet()).apply()
                Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show()
            }
            4, 12 -> {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Link", target))
                Toast.makeText(this, "Link copied", Toast.LENGTH_SHORT).show()
            }
            5, 7 -> downloadFromContext(target)
            6, 13 -> shareContextTarget(target, if (action == 13) "Share image" else "Share link")
            8 -> shareContextTarget(target, "Ask AI about this image")
            9 -> navigate("https://lens.google.com/uploadbyurl?url=" + Uri.encode(target))
            10 -> {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, target)
                }
                startActivity(Intent.createChooser(send, "Translate image with"))
            }
            11 -> { home = false; address.setText(target); web.loadUrl(target) }
        }
    }

    private inner class ImageTapBridge {
        @JavascriptInterface
        fun showImageMenu(imageUrl: String) {
            runOnUiThread {
                if (imageUrl.isBlank()) return@runOnUiThread
                showTappedImageMenu(imageUrl)
            }
        }
    }

    private fun showTappedImageMenu(imageUrl: String) {
        val options = arrayOf(
            "Download image",
            "Open image",
            "Copy image link",
            "Share image",
            "Search image"
        )
        val dialog = AlertDialog.Builder(this)
            .setTitle("Image options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> downloadFromContext(imageUrl)
                    1 -> { home = false; address.setText(imageUrl); web.loadUrl(imageUrl) }
                    2 -> {
                        val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Image URL", imageUrl))
                        Toast.makeText(this, "Image link copied", Toast.LENGTH_SHORT).show()
                    }
                    3 -> shareContextTarget(imageUrl, "Share image")
                    4 -> navigate("https://lens.google.com/uploadbyurl?url=" + Uri.encode(imageUrl))
                }
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(rounded(Color.rgb(33, 33, 35), 18))
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(gold)
            dialog.listView?.let { list ->
                list.setBackgroundColor(Color.rgb(33, 33, 35))
                for (i in 0 until list.childCount) {
                    (list.getChildAt(i) as? TextView)?.setTextColor(Color.WHITE)
                }
            }
            dialog.findViewById<TextView>(resources.getIdentifier("alertTitle", "id", "android"))?.setTextColor(Color.WHITE)
        }
        dialog.show()
    }

    private fun downloadFromContext(target: String) {
        try {
            val request = DownloadManager.Request(Uri.parse(target))
            request.setTitle(URLUtil.guessFileName(target, null, null))
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            val cookie = CookieManager.getInstance().getCookie(target)
            if (!cookie.isNullOrBlank()) request.addRequestHeader("Cookie", cookie)
            request.setAllowedOverMetered(true)
            request.setAllowedOverRoaming(true)
            (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
            Toast.makeText(this, "Download started", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Unable to download this item", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareContextTarget(target: String, title: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, target)
        }
        startActivity(Intent.createChooser(send, title))
    }

    private fun showMenu() {
        val entries = arrayOf(
            "◷   History", "☆   Bookmarks", "↓   Downloads",
            "▣   Recent Tabs", "⚙   Settings", "＋   New tab",
            if (!incognitoMode) "◉   Start Incognito mode" else "◉   Exit Incognito mode"
        )
        val panelView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(8))
            background = rounded(Color.rgb(33, 33, 35), 18)
        }
        panelView.addView(TextView(this).apply {
            text = "AZKTEK Browser"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(12), dp(18), dp(16))
        })
        entries.forEachIndexed { index, label ->
            val row = TextView(this).apply {
                text = label
                textSize = 16f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(22), 0, dp(18), 0)
                setBackgroundResource(android.R.drawable.list_selector_background)
                setOnClickListener {
                    menuPopup?.dismiss()
                    when (index) {
                        0 -> showList("History", history)
                        1 -> showList("Bookmarks", bookmarks)
                        2 -> openDownloads()
                        3 -> showTabs()
                        4 -> showSettings()
                        5 -> newTab()
                        6 -> {
                            if (!incognitoMode) {
                                CookieManager.getInstance().removeAllCookies(null)
                                CookieManager.getInstance().flush()
                                CookieManager.getInstance().setAcceptCookie(false)
                                web.settings.domStorageEnabled = false
                                incognitoMode = true
                                web.clearCache(true)
                                web.clearHistory()
                                Toast.makeText(this@MainActivity, "Incognito mode enabled", Toast.LENGTH_SHORT).show()
                            } else {
                                CookieManager.getInstance().setAcceptCookie(true)
                                web.settings.domStorageEnabled = true
                                incognitoMode = false
                                Toast.makeText(this@MainActivity, "Incognito mode disabled", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
            panelView.addView(row, LinearLayout.LayoutParams(-1, dp(54)))
        }
        val scroll = ScrollView(this).apply {
            addView(panelView)
            background = rounded(Color.rgb(33, 33, 35), 18)
            clipToOutline = true
        }
        menuPopup = PopupWindow(scroll, resources.displayMetrics.widthPixels - dp(40),
            minOf(dp(8 + 64 + entries.size * 54), (resources.displayMetrics.heightPixels * 0.82f).toInt()), true).apply {
            elevation = dp(12).toFloat()
            isOutsideTouchable = true
            setBackgroundDrawable(rounded(Color.rgb(33, 33, 35), 18))
            showAtLocation(root, Gravity.CENTER, 0, 0)
        }
    }

    private var menuPopup: PopupWindow? = null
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