from pathlib import Path

path = Path("app/src/main/java/com/azktek/browser/MainActivity.kt")
source = path.read_text(encoding="utf-8")

# Make the home address bar open the screenshot-style search sheet instead of
# activating its inline EditText.
needle = '''            setPadding(dp(48), 0, dp(48), 0)
            setOnEditorActionListener'''
replacement = '''            setPadding(dp(48), 0, dp(48), 0)
            isFocusable = false
            isFocusableInTouchMode = false
            setOnClickListener { showSearchOverlay() }
            setOnEditorActionListener'''
if "setOnClickListener { showSearchOverlay() }" not in source:
    if needle not in source:
        raise SystemExit("Could not locate address EditText block")
    source = source.replace(needle, replacement, 1)

needle2 = '''        searchRow.addView(searchGlow, LinearLayout.LayoutParams(-1, dp(58)))'''
replacement2 = '''        searchRow.addView(searchGlow, LinearLayout.LayoutParams(-1, dp(58)))
        searchRow.setOnClickListener { showSearchOverlay() }
        // Floating animated neon search capsule.
        val borderAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2400L
            repeatCount = android.animation.ValueAnimator.INFINITE
            repeatMode = android.animation.ValueAnimator.REVERSE
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
            addUpdateListener { animator ->
                val fraction = animator.animatedValue as Float
                val evaluator = android.animation.ArgbEvaluator()
                val pink = evaluator.evaluate(fraction, Color.rgb(255, 76, 105), Color.rgb(255, 170, 70)) as Int
                val purple = evaluator.evaluate(fraction, Color.rgb(151, 72, 255), Color.rgb(65, 145, 255)) as Int
                (searchGlow.background as? GradientDrawable)?.colors = intArrayOf(pink, purple)
                searchGlow.alpha = 0.90f + 0.10f * fraction
            }
        }
        val floatingSearch = android.animation.ObjectAnimator.ofFloat(searchGlow, View.TRANSLATION_Y, 0f, -dp(3).toFloat()).apply {
            duration = 1800L
            repeatCount = android.animation.ValueAnimator.INFINITE
            repeatMode = android.animation.ValueAnimator.REVERSE
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
        }
        searchGlow.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) { borderAnimator.start(); floatingSearch.start() }
            override fun onViewDetachedFromWindow(view: View) { borderAnimator.cancel(); floatingSearch.cancel() }
        })'''

if "val borderAnimator" not in source:
    if needle2 not in source:
        raise SystemExit("Could not locate search row block for animated search capsule")
    source = source.replace(needle2, replacement2, 1)
elif "searchRow.setOnClickListener { showSearchOverlay() }" not in source:
    source = source.replace(needle2, needle2 + "\n        searchRow.setOnClickListener { showSearchOverlay() }", 1)

