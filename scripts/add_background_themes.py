from pathlib import Path
path = Path("app/src/main/java/com/azktek/browser/MainActivity.kt")
src = path.read_text(encoding="utf-8")

gallery = r'''    private fun showBackgroundGallery() {
        data class Theme(val id: String, val name: String, val detail: String, val colors: IntArray)
        val themes = listOf(
            Theme("transparent", "Transparent Glass", "Translucent glass", intArrayOf(Color.rgb(35, 38, 49), Color.rgb(104, 76, 138))),
            Theme("miui_blue", "MIUI Ocean", "Blue flowing gradient", intArrayOf(Color.rgb(28, 108, 220), Color.rgb(130, 105, 240))),
            Theme("miui_orange", "MIUI Sunset", "Orange and golden light", intArrayOf(Color.rgb(255, 112, 42), Color.rgb(255, 195, 100))),
            Theme("miui_purple", "MIUI Violet", "Purple and electric blue", intArrayOf(Color.rgb(103, 65, 230), Color.rgb(28, 145, 255))),
            Theme("white", "Pure White", "Clean bright style", intArrayOf(Color.WHITE, Color.rgb(235, 240, 248))),
            Theme("cream", "Soft Cream", "Warm ivory and beige", intArrayOf(Color.rgb(255, 247, 229), Color.rgb(238, 221, 190))),
            Theme("full_glow", "Full Glow", "Neon purple glow", intArrayOf(Color.rgb(25, 8, 42), Color.rgb(104, 20, 150))),
            Theme("midnight", "Midnight Black", "Deep black graphite", intArrayOf(Color.rgb(5, 6, 9), Color.rgb(35, 37, 44))),
            Theme("nature", "Forest", "Fresh green atmosphere", intArrayOf(Color.rgb(13, 75, 51), Color.rgb(85, 145, 95))),
            Theme("city", "City Lights", "Blue and pink night", intArrayOf(Color.rgb(8, 32, 75), Color.rgb(120, 30, 105))),
            Theme("gold", "Gold Luxury", "Black with gold light", intArrayOf(Color.rgb(20, 17, 10), Color.rgb(151, 105, 32))),
            Theme("neon", "Neon Lines", "Cyber blue and magenta", intArrayOf(Color.rgb(5, 25, 55), Color.rgb(120, 15, 100))),
            Theme("sky", "Pastel Sky", "Soft pastel colors", intArrayOf(Color.rgb(100, 205, 245), Color.rgb(235, 125, 210))),
            Theme("bangladesh", "Bangladesh", "Green and red accent", intArrayOf(Color.rgb(0, 106, 78), Color.rgb(244, 42, 65)))
        )
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(12))
            background = rounded(Color.rgb(27, 27, 30), 24)
        }
        outer.addView(TextView(this).apply {
            text = "Background Gallery"; textSize = 21f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
        })
        outer.addView(TextView(this).apply {
            text = "Choose a look for your AZKTEK home screen"
            textSize = 12f; setTextColor(Color.LTGRAY); setPadding(0, dp(5), 0, dp(12))
        })
        val scroll = ScrollView(this)
        val grid = android.widget.GridLayout(this).apply { columnCount = 2; useDefaultMargins = false }
        themes.forEach { theme ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(7), dp(7), dp(7), dp(7))
                background = rounded(Color.rgb(43, 43, 47), 16)
                isClickable = true; isFocusable = true
                setOnClickListener {
                    prefs.edit().putString("home_theme", theme.id).apply()
                    root.setBackgroundColor(homeThemeBaseColor())
                    showHome()
                    Toast.makeText(this@MainActivity, theme.name + " applied", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            }
            card.addView(View(this).apply {
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, theme.colors).apply {
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), Color.argb(70, 255, 255, 255))
                }
            }, LinearLayout.LayoutParams(-1, dp(76)))
            card.addView(TextView(this).apply {
                text = theme.name; textSize = 13f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE); setPadding(dp(3), dp(7), dp(3), 0)
            })
            card.addView(TextView(this).apply {
                text = theme.detail; textSize = 10.5f; setTextColor(Color.LTGRAY)
                setPadding(dp(3), dp(2), dp(3), dp(5)); maxLines = 2
            })
            val p = android.widget.GridLayout.LayoutParams().apply {
                width = 0; height = dp(132)
                columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            }
            grid.addView(card, p)
        }
        scroll.addView(grid)
        outer.addView(scroll, LinearLayout.LayoutParams(-1, dp(430)))
        outer.addView(TextView(this).apply {
            text = "Close"; textSize = 14f; gravity = Gravity.CENTER
            setTextColor(gold); setPadding(0, dp(12), 0, dp(5))
            setOnClickListener { dialog.dismiss() }
        })
        dialog = AlertDialog.Builder(this).setView(outer).create()
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.94f).toInt(), -2)
    }

    private lateinit var dialog: AlertDialog

    private fun homeThemeBaseColor(): Int = when (prefs.getString("home_theme", "azktek_dark")) {
        "white" -> Color.rgb(247, 248, 251)
        "cream" -> Color.rgb(249, 241, 225)
        "miui_blue", "sky" -> Color.rgb(15, 37, 74)
        "miui_orange" -> Color.rgb(65, 30, 16)
        "miui_purple", "full_glow", "neon" -> Color.rgb(18, 10, 30)
        "nature" -> Color.rgb(9, 37, 27)
        "city" -> Color.rgb(8, 14, 35)
        "gold" -> Color.rgb(19, 16, 10)
        "bangladesh" -> Color.rgb(0, 55, 40)
        else -> Color.rgb(12, 12, 13)
    }

    private fun homeThemeCss(): String = when (prefs.getString("home_theme", "azktek_dark")) {
        "transparent" -> """body{background:rgba(12,14,22,.18);color:#fff} .tile{background:rgba(255,255,255,.12);border:1px solid rgba(255,255,255,.24);backdrop-filter:blur(18px);box-shadow:0 8px 24px #0003} .welcome{background:rgba(255,255,255,.10);border:1px solid rgba(255,255,255,.25);backdrop-filter:blur(22px);color:#fff} .welcome strong{color:#fff} .welcome span{color:#e5e5ed} .item{color:#f5f5f8} .glow{background:radial-gradient(ellipse,#9b5cff88,transparent 70%)}"""
        "miui_blue" -> """body{background:radial-gradient(ellipse at 15% 0%,#397ce8 0%,transparent 48%),linear-gradient(145deg,#101e43,#172d68 55%,#201b50);color:#fff} .tile{background:linear-gradient(145deg,#4b8df0,#6556c8);box-shadow:0 8px 22px #050c2d88} .welcome{background:linear-gradient(135deg,#254d91cc,#3e367dcc);border:1px solid #8ab8ff88;color:#fff} .welcome strong{color:#dceaff} .welcome span{color:#e4edff} .glow{background:radial-gradient(ellipse,#5ca7ff99,transparent 70%)}"""
        "miui_orange" -> """body{background:radial-gradient(ellipse at 90% 5%,#ffbd62 0%,transparent 42%),linear-gradient(145deg,#6b2717,#d65a28 52%,#40203b);color:#fff} .tile{background:linear-gradient(145deg,#ff9b4b,#e75a37);box-shadow:0 8px 22px #471b1688} .welcome{background:linear-gradient(135deg,#6d321dcc,#9e4c32cc);border:1px solid #ffc08b88;color:#fff} .welcome strong{color:#ffe2b8} .welcome span{color:#fff0dc} .glow{background:radial-gradient(ellipse,#ff8d4e99,transparent 70%)}"""
        "miui_purple" -> """body{background:radial-gradient(ellipse at 10% 0%,#7451e9 0%,transparent 45%),linear-gradient(145deg,#101a50,#3b1c70 65%,#101d3c);color:#fff} .tile{background:linear-gradient(145deg,#7959f5,#246cdb);box-shadow:0 8px 24px #2b176d99} .welcome{background:linear-gradient(135deg,#34206dcc,#263e83cc);border:1px solid #9e8bff88;color:#fff} .welcome strong{color:#e5dcff} .welcome span{color:#eeeaff} .glow{background:radial-gradient(ellipse,#9a5cffaa,transparent 70%)}"""
        "white" -> """body{background:linear-gradient(150deg,#fff,#edf1f7);color:#20232b} .item{color:#303744} .tile{background:linear-gradient(145deg,#fff,#e9edf4);box-shadow:0 5px 18px #18233a20;border:1px solid #d9dfe9} .welcome{background:rgba(255,255,255,.88);border:1px solid #dce2eb;color:#394150} .welcome strong{color:#9a6a14} .welcome span{color:#687080} .glow{background:radial-gradient(ellipse,#a78bfa55,transparent 70%)}"""
        "cream" -> """body{background:linear-gradient(145deg,#fff8e9,#eee0c4);color:#40372b} .item{color:#554a3b} .tile{background:linear-gradient(145deg,#fffaf0,#e8d9bb);box-shadow:0 5px 18px #5e452522;border:1px solid #dfcfad} .welcome{background:rgba(255,252,242,.86);border:1px solid #e2d2b5;color:#554a3b} .welcome strong{color:#9b6b25} .welcome span{color:#75664f} .glow{background:radial-gradient(ellipse,#e7b86b66,transparent 70%)}"""
        "full_glow" -> """body{background:radial-gradient(ellipse at 50% 0%,#7b20c8 0%,transparent 48%),radial-gradient(ellipse at 0% 80%,#2535a8 0%,transparent 42%),linear-gradient(145deg,#080611,#170b28 60%,#080611);color:#fff} .tile{background:linear-gradient(145deg,#31115b,#171b49);border:1px solid #b66aff99;box-shadow:0 0 10px #a52cff99,0 0 26px #7722d688,0 8px 20px #0008} .welcome{background:rgba(35,14,59,.72);border:1px solid #bd69ff99;box-shadow:0 0 18px #a52cff77,inset 0 0 18px #7421a944;color:#fff} .welcome strong{color:#e5c4ff;text-shadow:0 0 12px #c35aff} .welcome span{color:#e6d9f7} .glow{height:110px;background:radial-gradient(ellipse,#b22cffbb,transparent 68%);filter:blur(20px)}"""
        "midnight" -> """body{background:linear-gradient(150deg,#030407,#171a22 60%,#08090d);color:#f5f5f5} .tile{background:linear-gradient(145deg,#252a35,#101217);border:1px solid #414957;box-shadow:0 6px 18px #0009} .welcome{background:linear-gradient(145deg,#222630,#111319);border:1px solid #424956;color:#ddd} .glow{background:radial-gradient(ellipse,#45507866,transparent 70%)}"""
        "nature" -> """body{background:radial-gradient(ellipse at 80% 0%,#397e50 0%,transparent 45%),linear-gradient(145deg,#071e18,#123e2c 65%,#081b16);color:#f4fff6} .tile{background:linear-gradient(145deg,#286a45,#153b2b);border:1px solid #75bd8b66;box-shadow:0 7px 20px #03180f99} .welcome{background:rgba(16,62,41,.78);border:1px solid #70b88788;color:#eaffef} .welcome strong{color:#b9f1c8} .welcome span{color:#d6f2dc} .glow{background:radial-gradient(ellipse,#37a96877,transparent 70%)}"""
        "city" -> """body{background:radial-gradient(ellipse at 80% 5%,#792b91 0%,transparent 38%),linear-gradient(145deg,#050e2c,#10234d 60%,#190d2b);color:#fff} .tile{background:linear-gradient(145deg,#172e65,#4d2468);border:1px solid #638dff66;box-shadow:0 0 16px #6337a755} .welcome{background:linear-gradient(135deg,#101e49dd,#3b1c4ddd);border:1px solid #8b76ff88;color:#fff} .welcome strong{color:#d9d5ff} .welcome span{color:#e4e4ff} .glow{background:radial-gradient(ellipse,#e03ea677,transparent 70%)}"""
        "gold" -> """body{background:radial-gradient(ellipse at 80% 0%,#7a541c 0%,transparent 40%),linear-gradient(145deg,#080807,#1b170e 65%,#090806);color:#fff8e8} .tile{background:linear-gradient(145deg,#332713,#15120b);border:1px solid #c69b4c88;box-shadow:0 0 14px #d49c3d33} .welcome{background:linear-gradient(135deg,#29200fdd,#17130ddd);border:1px solid #b9904d88;color:#f8ecd3} .welcome strong{color:#f0cc7d} .welcome span{color:#e4d5b7} .glow{background:radial-gradient(ellipse,#d19a3d88,transparent 70%)}"""
        "neon" -> """body{background:radial-gradient(ellipse at 5% 0%,#0057a8 0%,transparent 42%),radial-gradient(ellipse at 90% 70%,#a00084 0%,transparent 40%),#050914;color:#fff} .tile{background:linear-gradient(145deg,#062d55,#37113f);border:1px solid #22c7ff88;box-shadow:0 0 12px #00aaff77,0 0 24px #ed22d455} .welcome{background:rgba(9,17,42,.82);border:1px solid #9c47ff99;box-shadow:0 0 18px #592bba77;color:#fff} .welcome strong{color:#8deaff;text-shadow:0 0 10px #00aaff} .welcome span{color:#e6e4ff} .glow{background:radial-gradient(ellipse,#ec27ff99,transparent 70%)}"""
        "sky" -> """body{background:linear-gradient(135deg,#9be7ff,#c8b8ff 52%,#ffc5dc);color:#243047} .item{color:#33415b} .tile{background:rgba(255,255,255,.56);border:1px solid #ffffffaa;box-shadow:0 8px 20px #5b78a333} .welcome{background:rgba(255,255,255,.58);border:1px solid #ffffffaa;color:#33415b} .welcome strong{color:#6746a6} .welcome span{color:#47536b} .glow{background:radial-gradient(ellipse,#fff9,transparent 70%)}"""
        "bangladesh" -> """body{background:linear-gradient(145deg,#003b2c,#006a4e 65%,#003b2c);color:#fff} .item{color:#fff} .tile{background:linear-gradient(145deg,#087c5b,#034a38);border:1px solid #8ad5b588;box-shadow:0 7px 20px #001e17aa} .welcome{background:rgba(0,57,42,.82);border:1px solid #7ac8a288;color:#fff} .welcome strong{color:#fff} .welcome span{color:#e0f7eb} .glow{background:radial-gradient(ellipse,#e51b3e88,transparent 70%)}"""
        else -> """body{background:#111113;color:#f5f5f5} .tile{background:#252529} .welcome{background:linear-gradient(135deg,#262629,#19191c);border:1px solid #39393d;color:#d6d6da} .glow{background:radial-gradient(ellipse at center,#5b245f66,transparent 70%)}"""
    }
'''
start = src.find("    private fun showBackgroundGallery() {")
end = src.find("    private fun togglePowerSaving()", start)
if start < 0 or end < 0:
    raise SystemExit("Background gallery method not found. Run update_yandex_menu.py first.")
