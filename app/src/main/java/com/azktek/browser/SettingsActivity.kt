package com.azktek.browser

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("azktek", MODE_PRIVATE) }
    private val wallpaperId get() = prefs.getString("home_wallpaper", "yandex_canyon") ?: "yandex_canyon"
    private val backgroundColor get() = HomeWallpaper.barColor(wallpaperId)
    private val cardColor = Color.rgb(56, 56, 56)
    private val textColor = Color.rgb(238, 238, 238)
    private val mutedColor = Color.rgb(190, 190, 190)
    private var selectedCategory = 0
    private lateinit var content: LinearLayout

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        // Keep all settings content inside Android system-bar safe areas.
        if (Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false)
        if (Build.VERSION.SDK_INT >= 29) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        try {
            render()
        } catch (error: Exception) {
            android.util.Log.e("AZKTEK-Settings", "Unable to render settings screen", error)
            showRecoveryScreen(error)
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
                    android.view.WindowInsets.Type.systemBars() or
                        android.view.WindowInsets.Type.displayCutout()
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

    private fun showRecoveryScreen(error: Exception) {
        val message = error.message ?: error.javaClass.simpleName
        val recovery = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            background = HomeWallpaper.drawable(wallpaperId)
        }
        recovery.addView(TextView(this).apply {
            text = "Settings could not be opened"
            textSize = 22f
            setTextColor(textColor)
            background = rounded(Color.argb(150, 0, 0, 0), 12)
        })
        recovery.addView(TextView(this).apply {
            text = "AZKTEK has caught a settings-screen error instead of closing.\n\n$message"
            textSize = 14f
            setTextColor(mutedColor)
            setPadding(0, dp(12), 0, dp(20))
            background = rounded(Color.argb(150, 0, 0, 0), 12)
        })
        recovery.addView(TextView(this).apply {
            text = "Back to browser"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(textColor)
            background = rounded(cardColor, 14)
            setPadding(dp(20), dp(14), dp(20), dp(14))
            setOnClickListener { finish() }
        })
        applySystemBarInsets(recovery)
        setContentView(recovery)
    }

    private fun render() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = HomeWallpaper.drawable(wallpaperId)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(16), dp(8))
            setBackgroundColor(Color.argb(145, 0, 0, 0))
        }
        header.addView(TextView(this).apply {
            text = "‹"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(52), dp(52)))
        header.addView(TextView(this).apply {
            text = "Settings"
            textSize = 25f
            setTextColor(textColor)
        }, LinearLayout.LayoutParams(0, dp(52), 1f))
        header.addView(TextView(this).apply {
            text = "?"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setOnClickListener { showAbout() }
        }, LinearLayout.LayoutParams(dp(40), dp(52)))
        page.addView(header)

        val search = TextView(this).apply {
            text = "⌕    Search settings"
            textSize = 16f
            setTextColor(mutedColor)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), 0, dp(18), 0)
            background = rounded(cardColor, 32)
        }
        val searchParams = LinearLayout.LayoutParams(-1, dp(58)).apply {
            setMargins(dp(24), dp(10), dp(24), dp(8))
        }
        page.addView(search, searchParams)

        val categories = arrayOf("You & Google", "Basics", "Advanced")
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val tabsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(12), 0, dp(12), 0)
            setBackgroundColor(Color.argb(125, 0, 0, 0))
            addView(tabs)
        }
        categories.forEachIndexed { index, label ->
            val tab = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (selectedCategory != index) {
                        selectedCategory = index
                        render()
                    }
                }
            }
            tab.addView(TextView(this).apply {
                text = label
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(if (selectedCategory == index) textColor else mutedColor)
                setPadding(dp(14), 0, dp(14), 0)
            }, LinearLayout.LayoutParams(-2, 0, 1f))
            tab.addView(View(this).apply {
                setBackgroundColor(if (selectedCategory == index) Color.rgb(225, 144, 71) else Color.TRANSPARENT)
            }, LinearLayout.LayoutParams(-1, dp(3)))
            tabs.addView(tab, LinearLayout.LayoutParams(-2, dp(52)))
        }
        page.addView(tabsScroll, LinearLayout.LayoutParams(-1, dp(54)))

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), 0, dp(24), dp(28))
        }
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        if (selectedCategory == 0) {
            section("You and Google")
            val accountCard = card()
            addRow(accountCard, "Faisal Karim", "Google account and sync", "F") {
                openWeb("https://myaccount.google.com/")
            }
            addDivider(accountCard)
            addRow(accountCard, "Google services", "Manage Google services", "G") {
                openGoogleServices()
            }
            content.addView(accountCard)
        }

        if (selectedCategory == 1) {
            section("Basics")
            val basics = card()
            val engine = prefs.getString("engine", "google") ?: "google"
            addRow(basics, "Search engine", engineLabel(engine), "⌕") { chooseSearchEngine() }
            addDivider(basics)
            val recentStyle = prefs.getString("recent_tabs_style", "stack") ?: "stack"
            val recentStyleLabel = when (recentStyle) {
                "grid" -> "Grid view"
                "list" -> "List view"
                else -> "Stack view"
            }
            addRow(basics, "Recent tabs layout", recentStyleLabel, "▦") {
                chooseRecentTabsLayout()
            }
            addDivider(basics)
            val position = prefs.getString("address_position", "bottom") ?: "bottom"
            addRow(basics, "Address bar", if (position == "top") "Top" else "Bottom", "↕") {
                chooseAddressPosition()
            }
            addDivider(basics)
            addRow(basics, "Privacy and security", "Clear browsing data and site information", "◈") {
                showPrivacy()
            }
            addDivider(basics)
            addRow(basics, "Safety check", "Open Android security settings", "✓") {
                openSystemSettings(Settings.ACTION_SECURITY_SETTINGS)
            }
            addDivider(basics)
            addRow(basics, "Default browser", "Choose AZKTEK as your default browser", "◎") {
                openSystemSettings(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            }
            addDivider(basics)
            addRow(basics, "Autofill and passwords", "Android autofill and password settings", "▤") {
                openSystemSettings(Settings.ACTION_SETTINGS)
            }
            content.addView(basics)
        }

        if (selectedCategory == 2) {
            section("Advanced")
            val advanced = card()
            val js = prefs.getBoolean("javascript_enabled", true)
            addRow(advanced, "JavaScript", if (js) "Enabled" else "Disabled", "JS") {
                AlertDialog.Builder(this)
                    .setTitle("JavaScript")
                    .setSingleChoiceItems(arrayOf("Enabled", "Disabled"), if (js) 0 else 1) { dialog, which ->
                        prefs.edit().putBoolean("javascript_enabled", which == 0).apply()
                        dialog.dismiss()
                        render()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            addDivider(advanced)
            addRow(advanced, "About AZKTEK", "Version 1.0", "A") { showAbout() }
            content.addView(advanced)
        }

        applySystemBarInsets(page)
        setContentView(page)
    }

    private fun section(label: String) {
        content.addView(TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(textColor)
            background = rounded(Color.argb(120, 0, 0, 0), 10)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            val params = LinearLayout.LayoutParams(-2, -2).apply {
                topMargin = dp(14)
                bottomMargin = dp(10)
            }
            layoutParams = params
        })
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(cardColor, 18)
        clipToOutline = true
    }

    private fun addDivider(parent: LinearLayout) {
        parent.addView(View(this).apply {
            setBackgroundColor(Color.rgb(72, 72, 72))
        }, LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun addRow(parent: LinearLayout, title: String, summary: String, symbol: String, action: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(72)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            isClickable = true
            isFocusable = true
            setBackgroundResource(android.R.drawable.list_selector_background)
            setOnClickListener { action() }
        }
        row.addView(TextView(this).apply {
            text = symbol
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(textColor)
        }, LinearLayout.LayoutParams(dp(44), dp(48)))
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        labels.addView(TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(textColor)
        })
        labels.addView(TextView(this).apply {
            text = summary
            textSize = 13f
            setTextColor(mutedColor)
            setPadding(0, dp(4), 0, 0)
        })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(this).apply {
            text = "›"
            textSize = 26f
            setTextColor(mutedColor)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(24), dp(48)))
        parent.addView(row, LinearLayout.LayoutParams(-1, -2))
    }

    private fun engineLabel(value: String) = when (value) {
        "bing" -> "Bing"
        "duck" -> "DuckDuckGo"
        else -> "Google"
    }

    private fun chooseSearchEngine() {
        val values = arrayOf("google", "bing", "duck")
        AlertDialog.Builder(this)
            .setTitle("Search engine")
            .setSingleChoiceItems(arrayOf("Google", "Bing", "DuckDuckGo"),
                values.indexOf(prefs.getString("engine", "google"))) { dialog, which ->
                prefs.edit().putString("engine", values[which]).apply()
                dialog.dismiss()
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun chooseRecentTabsLayout() {
        val values = arrayOf("grid", "list", "stack")
        val labels = arrayOf("Grid", "List", "Stack")
        var selected = values.indexOf(prefs.getString("recent_tabs_style", "stack")).coerceAtLeast(0)
        val dialog = Dialog(this)
        val orange = Color.rgb(225, 144, 71)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(22), dp(24), dp(12))
            background = rounded(Color.WHITE, 26)
        }
        panel.addView(TextView(this).apply {
            text = "Choose how to view your open tabs"
            textSize = 21f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.rgb(35, 35, 39))
            setPadding(0, 0, 0, dp(20))
        })

        val options = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val radios = mutableListOf<RadioButton>()
        val previews = mutableListOf<FrameLayout>()

        fun createPreview(style: String): FrameLayout {
            val tile = FrameLayout(this).apply {
                background = rounded(Color.rgb(239, 240, 242), 14)
                clipToOutline = true
            }
            when (style) {
                "grid" -> {
                    val cells = GridLayout(this).apply {
                        columnCount = 2
                        setPadding(dp(7), dp(8), dp(7), dp(8))
                    }
                    repeat(6) {
                        val params = GridLayout.LayoutParams().apply {
                            width = 0
                            height = dp(23)
                            columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                            setMargins(dp(3), dp(3), dp(3), dp(3))
                        }
                        cells.addView(
                            View(this).apply { background = rounded(Color.WHITE, 5) },
                            params
                        )
                    }
                    tile.addView(cells, FrameLayout.LayoutParams(-1, -1))
                }
                "list" -> {
                    val rows = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(7), dp(9), dp(7), dp(9))
                    }
                    repeat(4) {
                        val row = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                        }
                        row.addView(
                            View(this).apply { background = rounded(Color.rgb(159, 168, 173), 4) },
                            LinearLayout.LayoutParams(dp(13), dp(13))
                        )
                        val line = View(this).apply {
                            background = rounded(Color.WHITE, 6)
                        }
                        val lineParams = LinearLayout.LayoutParams(0, dp(22), 1f).apply {
                            marginStart = dp(5)
                        }
                        row.addView(line, lineParams)
                        val rowParams = LinearLayout.LayoutParams(-1, dp(25))
                        rows.addView(row, rowParams)
                    }
                    tile.addView(rows, FrameLayout.LayoutParams(-1, -1))
                }
                else -> {
                    val colors = intArrayOf(
                        Color.WHITE,
                        Color.WHITE,
                        Color.rgb(219, 232, 249),
                        Color.rgb(111, 169, 240),
                        Color.rgb(28, 126, 224)
                    )
                    colors.forEachIndexed { index, color ->
                        val cardWidth = dp(66 - index * 3)
                        val params = FrameLayout.LayoutParams(cardWidth, dp(32), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
                            topMargin = dp(10 + index * 15)
                        }
                        tile.addView(
                            View(this).apply {
                                background = rounded(color, 6)
                                elevation = dp(index + 1).toFloat()
                            },
                            params
                        )
                    }
                }
            }
            return tile
        }

        fun updateSelection() {
            radios.forEachIndexed { index, radio -> radio.isChecked = index == selected }
            previews.forEachIndexed { index, preview ->
                preview.background = GradientDrawable().apply {
                    setColor(Color.rgb(239, 240, 242))
                    cornerRadius = dp(14).toFloat()
                    if (index == selected) setStroke(dp(2), orange)
                }
            }
        }

        values.forEachIndexed { index, value ->
            val option = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isClickable = true
                isFocusable = true
            }
            val preview = createPreview(value)
            previews.add(preview)
            option.addView(preview, LinearLayout.LayoutParams(-1, dp(118)))
            option.addView(TextView(this).apply {
                text = labels[index]
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(73, 73, 78))
                setPadding(0, dp(10), 0, dp(2))
            })
            val radio = RadioButton(this).apply {
                buttonTintList = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(orange, Color.rgb(160, 160, 160))
                )
                gravity = Gravity.CENTER
                setOnClickListener {
                    selected = index
                    updateSelection()
                }
            }
            radios.add(radio)
            option.addView(radio, LinearLayout.LayoutParams(-2, dp(42)))
            option.setOnClickListener {
                selected = index
                updateSelection()
            }
            val optionParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginEnd = if (index < values.lastIndex) dp(8) else 0
            }
            options.addView(option, optionParams)
        }
        panel.addView(options)
        updateSelection()

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(15), 0, 0)
        }
        val cancel = TextView(this).apply {
            text = "Cancel"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(42, 42, 46))
            setOnClickListener { dialog.dismiss() }
        }
        val confirm = TextView(this).apply {
            text = "OK"
            textSize = 16f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(42, 42, 46))
            setOnClickListener {
                val value = values[selected]
                prefs.edit().putString("recent_tabs_style", value).apply()
                dialog.dismiss()
                render()
                val selectedLabel = when (value) {
                    "grid" -> "Grid view selected"
                    "list" -> "List view selected"
                    else -> "Stack view selected"
                }
                Toast.makeText(this@SettingsActivity, selectedLabel, Toast.LENGTH_SHORT).show()
            }
        }
        actions.addView(cancel, LinearLayout.LayoutParams(0, dp(50), 1f))
        actions.addView(View(this).apply {
            setBackgroundColor(Color.rgb(232, 232, 235))
        }, LinearLayout.LayoutParams(dp(1), dp(24)))
        actions.addView(confirm, LinearLayout.LayoutParams(0, dp(50), 1f))
        panel.addView(actions)

        dialog.setContentView(panel)
        dialog.setCancelable(true)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setDimAmount(0.55f)
            addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout((resources.displayMetrics.widthPixels * 0.90f).toInt(), -2)
        }
    }

    private fun chooseAddressPosition() {
        val values = arrayOf("top", "bottom")
        val current = prefs.getString("address_position", "bottom") ?: "bottom"
        AlertDialog.Builder(this)
            .setTitle("Address bar position")
            .setSingleChoiceItems(arrayOf("Top", "Bottom"), values.indexOf(current)) { dialog, which ->
                prefs.edit().putString("address_position", values[which]).apply()
                dialog.dismiss()
                Toast.makeText(this, "Address bar position saved", Toast.LENGTH_SHORT).show()
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPrivacy() {
        AlertDialog.Builder(this)
            .setTitle("Privacy and security")
            .setItems(arrayOf("Clear browsing data", "Open Android app permissions")) { _, which ->
                if (which == 0) {
                    AlertDialog.Builder(this)
                        .setTitle("Clear browsing data?")
                        .setMessage("This clears AZKTEK browsing history, cached pages, cookies and site data.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Clear data") { _, _ ->
                            prefs.edit().putBoolean("clear_data_requested", true).apply()
                            Toast.makeText(this, "Browsing data will be cleared", Toast.LENGTH_SHORT).show()
                        }.show()
                } else {
                    openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                }
            }.show()
    }

    private fun openGoogleServices() {
        try {
            startActivity(Intent("com.google.android.gms.settings.GOOGLE_SETTINGS"))
        } catch (_: Exception) {
            openWeb("https://myaccount.google.com/")
        }
    }

    private fun openSystemSettings(action: String, uri: Uri? = null) {
        try {
            val intent = Intent(action)
            if (uri != null) intent.data = uri
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "This setting is not available on this device", Toast.LENGTH_LONG).show()
        }
    }

    private fun openWeb(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { Toast.makeText(this, "Unable to open this page", Toast.LENGTH_SHORT).show() }
    }

    private fun showAbout() {
        AlertDialog.Builder(this)
            .setTitle("AZKTEK Browser")
            .setMessage("Version 1.0\nA fast Android web browser.")
            .setPositiveButton("OK", null)
            .show()
    }
}