marker = "    private fun showHome() {"
if "private fun showSearchOverlay()" not in source:
    method = r'''    private fun showSearchOverlay() {
        val dialog = Dialog(this)
        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackground(GradientDrawable().apply {
                setColor(Color.rgb(37, 37, 39))
                cornerRadii = floatArrayOf(dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), 0f, 0f, 0f, 0f)
            })
            setPadding(0, dp(14), 0, dp(10))
        }
        val suggestions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(10), dp(20), dp(12))
        }
        heading.addView(TextView(this).apply {
            text = "◷"
            textSize = 22f
            setTextColor(Color.LTGRAY)
        })
        heading.addView(TextView(this).apply {
            text = "Search history"
            textSize = 16f
            setTextColor(Color.LTGRAY)
            setPadding(dp(16), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        heading.addView(TextView(this).apply {
            text = "›"
            textSize = 30f
            setTextColor(Color.LTGRAY)
            setOnClickListener { dialog.dismiss(); showHistoryPage() }
        })
        suggestions.addView(heading)

        fun addSuggestion(value: String) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(22), dp(9), dp(18), dp(9))
                minimumHeight = dp(54)
            }
            row.addView(TextView(this).apply {
                text = "◷"
                textSize = 20f
                setTextColor(Color.LTGRAY)
            })
            val label = TextView(this).apply {
                text = value
                textSize = 15f
                setTextColor(Color.WHITE)
                maxLines = 2
                setPadding(dp(16), 0, dp(8), 0)
            }
            row.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(TextView(this).apply {
                text = "×"
                textSize = 25f
                gravity = Gravity.CENTER
                setTextColor(Color.LTGRAY)
                setPadding(dp(8), 0, 0, 0)
                setOnClickListener {
                    history.remove(value)
                    prefs.edit().putStringSet("history", history.toSet()).apply()
                    suggestions.removeView(row)
                }
            }, LinearLayout.LayoutParams(dp(34), dp(44)))
            row.setOnClickListener {
                dialog.dismiss()
                address.setText(value)
                navigate(value)
            }
            suggestions.addView(row)
        }
        history.take(5).forEach { addSuggestion(it) }
        if (history.isEmpty()) {
            suggestions.addView(TextView(this).apply {
                text = "Your recent searches and websites will appear here"
                textSize = 13f
                setTextColor(Color.GRAY)
                setPadding(dp(58), dp(8), dp(24), dp(18))
            })
        }

        val searchBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(5), dp(12), dp(5))
            background = GradientDrawable().apply {
                setColor(Color.rgb(48, 48, 50))
                cornerRadius = dp(36).toFloat()
                setStroke(dp(1), Color.rgb(75, 75, 78))
            }
        }
        searchBox.addView(TextView(this).apply {
            text = "+"
            textSize = 32f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setOnClickListener { dialog.dismiss(); newTab() }
        }, LinearLayout.LayoutParams(dp(44), dp(54)))
        val field = EditText(this).apply {
            hint = "Search or enter a website address"
            setHintTextColor(Color.rgb(160, 160, 165))
            setTextColor(Color.WHITE)
            textSize = 16f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            background = null
            setPadding(dp(8), 0, dp(4), 0)
            setText(address.text)
            selectAll()
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE) {
                    val query = text.toString()
                    dialog.dismiss()
                    address.setText(query)
                    navigate(query)
                    true
                } else false
            }
        }
        searchBox.addView(field, LinearLayout.LayoutParams(0, dp(54), 1f))
        searchBox.addView(TextView(this).apply {
            text = "🎙"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setOnClickListener { dialog.dismiss(); voiceSearch() }
        }, LinearLayout.LayoutParams(dp(42), dp(54)))

        sheet.addView(ScrollView(this).apply {
            isFillViewport = false
            addView(suggestions)
        }, LinearLayout.LayoutParams(-1, dp(270)))
        sheet.addView(searchBox, LinearLayout.LayoutParams(-1, dp(64)))
        dialog.setContentView(sheet)
        dialog.setOnShowListener {
            dialog.window?.apply {
                setBackgroundDrawableResource(android.R.color.transparent)
                setLayout(-1, -2)
                setGravity(Gravity.BOTTOM)
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.68f)
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
            field.requestFocus()
            field.post {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.showSoftInput(field, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }
        }
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(-1, -2)
            setGravity(Gravity.BOTTOM)
            setDimAmount(0.68f)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        // Slide the panel up like the reference and gently float the search capsule.
        sheet.translationY = dp(90).toFloat()
        sheet.alpha = 0.92f
        sheet.animate().translationY(0f).alpha(1f).setDuration(360L)
            .setInterpolator(android.view.animation.DecelerateInterpolator(1.8f)).start()
        searchBox.animate().translationY(-dp(2).toFloat()).setDuration(1500L)
            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
            .withEndAction {
                searchBox.animate().translationY(0f).setDuration(1500L)
                    .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator()).start()
            }.start()
    }

'''
    if marker not in source:
        raise SystemExit("Could not locate showHome insertion point")
    source = source.replace(marker, method + marker, 1)

# Force the home search capsule to retain a visible, measured slot above the bottom toolbar.
# This is deliberately independent of the animation/click-handler guards above.
layout_marker = "        root.addView(searchRow)"
layout_fix = """        root.addView(searchRow)
        searchRow.visibility = View.VISIBLE
        searchRow.alpha = 1f
        searchRow.minimumHeight = dp(68)
        searchRow.isClickable = true
        searchRow.setBackgroundColor(Color.TRANSPARENT)
        searchRow.bringToFront()
        searchGlow.visibility = View.VISIBLE
        searchGlow.alpha = 1f
        searchGlow.minimumHeight = dp(58)"""
if "searchRow.minimumHeight = dp(68)" not in source:
    if layout_marker not in source:
        raise SystemExit("Could not locate searchRow insertion to enforce visible home bar")
    source = source.replace(layout_marker, layout_fix, 1)

path.write_text(source, encoding="utf-8")
print("Installed AZKTEK screenshot-style search overlay")