src = src[:start] + gallery + "\n" + src[end:]

if "private fun homeThemeCss()" not in src:
    marker = '    private fun homeHtml() = """'
    if marker not in src:
        raise SystemExit("homeHtml marker not found")
    helpers = r'''    private fun homeThemeBaseColor(): Int = when (prefs.getString("home_theme", "azktek_dark")) {
        "white" -> Color.rgb(247, 248, 251)
        "cream" -> Color.rgb(249, 241, 225)
        "miui_blue", "sky" -> Color.rgb(15, 37, 74)
        "miui_orange" -> Color.rgb(65, 30, 16)
        "miui_purple", "full_glow", "neon" -> Color.rgb(18, 10, 30)
        "nature" -> Color.rgb(9, 37, 27)
        "city" -> Color.rgb(8, 14, 35)
        "gold" -> Color.rgb(19, 16, 10)
        "bangladesh" -> Color.rgb(0, 55, 40)
        else -> Color.rgb(12, 12, 13)
    }

    private fun homeThemeCss(): String = when (prefs.getString("home_theme", "azktek_dark")) {
        "transparent" -> """body{background:rgba(12,14,22,.18);color:#fff} .tile{background:rgba(255,255,255,.12);border:1px solid rgba(255,255,255,.24);backdrop-filter:blur(18px);box-shadow:0 8px 24px #0003} .welcome{background:rgba(255,255,255,.10);border:1px solid rgba(255,255,255,.25);backdrop-filter:blur(22px);color:#fff} .welcome strong{color:#fff} .welcome span{color:#e5e5ed} .item{color:#f5f5f8} .glow{background:radial-gradient(ellipse,#9b5cff88,transparent 70%)}"""
        "miui_blue" -> """body{background:radial-gradient(ellipse at 15% 0%,#397ce8 0%,transparent 48%),linear-gradient(145deg,#101e43,#172d68 55%,#201b50);color:#fff} .tile{background:linear-gradient(145deg,#4b8df0,#6556c8);box-shadow:0 8px 22px #050c2d88} .welcome{background:linear-gradient(135deg,#254d91cc,#3e367dcc);border:1px solid #8ab8ff88;color:#fff} .welcome strong{color:#dceaff} .welcome span{color:#e4edff} .glow{background:radial-gradient(ellipse,#5ca7ff99,transparent 70%)}"""
        "miui_orange" -> """body{background:radial-gradient(ellipse at 90% 5%,#ffbd62 0%,transparent 42%),linear-gradient(145deg,#6b2717,#d65a28 52%,#40203b);color:#fff} .tile{background:linear-gradient(145deg,#ff9b4b,#e75a37);box-shadow:0 8px 22px #471b1688} .welcome{background:linear-gradient(135deg,#6d321dcc,#9e4c32cc);border:1px solid #ffc08b88;color:#fff} .welcome strong{color:#ffe2b8} .welcome span{color:#fff0dc} .glow{background:radial-gradient(ellipse,#ff8d4e99,transparent 70%)}"""
        "miui_purple" -> """body{background:radial-gradient(ellipse at 10% 0%,#7451e9 0%,transparent 45%),linear-gradient(145deg,#101a50,#3b1c70 65%,#101d3c);color:#fff} .tile{background:linear-gradient(145deg,#7959f5,#246cdb);box-shadow:0 8px 24px #2b176d99} .welcome{background:linear-gradient(135deg,#34206dcc,#263e83cc);border:1px solid #9e8bff88;color:#fff} .welcome strong{color:#e5dcff} .welcome span{color:#eeeaff} .glow{background:radial-gradient(ellipse,#9a5cffaa,transparent 70%)}"""
        "white" -> """body{background:linear-gradient(150deg,#fff,#edf1f7);color:#20232b} .item{color:#303744} .tile{background:linear-gradient(145deg,#fff,#e9edf4);box-shadow:0 5px 18px #18233a20;border:1px solid #d9dfe9} .welcome{background:rgba(255,255,255,.88);border:1px solid #dce2eb;color:#394150} .welcome strong{color:#9a6a14} .welcome span{color:#687080} .glow{background:radial-gradient(ellipse,#a78bfa55,transparent 70%)}"""
        "cream" -> """body{background:linear-gradient(145deg,#fff8e9,#eee0c4);color:#40372b} .item{color:#554a3b} .tile{background:linear-gradient(145deg,#fffaf0,#e8d9bb);box-shadow:0 5px 18px #5e452522;border:1px solid #dfcfad} .welcome{background:rgba(255,252,242,.86);border:1px solid #e2d2b5;color:#554a3b} .welcome strong{color:#9b6b25} .welcome span{color:#75664f} .glow{background:radial-gradient(ellipse,#e7b86b66,transparent 70%)}"""
        "full_glow" -> """body{background:radial-gradient(ellipse at 50% 0%,#7b20c8 0%,transparent 48%),radial-gradient(ellipse at 0% 80%,#2535a8 0%,transparent 42%),linear-gradient(145deg,#080611,#170b28 60%,#080611);color:#fff} .tile{background:linear-gradient(145deg,#31115b,#171b49);border:1px solid #b66aff99;box-shadow:0 0 10px #a52cff99,0 0 26px #7722d688,0 8px 20px #0008} .welcome{background:rgba(35,14,59,.72);border:1px solid #bd69ff99;box-shadow:0 0 18px #a52cff77,inset 0 0 18px #7421a944;color:#fff} .welcome strong{color:#e5c4ff;text-shadow:0 0 12px #c35aff} .welcome span{color:#e6d9f7} .glow{height:110px;background:radial-gradient(ellipse,#b22cffbb,transparent 68%);filter:blur(20px)}"""
        "midnight" -> """body{background:linear-gradient(150deg,#030407,#171a22 60%,#08090d);color:#f5f5f5} .tile{background:linear-gradient(145deg,#252a35,#101217);border:1px solid #414957;box-shadow:0 6px 18px #0009} .welcome{background:linear-gradient(145deg,#222630,#111319);border:1px solid #424956;color:#ddd} .glow{background:radial-gradient(ellipse,#45507866,transparent 70%)}"""
        "nature" -> """body{background:radial-gradient(ellipse at 80% 0%,#397e50 0%,transparent 45%),linear-gradient(145deg,#071e18,#123e2c 65%,#081b16);color:#f4fff6} .tile{background:linear-gradient(145deg,#286a45,#153b2b);border:1px solid #75bd8b66;box-shadow:0 7px 20px #03180f99} .welcome{background:rgba(16,62,41,.78);border:1px solid #70b88788;color:#eaffef} .welcome strong{color:#b9f1c8} .welcome span{color:#d6f2dc} .glow{background:radial-gradient(ellipse,#37a96877,transparent 70%)}"""
        "city" -> """body{background:radial-gradient(ellipse at 80% 5%,#792b91 0%,transparent 38%),linear-gradient(145deg,#050e2c,#10234d 60%,#190d2b);color:#fff} .tile{background:linear-gradient(145deg,#172e65,#4d2468);border:1px solid #638dff66;box-shadow:0 0 16px #6337a755} .welcome{background:linear-gradient(135deg,#101e49dd,#3b1c4ddd);border:1px solid #8b76ff88;color:#fff} .welcome strong{color:#d9d5ff} .welcome span{color:#e4e4ff} .glow{background:radial-gradient(ellipse,#e03ea677,transparent 70%)}"""
        "gold" -> """body{background:radial-gradient(ellipse at 80% 0%,#7a541c 0%,transparent 40%),linear-gradient(145deg,#080807,#1b170e 65%,#090806);color:#fff8e8} .tile{background:linear-gradient(145deg,#332713,#15120b);border:1px solid #c69b4c88;box-shadow:0 0 14px #d49c3d33} .welcome{background:linear-gradient(135deg,#29200fdd,#17130ddd);border:1px solid #b9904d88;color:#f8ecd3} .welcome strong{color:#f0cc7d} .welcome span{color:#e4d5b7} .glow{background:radial-gradient(ellipse,#d19a3d88,transparent 70%)}"""
        "neon" -> """body{background:radial-gradient(ellipse at 5% 0%,#0057a8 0%,transparent 42%),radial-gradient(ellipse at 90% 70%,#a00084 0%,transparent 40%),#050914;color:#fff} .tile{background:linear-gradient(145deg,#062d55,#37113f);border:1px solid #22c7ff88;box-shadow:0 0 12px #00aaff77,0 0 24px #ed22d455} .welcome{background:rgba(9,17,42,.82);border:1px solid #9c47ff99;box-shadow:0 0 18px #592bba77;color:#fff} .welcome strong{color:#8deaff;text-shadow:0 0 10px #00aaff} .welcome span{color:#e6e4ff} .glow{background:radial-gradient(ellipse,#ec27ff99,transparent 70%)}"""
        "sky" -> """body{background:linear-gradient(135deg,#9be7ff,#c8b8ff 52%,#ffc5dc);color:#243047} .item{color:#33415b} .tile{background:rgba(255,255,255,.56);border:1px solid #ffffffaa;box-shadow:0 8px 20px #5b78a333} .welcome{background:rgba(255,255,255,.58);border:1px solid #ffffffaa;color:#33415b} .welcome strong{color:#6746a6} .welcome span{color:#47536b} .glow{background:radial-gradient(ellipse,#fff9,transparent 70%)}"""
        "bangladesh" -> """body{background:linear-gradient(145deg,#003b2c,#006a4e 65%,#003b2c);color:#fff} .item{color:#fff} .tile{background:linear-gradient(145deg,#087c5b,#034a38);border:1px solid #8ad5b588;box-shadow:0 7px 20px #001e17aa} .welcome{background:rgba(0,57,42,.82);border:1px solid #7ac8a288;color:#fff} .welcome strong{color:#fff} .welcome span{color:#e0f7eb} .glow{background:radial-gradient(ellipse,#e51b3e88,transparent 70%)}"""
        else -> """body{background:#111113;color:#f5f5f5} .tile{background:#252529} .welcome{background:linear-gradient(135deg,#262629,#19191c);border:1px solid #39393d;color:#d6d6da} .glow{background:radial-gradient(ellipse at center,#5b245f66,transparent 70%)}"""
    }
'''
start = src.find("    private fun showBackgroundGallery() {")
end = src.find("    private fun togglePowerSaving()", start)
if start < 0 or end < 0:
    raise SystemExit("Background gallery method not found. Run update_yandex_menu.py first.")
