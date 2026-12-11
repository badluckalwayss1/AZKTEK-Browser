from pathlib import Path

target = Path("app/src/main/java/com/azktek/browser/MainActivity.kt")
source = target.read_text(encoding="utf-8")

old = """        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(dp(5), dp(2), dp(5), dp(3))
        }
        bottom.addView(button("♧") { shareCurrentPage() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(button("＋") { newTab() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        val siriButton = FrameLayout(this).apply {
            contentDescription = "Siri AI"
            isClickable = true
            isFocusable = true
            setOnClickListener { openSiri() }
        }
        val siriIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_siri)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(116, 42, 255), Color.rgb(70, 38, 224))
            ).apply { shape = GradientDrawable.OVAL }
            setPadding(dp(10), dp(10), dp(10), dp(10))
            isClickable = false
        }
        siriButton.addView(siriIcon, FrameLayout.LayoutParams(dp(42), dp(42), Gravity.CENTER))
        bottom.addView(siriButton, LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(button("▢ " + tabs.size) { showTabs() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(button("☰") { showMenu() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        root.addView(bottom)
"""

new = """        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(dp(5), dp(2), dp(5), dp(3))
            setBackgroundColor(Color.rgb(18, 18, 20))
        }
        bottom.addView(yandexBottomIcon("share") { shareCurrentPage() },
            LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(yandexBottomIcon("new_tab") { newTab() },
            LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_siri)
            contentDescription = "Siri AI"
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(10), dp(9), dp(10), dp(9))
            isClickable = true
            isFocusable = true
            setOnClickListener { openSiri() }
        }, LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(yandexBottomIcon("tabs", tabs.size) { showTabs() },
            LinearLayout.LayoutParams(0, dp(50), 1f))
        bottom.addView(yandexBottomIcon("menu") { showMenu() },
            LinearLayout.LayoutParams(0, dp(50), 1f))
        root.addView(bottom)
"""

if old not in source:
    raise SystemExit("Could not find the expected bottom toolbar. No source changes were made.")

helper = """    private fun yandexBottomIcon(kind: String, count: Int = 0, action: () -> Unit): View {
        return object : View(this) {
            private val stroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = dp(2).toFloat()
                strokeCap = android.graphics.Paint.Cap.ROUND
                strokeJoin = android.graphics.Paint.Join.ROUND
            }
            private val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = android.graphics.Paint.Style.FILL
                textAlign = android.graphics.Paint.Align.CENTER
            }
            override fun onDraw(canvas: android.graphics.Canvas) {
                super.onDraw(canvas)
                val x = width / 2f
                val y = height / 2f
                val r = dp(8).toFloat()
                when (kind) {
                    "share" -> {
                        val path = android.graphics.Path().apply {
                            moveTo(x - r * 0.65f, y)
                            lineTo(x + r * 0.55f, y - r * 0.72f)
                            moveTo(x - r * 0.65f, y)
                            lineTo(x + r * 0.55f, y + r * 0.72f)
                        }
                        canvas.drawPath(path, stroke)
                        canvas.drawCircle(x - r * 0.8f, y, r * 0.34f, fill)
                        canvas.drawCircle(x + r * 0.72f, y - r * 0.82f, r * 0.34f, fill)
                        canvas.drawCircle(x + r * 0.72f, y + r * 0.82f, r * 0.34f, fill)
                    }
                    "new_tab" -> {
                        canvas.drawRoundRect(x-r, y-r, x+r, y+r,
                            dp(3).toFloat(), dp(3).toFloat(), stroke)
                        canvas.drawLine(x-r*0.55f, y, x+r*0.55f, y, stroke)
                        canvas.drawLine(x, y-r*0.55f, x, y+r*0.55f, stroke)
                    }
                    "tabs" -> {
                        canvas.drawRoundRect(x-r*0.9f, y-r*0.9f, x+r*0.65f, y+r*0.65f,
                            dp(3).toFloat(), dp(3).toFloat(), stroke)
                        canvas.drawRoundRect(x-r*0.25f, y-r*0.55f, x+r*1.05f, y+r*1.05f,
                            dp(3).toFloat(), dp(3).toFloat(), stroke)
                        fill.textSize = dp(9).toFloat()
                        canvas.drawText(count.toString(), x+r*0.38f, y+r*0.38f, fill)
                    }
                    "menu" -> {
                        for (offset in listOf(-1, 0, 1)) {
                            canvas.drawLine(x-r, y+offset*r*0.72f, x+r, y+offset*r*0.72f, stroke)
                        }
                    }
                }
            }
        }.apply {
            contentDescription = when (kind) {
                "share" -> "Share page"
                "new_tab" -> "New tab"
                "tabs" -> "Open tabs: $count"
                else -> "Browser menu"
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            setBackgroundResource(android.R.drawable.list_selector_background)
        }
    }

"""

if "private fun yandexBottomIcon(" not in source:
    anchor = "    private fun shareCurrentPage() {"
    if anchor not in source:
        raise SystemExit("Could not find the toolbar helper insertion point.")
    source = source.replace(anchor, helper + anchor, 1)

source = source.replace(old, new, 1)
target.write_text(source, encoding="utf-8")
print("Updated the five bottom toolbar icons; button actions are unchanged.")
