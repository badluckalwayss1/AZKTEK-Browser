from pathlib import Path

path = Path("app/src/main/java/com/azktek/browser/MainActivity.kt")
source = path.read_text(encoding="utf-8")
old = '''        searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(5), dp(12), dp(5))
        }
        searchRow.addView(button("＋") { newTab() })
        address = EditText(this).apply {
            hint = "Search or site"; setHintTextColor(Color.rgb(155, 155, 160)); setTextColor(Color.BLACK)
            textSize = 15f; setSingleLine(true); imeOptions = EditorInfo.IME_ACTION_GO
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(40).toFloat()
            }
            setPadding(dp(18), 0, dp(18), 0)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE) {
                    navigate(text.toString()); true
                } else false
            }
        }
        val searchGlow = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(255, 76, 105), Color.rgb(151, 72, 255))
            ).apply { cornerRadius = dp(42).toFloat() }
            elevation = dp(12).toFloat()
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        searchGlow.addView(address, FrameLayout.LayoutParams(-1, -1))
        searchRow.addView(searchGlow, LinearLayout.LayoutParams(0, dp(54), 1f))
        searchRow.addView(button("🎙") { voiceSearch() })
        root.addView(searchRow)
'''
new = '''        searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(7), dp(10), dp(7))
        }
        val searchGlow = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(255, 76, 105), Color.rgb(151, 72, 255))
            ).apply { cornerRadius = dp(42).toFloat() }
            elevation = dp(10).toFloat()
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        val searchContent = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(40).toFloat()
            }
            setPadding(dp(8), 0, dp(8), 0)
        }
        val searchPlus = TextView(this).apply {
            text = "＋"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(25, 25, 28))
            isClickable = true
            setOnClickListener { newTab() }
            contentDescription = "New tab"
        }
        searchContent.addView(searchPlus, LinearLayout.LayoutParams(dp(42), -1))
        address = EditText(this).apply {
            hint = "Search or site"
            setHintTextColor(Color.rgb(165, 165, 170))
            setTextColor(Color.BLACK)
            textSize = 16f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            gravity = Gravity.CENTER
            background = null
            setPadding(dp(2), 0, dp(2), 0)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE) {
                    navigate(text.toString()); true
                } else false
            }
        }
        searchContent.addView(address, LinearLayout.LayoutParams(0, -1, 1f))
        val searchMic = TextView(this).apply {
            text = "🎙"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(25, 25, 28))
            isClickable = true
            setOnClickListener { voiceSearch() }
            contentDescription = "Voice search"
        }
        searchContent.addView(searchMic, LinearLayout.LayoutParams(dp(42), -1))
        searchGlow.addView(searchContent, FrameLayout.LayoutParams(-1, -1))
        searchRow.addView(searchGlow, LinearLayout.LayoutParams(-1, dp(62)))
        root.addView(searchRow)
'''
if new in source:
    print("Search bar update already applied")
elif old not in source:
    raise SystemExit("Could not find the existing AZKTEK search bar block; no source changes made")
else:
    path.write_text(source.replace(old, new, 1), encoding="utf-8")
    print("Updated search bar: full-width 62dp Yandex-style pill, plus and microphone inside")