src = src[:start] + gallery + "\n" + src[end:]

if "private fun homeThemeCss()" not in src:
    marker = '    private fun homeHtml() = """'
    if marker not in src:
        raise SystemExit("homeHtml marker not found")
    helpers = r'''    private fun homeThemeBaseColor(): Int = when (prefs.getString("home_theme", "azktek_dark")) {
        "white" -> Color.rgb(247, 248, 251)
        "cream" -> Color.rgb(249, 241, 225)
        "miui_blue", "sky" -> Color.rgb(15, 37, 74)
        "miui_orange" -> Color.rgb(65, 30, 16)
        "miui_purple", "full_glow", "neon" -> Color.rgb(18, 10, 30)
        "nature" -> Color.rgb(9, 37, 27)
        "city" -> Color.rgb(8, 14, 35)
        "gold" -> Color.rgb(19, 16, 10)
        "bangladesh" -> Color.rgb(0, 55, 40)
        else -> Color.rgb(12, 12, 13)
    }

'''
    src = src.replace(marker, helpers + marker, 1)
    style_marker = '      .glow{height:75px;margin-top:100px;background:radial-gradient(ellipse at center,#5b245f66,transparent 70%);filter:blur(16px)}\n      </style>'
    if style_marker not in src:
        raise SystemExit("homeHtml CSS insertion marker not found")
    theme_injection = (
        "\n      html,body{width:100%;height:100%;min-height:100%;margin:0;background-color:transparent}\n"
        "      body{min-height:100vh;background-attachment:fixed;background-repeat:no-repeat;background-size:cover}\n"
        "      .grid,.welcome,.glow{position:relative;z-index:1}\n"
        "      " + "$" + "{homeThemeCss()}\n"
    )
    src = src.replace(style_marker, style_marker.replace("\n      </style>", theme_injection + "      </style>"), 1)
    css_method = r'''
    private fun homeThemeCss(): String = when (prefs.getString("home_theme", "azktek_dark")) {
        "transparent" -> """body{background:rgba(12,14,22,.18);color:#fff} .tile{background:rgba(255,255,255,.12);border:1px solid rgba(255,255,255,.24);backdrop-filter:blur(18px);box-shadow:0 8px 24px #0003} .welcome{background:rgba(255,255,255,.10);border:1px solid rgba(255,255,255,.25);backdrop-filter:blur(22px);color:#fff} .welcome strong{color:#fff} .welcome span{color:#e5e5ed} .item{color:#f5f5f8} .glow{background:radial-gradient(ellipse,#9b5cff88,transparent 70%)}"""
        "miui_blue" -> """body{background:radial-gradient(ellipse at 15% 0%,#397ce8 0%,transparent 48%),linear-gradient(145deg,#101e43,#172d68 55%,#201b50);color:#fff} .tile{background:linear-gradient(145deg,#4b8df0,#6556c8);box-shadow:0 8px 22px #050c2d88} .welcome{background:linear-gradient(135deg,#254d91cc,#3e367dcc);border:1px solid #8ab8ff88;color:#fff} .welcome strong{color:#dceaff} .welcome span{color:#e4edff} .glow{background:radial-gradient(ellipse,#5ca7ff99,transparent 70%)}"""
        "miui_orange" -> """body{background:radial-gradient(ellipse at 90% 5%,#ffbd62 0%,transparent 42%),linear-gradient(145deg,#6b2717,#d65a28 52%,#40203b);color:#fff} .tile{background:linear-gradient(145deg,#ff9b4b,#e75a37);box-shadow:0 8px 22px #471b1688} .welcome{background:linear-gradient(135deg,#6d321dcc,#9e4c32cc);border:1px solid #ffc08b88;color:#fff} .welcome strong{color:#ffe2b8} .welcome span{color:#fff0dc} .glow{background:radial-gradient(ellipse,#ff8d4e99,transparent 70%)}"""
        "miui_purple" -> """body{background:radial-gradient(ellipse at 10% 0%,#7451e9 0%,transparent 45%),linear-gradient(145deg,#101a50,#3b1c70 65%,#101d3c);color:#fff} .tile{background:linear-gradient(145deg,#7959f5,#246cdb);box-shadow:0 8px 24px #2b176d99} .welcome{background:linear-gradient(135deg,#34206dcc,#263e83cc);border:1px solid #9e8bff88;color:#fff} .welcome strong{color:#e5dcff} .welcome span{color:#eeeaff} .glow{background:radial-gradient(ellipse,#9a5cffaa,transparent 70%)}"""
        "white" -> """body{background:linear-gradient(150deg,#fff,#edf1f7);color:#20232b} .item{color:#303744} .tile{background:linear-gradient(145deg,#fff,#e9edf4);box-shadow:0 5px 18px #18233a20;border:1px solid #d9dfe9} .welcome{background:rgba(255,255,255,.88);border:1px solid #dce2eb;color:#394150} .welcome strong{color:#9a6a14} .welcome span{color:#687080} .glow{background:radial-gradient(ellipse,#a78bfa55,transparent 70%)}"""
        "cream" -> """body{background:linear-gradient(145deg,#fff8e9,#eee0c4);color:#40372b} .item{color:#554a3b} .tile{background:linear-gradient(145deg,#fffaf0,#e8d9bb);box-shadow:0 5px 18px #5e452522;border:1px solid #dfcfad} .welcome{background:rgba(255,252,242,.86);border:1px solid #e2d2b5;color:#554a3b} .welcome strong{color:#9b6b25} .welcome span{color:#75664f} .glow{background:radial-gradient(ellipse,#e7b86b66,transparent 70%)}"""
        "full_glow" -> """body{background:radial-gradient(ellipse at 50% 0%,#7b20c8 0%,transparent 48%),radial-gradient(ellipse at 0% 80%,#2535a8 0%,transparent 42%),linear-gradient(145deg,#080611,#170b28 60%,#080611);color:#fff} .tile{background:linear-gradient(145deg,#31115b,#171b49);border:1px solid #b66aff99;box-shadow:0 0 10px #a52cff99,0 0 26px #7722d688,0 8px 20px #0008} .welcome{background:rgba(35,14,59,.72);border:1px solid #bd69ff99;box-shadow:0 0 18px #a52cff77,inset 0 0 18px #7421a944;color:#fff} .welcome strong{color:#e5c4ff;text-shadow:0 0 12px #c35aff} .welcome span{color:#e6d9f7} .glow{height:110px;background:radial-gradient(ellipse,#b22cffbb,transparent 68%);filter:blur(20px)}"""
        "midnight" -> """body{background:linear-gradient(150deg,#030407,#171a22 60%,#08090d);color:#f5f5f5} .tile{background:linear-gradient(145deg,#252a35,#101217);border:1px solid #414957;box-shadow:0 6px 18px #0009} .welcome{background:linear-gradient(145deg,#222630,#111319);border:1px solid #424956;color:#ddd} .glow{background:radial-gradient(ellipse,#45507866,transparent 70%)}"""
        "nature" -> """body{background:radial-gradient(ellipse at 80% 0%,#397e50 0%,transparent 45%),linear-gradient(145deg,#071e18,#123e2c 65%,#081b16);color:#f4fff6} .tile{background:linear-gradient(145deg,#286a45,#153b2b);border:1px solid #75bd8b66;box-shadow:0 7px 20px #03180f99} .welcome{background:rgba(16,62,41,.78);border:1px solid #70b88788;color:#eaffef} .welcome strong{color:#b9f1c8} .welcome span{color:#d6f2dc} .glow{background:radial-gradient(ellipse,#37a96877,transparent 70%)}"""
        "city" -> """body{background:radial-gradient(ellipse at 80% 5%,#792b91 0%,transparent 38%),linear-gradient(145deg,#050e2c,#10234d 60%,#190d2b);color:#fff} .tile{background:linear-gradient(145deg,#172e65,#4d2468);border:1px solid #638dff66;box-shadow:0 0 16px #6337a755} .welcome{background:linear-gradient(135deg,#101e49dd,#3b1c4ddd);border:1px solid #8b76ff88;color:#fff} .welcome strong{color:#d9d5ff} .welcome span{color:#e4e4ff} .glow{background:radial-gradient(ellipse,#e03ea677,transparent 70%)}"""
        "gold" -> """body{background:radial-gradient(ellipse at 80% 0%,#7a541c 0%,transparent 40%),linear-gradient(145deg,#080807,#1b170e 65%,#090806);color:#fff8e8} .tile{background:linear-gradient(145deg,#332713,#15120b);border:1px solid #c69b4c88;box-shadow:0 0 14px #d49c3d33} .welcome{background:linear-gradient(135deg,#29200fdd,#17130ddd);border:1px solid #b9904d88;color:#f8ecd3} .welcome strong{color:#f0cc7d} .welcome span{color:#e4d5b7} .glow{background:radial-gradient(ellipse,#d19a3d88,transparent 70%)}"""
        "neon" -> """body{background:radial-gradient(ellipse at 5% 0%,#0057a8 0%,transparent 42%),radial-gradient(ellipse at 90% 70%,#a00084 0%,transparent 40%),#050914;color:#fff} .tile{background:linear-gradient(145deg,#062d55,#37113f);border:1px solid #22c7ff88;box-shadow:0 0 12px #00aaff77,0 0 24px #ed22d455} .welcome{background:rgba(9,17,42,.82);border:1px solid #9c47ff99;box-shadow:0 0 18px #592bba77;color:#fff} .welcome strong{color:#8deaff;text-shadow:0 0 10px #00aaff} .welcome span{color:#e6e4ff} .glow{background:radial-gradient(ellipse,#ec27ff99,transparent 70%)}"""
        "sky" -> """body{background:linear-gradient(135deg,#9be7ff,#c8b8ff 52%,#ffc5dc);color:#243047} .item{color:#33415b} .tile{background:rgba(255,255,255,.56);border:1px solid #ffffffaa;box-shadow:0 8px 20px #5b78a333} .welcome{background:rgba(255,255,255,.58);border:1px solid #ffffffaa;color:#33415b} .welcome strong{color:#6746a6} .welcome span{color:#47536b} .glow{background:radial-gradient(ellipse,#fff9,transparent 70%)}"""
        "bangladesh" -> """body{background:linear-gradient(145deg,#003b2c,#006a4e 65%,#003b2c);color:#fff} .item{color:#fff} .tile{background:linear-gradient(145deg,#087c5b,#034a38);border:1px solid #8ad5b588;box-shadow:0 7px 20px #001e17aa} .welcome{background:rgba(0,57,42,.82);border:1px solid #7ac8a288;color:#fff} .welcome strong{color:#fff} .welcome span{color:#e0f7eb} .glow{background:radial-gradient(ellipse,#e51b3e88,transparent 70%)}"""
        else -> """body{background:#111113;color:#f5f5f5} .tile{background:#252529} .welcome{background:linear-gradient(135deg,#262629,#19191c);border:1px solid #39393d;color:#d6d6da} .glow{background:radial-gradient(ellipse at center,#5b245f66,transparent 70%)}"""
    }
'''
    src = src.replace(marker, helpers + marker, 1)
    style_marker = '      .glow{height:75px;margin-top:100px;background:radial-gradient(ellipse at center,#5b245f66,transparent 70%);filter:blur(16px)}\n      </style>'
    if style_marker not in src:
        raise SystemExit("homeHtml CSS insertion marker not found")
    src = src.replace(style_marker, style_marker.replace("\n      </style>", "\n      " + "$" + "{homeThemeCss()}\n      </style>"), 1)
    src = src.replace(helpers + marker, helpers + css_method + marker, 1)

marker = '    private fun showHome() {\n        home = true'
if marker not in src:
    raise SystemExit("showHome marker not found")
src = src.replace(marker, '    private fun showHome() {\n        root.setBackgroundColor(homeThemeBaseColor())\n        web.setBackgroundColor(Color.TRANSPARENT)\n        home = true', 1)
src = src.replace('        home = false; address.setText(url); web.loadUrl(url)',
                  '        home = false; web.setBackgroundColor(bg); address.setText(url); web.loadUrl(url)', 1)
path.write_text(src, encoding="utf-8")
print("Added 14 selectable home themes with persistent selection and styled home page")
