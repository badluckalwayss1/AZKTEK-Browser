from pathlib import Path
import re

path = Path("app/src/main/java/com/azktek/browser/MainActivity.kt")
src = path.read_text(encoding="utf-8")

new_menu = r'''    private fun showMenu() {
        menuPopup?.dismiss()
        val overlay = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(175, 0, 0, 0))
            setOnClickListener { menuPopup?.dismiss() }
        }
        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.rgb(34, 34, 36), 28)
            setPadding(dp(12), dp(10), dp(12), dp(14))
            elevation = dp(18).toFloat()
            isClickable = true
            setOnClickListener { }
        }
        val handle = View(this).apply { background = rounded(Color.rgb(125, 125, 130), 20) }
        val handleWrap = FrameLayout(this).apply {
            addView(handle, FrameLayout.LayoutParams(dp(44), dp(5), Gravity.CENTER))
        }
        sheet.addView(handleWrap, LinearLayout.LayoutParams(-1, dp(22)))

        val profile = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(8), dp(8))
            isClickable = true
            setOnClickListener { showAztekProfile() }
        }
        profile.addView(TextView(this).apply {
            text = "A"; textSize = 24f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(218, 183, 94)); gravity = Gravity.CENTER
            background = rounded(Color.WHITE, 40)
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        profile.addView(TextView(this).apply {
            text = "AZKTEK Profile"; textSize = 17f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, dp(50), 1f))
        profile.addView(TextView(this).apply {
            text = "›"; textSize = 30f; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(32), dp(50)))
        sheet.addView(profile)

        val defaultCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(73, 34, 95), Color.rgb(63, 55, 34))
            ).apply { cornerRadius = dp(26).toFloat(); setStroke(dp(1), gold) }
            setPadding(dp(14), dp(10), dp(14), dp(10))
            isClickable = true
            setOnClickListener { requestDefaultBrowser() }
        }
        defaultCard.addView(TextView(this).apply {
            text = "A"; textSize = 24f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(gold); gravity = Gravity.CENTER
            background = rounded(Color.WHITE, 28)
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        defaultCard.addView(TextView(this).apply {
            text = "Make AZKTEK the default browser"; textSize = 14f
            setTextColor(Color.WHITE); gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(4), 0)
        }, LinearLayout.LayoutParams(0, dp(46), 1f))
        defaultCard.addView(TextView(this).apply {
            text = "›"; textSize = 28f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        })
        val defaultParams = LinearLayout.LayoutParams(-1, dp(62))
        defaultParams.setMargins(dp(2), dp(6), dp(2), dp(12))
        sheet.addView(defaultCard, defaultParams)

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            clipToPadding = false
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(8))
        }
        fun separator() {
            val line = View(this).apply { setBackgroundColor(Color.rgb(70, 70, 73)) }
            val p = LinearLayout.LayoutParams(-1, dp(1))
            p.setMargins(dp(6), dp(12), dp(6), dp(12))
            content.addView(line, p)
        }
        data class MenuAction(val icon: String, val title: String, val run: () -> Unit)
        val groups = listOf(
            listOf(
                MenuAction("＋", "New\ntab") { newTab() },
                MenuAction("◉", "Incognito\ntab") { toggleIncognitoMode() },
                MenuAction("⚿", "Passwords") { openPasswords() },
                MenuAction("▣", "Wallet\nand cards") { openWallet() }
            ),
            listOf(
                MenuAction("↓", "Downloads") { openDownloads() },
                MenuAction("☆", "Bookmarks") { showList("Bookmarks", bookmarks) },
                MenuAction("◷", "History") { showHistoryPage() },
                MenuAction("⚙", "Settings") { showSettings() }
            ),
            listOf(
                MenuAction("✎", "Editor") { showEditor() },
                MenuAction("文", "Translation") { openTranslation() },
                MenuAction("▤", "Summary") { openSummary() },
                MenuAction("▧", "Background\ngallery") { showBackgroundGallery() }
            ),
            listOf(
                MenuAction("▱", "Power saving\nmode") { togglePowerSaving() },
                MenuAction("♧", "Caller ID") { showCallerIdInfo() },
                MenuAction("○", "Feedback") { sendFeedback() },
                MenuAction("⏻", "Exit\nbrowser") { menuPopup?.dismiss(); finish() }
            )
        )
        groups.forEachIndexed { groupIndex, group ->
            val grid = android.widget.GridLayout(this).apply {
                columnCount = 4
                rowCount = 1
                useDefaultMargins = false
                alignmentMode = android.widget.GridLayout.ALIGN_BOUNDS
            }
            group.forEach { item ->
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(2), dp(5), dp(2), dp(5))
                    isClickable = true
                    isFocusable = true
                    val out = android.util.TypedValue()
                    theme.resolveAttribute(android.R.attr.selectableItemBackground, out, true)
                    if (out.resourceId != 0) background = getDrawable(out.resourceId)
                    setOnClickListener { menuPopup?.dismiss(); item.run() }
                }
                val iconBox = TextView(this).apply {
                    text = item.icon; textSize = 29f
                    setTextColor(Color.WHITE); gravity = Gravity.CENTER
                    background = rounded(Color.rgb(49, 49, 52), 20)
                }
                cell.addView(iconBox, LinearLayout.LayoutParams(dp(66), dp(66)))
                cell.addView(TextView(this).apply {
                    text = item.title; textSize = 12.5f
                    setTextColor(Color.WHITE); gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    maxLines = 2; setPadding(0, dp(6), 0, 0)
                }, LinearLayout.LayoutParams(-1, dp(42)))
                val params = android.widget.GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(112)
                    columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f)
                }
                grid.addView(cell, params)
            }
            content.addView(grid, LinearLayout.LayoutParams(-1, dp(112)))
            if (groupIndex == 1 || groupIndex == 2) separator()
        }
        scroll.addView(content)
        sheet.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        sheet.addView(TextView(this).apply {
            text = "AZKTEK Browser"; textSize = 11f
            setTextColor(Color.GRAY); gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
        })
        val sheetParams = FrameLayout.LayoutParams(-1, (resources.displayMetrics.heightPixels * 0.86f).toInt(), Gravity.BOTTOM)
        overlay.addView(sheet, sheetParams)
        menuPopup = PopupWindow(overlay, -1, -1, true).apply {
            isClippingEnabled = false
            isOutsideTouchable = true
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            elevation = dp(20).toFloat()
            setOnDismissListener { menuPopup = null }
            showAtLocation(root, Gravity.FILL, 0, 0)
        }
    }

    private fun showAztekProfile() {
        AlertDialog.Builder(this)
            .setTitle("AZKTEK Profile")
            .setMessage("Your browser profile and local browsing preferences are stored on this device.")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun requestDefaultBrowser() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val roleManager = getSystemService(android.app.role.RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_BROWSER)) {
                    if (!roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_BROWSER)) {
                        startActivityForResult(roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_BROWSER), 402)
                    } else Toast.makeText(this, "AZKTEK is already your default browser", Toast.LENGTH_SHORT).show()
                    return
                }
            }
            startActivity(Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "Open Android Settings to choose the default browser", Toast.LENGTH_LONG).show()
        }
    }

    private fun toggleIncognitoMode() {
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

    private fun openPasswords() {
        AlertDialog.Builder(this)
            .setTitle("Passwords")
            .setMessage("Password saving and autofill are managed by your Android password manager.")
            .setPositiveButton("Open device settings") { _, _ ->
                try { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
                catch (_: Exception) { Toast.makeText(this, "Settings unavailable", Toast.LENGTH_SHORT).show() }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun openWallet() { navigate("https://wallet.google.com/") }

    private fun showEditor() {
        val editor = EditText(this).apply {
            hint = "Write or paste text here"
            setHintTextColor(Color.GRAY); setTextColor(Color.WHITE); textSize = 15f
            gravity = Gravity.TOP or Gravity.START; minLines = 6
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(Color.rgb(48, 48, 51), 14)
        }
        AlertDialog.Builder(this).setTitle("AZKTEK Editor").setView(editor)
            .setNegativeButton("Close", null)
            .setPositiveButton("Share") { _, _ ->
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, editor.text.toString())
                }
                startActivity(Intent.createChooser(send, "Share text"))
            }.show()
    }

    private fun openTranslation() {
        val current = web.url
        val target = if (!current.isNullOrBlank() && !current.startsWith("file:") && !current.startsWith("about:")) {
            "https://translate.google.com/translate?sl=auto&tl=en&u=" + Uri.encode(current)
        } else "https://translate.google.com/"
        navigate(target)
    }

    private fun openSummary() {
        val current = web.url
        if (current.isNullOrBlank() || current.startsWith("file:") || current.startsWith("about:")) {
            navigate("https://chatgpt.com/")
        } else navigate("https://chatgpt.com/?q=" + Uri.encode("Please summarize this webpage: " + current))
    }

    private fun showBackgroundGallery() {
        val names = arrayOf("AZKTEK Dark", "Purple Glow", "Midnight")
        val values = arrayOf("#111113", "#171020", "#08090D")
        AlertDialog.Builder(this).setTitle("Background gallery")
            .setItems(names) { _, which ->
                prefs.edit().putString("home_background", values[which]).apply()
                Toast.makeText(this, names[which] + " selected", Toast.LENGTH_SHORT).show()
                if (home) showHome()
            }.show()
    }

    private fun togglePowerSaving() {
        val enabled = !prefs.getBoolean("power_saving", false)
        prefs.edit().putBoolean("power_saving", enabled).apply()
        web.settings.loadsImagesAutomatically = !enabled
        web.settings.blockNetworkImage = enabled
        Toast.makeText(this, if (enabled) "Power saving enabled: images paused" else "Power saving disabled: images restored", Toast.LENGTH_LONG).show()
    }

    private fun showCallerIdInfo() {
        AlertDialog.Builder(this)
            .setTitle("Caller ID")
            .setMessage("Caller ID is controlled by your phone and caller-ID apps. AZKTEK cannot identify incoming calls.")
            .setPositiveButton("Open phone settings") { _, _ ->
                try { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) } catch (_: Exception) { }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun sendFeedback() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "AZKTEK Browser feedback")
            putExtra(Intent.EXTRA_TEXT, "AZKTEK Browser feedback:\\n\\n")
        }
        startActivity(Intent.createChooser(send, "Send feedback"))
    }

    private var menuPopup: PopupWindow? = null
'''
pattern = r'    private fun showMenu\(\) \{.*?\n    private var menuPopup: PopupWindow\? = null'
if "private fun showAztekProfile()" in src:
    print("Yandex-style AZKTEK menu already installed")
else:
    updated, count = re.subn(pattern, lambda m: new_menu, src, count=1, flags=re.S)
    if count != 1:
        raise SystemExit("Could not locate existing showMenu() block; no source changes made")
    src = updated
    src = src.replace('body{margin:0;background:#111113;color:#f5f5f5;', 'body{margin:0;background:' + '$' + '{prefs.getString("home_background", "#111113") ?: "#111113"};color:#f5f5f5;', 1)
    path.write_text(src, encoding="utf-8")
    print("Installed Yandex-style bottom-sheet menu with 16 action tiles and handlers")
