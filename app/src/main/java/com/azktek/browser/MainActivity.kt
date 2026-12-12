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
import android.view.inputmethod.InputMethodManager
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
    private lateinit var searchRow: LinearLayout
    private val prefs by lazy { getSharedPreferences("azktek", MODE_PRIVATE) }
    private val history = mutableListOf<String>()
    private val searchQueries = mutableListOf<String>()
    private val bookmarks = mutableListOf<String>()
    private var home = true
    private var incognitoMode = false
    private var historyPageOpen = false
    private var downloadsSystemUiVisibility: Int? = null
    private val tabs = mutableListOf<String>()
    private val tabPreviews = mutableListOf<Bitmap?>()
    private var currentTab = 0
    private var tabSearchQuery = ""
    private val VOICE = 401
    private val INITIAL_PERMISSIONS = 402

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
        searchQueries.addAll(prefs.getStringSet("search_queries", emptySet()) ?: emptySet())
        bookmarks.addAll(prefs.getStringSet("bookmarks", emptySet()) ?: emptySet())
        tabs.add("")
        tabPreviews.add(null)
        buildUi()
        showHome()
        requestInitialPermissionsOnce()
    }

    private fun requestInitialPermissionsOnce() {
        if (prefs.getBoolean("initial_permissions_requested", false)) return
        prefs.edit().putBoolean("initial_permissions_requested", true).apply()
        val requested = mutableListOf(
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) requested.add(android.Manifest.permission.POST_NOTIFICATIONS)
        val needed = requested.distinct().filter {
            checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (needed.isEmpty()) return

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(18))
            background = rounded(Color.rgb(36, 36, 40), 26)
            elevation = dp(18).toFloat()
        }
        card.addView(TextView(this).apply {
            text = "AZKTEK permissions"
            textSize = 21f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(12))
        })
        card.addView(TextView(this).apply {
            text = "Give AZKTEK access to the features you want to use."
            textSize = 14f
            setTextColor(Color.rgb(190, 190, 198))
            setPadding(0, 0, 0, dp(16))
        })

        fun permissionRow(symbol: String, title: String, detail: String) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(11), dp(12), dp(11))
                background = rounded(Color.rgb(47, 47, 52), 17)
            }
            val icon = TextView(this).apply {
                text = symbol
                textSize = 21f
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(230, 195, 112))
                background = rounded(Color.rgb(62, 57, 49), 14)
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)))
            val labels = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, 0, 0)
            }
            labels.addView(TextView(this).apply {
                text = title
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            })
            labels.addView(TextView(this).apply {
                text = detail
                textSize = 12f
                setTextColor(Color.rgb(174, 174, 183))
                setPadding(0, dp(3), 0, 0)
            })
            row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(row)
        }
        permissionRow("🎙", "Microphone & audio", "Voice search and audio-enabled websites")
        val gap = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(9)) }
        card.addView(gap)
        permissionRow("▣", "Camera", "Camera-enabled websites when you choose to use them")
        card.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(9)) })
        permissionRow("⌖", "Location", "GPS and location-aware websites")
        if (Build.VERSION.SDK_INT >= 33) {
            card.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(9)) })
            permissionRow("♧", "Notifications", "Browser and website notifications")
        }
        card.addView(TextView(this).apply {
            text = "You can deny access and keep browsing. Change permissions later in Android Settings. Audio playback does not need a separate permission."
            textSize = 12f
            setTextColor(Color.rgb(165, 165, 174))
            setPadding(dp(2), dp(15), dp(2), dp(8))
        })

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        val later = TextView(this).apply {
            text = "NOT NOW"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(196, 196, 204))
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        val continueButton = TextView(this).apply {
            text = "CONTINUE"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(24, 24, 26))
            background = rounded(Color.rgb(226, 190, 105), 24)
            setPadding(dp(20), dp(13), dp(20), dp(13))
        }
        actions.addView(later)
        val actionGap = View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) }
        actions.addView(actionGap)
        actions.addView(continueButton)
        card.addView(actions)

        val dialog = Dialog(this)
        dialog.setContentView(card)
        dialog.setCancelable(true)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            val width = (resources.displayMetrics.widthPixels * 0.90f).toInt()
            setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.68f)
            attributes = attributes.apply {
                gravity = Gravity.CENTER
                dimAmount = 0.68f
            }
        }
        later.setOnClickListener { dialog.dismiss() }
        continueButton.setOnClickListener {
            dialog.dismiss()
            requestPermissions(needed.toTypedArray(), INITIAL_PERMISSIONS)
        }
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == INITIAL_PERMISSIONS && grantResults.any {
                it == android.content.pm.PackageManager.PERMISSION_GRANTED
            }) {
            Toast.makeText(this, "Permission settings updated", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applySystemBarInsets(target: View) {
        target.setOnApplyWindowInsetsListener { view, insets ->
            val left: Int
            val top: Int
            val right: Int
            val bottom: Int
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                left = bars.left
                top = bars.top
                right = bars.right
                bottom = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                run {
                    left = insets.systemWindowInsetLeft
                    top = insets.systemWindowInsetTop
                    right = insets.systemWindowInsetRight
                    bottom = insets.systemWindowInsetBottom
                }
            }
            view.setPadding(left, top, right, bottom)
            insets
        }
        target.requestApplyInsets()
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

    private fun toolbarOutlineIcon(kind: Int, label: String, action: () -> Unit): View =
        object : View(this@MainActivity) {
            private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 2.1f
                strokeCap = android.graphics.Paint.Cap.ROUND
                strokeJoin = android.graphics.Paint.Join.ROUND
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                canvas.save()
                canvas.translate(width / 2f, height / 2f)
                canvas.scale(1.10f, 1.10f)
                when (kind) {
                    0 -> {
                        for (offset in listOf(-4f, 3f)) {
                            val bookmark = android.graphics.Path().apply {
                                moveTo(-12f + offset, -16f)
                                lineTo(12f + offset, -16f)
                                lineTo(12f + offset, 16f)
                                lineTo(offset, 8f)
                                lineTo(-12f + offset, 16f)
                                close()
                            }
                            canvas.drawPath(bookmark, paint)
                        }
                    }
                    1 -> {
                        canvas.drawCircle(0f, 0f, 16f, paint)
                        canvas.drawLine(0f, 0f, 0f, -9f, paint)
                        canvas.drawLine(0f, 0f, 7f, 4f, paint)
                    }
                    2 -> {
                        canvas.drawRoundRect(-15f, -17f, 9f, 13f, 4f, 4f, paint)
                        canvas.drawRoundRect(-9f, -13f, 15f, 17f, 4f, 4f, paint)
                    }
                    3 -> {
                        canvas.drawRoundRect(-15f, -15f, 15f, 15f, 5f, 5f, paint)
                        canvas.drawLine(0f, -8f, 0f, 8f, paint)
                        canvas.drawLine(-8f, 0f, 8f, 0f, paint)
                    }
                    4 -> {
                        for (offset in -8..8 step 8) {
                            canvas.drawLine(-18f, offset.toFloat(), 18f, offset.toFloat(), paint)
                        }
                    }
                }
                canvas.restore()
            }
        }.apply {
            contentDescription = label
            isClickable = true
            isFocusable = true
            setBackgroundResource(android.R.drawable.list_selector_background)
            setOnClickListener { action() }
        }

    private fun buildUi() {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(5), dp(8), dp(5))
        }
        top.addView(TextView(this).apply {
            text = "A"; textSize = 27f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(229, 9, 20)); gravity = Gravity.CENTER
            background = rounded(Color.WHITE, 50)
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
        top.addView(button("✦") { openAlice() })
        top.addView(button("●") { showSettings() })
        top.addView(button("⋮") { showMenu() })
        root.addView(top)

        web = WebView(this).apply {
            setBackgroundColor(bg)
            addJavascriptInterface(ImageTapBridge(), "AztekImageActions")
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.setGeolocationEnabled(true)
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
                    if (url != null && !url.startsWith("about:") && !home) {
                        address.setText(url)
                        history.remove(url); history.add(0, url)
                        if (history.size > 100) history.removeAt(history.lastIndex)
                        prefs.edit().putStringSet("history", history.toSet()).apply()
                        tabs[currentTab] = url
                    }
                    view?.post { captureTabScreenshot() }
                }
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val u = request?.url?.toString() ?: return false
                    return !(u.startsWith("http://") || u.startsWith("https://"))
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onPermissionRequest(request: PermissionRequest?) {
                    val canUseMicrophone =
                        checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                    val canUseCamera =
                        checkSelfPermission(android.Manifest.permission.CAMERA) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                    val allowed = request?.resources
                        ?.filter {
                            (it == PermissionRequest.RESOURCE_AUDIO_CAPTURE && canUseMicrophone) ||
                            (it == PermissionRequest.RESOURCE_VIDEO_CAPTURE && canUseCamera)
                        }
                        ?.toTypedArray()
                    if (request != null && !allowed.isNullOrEmpty()) request.grant(allowed)
                    else request?.deny()
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    val hasLocation =
                        checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED ||
                        checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                    callback?.invoke(origin, hasLocation, false)
                }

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
                            captureTabScreenshot()
                            tabs.add(target)
                            tabPreviews.add(null)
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
            setDownloadListener { url, userAgent, contentDisposition, mime, _ ->
                startInAppDownload(url, userAgent, contentDisposition, mime)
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

        searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(5), 0, dp(5))
        }
        val searchGlow = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(255, 76, 105), Color.rgb(151, 72, 255))
            ).apply { cornerRadius = dp(42).toFloat() }
            elevation = dp(12).toFloat()
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        address = EditText(this).apply {
            hint = "Search or site"
            setHintTextColor(Color.rgb(145, 145, 150))
            setTextColor(Color.BLACK)
            textSize = 15f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(40).toFloat()
            }
            setPadding(dp(48), 0, dp(48), 0)
            isFocusable = false
            isFocusableInTouchMode = false
            setOnClickListener { showSearchOverlay() }
        }
        searchGlow.addView(address, FrameLayout.LayoutParams(-1, -1))
        searchGlow.addView(TextView(this).apply {
            text = "+"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(190, 155, 55))
            setOnClickListener { newTab() }
        }, FrameLayout.LayoutParams(dp(42), -1, Gravity.START or Gravity.CENTER_VERTICAL))
        searchGlow.addView(TextView(this).apply {
            text = "🎙"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(85, 85, 90))
            setOnClickListener { voiceSearch() }
        }, FrameLayout.LayoutParams(dp(42), -1, Gravity.END or Gravity.CENTER_VERTICAL))
        searchRow.addView(searchGlow, LinearLayout.LayoutParams(-1, dp(58)))
        searchGlow.isClickable = true
        searchGlow.setOnClickListener { showSearchOverlay() }
        root.addView(searchRow)

        // Yandex-style bottom toolbar: compact, light-weight line icons.
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(7), dp(3), dp(7), dp(3))
            setBackgroundColor(Color.TRANSPARENT)
        }
        fun navIcon(kind: Int, description: String, action: () -> Unit): View =
            object : View(this) {
                private val stroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 2.1f
                    strokeCap = android.graphics.Paint.Cap.ROUND
                    strokeJoin = android.graphics.Paint.Join.ROUND
                    color = Color.WHITE
                }
                private val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.FILL
                    color = Color.WHITE
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                private val liquidPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.FILL
                    color = Color.rgb(151, 111, 255)
                    alpha = 155
                }
                private val wavePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.FILL
                    color = Color.rgb(194, 167, 255)
                    alpha = 190
                }
                init {
                    contentDescription = description
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { action() }
                }
                override fun onDraw(canvas: Canvas) {
                    super.onDraw(canvas)
                    canvas.save()
                    canvas.translate(width / 2f, height / 2f)
                    canvas.scale(1.10f, 1.10f)
                    when (kind) {
                        // Share: slim connected nodes, like the Yandex toolbar.
                        0 -> {
                            stroke.color = Color.rgb(166, 139, 145)
                            val p = android.graphics.Path().apply {
                                moveTo(-10f, 0f); lineTo(8f, -10f)
                                moveTo(-10f, 0f); lineTo(8f, 10f)
                            }
                            canvas.drawPath(p, stroke)
                            canvas.drawCircle(-11f, 0f, 3.5f, stroke)
                            canvas.drawCircle(10f, -11f, 3.5f, stroke)
                            canvas.drawCircle(10f, 11f, 3.5f, stroke)
                            stroke.color = Color.WHITE
                        }
                        // New tab: thin rounded-square outline and plus.
                        1 -> {
                            canvas.drawRoundRect(-16f, -16f, 16f, 16f, 5f, 5f, stroke)
                            canvas.drawLine(-9f, 0f, 9f, 0f, stroke)
                            canvas.drawLine(0f, -9f, 0f, 9f, stroke)
                        }
                        // Alice: unfilled droplet outline, no oversized purple disc.
                        2 -> {
                            val droplet = android.graphics.Path().apply {
                                moveTo(0f, -19f)
                                cubicTo(-5f, -11f, -15f, 1f, -15f, 9f)
                                cubicTo(-15f, 17f, -8f, 21f, 0f, 21f)
                                cubicTo(8f, 21f, 15f, 17f, 15f, 9f)
                                cubicTo(15f, 1f, 5f, -11f, 0f, -19f)
                                close()
                            }
                            // A restrained liquid fill moves inside the droplet silhouette.
                            val phase = (android.os.SystemClock.uptimeMillis() % 2400L) / 2400f
                            canvas.save()
                            canvas.clipPath(droplet)
                            canvas.drawRect(-17f, 2f, 17f, 23f, liquidPaint)
                            val wave = android.graphics.Path().apply {
                                val level = 4f + kotlin.math.sin(phase * Math.PI * 2.0).toFloat() * 3f
                                moveTo(-17f, level)
                                cubicTo(-9f, level - 5f, 0f, level + 5f, 17f, level - 1f)
                                lineTo(17f, 23f)
                                lineTo(-17f, 23f)
                                close()
                            }
                            canvas.drawPath(wave, wavePaint)
                            canvas.restore()
                            canvas.drawPath(droplet, stroke)
                        }
                        // Tabs: small overlapping outline cards with tab count.
                        3 -> {
                            canvas.drawRoundRect(-15f, -17f, 9f, 13f, 4f, 4f, stroke)
                            canvas.drawRoundRect(-9f, -13f, 15f, 17f, 4f, 4f, stroke)
                            fill.textSize = 12f
                            canvas.drawText(tabs.size.toString(), 3f, 5f, fill)
                        }
                        // Menu: three thin, evenly spaced lines.
                        4 -> {
                            canvas.drawLine(-18f, -11f, 18f, -11f, stroke)
                            canvas.drawLine(-18f, 0f, 18f, 0f, stroke)
                            canvas.drawLine(-18f, 11f, 18f, 11f, stroke)
                        }
                    }
                    canvas.restore()
                    if (kind == 2 && isShown) postInvalidateDelayed(60L)
                }
            }
        bottom.addView(navIcon(0, "Share current page") { shareCurrentPage() },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        bottom.addView(navIcon(1, "Open new tab") { newTab() },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        bottom.addView(navIcon(2, "Open Alice AI") { openAlice() },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        bottom.addView(navIcon(3, "Open tabs") { showTabs() },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        bottom.addView(navIcon(4, "Browser menu") { showMenu() },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        root.addView(bottom)
        setContentView(root)
        applySystemBarInsets(root)
    }

    private fun homeHtml() = """
      <html><meta name="viewport" content="width=device-width,initial-scale=1">
      <style>
      *{box-sizing:border-box}
      html,body{width:100%;min-height:100%;overflow-x:hidden;overflow-y:auto;background:transparent!important} body{margin:0;background:transparent!important;color:#f5f5f5;font-family:Arial,sans-serif;padding:18px 16px 30px;-webkit-overflow-scrolling:touch}
      .grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:22px 10px;margin:20px 0 28px}
      .item{text-align:center;color:#c9c9ce;text-decoration:none;font-size:12px;min-width:0}
      .tile{height:68px;width:68px;max-width:100%;margin:0 auto 8px;border-radius:22px;background:#252529;display:flex;align-items:center;justify-content:center;box-shadow:0 5px 14px #0008}
      svg{width:48px;height:48px}
      .brand-mark{font-size:31px;font-weight:700;line-height:1}
      .label{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
      .glow{height:75px;margin-top:100px;background:radial-gradient(ellipse at center,#5b245f66,transparent 70%);filter:blur(16px)}
      .azktek-weather{width:max-content;max-width:100%;margin:2px auto 38px;padding:13px 24px;border-radius:40px;background:rgba(92,92,98,.38);border:1px solid rgba(255,255,255,.15);box-shadow:inset 0 1px 0 rgba(255,255,255,.05);backdrop-filter:blur(14px);-webkit-backdrop-filter:blur(14px);display:flex;align-items:center;justify-content:center;gap:11px;color:#d7d7dc;font-size:16px;letter-spacing:.1px;white-space:nowrap;text-decoration:none}
      .azktek-weather .weather-icon{font-size:23px;color:#d7d7dc;line-height:1}
      .azktek-weather #azktek-temp{font-variant-numeric:tabular-nums}
      </style>
      <a class="azktek-weather" id="azktek-weather" href="https://www.google.com/search?q=weather+in+Brahmanbaria" aria-label="Current weather in Brahmanbaria">
        <span class="weather-icon" id="azktek-weather-icon" aria-hidden="true">☾</span>
        <span id="azktek-temp">--°</span><span>,</span><span id="azktek-location">Brahmanbaria</span>
      </a>
      <script>
      (function(){
        var temp=document.getElementById('azktek-temp');
        var icon=document.getElementById('azktek-weather-icon');
        var location=document.getElementById('azktek-location');
        if(!temp||!icon||!location)return;
        function refreshAztekWeather(){
          fetch('https://api.open-meteo.com/v1/forecast?latitude=23.96&longitude=91.11&current=temperature_2m,weather_code,is_day&timezone=Asia%2FDhaka',{cache:'no-store'})
            .then(function(response){
              if(!response.ok)throw new Error('Weather service returned '+response.status);
              return response.json();
            })
            .then(function(data){
              var current=data&&data.current;
              if(!current||typeof current.temperature_2m!=='number')throw new Error('Weather response was incomplete');
              temp.textContent=Math.round(current.temperature_2m)+'°';
              var code=Number(current.weather_code);
              var isDay=Number(current.is_day)===1;
              icon.textContent=code===0?(isDay?'☀':'☾'):
                (code<=3||code===45||code===48?'☁':
                (code>=95?'ϟ':(code>=71&&code<=86?'❄':'☂')));
              location.textContent='Brahmanbaria';
            })
            .catch(function(){
              temp.textContent='--°';
              location.textContent='Brahmanbaria · offline';
            });
        }
        refreshAztekWeather();
        window.setInterval(refreshAztekWeather,1800000);
      })();
      </script>
      <div class="grid">
        <a class="item" href="https://alice.yandex.ru/"><div class="tile"><svg viewBox="0 0 48 48"><path fill="#8B5CF6" d="M24 3 29 17 44 24 29 30 24 45 18 30 4 24 18 17Z"/><circle cx="24" cy="24" r="5" fill="#fff"/></svg></div><div class="label">Alice AI</div></a>
        <a class="item" href="https://www.google.com"><div class="tile"><svg viewBox="0 0 48 48"><path fill="#4285F4" d="M43.6 24.5c0-1.4-.1-2.8-.4-4.1H24v7.8h11a9.4 9.4 0 0 1-4.1 6.2v5.1h6.6c3.9-3.6 6.1-8.8 6.1-15z"/><path fill="#34A853" d="M24 44c5.5 0 10.1-1.8 13.5-4.8l-6.6-5.1c-1.8 1.2-4.1 2-6.9 2-5.3 0-9.8-3.6-11.4-8.4H5.8v5.3A20 20 0 0 0 24 44z"/><path fill="#FBBC05" d="M12.6 27.7a12 12 0 0 1 0-7.4V15H5.8a20 20 0 0 0 0 18z"/><path fill="#EA4335" d="M24 12.1c3 0 5.7 1 7.8 3.1l5.8-5.8C34.1 6.1 29.5 4 24 4A20 20 0 0 0 5.8 15l6.8 5.3c1.6-4.8 6.1-8.2 11.4-8.2z"/></svg></div><div class="label">Google</div></a>
        <a class="item" href="https://www.youtube.com"><div class="tile"><svg viewBox="0 0 48 48"><rect x="3" y="9" width="42" height="30" rx="9" fill="#ff0033"/><path d="M20 17v14l12-7z" fill="#fff"/></svg></div><div class="label">YouTube</div></a>
        <a class="item" href="https://www.facebook.com"><div class="tile"><svg viewBox="0 0 48 48"><circle cx="24" cy="24" r="21" fill="#1877F2"/><path fill="#fff" d="M27 42V26h5.4l.8-6.2H27v-4c0-1.8.5-3 3.1-3H33V7.3c-1.2-.2-2.8-.3-4.8-.3-4.8 0-8.1 2.9-8.1 8.3v4.5h-5.4V26h5.4v16z"/></svg></div><div class="label">Facebook</div></a>
        <a class="item" href="https://www.binance.com"><div class="tile"><svg viewBox="0 0 48 48" fill="#F3BA2F"><path d="M24 3 32 11 24 19 16 11zM11 16l5.5 5.5L11 27l-5.5-5.5zM37 16l5.5 5.5L37 27l-5.5-5.5zM24 29l8 8-8 8-8-8zM24 16l8 8-8 8-8-8z"/></svg></div><div class="label">Binance</div></a>
        <a class="item" href="https://www.wikipedia.org"><div class="tile"><svg viewBox="0 0 48 48"><circle cx="24" cy="24" r="21" fill="#eee"/><path d="m8 15 5 2 5 14 5-14 4 0 5 14 5-14 4-2" fill="none" stroke="#222" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/></svg></div><div class="label">Wikipedia</div></a>
        <a class="item" href="https://chatgpt.com"><div class="tile"><svg viewBox="0 0 48 48" fill="none" stroke="#eee" stroke-width="3.2" stroke-linecap="round"><path d="M24 7a9 9 0 0 1 8.5 6 9 9 0 0 1 7.8 12.5 9 9 0 0 1-4.5 11.7A9 9 0 0 1 24 43a9 9 0 0 1-8.5-6 9 9 0 0 1-7.8-12.5A9 9 0 0 1 12.2 12 9 9 0 0 1 24 7Z"/></svg></div><div class="label">ChatGPT</div></a>
        <a class="item" href="https://mail.google.com"><div class="tile"><svg viewBox="0 0 48 48"><rect x="5" y="10" width="38" height="28" rx="5" fill="#fff"/><path d="M7 14 24 27 41 14" fill="none" stroke="#EA4335" stroke-width="5"/></svg></div><div class="label">Gmail</div></a>
        <a class="item" href="https://maps.google.com"><div class="tile"><svg viewBox="0 0 48 48"><path fill="#34A853" d="M24 4c-9 0-16 7-16 16 0 11 16 25 16 25s16-14 16-25C40 11 33 4 24 4z"/><circle cx="24" cy="20" r="7" fill="#fff"/></svg></div><div class="label">Maps</div></a>
        <a class="item" href="https://www.amazon.com"><div class="tile" style="background:#232f3e"><span class="brand-mark" style="color:#ff9900">a</span></div><div class="label">Amazon</div></a>
        <a class="item" href="https://www.instagram.com"><div class="tile" style="background:linear-gradient(135deg,#7b39b6,#e1306c,#f77737)"><svg viewBox="0 0 48 48" fill="none" stroke="#fff" stroke-width="3"><rect x="8" y="8" width="32" height="32" rx="9"/><circle cx="24" cy="24" r="8"/><circle cx="34" cy="14" r="1.5" fill="#fff" stroke="none"/></svg></div><div class="label">Instagram</div></a>
        <a class="item" href="https://www.booking.com"><div class="tile" style="background:#003b95"><span class="brand-mark" style="color:#fff">B</span></div><div class="label">Booking.com</div></a>
        <a class="item" href="https://x.com"><div class="tile" style="background:#000"><span class="brand-mark" style="color:#fff">𝕏</span></div><div class="label">X</div></a>
        <a class="item" href="https://yandex.com"><div class="tile" style="background:#fff"><span class="brand-mark" style="color:#fc3f1d">Я</span></div><div class="label">Yandex</div></a>
        <a class="item" href="https://www.reddit.com"><div class="tile" style="background:#ff4500"><span class="brand-mark" style="color:#fff">r</span></div><div class="label">Reddit</div></a>
        <a class="item" href="https://open.spotify.com"><div class="tile" style="background:#1db954;border-radius:50%"><svg viewBox="0 0 48 48" fill="none" stroke="#111" stroke-width="3.5" stroke-linecap="round"><path d="M11 18c9-3 19-2 27 3M13 25c7-2 15-1 22 3M15 32c6-1 11 0 16 3"/></svg></div><div class="label">Spotify</div></a>
        <a class="item" href="https://www.pinterest.com"><div class="tile" style="background:#e60023"><span class="brand-mark" style="color:#fff">P</span></div><div class="label">Pinterest</div></a>
      </div>
      <div class="glow"></div>
      </html>
    """.trimIndent()

    private fun openAlice() {
        try {
            val aliceIntent = packageManager.getLaunchIntentForPackage("com.yandex.aliceapp")
            if (aliceIntent != null) {
                startActivity(aliceIntent)
            } else {
                Toast.makeText(this, "Opening Alice AI in AZKTEK", Toast.LENGTH_SHORT).show()
                navigate("https://alice.yandex.ru/")
            }
        } catch (_: Exception) {
            navigate("https://alice.yandex.ru/")
        }
    }

    private fun shareCurrentPage() {
        val url = web.url ?: "https://www.google.com"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
        }
        startActivity(Intent.createChooser(intent, "Share page"))
    }

    private fun showHome() {
        val wallpaper = prefs.getString("home_wallpaper", "yandex_canyon") ?: "yandex_canyon"
        root.background = HomeWallpaper.drawable(wallpaper)
        web.setBackgroundColor(Color.TRANSPARENT)
        val barColor = HomeWallpaper.barColor(wallpaper)
        window.statusBarColor = barColor
        window.navigationBarColor = barColor
        home = true
        address.setText("")
        web.loadDataWithBaseURL("https://www.google.com/", homeHtml(), "text/html", "UTF-8", null)
        status.text = "Ready"
    }

    private fun showSearchOverlay() {
        val dialog = Dialog(this)
        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.rgb(38, 38, 40))
                cornerRadii = floatArrayOf(dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), 0f, 0f, 0f, 0f)
            }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(52)
            setPadding(dp(4), 0, dp(4), 0)
        }
        header.addView(TextView(this).apply {
            text = "◷"; textSize = 24f; gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }, LinearLayout.LayoutParams(dp(42), dp(48)))
        header.addView(TextView(this).apply {
            text = "Search history"; textSize = 16f
            setTextColor(Color.rgb(205, 205, 210)); gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, -1, 1f))
        header.addView(TextView(this).apply {
            text = "›"; textSize = 30f; gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }, LinearLayout.LayoutParams(dp(32), dp(48)))
        sheet.addView(header)

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(list) }
        sheet.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        fun renderRows() {
            list.removeAllViews()
            val items = searchQueries.toList().take(8)
            if (items.isEmpty()) {
                list.addView(TextView(this).apply {
                    text = "Your recent searches will appear here"
                    textSize = 14f; setTextColor(Color.GRAY)
                    setPadding(dp(42), dp(14), dp(8), dp(18))
                })
            }
            items.forEach { query ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = dp(56)
                }
                row.addView(TextView(this).apply {
                    text = "◷"; textSize = 22f; gravity = Gravity.CENTER
                    setTextColor(Color.GRAY)
                }, LinearLayout.LayoutParams(dp(40), dp(52)))
                row.addView(TextView(this).apply {
                    text = query; textSize = 16f; setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER_VERTICAL; maxLines = 2
                    setPadding(dp(8), 0, dp(8), 0)
                    setOnClickListener { dialog.dismiss(); navigate(query) }
                }, LinearLayout.LayoutParams(0, -1, 1f))
                row.addView(TextView(this).apply {
                    text = "×"; textSize = 28f; gravity = Gravity.CENTER
                    setTextColor(Color.GRAY)
                    setOnClickListener {
                        searchQueries.remove(query)
                        prefs.edit().putStringSet("search_queries", searchQueries.toSet()).apply()
                        renderRows()
                    }
                }, LinearLayout.LayoutParams(dp(40), dp(52)))
                list.addView(row)
            }
        }
        renderRows()

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = GradientDrawable().apply {
                setColor(Color.rgb(48, 48, 50))
                cornerRadius = dp(32).toFloat()
                setStroke(dp(1), Color.rgb(78, 78, 82))
            }
        }
        inputRow.addView(TextView(this).apply {
            text = "+"; textSize = 34f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setOnClickListener { dialog.dismiss(); newTab() }
        }, LinearLayout.LayoutParams(dp(48), dp(54)))
        val field = EditText(this).apply {
            hint = "Search or enter a website address"
            setHintTextColor(Color.rgb(155, 155, 160))
            setTextColor(Color.WHITE); textSize = 16f
            setSingleLine(true); imeOptions = EditorInfo.IME_ACTION_GO
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            background = null; setPadding(dp(4), 0, dp(4), 0)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE) {
                    val q = text.toString().trim()
                    if (q.isNotEmpty()) {
                        searchQueries.remove(q); searchQueries.add(0, q)
                        while (searchQueries.size > 30) searchQueries.removeAt(searchQueries.lastIndex)
                        prefs.edit().putStringSet("search_queries", searchQueries.toSet()).apply()
                        dialog.dismiss(); navigate(q)
                    }
                    true
                } else false
            }
        }
        inputRow.addView(field, LinearLayout.LayoutParams(0, dp(54), 1f))
        inputRow.addView(TextView(this).apply {
            text = "🎙"; textSize = 22f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); setOnClickListener { voiceSearch() }
        }, LinearLayout.LayoutParams(dp(48), dp(54)))
        sheet.addView(inputRow)

        dialog.setContentView(sheet)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setDimAmount(0.62f)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setGravity(Gravity.BOTTOM)
            setLayout(-1, (resources.displayMetrics.heightPixels * 0.62f).toInt())
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        }
        dialog.setOnShowListener {
            field.requestFocus()
            field.postDelayed({
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showSoftInput(field, InputMethodManager.SHOW_IMPLICIT)
            }, 180)
        }
        dialog.show()
        dialog.window?.setLayout(-1, (resources.displayMetrics.heightPixels * 0.62f).toInt())
    }

    private fun navigate(raw: String) {
        val s = raw.trim()
        if (s.isEmpty()) return
        val engine = prefs.getString("engine", "google") ?: "google"
        val query = URLEncoder.encode(s, "UTF-8")
        val searchUrl = when (engine) {
            "bing" -> "https://www.bing.com/search?q=$query"
            "duck" -> "https://duckduckgo.com/?q=$query"
            else -> "https://www.google.com/search?q=$query"
        }
        val url = if (s.contains(" ") || (!s.contains(".") && !s.startsWith("http"))) {
            searchUrl
        } else if (s.startsWith("http://") || s.startsWith("https://")) s else "https://$s"
        home = false; address.setText(url); web.loadUrl(url)
    }
    private fun openUrlInNewTab(url: String) {
        captureTabScreenshot()
        tabs.add(url)
        tabPreviews.add(null)
        currentTab = tabs.lastIndex
        home = false
        root.setBackgroundColor(bg)
        web.setBackgroundColor(bg)
        address.setText(url)
        web.loadUrl(url)
        Toast.makeText(this, "Opened in new tab", Toast.LENGTH_SHORT).show()
    }

    private fun newTab() {
        captureTabScreenshot()
        tabs.add(""); tabPreviews.add(null); currentTab = tabs.lastIndex
        web.animate().alpha(0.35f).setDuration(90).withEndAction {
            web.alpha = 1f; showHome()
        }.start()
        Toast.makeText(this, "New tab", Toast.LENGTH_SHORT).show()
    }
    private var activeWorkspace = "All Tabs"
    private val workspaces by lazy {
        (prefs.getStringSet("workspaces", setOf("News", "Work")) ?: setOf("News", "Work"))
            .toMutableList().also { if (!it.contains("News")) it.add("News"); if (!it.contains("Work")) it.add("Work") }
    }

    // Keep a real rendered snapshot for each tab so inactive cards never use fake previews.
    private fun captureTabScreenshot() {
        if (!::web.isInitialized || currentTab !in tabs.indices || web.width <= 0 || web.height <= 0) return
        try {
            val maxWidth = 480
            val scale = minOf(1f, maxWidth.toFloat() / web.width.toFloat())
            val outWidth = (web.width * scale).toInt().coerceAtLeast(1)
            val outHeight = (web.height * scale).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.scale(scale, scale)
            web.draw(canvas)
            if (currentTab < tabPreviews.size) tabPreviews[currentTab] = bitmap
            else {
                while (tabPreviews.size < tabs.size) tabPreviews.add(null)
                tabPreviews[currentTab] = bitmap
            }
        } catch (_: Exception) {
            // Keep the previous screenshot if WebView cannot be drawn during a transition.
        }
    }

    private fun showTabs() {
        captureTabScreenshot()
        val cardBackground = Color.rgb(255, 255, 255)
        val primaryText = Color.rgb(30, 30, 36)
        val tabAccents = intArrayOf(
            Color.rgb(255, 126, 86),
            Color.rgb(66, 153, 225),
            Color.rgb(150, 103, 232),
            Color.rgb(38, 174, 145),
            Color.rgb(225, 84, 139),
            Color.rgb(226, 163, 57)
        )
        fun blend(color: Int, tint: Int, amount: Float): Int = Color.rgb(
            (Color.red(color) * (1f - amount) + Color.red(tint) * amount).toInt(),
            (Color.green(color) * (1f - amount) + Color.green(tint) * amount).toInt(),
            (Color.blue(color) * (1f - amount) + Color.blue(tint) * amount).toInt()
        )
        val tabScreen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(44, 58, 123),
                    Color.rgb(87, 52, 126),
                    Color.rgb(31, 102, 120)
                )
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(43, 55, 116), Color.rgb(76, 48, 112))
            )
        }
        fun headerAction(glyph: String, description: String, action: () -> Unit) =
            TextView(this).apply {
                text = glyph
                contentDescription = description
                textSize = 25f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
            }
        header.addView(headerAction("‹", "Return to current tab") {
            selectTab(currentTab)
        }, LinearLayout.LayoutParams(dp(42), dp(48)))
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, 0, 0)
            setOnClickListener { showWorkspacePicker() }
        }
        heading.addView(TextView(this).apply {
            text = "Tabs"
            textSize = 19f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
        })
        heading.addView(TextView(this).apply {
            text = "$activeWorkspace · ${tabs.size} open"
            textSize = 12f
            setTextColor(Color.rgb(219, 218, 241))
        })
        header.addView(heading, LinearLayout.LayoutParams(0, dp(48), 1f))
        header.addView(headerAction("⌕", "Search tabs") {
            val search = EditText(this).apply {
                hint = "Search open tabs"
                setSingleLine(true)
                setTextColor(primaryText)
                setHintTextColor(Color.rgb(130, 132, 143))
                setText(tabSearchQuery)
            }
            AlertDialog.Builder(this)
                .setTitle("Search tabs")
                .setView(search)
                .setNegativeButton("Close", null)
                .setNeutralButton("Clear") { _, _ ->
                    tabSearchQuery = ""
                    showTabs()
                }
                .setPositiveButton("Search") { _, _ ->
                    tabSearchQuery = search.text.toString().trim()
                    showTabs()
                }
                .show()
        }, LinearLayout.LayoutParams(dp(44), dp(48)))
        header.addView(headerAction("⋮", "Tab options") {
            AlertDialog.Builder(this)
                .setItems(arrayOf("Close all tabs", "Choose workspace")) { _, which ->
                    if (which == 0) {
                        AlertDialog.Builder(this).setTitle("Close all tabs?")
                            .setMessage("This will close all open tabs.")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Close all") { _, _ ->
                                tabs.clear()
                                tabPreviews.clear()
                                tabs.add("")
                                tabPreviews.add(null)
                                currentTab = 0
                                activeWorkspace = "All Tabs"
                                tabSearchQuery = ""
                                setContentView(root)
                                showHome()
                            }.show()
                    } else {
                        showWorkspacePicker()
                    }
                }.show()
        }, LinearLayout.LayoutParams(dp(40), dp(48)))
        tabScreen.addView(header)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setBackgroundColor(Color.TRANSPARENT)
        }
        val recentTabsStyle = prefs.getString("recent_tabs_style", "stack") ?: "stack"
        val gridMode = recentTabsStyle == "grid"
        val listMode = recentTabsStyle == "list"
        val list: ViewGroup = if (gridMode) {
            GridLayout(this).apply {
                columnCount = 2
                setPadding(dp(8), dp(12), dp(8), dp(18))
                useDefaultMargins = false
            }
        } else {
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(18), dp(14), dp(24))
            }
        }

        val visibleTabs = tabs.mapIndexed { index, url -> index to url }.filter { (_, url) ->
            tabSearchQuery.isBlank() || url.contains(tabSearchQuery, ignoreCase = true) ||
                (url.isBlank() && "AZKTEK Start Page".contains(tabSearchQuery, ignoreCase = true))
        }
        if (visibleTabs.isEmpty()) {
            val emptyParams: ViewGroup.LayoutParams = if (gridMode) {
                GridLayout.LayoutParams().apply {
                    width = -1
                    height = dp(160)
                    columnSpec = GridLayout.spec(0, 2)
                }
            } else {
                LinearLayout.LayoutParams(-1, dp(180))
            }
            list.addView(TextView(this).apply {
                text = "No matching tabs"
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(232, 229, 248))
            }, emptyParams)
        }
        visibleTabs.forEachIndexed { visibleIndex, (index, url) ->
            val accent = tabAccents[index % tabAccents.size]
            val card = LinearLayout(this).apply {
                orientation = if (listMode) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
                background = rounded(cardBackground, 22).apply {
                    if (index == currentTab) {
                        setStroke(dp(if (listMode) 2 else 3), accent)
                    } else {
                        setStroke(dp(1), blend(accent, cardBackground, 0.45f))
                    }
                }
                clipToOutline = true
                elevation = dp(if (index == currentTab) 7 else 4).toFloat()
                setOnClickListener { selectTab(index) }
            }

            val titleBar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), 0, dp(7), 0)
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(
                        blend(accent, cardBackground, 0.24f),
                        blend(accent, cardBackground, 0.43f)
                    )
                )
            }
            val host = if (url.isBlank()) "AZKTEK Start Page" else
                url.removePrefix("https://").removePrefix("http://").substringBefore("/").ifBlank { url }.take(38)
            val siteMark = TextView(this).apply {
                text = if (url.isBlank()) "A" else host.firstOrNull()?.uppercaseChar()?.toString() ?: "W"
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = rounded(accent, 12)
            }
            titleBar.addView(siteMark, LinearLayout.LayoutParams(dp(27), dp(27)))
            titleBar.addView(TextView(this).apply {
                text = host
                textSize = 14f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(primaryText)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), 0, dp(4), 0)
            }, LinearLayout.LayoutParams(0, dp(48), 1f))
            titleBar.addView(TextView(this).apply {
                text = "×"
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(58, 59, 72))
                background = rounded(blend(accent, cardBackground, 0.70f), 20)
                contentDescription = "Close $host"
                setOnClickListener { closeTab(index) }
            }, LinearLayout.LayoutParams(dp(30), dp(30)))
            if (listMode) {
                card.addView(titleBar, LinearLayout.LayoutParams(0, -1, 1f))
            } else {
                card.addView(titleBar)
            }

            val preview = FrameLayout(this).apply {
                setBackgroundColor(
                    if (listMode) blend(accent, cardBackground, 0.72f)
                    else Color.rgb(250, 250, 252)
                )
            }
            val previewImage = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(
                    if (listMode) blend(accent, cardBackground, 0.72f)
                    else Color.rgb(250, 250, 252)
                )
                setImageBitmap(tabPreviews.getOrNull(index))
                contentDescription = "Live page screenshot for $host"
            }
            val previewHeight = when {
                gridMode -> dp(122)
                listMode -> dp(68)
                else -> dp(214)
            }
            preview.addView(previewImage, FrameLayout.LayoutParams(-1, previewHeight))
            if (tabPreviews.getOrNull(index) == null) {
                preview.addView(TextView(this).apply {
                    text = if (listMode) host.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
                    else if (url.isBlank()) "AZKTEK Start Page" else host
                    textSize = if (listMode) 18f else 14f
                    gravity = Gravity.CENTER
                    setTextColor(if (listMode) accent else Color.rgb(137, 139, 151))
                    setPadding(dp(12), dp(8), dp(12), dp(8))
                }, FrameLayout.LayoutParams(-1, -1))
            }
            val previewWidth = if (listMode) dp(88) else -1
            card.addView(preview, LinearLayout.LayoutParams(previewWidth, previewHeight))
            if (gridMode) {
                val params = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(166)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(5), dp(5), dp(5), dp(5))
                }
                list.addView(card, params)
            } else if (listMode) {
                val params = LinearLayout.LayoutParams(-1, dp(86))
                params.bottomMargin = dp(8)
                list.addView(card, params)
            } else {
                val params = LinearLayout.LayoutParams(-1, dp(262))
                params.bottomMargin = if (visibleIndex == visibleTabs.lastIndex) dp(12) else -dp(34)
                list.addView(card, params)
            }
        }

        scroll.addView(list)
        tabScreen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val shortcuts = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(Color.TRANSPARENT)
        }
        val shortcutRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(5), dp(10), dp(7))
        }
        bookmarks.take(6).forEachIndexed { index, saved ->
            val accent = tabAccents[index % tabAccents.size]
            val chip = TextView(this).apply {
                text = "☆  " + saved.removePrefix("https://").removePrefix("http://").take(18)
                textSize = 12f
                setTextColor(Color.WHITE)
                background = rounded(accent, 24)
                setPadding(dp(13), dp(9), dp(13), dp(9))
                setOnClickListener { navigate(saved); setContentView(root) }
            }
            val chipParams = LinearLayout.LayoutParams(-2, dp(38))
            chipParams.marginEnd = dp(7)
            shortcutRow.addView(chip, chipParams)
        }
        shortcuts.addView(shortcutRow)
        tabScreen.addView(shortcuts)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(4), dp(5), dp(4))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(37, 46, 99), Color.rgb(67, 45, 99))
            )
        }
        bottom.addView(toolbarOutlineIcon(0, "Bookmarks") { showList("Bookmarks", bookmarks) },
            LinearLayout.LayoutParams(0, dp(58), 1f))
        bottom.addView(toolbarOutlineIcon(1, "History") { showHistoryPage() },
            LinearLayout.LayoutParams(0, dp(58), 1f))
        bottom.addView(toolbarOutlineIcon(2, "Recent tabs") { showTabs() },
            LinearLayout.LayoutParams(0, dp(58), 1f))
        bottom.addView(toolbarOutlineIcon(3, "New tab") { newTab() },
            LinearLayout.LayoutParams(0, dp(58), 1f))
        bottom.addView(toolbarOutlineIcon(4, "Browser menu") { showMenu() },
            LinearLayout.LayoutParams(0, dp(58), 1f))
        tabScreen.addView(bottom)
        setContentView(tabScreen)
        // Recent Tabs is a separate root view: apply status/navigation bar insets here too.
        applySystemBarInsets(tabScreen)
    }

    private fun showWorkspacePicker() {
        val options = mutableListOf("＋  Create Workspace", "▦  All Tabs")
        workspaces.forEach { options.add("▣  $it") }
        AlertDialog.Builder(this)
            .setTitle("Workspaces")
            .setItems(options.toTypedArray()) { _, which ->
                if (which == 0) {
                    val field = EditText(this).apply {
                        hint = "Workspace name"
                        setTextColor(Color.WHITE)
                        setHintTextColor(Color.GRAY)
                        setPadding(dp(16), dp(12), dp(16), dp(12))
                    }
                    AlertDialog.Builder(this).setTitle("Create Workspace").setView(field)
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Create") { _, _ ->
                            val name = field.text.toString().trim()
                            if (name.isNotEmpty() && !workspaces.contains(name)) {
                                workspaces.add(name)
                                prefs.edit().putStringSet("workspaces", workspaces.toSet()).apply()
                                activeWorkspace = name
                                showTabs()
                            }
                        }.show()
                } else {
                    activeWorkspace = if (which == 1) "All Tabs" else options[which].substringAfter("  ")
                    showTabs()
                }
            }.show()
    }

    private fun selectTab(index: Int) {
        if (index !in tabs.indices) return
        captureTabScreenshot()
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
        captureTabScreenshot()
        tabs.removeAt(index)
        if (index < tabPreviews.size) tabPreviews.removeAt(index)
        if (tabs.isEmpty()) { tabs.add(""); tabPreviews.add(null) }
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
                tabPreviews.add(null)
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
                captureTabScreenshot()
                tabs.add(target)
                tabPreviews.add(null)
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
        startInAppDownload(target, web.settings.userAgentString, null, null)
    }

    private fun startInAppDownload(
        target: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?
    ) {
        val uri = try { Uri.parse(target) } catch (_: Exception) { null }
        if (uri == null || (uri.scheme != "http" && uri.scheme != "https")) {
            Toast.makeText(this, "This download link is not supported", Toast.LENGTH_LONG).show()
            return
        }
        val cookie = CookieManager.getInstance().getCookie(target)
        val referer = if (::web.isInitialized) web.url else null
        val suggestedName = URLUtil.guessFileName(target, contentDisposition, mimeType)
        Toast.makeText(this, "AZKTEK: download starting…", Toast.LENGTH_SHORT).show()
        Thread {
            var connection: java.net.HttpURLConnection? = null
            var partFile: java.io.File? = null
            try {
                val directory = getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: filesDir
                if (!directory.exists() && !directory.mkdirs()) throw java.io.IOException("Cannot create download folder")
                val safeName = suggestedName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "download" }
                var outputFile = java.io.File(directory, safeName)
                var index = 1
                while (outputFile.exists()) {
                    val dot = safeName.lastIndexOf('.').takeIf { it > 0 } ?: safeName.length
                    outputFile = java.io.File(directory, safeName.substring(0, dot) + " (" + index++ + ")" + safeName.substring(dot))
                }
                val tempFile = java.io.File(directory, outputFile.name + ".part")
                partFile = tempFile
                val conn = (java.net.URL(target).openConnection() as java.net.HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 30000
                    readTimeout = 120000
                    useCaches = false
                    setRequestProperty("Accept-Encoding", "identity")
                    if (!userAgent.isNullOrBlank()) setRequestProperty("User-Agent", userAgent)
                    if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
                    if (!referer.isNullOrBlank()) setRequestProperty("Referer", referer)
                }
                connection = conn
                conn.connect()
                val code = conn.responseCode
                if (code !in 200..299) throw java.io.IOException("Server returned HTTP $code")
                val expected = conn.contentLengthLong
                conn.inputStream.buffered().use { input ->
                    tempFile.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                        }
                        output.flush()
                    }
                }
                if (expected > 0 && tempFile.length() != expected) {
                    throw java.io.IOException("Incomplete transfer (${tempFile.length()} of $expected bytes)")
                }
                if (!tempFile.renameTo(outputFile)) throw java.io.IOException("Could not save the downloaded file")
                runOnUiThread {
                    Toast.makeText(this, "Saved in AZKTEK Downloads: ${outputFile.name}", Toast.LENGTH_LONG).show()
                }
            } catch (error: Exception) {
                partFile?.delete()
                runOnUiThread {
                    Toast.makeText(this, "AZKTEK download failed: ${error.localizedMessage ?: "network error"}", Toast.LENGTH_LONG).show()
                }
                android.util.Log.e("AZKTEK_DOWNLOAD", "Download failed for $target", error)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    private fun shareContextTarget(target: String, title: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, target)
        }
        startActivity(Intent.createChooser(send, title))
    }


    private fun showBackgroundGallery() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(29, 29, 31))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundColor(Color.rgb(12, 12, 13))
        }
        header.addView(button("‹") { setContentView(root); showHome() })
        header.addView(TextView(this).apply {
            text = "Background Gallery"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, dp(52), 1f))
        header.addView(TextView(this).apply {
            text = "Upload from phone"
            textSize = 14f
            setTextColor(Color.rgb(80, 145, 255))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(4), dp(10))
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                }
                try { startActivityForResult(intent, 402) }
                catch (_: Exception) { Toast.makeText(this@MainActivity, "Image picker unavailable", Toast.LENGTH_SHORT).show() }
            }
        })
        page.addView(header)

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(18), dp(10), dp(24))
        }
        val daily = TextView(this).apply {
            text = "⤨   Change background every day"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(39, 39, 42), 14)
            setPadding(dp(12), dp(18), dp(12), dp(18))
            setOnClickListener {
                val ids = listOf("yandex_canyon", "miui_blush", "soft_cream", "pure_white", "ocean", "aurora", "full_glow", "midnight")
                val current = prefs.getString("home_wallpaper", "yandex_canyon")
                val next = ids[(ids.indexOf(current).coerceAtLeast(0) + 1) % ids.size]
                applyWallpaper(next, "Daily wallpaper")
            }
        }
        content.addView(daily)
        content.addView(TextView(this).apply {
            text = "Albums"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.LTGRAY)
            setPadding(dp(18), dp(24), 0, dp(12))
        })
        val albums = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun album(title: String, subtitle: String, id: String) {
            val card = FrameLayout(this).apply {
                background = HomeWallpaper.drawable(id)
                clipToOutline = true
                setPadding(dp(12), dp(12), dp(12), dp(12))
                setOnClickListener { showWallpaperPreview(id, title) }
            }
            val labels = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM
            }
            labels.addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 19f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            })
            labels.addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 11f
                setTextColor(Color.WHITE)
            })
            card.addView(labels, FrameLayout.LayoutParams(-1, -1, Gravity.BOTTOM))
            val lp = LinearLayout.LayoutParams(0, dp(155), 1f)
            lp.marginEnd = dp(7)
            albums.addView(card, lp)
        }
        album("Light", "4 wallpapers", "miui_blush")
        album("Dark", "4 wallpapers", "full_glow")
        content.addView(albums)
        content.addView(TextView(this).apply {
            text = "All backgrounds"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.LTGRAY)
            setPadding(dp(18), dp(18), 0, dp(12))
        })
        val grid = android.widget.GridLayout(this).apply {
            columnCount = 2
            useDefaultMargins = false
        }
        val items = listOf(
            "yandex_canyon" to "Yandex Canyon",
            "miui_blush" to "MIUI Blush",
            "soft_cream" to "Soft Cream",
            "pure_white" to "Pure White",
            "ocean" to "Ocean Blue",
            "aurora" to "Aurora",
            "full_glow" to "Full Glow",
            "midnight" to "Midnight"
        )
        items.forEach { (id, title) ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(5), dp(5), dp(5), dp(8))
                setOnClickListener { showWallpaperPreview(id, title) }
            }
            val preview = View(this).apply {
                background = HomeWallpaper.drawable(id)
                clipToOutline = true
            }
            card.addView(preview, LinearLayout.LayoutParams(-1, dp(138)))
            card.addView(TextView(this).apply {
                text = title
                textSize = 13f
                setTextColor(Color.WHITE)
                setPadding(dp(5), dp(8), dp(4), dp(2))
            })
            val params = android.widget.GridLayout.LayoutParams().apply {
                width = 0
                height = -2
                columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f)
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
            grid.addView(card, params)
        }
        content.addView(grid)
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
        applySystemBarInsets(page)
        window.statusBarColor = Color.rgb(12, 12, 13)
        window.navigationBarColor = Color.rgb(12, 12, 13)
    }

    private fun showWallpaperPreview(id: String, title: String) {
        val page = FrameLayout(this).apply { background = HomeWallpaper.drawable(id) }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(Color.argb(45, 0, 0, 0))
        }
        heading.addView(button("‹") { showBackgroundGallery() })
        heading.addView(TextView(this).apply {
            text = "Change background"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, 0, 0)
        })
        page.addView(heading, FrameLayout.LayoutParams(-1, dp(58), Gravity.TOP))
        val apply = TextView(this).apply {
            text = "APPLY"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(38, 34, 22))
            setBackgroundColor(Color.rgb(255, 220, 91))
            setOnClickListener { applyWallpaper(id, title) }
        }
        page.addView(apply, FrameLayout.LayoutParams(-1, dp(58), Gravity.BOTTOM))
        setContentView(page)
        applySystemBarInsets(page)
        window.statusBarColor = HomeWallpaper.barColor(id)
        window.navigationBarColor = Color.rgb(25, 20, 25)
    }

    private fun applyWallpaper(id: String, title: String) {
        prefs.edit().putString("home_wallpaper", id).apply()
        setContentView(root)
        showHome()
        Toast.makeText(this, "$title applied", Toast.LENGTH_SHORT).show()
    }

    private fun showMenu() {
        val entries = arrayOf(
            "◷   History", "☆   Bookmarks", "↓   Downloads",
            "▣   Recent Tabs", "▦   Recent Tabs Layout", "⚙   Settings",
            "＋   New tab", if (!incognitoMode) "◉   Start Incognito mode" else "◉   Exit Incognito mode",
            "✦   Alice AI", "▧   Background Gallery"
        )
        val sheetColor = Color.rgb(9, 9, 10)
        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(12))
            background = GradientDrawable().apply {
                setColor(sheetColor)
                cornerRadii = floatArrayOf(
                    dp(28).toFloat(), dp(28).toFloat(),
                    dp(28).toFloat(), dp(28).toFloat(),
                    0f, 0f, 0f, 0f
                )
            }
        }
        val dialog = Dialog(this)
        fun activateEntry(index: Int) {
            dialog.dismiss()
            when (index) {
                0 -> showHistoryPage()
                1 -> showList("Bookmarks", bookmarks)
                2 -> openDownloads()
                3 -> showTabs()
                4 -> startActivity(Intent(this, SettingsActivity::class.java).putExtra(
                    SettingsActivity.EXTRA_OPEN_RECENT_TABS_LAYOUT, true
                ))
                5 -> showSettings()
                6 -> newTab()
                8 -> openAlice()
                9 -> showBackgroundGallery()
                7 -> {
                    if (!incognitoMode) {
                        CookieManager.getInstance().removeAllCookies(null)
                        CookieManager.getInstance().flush()
                        CookieManager.getInstance().setAcceptCookie(false)
                        web.settings.domStorageEnabled = false
                        incognitoMode = true
                        web.clearCache(true)
                        web.clearHistory()
                        Toast.makeText(this, "Incognito mode enabled", Toast.LENGTH_SHORT).show()
                    } else {
                        CookieManager.getInstance().setAcceptCookie(true)
                        web.settings.domStorageEnabled = true
                        incognitoMode = false
                        Toast.makeText(this, "Incognito mode disabled", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        sheet.addView(View(this).apply {
            setBackgroundColor(Color.rgb(67, 67, 70))
        }, LinearLayout.LayoutParams(-1, dp(4)).apply {
            width = dp(44)
            gravity = Gravity.CENTER_HORIZONTAL
            setMargins(0, dp(10), 0, dp(14))
        })
        sheet.addView(TextView(this).apply {
            text = "AZKTEK Browser"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), dp(14))
        }, LinearLayout.LayoutParams(-1, dp(46)))
        sheet.addView(View(this).apply {
            setBackgroundColor(Color.rgb(68, 68, 70))
        }, LinearLayout.LayoutParams(-1, dp(1)).apply {
            bottomMargin = dp(14)
        })

        val menuBody = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val browserRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        (0..7).toList().chunked(4).forEach { group ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
            }
            group.forEach { index ->
                val icon = entries[index].takeWhile { !it.isWhitespace() }
                val title = entries[index].substringAfter("   ")
                val tile = menuEntryTile(icon, title) { activateEntry(index) }
                row.addView(tile, LinearLayout.LayoutParams(0, dp(112), 1f).apply {
                    setMargins(dp(2), 0, dp(2), dp(8))
                })
            }
            repeat(4 - group.size) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(112), 1f))
            }
            browserRows.addView(row)
        }
        menuBody.addView(browserRows)
        menuBody.addView(View(this).apply {
            setBackgroundColor(Color.rgb(68, 68, 70))
        }, LinearLayout.LayoutParams(-1, dp(1)).apply {
            setMargins(0, dp(6), 0, dp(14))
        })
        val specialRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        (8..9).forEach { index ->
            val icon = entries[index].takeWhile { !it.isWhitespace() }
            val title = entries[index].substringAfter("   ")
            specialRow.addView(menuEntryTile(icon, title) { activateEntry(index) },
                LinearLayout.LayoutParams(0, dp(112), 1f).apply {
                    setMargins(dp(2), 0, dp(2), dp(8))
                })
        }
        repeat(2) {
            specialRow.addView(View(this), LinearLayout.LayoutParams(0, dp(112), 1f))
        }
        menuBody.addView(specialRow)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(menuBody)
            clipToPadding = false
        }
        sheet.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        dialog.setContentView(sheet)
        dialog.setCanceledOnTouchOutside(true)
        dialog.setOnDismissListener {
            if (menuDialog === dialog) menuDialog = null
        }
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.55f)
            setGravity(Gravity.BOTTOM)
            navigationBarColor = sheetColor
            setLayout(-1, minOf(dp(520), (this@MainActivity.resources.displayMetrics.heightPixels * 0.82f).toInt()))
        }
        menuDialog = dialog
    }

    private fun menuEntryTile(icon: String, title: String, action: () -> Unit): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            isClickable = true
            isFocusable = true
            setBackgroundResource(android.R.drawable.list_selector_background)
            setOnClickListener { action() }
        }
        tile.addView(TextView(this).apply {
            text = icon
            textSize = 29f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(27, 27, 30), 22)
        }, LinearLayout.LayoutParams(dp(58), dp(58)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })
        tile.addView(TextView(this).apply {
            text = title
            textSize = 13f
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setTextColor(Color.WHITE)
            maxLines = 2
            setPadding(dp(2), dp(7), dp(2), 0)
        }, LinearLayout.LayoutParams(-1, dp(42)))
        return tile
    }

    private var menuDialog: Dialog? = null

    private fun showHistoryPage() {
        historyPageOpen = true
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(9, 9, 10))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(5), dp(12), dp(5))
            background = rounded(Color.rgb(25, 25, 28), 20)
        }
        fun historyHeaderButton(label: String, action: () -> Unit) =
            button(label, action).apply { setTextColor(Color.WHITE) }
        header.addView(historyHeaderButton("‹") { historyPageOpen = false; setContentView(root) })
        val heading = TextView(this).apply {
            text = "History"; textSize = 20f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        }
        header.addView(heading, LinearLayout.LayoutParams(0, dp(52), 1f))
        header.addView(historyHeaderButton("⌕") {
            val field = EditText(this).apply {
                hint = "Search history"; setHintTextColor(Color.LTGRAY)
                setTextColor(Color.WHITE); textSize = 15f
                setSingleLine(true); setPadding(dp(12), 0, dp(12), 0)
                background = rounded(Color.rgb(38, 38, 41), 24)
            }
            AlertDialog.Builder(this).setTitle("Search history").setView(field)
                .setPositiveButton("Search") { _, _ -> renderHistoryRows(page, field.text.toString()) }
                .setNegativeButton("Cancel", null).show()
        })
        header.addView(historyHeaderButton("♜") {
            AlertDialog.Builder(this).setTitle("Clear browsing history?")
                .setMessage("This will remove all AZKTEK history entries.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Clear") { _, _ ->
                    history.clear()
                    prefs.edit().remove("history").apply()
                    renderHistoryRows(page, "")
                }.show()
        })
        page.addView(header, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(12), dp(10), dp(12), dp(8))
        })
        val searchHistory = TextView(this).apply {
            text = "Search history     ›"; textSize = 15f
            setTextColor(Color.WHITE); gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(15), dp(20), dp(15))
            background = rounded(Color.rgb(25, 25, 28), 18)
            setOnClickListener {
                val field = EditText(this@MainActivity).apply {
                    hint = "Search history"; setTextColor(Color.WHITE)
                    setHintTextColor(Color.GRAY); setSingleLine(true)
                }
                AlertDialog.Builder(this@MainActivity).setTitle("Search history").setView(field)
                    .setPositiveButton("Search") { _, _ -> renderHistoryRows(page, field.text.toString()) }
                    .setNegativeButton("Cancel", null).show()
            }
        }
        page.addView(searchHistory, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(14), 0, dp(14), dp(8))
        })
        val scroll = ScrollView(this)
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(rows)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(3), dp(4), dp(3))
            background = rounded(Color.rgb(25, 25, 28), 22)
        }
        fun historyNavIcon(kind: Int, label: String, action: () -> Unit): View {
            return object : View(this@MainActivity) {
                private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 2.1f
                    strokeCap = android.graphics.Paint.Cap.ROUND
                    strokeJoin = android.graphics.Paint.Join.ROUND
                }
                override fun onDraw(canvas: android.graphics.Canvas) {
                    super.onDraw(canvas)
                    canvas.save()
                    val cx = width / 2f
                    val cy = height / 2f
                    canvas.translate(cx, cy)
                    canvas.scale(1.10f, 1.10f)
                    val p = paint
                    when (kind) {
                        0 -> {
                            val path = android.graphics.Path().apply {
                                moveTo(-12f, -16f)
                                lineTo(12f, -16f)
                                lineTo(12f, 16f)
                                lineTo(0f, 8f)
                                lineTo(-12f, 16f)
                                close()
                            }
                            canvas.drawPath(path, p)
                        }
                        1 -> {
                            canvas.drawCircle(0f, 0f, 16f, p)
                            canvas.drawLine(0f, 0f, 0f, -9f, p)
                            canvas.drawLine(0f, 0f, 7f, 4f, p)
                        }
                        2 -> {
                            canvas.drawRoundRect(-15f, -17f, 9f, 13f, 4f, 4f, p)
                            canvas.drawRoundRect(-9f, -13f, 15f, 17f, 4f, 4f, p)
                        }
                        3 -> {
                            canvas.drawRoundRect(-15f, -15f, 15f, 15f, 5f, 5f, p)
                            canvas.drawLine(0f, -8f, 0f, 8f, p)
                            canvas.drawLine(-8f, 0f, 8f, 0f, p)
                        }
                        4 -> {
                            for (offset in -8..8 step 8) canvas.drawLine(-18f, offset.toFloat(), 18f, offset.toFloat(), p)
                        }
                    }
                    canvas.restore()
                }
            }.apply {
                contentDescription = label
                setOnClickListener { action() }
                isClickable = true
            }
        }
        nav.addView(historyNavIcon(0, "Bookmarks") { showList("Bookmarks", bookmarks) },
            LinearLayout.LayoutParams(0, dp(60), 1f))
        nav.addView(historyNavIcon(1, "History") { showHistoryPage() },
            LinearLayout.LayoutParams(0, dp(60), 1f))
        nav.addView(historyNavIcon(2, "Recent tabs") { showTabs() },
            LinearLayout.LayoutParams(0, dp(60), 1f))
        nav.addView(historyNavIcon(3, "New tab") { newTab() },
            LinearLayout.LayoutParams(0, dp(60), 1f))
        nav.addView(historyNavIcon(4, "Browser menu") { showMenu() },
            LinearLayout.LayoutParams(0, dp(60), 1f))
        page.addView(nav, LinearLayout.LayoutParams(-1, dp(66)).apply {
            setMargins(dp(12), dp(6), dp(12), dp(10))
        })
        renderHistoryRows(page, "")
        setContentView(page)
        applySystemBarInsets(page)
        window.statusBarColor = Color.rgb(9, 9, 10)
        window.navigationBarColor = Color.rgb(9, 9, 10)
    }

    private fun renderHistoryRows(page: LinearLayout, query: String) {
        val scroll = page.getChildAt(2) as? ScrollView ?: return
        val rows = scroll.getChildAt(0) as? LinearLayout ?: return
        rows.removeAllViews()
        val filtered = history.filter { it.contains(query, ignoreCase = true) }
        if (filtered.isEmpty()) {
            rows.addView(TextView(this).apply {
                text = if (query.isBlank()) "No browsing history yet" else "No matching history"
                textSize = 16f; setTextColor(Color.LTGRAY)
                setPadding(dp(20), dp(24), dp(20), dp(24))
                background = rounded(Color.rgb(25, 25, 28), 18)
            }, LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(dp(14), dp(8), dp(14), dp(4))
            })
            return
        }
        rows.addView(TextView(this).apply {
            text = "Today"; textSize = 16f; setTextColor(Color.LTGRAY)
            setPadding(dp(18), dp(16), dp(12), dp(8))
        })
        filtered.forEach { url ->
            val uri = try { Uri.parse(url) } catch (_: Exception) { null }
            val host = uri?.host ?: url
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(18), dp(8), dp(12), dp(8))
                minimumHeight = dp(70)
                background = rounded(Color.rgb(25, 25, 28), 18)
                clipToOutline = true
            }
            val favicon = TextView(this).apply {
                text = host.firstOrNull()?.uppercase() ?: "•"
                textSize = 17f; typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = rounded(Color.rgb(55,55,58), 28)
            }
            row.addView(favicon, LinearLayout.LayoutParams(dp(42), dp(42)))
            val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, dp(6), 0) }
            labels.addView(TextView(this).apply {
                text = host; textSize = 16f; setTextColor(Color.WHITE)
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            })
            labels.addView(TextView(this).apply {
                text = url; textSize = 12f; setTextColor(Color.LTGRAY)
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            })
            labels.setOnClickListener { historyPageOpen = false; navigate(url) }
            row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(button("×") {
                history.remove(url)
                prefs.edit().putStringSet("history", history.toSet()).apply()
                renderHistoryRows(page, query)
            })
            rows.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(dp(14), dp(4), dp(14), dp(4))
            })
        }
    }

    private fun showList(title: String, list: List<String>) {
        if (list.isEmpty()) { AlertDialog.Builder(this).setTitle(title).setMessage("Nothing here yet").setPositiveButton("OK", null).show(); return }
        AlertDialog.Builder(this).setTitle(title).setItems(list.toTypedArray()) { _, i -> navigate(list[i]) }
            .setNeutralButton("Clear") { _, _ -> if (title == "History") { history.clear(); prefs.edit().remove("history").apply() } else { bookmarks.clear(); prefs.edit().remove("bookmarks").apply() } }.show()
    }
    private fun openDownloads() {
        val manager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
        val downloadedItems = mutableListOf<DownloadEntry>()
        var searchQuery = ""
        var refreshDownloads: (() -> Unit)? = null
        manager.query(DownloadManager.Query())?.use { cursor ->
            val idColumn = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
            val titleColumn = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE)
            val statusColumn = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val sizeColumn = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val mimeColumn = cursor.getColumnIndex(DownloadManager.COLUMN_MEDIA_TYPE)
            val modifiedColumn = cursor.getColumnIndex(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP)
            val sourceColumn = cursor.getColumnIndex(DownloadManager.COLUMN_URI)
            while (cursor.moveToNext()) {
                val id = if (idColumn >= 0) cursor.getLong(idColumn) else -1L
                if (id < 0L) continue
                val title = if (titleColumn >= 0) cursor.getString(titleColumn) else null
                downloadedItems.add(
                    DownloadEntry(
                        id = id,
                        title = title?.takeIf { it.isNotBlank() } ?: "Download",
                        size = if (sizeColumn >= 0) cursor.getLong(sizeColumn).coerceAtLeast(0L) else 0L,
                        mimeType = if (mimeColumn >= 0) cursor.getString(mimeColumn) else null,
                        status = if (statusColumn >= 0) cursor.getInt(statusColumn) else -1,
                        modifiedAt = if (modifiedColumn >= 0) cursor.getLong(modifiedColumn) else 0L,
                        source = if (sourceColumn >= 0) cursor.getString(sourceColumn) else null
                    )
                )
            }
        }
        val downloadDirectory = getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: filesDir
        downloadDirectory.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".part") }
            ?.forEach { file ->
                downloadedItems.add(
                    DownloadEntry(
                        id = -1L,
                        title = file.name,
                        size = file.length(),
                        mimeType = java.net.URLConnection.guessContentTypeFromName(file.name),
                        status = DownloadManager.STATUS_SUCCESSFUL,
                        modifiedAt = file.lastModified(),
                        source = null,
                        localFile = file
                    )
                )
            }

        if (downloadsSystemUiVisibility == null) {
            downloadsSystemUiVisibility = window.decorView.systemUiVisibility
        }
        var lightSystemBars = window.decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        if (Build.VERSION.SDK_INT >= 26) {
            lightSystemBars = lightSystemBars or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        window.decorView.systemUiVisibility = lightSystemBars

        val pageBackground = Color.rgb(250, 250, 250)
        val textPrimary = Color.rgb(32, 33, 36)
        val textSecondary = Color.rgb(95, 99, 104)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pageBackground)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(8), dp(12), dp(8))
        }
        header.addView(TextView(this).apply {
            text = "Downloads"
            textSize = 24f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(textPrimary)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        fun headerAction(glyph: String, description: String, action: () -> Unit) {
            header.addView(TextView(this).apply {
                text = glyph
                textSize = 26f
                gravity = Gravity.CENTER
                contentDescription = description
                setTextColor(textSecondary)
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(dp(44), dp(48)))
        }
        headerAction("⚙", "Settings") { showSettings() }
        headerAction("⌕", "Search downloads") {
            val input = EditText(this).apply {
                hint = "Search downloads"
                setSingleLine(true)
            }
            AlertDialog.Builder(this)
                .setTitle("Search downloads")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Search") { _, _ ->
                    searchQuery = input.text.toString().trim()
                    refreshDownloads?.invoke()
                }
                .show()
        }
        headerAction("×", "Close downloads") {
            restoreDownloadsSystemBars()
            setContentView(root)
            applySystemBarInsets(root)
        }
        page.addView(header, LinearLayout.LayoutParams(-1, dp(64)))

        val storageStats = android.os.StatFs(android.os.Environment.getExternalStorageDirectory().path)
        val totalStorage = storageStats.totalBytes.coerceAtLeast(1L)
        val usedStorage = (totalStorage - storageStats.availableBytes).coerceAtLeast(0L)
        page.addView(TextView(this).apply {
            text = "Using ${android.text.format.Formatter.formatFileSize(this@MainActivity, usedStorage)} of ${android.text.format.Formatter.formatFileSize(this@MainActivity, totalStorage)}"
            textSize = 14f
            setTextColor(textSecondary)
            setPadding(dp(20), dp(4), dp(20), dp(16))
        }, LinearLayout.LayoutParams(-1, -2))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(pageBackground)
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val categories = listOf("All", "Videos", "Audio", "Images", "Documents", "Other")
        var selectedCategory = "All"
        val chips = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        }
        content.addView(chipScroll, LinearLayout.LayoutParams(-1, dp(60)))
        val results = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(24))
        }
        content.addView(results, LinearLayout.LayoutParams(-1, -2))
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        fun categoryFor(item: DownloadEntry): String {
            val mime = item.mimeType.orEmpty().lowercase(Locale.ROOT)
            val extension = item.title.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return when {
                mime.startsWith("video/") || extension in setOf("mp4", "mkv", "webm", "mov", "avi") -> "Videos"
                mime.startsWith("audio/") || extension in setOf("mp3", "m4a", "aac", "wav", "ogg", "flac") -> "Audio"
                mime.startsWith("image/") || extension in setOf("jpg", "jpeg", "png", "gif", "webp", "heic") -> "Images"
                extension in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "zip", "rar", "7z") -> "Documents"
                else -> "Other"
            }
        }

        fun openItem(item: DownloadEntry) {
            if (item.status != DownloadManager.STATUS_SUCCESSFUL) {
                Toast.makeText(this, "This download is not complete yet", Toast.LENGTH_SHORT).show()
                return
            }
            item.localFile?.let { file ->
                restoreDownloadsSystemBars()
                home = false
                web.loadUrl(Uri.fromFile(file).toString())
                setContentView(root)
                applySystemBarInsets(root)
                return
            }
            try {
                val uri = manager.getUriForDownloadedFile(item.id)
                if (uri == null) {
                    Toast.makeText(this, "Can't open this download", Toast.LENGTH_SHORT).show()
                    return
                }
                val mime = item.mimeType ?: contentResolver.getType(uri) ?: "*/*"
                startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, "No app can open this download", Toast.LENGTH_SHORT).show()
            } catch (_: SecurityException) {
                Toast.makeText(this, "Can't open this download", Toast.LENGTH_SHORT).show()
            }
        }

        fun shareItem(item: DownloadEntry) {
            if (item.localFile != null) {
                Toast.makeText(this, "Sharing this download is not available", Toast.LENGTH_SHORT).show()
                return
            }
            val uri = manager.getUriForDownloadedFile(item.id)
            if (uri == null || item.status != DownloadManager.STATUS_SUCCESSFUL) {
                Toast.makeText(this, "This download is not ready to share", Toast.LENGTH_SHORT).show()
                return
            }
            val shareIntent = Intent(Intent.ACTION_SEND)
                .setType(item.mimeType ?: contentResolver.getType(uri) ?: "*/*")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            try {
                startActivity(Intent.createChooser(shareIntent, "Share download"))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, "Sharing is not available", Toast.LENGTH_SHORT).show()
            }
        }

        fun showItemMenu(item: DownloadEntry, anchor: View) {
            val popup = PopupMenu(this, anchor)
            popup.menu.add(Menu.NONE, 1, 1, "Open")
            if (item.localFile == null) popup.menu.add(Menu.NONE, 2, 2, "Share")
            popup.menu.add(Menu.NONE, 3, 3, "Remove")
            popup.setOnMenuItemClickListener { selected ->
                when (selected.itemId) {
                    1 -> openItem(item)
                    2 -> shareItem(item)
                    3 -> AlertDialog.Builder(this)
                        .setTitle("Remove download?")
                        .setMessage(item.title)
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Remove") { _, _ ->
                            val removed = item.localFile?.delete() ?: (manager.remove(item.id) > 0L)
                            if (!removed) {
                                Toast.makeText(this, "Couldn't remove this download", Toast.LENGTH_SHORT).show()
                            }
                            openDownloads()
                        }
                        .show()
                }
                true
            }
            popup.show()
        }

        fun renderDownloads() {
            chips.removeAllViews()
            categories.forEach { category ->
                val selected = category == selectedCategory
                val chip = TextView(this).apply {
                    text = when (category) {
                        "All" -> "✓  All"
                        "Videos" -> "▶  Videos"
                        "Audio" -> "♫  Audio"
                        "Images" -> "▧  Images"
                        "Documents" -> "▤  Documents"
                        else -> "⋯  Other"
                    }
                    textSize = 14f
                    setTextColor(textPrimary)
                    gravity = Gravity.CENTER
                    setPadding(dp(16), 0, dp(16), 0)
                    background = GradientDrawable().apply {
                        setColor(if (selected) Color.rgb(252, 226, 228) else Color.WHITE)
                        cornerRadius = dp(22).toFloat()
                        if (!selected) setStroke(dp(1), Color.rgb(218, 220, 224))
                    }
                    setOnClickListener {
                        selectedCategory = category
                        renderDownloads()
                    }
                }
                chips.addView(chip, LinearLayout.LayoutParams(-2, dp(40)).apply {
                    setMargins(dp(4), dp(8), dp(4), dp(8))
                })
            }
            results.removeAllViews()
            val query = searchQuery.lowercase(Locale.ROOT)
            val filtered = downloadedItems.filter { item ->
                (selectedCategory == "All" || categoryFor(item) == selectedCategory) &&
                    (query.isBlank() || item.title.lowercase(Locale.ROOT).contains(query) ||
                        item.source.orEmpty().lowercase(Locale.ROOT).contains(query))
            }
            if (filtered.isEmpty()) {
                results.addView(TextView(this).apply {
                    text = if (downloadedItems.isEmpty()) "You’ll find your downloads here" else "No matching downloads"
                    textSize = 16f
                    gravity = Gravity.CENTER
                    setTextColor(textSecondary)
                    setPadding(0, dp(88), 0, dp(88))
                }, LinearLayout.LayoutParams(-1, -2))
                return
            }
            val groups = filtered.sortedByDescending { it.modifiedAt }.groupBy { item ->
                when {
                    item.modifiedAt <= 0L -> "Downloads"
                    System.currentTimeMillis() - item.modifiedAt < 60_000L -> "Just now"
                    android.text.format.DateUtils.isToday(item.modifiedAt) -> "Today"
                    else -> java.text.SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
                        .format(java.util.Date(item.modifiedAt))
                }
            }
            groups.forEach { (date, items) ->
                results.addView(TextView(this).apply {
                    text = date
                    textSize = 18f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setTextColor(textPrimary)
                    setPadding(0, dp(18), 0, dp(10))
                }, LinearLayout.LayoutParams(-1, -2))
                items.forEach { item ->
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(4), dp(8), 0, dp(8))
                        setOnClickListener { openItem(item) }
                    }
                    val icon = TextView(this).apply {
                        text = when (categoryFor(item)) {
                            "Videos" -> "▶"
                            "Audio" -> "♫"
                            "Images" -> "▧"
                            else -> "▤"
                        }
                        textSize = 23f
                        gravity = Gravity.CENTER
                        setTextColor(textSecondary)
                        background = rounded(Color.rgb(241, 243, 244), 12)
                    }
                    row.addView(icon, LinearLayout.LayoutParams(dp(52), dp(52)))
                    val details = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(14), 0, dp(6), 0)
                    }
                    details.addView(TextView(this).apply {
                        text = item.title
                        textSize = 15f
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        setTextColor(textPrimary)
                    })
                    val sourceHost = try {
                        item.source?.let { Uri.parse(it).host?.removePrefix("www.") }
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                    val subtitle = when (item.status) {
                        DownloadManager.STATUS_SUCCESSFUL -> listOfNotNull(
                            android.text.format.Formatter.formatFileSize(this@MainActivity, item.size),
                            sourceHost
                        ).joinToString(" · ")
                        DownloadManager.STATUS_FAILED -> "Download failed"
                        else -> "Downloading"
                    }
                    details.addView(TextView(this).apply {
                        text = subtitle
                        textSize = 12f
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        setTextColor(textSecondary)
                    })
                    row.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
                    val overflow = TextView(this).apply {
                        text = "⋮"
                        textSize = 24f
                        gravity = Gravity.CENTER
                        contentDescription = "More options"
                        setTextColor(textSecondary)
                        setOnClickListener { showItemMenu(item, this) }
                    }
                    row.addView(overflow, LinearLayout.LayoutParams(dp(40), dp(48)))
                    results.addView(row, LinearLayout.LayoutParams(-1, dp(68)))
                    results.addView(View(this).apply {
                        setBackgroundColor(Color.rgb(232, 234, 237))
                    }, LinearLayout.LayoutParams(-1, dp(1)))
                }
            }
        }

        refreshDownloads = { renderDownloads() }
        renderDownloads()
        setContentView(page)
        applySystemBarInsets(page)
        window.statusBarColor = pageBackground
        window.navigationBarColor = pageBackground
    }

    private data class DownloadEntry(
        val id: Long,
        val title: String,
        val size: Long,
        val mimeType: String?,
        val status: Int,
        val modifiedAt: Long,
        val source: String?,
        val localFile: java.io.File? = null
    )

    private fun restoreDownloadsSystemBars() {
        downloadsSystemUiVisibility?.let { window.decorView.systemUiVisibility = it }
        downloadsSystemUiVisibility = null
        val wallpaper = prefs.getString("home_wallpaper", "yandex_canyon") ?: "yandex_canyon"
        window.statusBarColor = HomeWallpaper.barColor(wallpaper)
        window.navigationBarColor = HomeWallpaper.barColor(wallpaper)
    }
    private fun showSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    override fun onResume() {
        super.onResume()
        if (!::web.isInitialized || !::root.isInitialized || !::searchRow.isInitialized) return
        web.settings.javaScriptEnabled = prefs.getBoolean("javascript_enabled", true)
        if (searchRow.parent === root) root.removeView(searchRow)
        val position = if ((prefs.getString("address_position", "bottom") ?: "bottom") == "top") 1 else (root.childCount - 1).coerceAtLeast(1)
        root.addView(searchRow, position)

        if (prefs.getBoolean("clear_data_requested", false)) {
            web.clearCache(true)
            web.clearHistory()
            web.clearFormData()
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            web.evaluateJavascript("try{localStorage.clear();sessionStorage.clear();}catch(e){}", null)
            history.clear()
            prefs.edit().remove("history").putBoolean("clear_data_requested", false).apply()
            Toast.makeText(this, "Browsing data cleared", Toast.LENGTH_SHORT).show()
        }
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
        if (downloadsSystemUiVisibility != null) restoreDownloadsSystemBars()
        if (historyPageOpen) {
            historyPageOpen = false
            setContentView(root)
        } else if (web.canGoBack() && !home) web.goBack() else showHome()
    }
    override fun onDestroy() {
        if (::web.isInitialized) {
            try {
                web.stopLoading()
                web.removeJavascriptInterface("AztekImageActions")
                web.destroy()
            } catch (error: Exception) {
                android.util.Log.w("AZKTEK", "WebView cleanup failed", error)
            }
        }
        super.onDestroy()
    }
}