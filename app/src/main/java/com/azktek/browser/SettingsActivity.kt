package com.azktek.browser

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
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
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("azktek", MODE_PRIVATE) }
    private val backgroundColor = Color.rgb(39, 39, 39)
    private val cardColor = Color.rgb(56, 56, 56)
    private val textColor = Color.rgb(238, 238, 238)
    private val mutedColor = Color.rgb(190, 190, 190)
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
            setBackgroundColor(backgroundColor)
        }
        recovery.addView(TextView(this).apply {
            text = "Settings could not be opened"
            textSize = 22f
            setTextColor(textColor)
        })
        recovery.addView(TextView(this).apply {
            text = "AZKTEK has caught a settings-screen error instead of closing.\n\n$message"
            textSize = 14f
            setTextColor(mutedColor)
            setPadding(0, dp(12), 0, dp(20))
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
            setBackgroundColor(backgroundColor)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(16), dp(8))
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
            setMargins(dp(24), dp(10), dp(24), dp(24))
        }
        page.addView(search, searchParams)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), 0, dp(24), dp(28))
        }
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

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

        applySystemBarInsets(page)
        setContentView(page)
    }

    private fun section(label: String) {
        content.addView(TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(mutedColor)
            setPadding(dp(24), dp(18), 0, dp(16))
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
        val values = arrayOf("stack", "grid", "list")
        val labels = arrayOf("Stack view", "Grid view (two columns)", "List view (compact rows)")
        val selected = values.indexOf(prefs.getString("recent_tabs_style", "stack")).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Recent tabs layout")
            .setSingleChoiceItems(labels, selected) { dialog, which ->
                prefs.edit().putString("recent_tabs_style", values[which]).apply()
                dialog.dismiss()
                render()
                val selectedLabel = when (which) {
                    1 -> "Grid view selected"
                    2 -> "List view selected"
                    else -> "Stack view selected"
                }
                Toast.makeText(this, selectedLabel, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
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
