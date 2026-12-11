package com.azktek.browser

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class WelcomeActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("azktek", MODE_PRIVATE) }
    private val backgroundColor = Color.rgb(24, 5, 43)
    private val cardColor = Color.rgb(43, 42, 48)
    private val gold = Color.rgb(225, 190, 105)
    private val textColor = Color.rgb(244, 242, 248)
    private val mutedColor = Color.rgb(190, 186, 199)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        render()
    }

    private fun render() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(22), dp(20), dp(18))
            setBackgroundColor(backgroundColor)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = rounded(cardColor, 22, Color.rgb(67, 64, 75))
            setPadding(dp(24), dp(28), dp(24), dp(24))
        }

        val logo = TextView(this).apply {
            text = "A"
            textSize = 76f
            typeface = Typeface.create("serif", Typeface.BOLD_ITALIC)
            gravity = Gravity.CENTER
            setTextColor(gold)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(69, 43, 83), Color.rgb(29, 24, 38))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), gold)
            }
        }
        card.addView(logo, LinearLayout.LayoutParams(dp(150), dp(150)).apply {
            bottomMargin = dp(24)
        })

        card.addView(TextView(this).apply {
            text = "Welcome to AZKTEK Browser"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(textColor)
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })

        card.addView(TextView(this).apply {
            text = "Fast, private, and made for the way you browse. Your favorite websites are just a tap away."
            textSize = 16f
            gravity = Gravity.CENTER
            setLineSpacing(dp(4).toFloat(), 1f)
            setTextColor(mutedColor)
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(30) })

        val terms = SpannableString(
            "By continuing, you agree to the AZKTEK Terms of Use. Read our Privacy Notice."
        )
        val termsStart = terms.indexOf("Terms of Use")
        val privacyStart = terms.indexOf("Privacy Notice")
        terms.setSpan(object : ClickableSpan() {
            override fun onClick(widget: View) { showLegalPage("Terms of Use") }
        }, termsStart, termsStart + "Terms of Use".length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        terms.setSpan(object : ClickableSpan() {
            override fun onClick(widget: View) { showLegalPage("Privacy Notice") }
        }, privacyStart, privacyStart + "Privacy Notice".length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        card.addView(TextView(this).apply {
            text = terms
            textSize = 14f
            setTextColor(mutedColor)
            setLinkTextColor(Color.rgb(190, 157, 255))
            movementMethod = LinkMovementMethod.getInstance()
            setLineSpacing(dp(3).toFloat(), 1f)
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(28) })

        val continueButton = TextView(this).apply {
            text = "Continue"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(28, 20, 35))
            background = rounded(gold, 40)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                prefs.edit()
                    .putBoolean("welcome_accepted", true)
                    .putInt("accepted_terms_version", 1)
                    .apply()
                startActivity(Intent(this@WelcomeActivity, MainActivity::class.java))
                finish()
            }
        }
        card.addView(continueButton, LinearLayout.LayoutParams(-1, dp(58)))

        scroll.addView(card, ViewGroup.LayoutParams(-1, -2))
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        page.addView(TextView(this).apply {
            text = "AZKTEK  •  BROWSE FREELY"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 1.3f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(155, 130, 180))
            setPadding(0, dp(14), 0, 0)
        }, LinearLayout.LayoutParams(-1, dp(34)))

        setContentView(page)
    }

    private fun showLegalPage(title: String) {
        val message = if (title == "Terms of Use") {
            """
                Welcome to AZKTEK Browser.

                1. Using the browser
                AZKTEK is provided as a tool for accessing websites on the internet. You are responsible for the websites you visit, the content you access, and your use of those websites.

                2. Third-party websites
                Websites, search engines, downloads, and online services you open may have their own terms, privacy policies, and security practices. AZKTEK does not control or endorse their content.

                3. Safe and lawful use
                Do not use AZKTEK to violate applicable laws, infringe other people's rights, or distribute harmful content.

                4. Availability
                Browser features and website compatibility may change. Internet access and some device features depend on your device, Android version, and network.

                5. Acceptance
                By selecting Continue, you confirm that you have read and agree to these Terms of Use.
            """.trimIndent()
        } else {
            """
                AZKTEK Browser privacy notice

                Browsing activity
                Websites you visit receive the information needed to load their pages. Your browsing history and bookmarks are stored locally by AZKTEK on your device.

                Search
                Searches are sent to the search engine you select (Google by default). The selected search provider handles those searches under its own privacy policy.

                Downloads
                Downloads are handled through Android's download service and are stored according to your device settings.

                Cookies and site storage
                Websites may store cookies and other site data on your device. You can clear browsing data from AZKTEK Settings.

                Data collection
                AZKTEK does not currently provide an in-app account or claim to operate an analytics service. This notice does not cover data collected independently by websites, search providers, Android, or your device manufacturer.

                Controls
                You can clear browsing history, cache, cookies, and site data from Settings. You can also manage AZKTEK permissions in Android settings.
            """.trimIndent()
        }
        val body = TextView(this).apply {
            text = message
            textSize = 15f
            setTextColor(textColor)
            setPadding(dp(20), dp(8), dp(12), dp(8))
            setLineSpacing(dp(5).toFloat(), 1f)
        }
        val scroll = ScrollView(this).apply { addView(body) }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton("Close", null)
            .show()
    }

    override fun onBackPressed() {
        Toast.makeText(this, "Tap Continue when you're ready to use AZKTEK.", Toast.LENGTH_SHORT).show()
    }
}
