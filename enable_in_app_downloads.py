from pathlib import Path

manifest_path = Path("app/src/main/AndroidManifest.xml")
manifest = manifest_path.read_text(encoding="utf-8")
manifest = manifest.replace('android:usesCleartextTraffic="false"', 'android:usesCleartextTraffic="true"', 1)
manifest_path.write_text(manifest, encoding="utf-8")

p = Path("app/src/main/java/com/azktek/browser/MainActivity.kt")
s = p.read_text(encoding="utf-8")

old = '''            setDownloadListener { url, _, contentDisposition, mime, _ ->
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
            }'''
new = '''            setDownloadListener { url, userAgent, contentDisposition, mime, _ ->
                val uri = Uri.parse(url)
                if (uri.scheme != "http" && uri.scheme != "https") {
                    Toast.makeText(this@MainActivity, "Only HTTP/HTTPS downloads are supported", Toast.LENGTH_LONG).show()
                } else {
                    val cookie = CookieManager.getInstance().getCookie(url)
                    val referer = this@MainActivity.web.url
                    val suggestedName = URLUtil.guessFileName(url, contentDisposition, mime)
                    Toast.makeText(this@MainActivity, "Downloading inside AZKTEK…", Toast.LENGTH_SHORT).show()
                    Thread {
                        try {
                            val directory = getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: filesDir
                            if (!directory.exists() && !directory.mkdirs()) throw java.io.IOException("Cannot create AZKTEK Downloads folder")
                            val safeName = suggestedName.replace(Regex("[\\\\/:*?\\"<>|]"), "_").ifBlank { "download" }
                            var target = java.io.File(directory, safeName)
                            var index = 1
                            while (target.exists()) {
                                val dot = safeName.lastIndexOf('.').takeIf { it > 0 } ?: safeName.length
                                target = java.io.File(directory, safeName.substring(0, dot) + " (" + index++ + ")" + safeName.substring(dot))
                            }
                            val temporary = java.io.File(directory, target.name + ".part")
                            var lastError: Exception? = null
                            var completed = false
                            for (attempt in 1..3) {
                                var connection: java.net.HttpURLConnection? = null
                                try {
                                    connection = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                                        instanceFollowRedirects = true
                                        connectTimeout = 60000
                                        readTimeout = 60000
                                        useCaches = false
                                        setRequestProperty("Accept-Encoding", "identity")
                                        setRequestProperty("Connection", "close")
                                        if (!userAgent.isNullOrBlank()) setRequestProperty("User-Agent", userAgent)
                                        if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
                                        if (!referer.isNullOrBlank()) setRequestProperty("Referer", referer)
                                    }
                                    connection.connect()
                                    val code = connection.responseCode
                                    if (code !in 200..299) throw java.io.IOException("HTTP $code")
                                    connection.inputStream.buffered().use { input ->
                                        temporary.outputStream().buffered().use { output ->
                                            val buffer = ByteArray(64 * 1024)
                                            while (true) {
                                                val count = input.read(buffer)
                                                if (count < 0) break
                                                output.write(buffer, 0, count)
                                            }
                                            output.flush()
                                        }
                                    }
                                    if (connection.contentLengthLong > 0 && temporary.length() != connection.contentLengthLong) {
                                        throw java.io.IOException("Incomplete file: received ${temporary.length()} of ${connection.contentLengthLong} bytes")
                                    }
                                    completed = true
                                    break
                                } catch (e: Exception) {
                                    lastError = e
                                    temporary.delete()
                                    if (attempt < 3) Thread.sleep(1200L * attempt)
                                } finally {
                                    connection?.disconnect()
                                }
                            }
                            if (!completed) throw java.io.IOException("Download stopped after 3 attempts: ${lastError?.localizedMessage ?: "connection interrupted"}")
                            if (!temporary.renameTo(target)) throw java.io.IOException("Could not save downloaded file")
                            runOnUiThread {
                                Toast.makeText(this@MainActivity, "Saved in AZKTEK Downloads: ${target.name}", Toast.LENGTH_LONG).show()
                            }
                        } catch (e: Exception) {
                            runOnUiThread {
                                Toast.makeText(this@MainActivity, "Download failed: ${e.localizedMessage ?: "network error"}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }.start()
                }
            }'''
if old in s:
    s = s.replace(old, new, 1)
elif "startInAppDownload(url, userAgent, contentDisposition, mime)" not in s:
    raise SystemExit("Could not find a recognized download listener; no source changes made.")

if "private fun restoreDownloadsSystemBars()" in s:
    p.write_text(s, encoding="utf-8")
    print("Enabled in-app downloads while preserving the shared Downloads page.")
    raise SystemExit(0)

start = s.index("    private fun openDownloads() {")
end = s.index("    private fun showSettings() {", start)
method = '''    private fun openDownloads() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(18, 18, 18))
        }
        val tabsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(18, 18, 18))
        }
        fun tabIcon(glyph: String, selected: Boolean, action: () -> Unit) {
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setOnClickListener { action() }
            }
            cell.addView(TextView(this).apply {
                text = glyph
                textSize = 29f
                gravity = Gravity.CENTER
                setTextColor(if (selected) Color.rgb(85, 145, 255) else Color.LTGRAY)
            }, LinearLayout.LayoutParams(-1, dp(54)))
            cell.addView(View(this).apply {
                setBackgroundColor(if (selected) Color.rgb(75, 135, 255) else Color.TRANSPARENT)
            }, LinearLayout.LayoutParams(dp(66), dp(3)))
            tabsBar.addView(cell, LinearLayout.LayoutParams(0, dp(57), 1f))
        }
        tabIcon("☆", false) { showList("Bookmarks", bookmarks) }
        tabIcon("◷", false) { showHistoryPage() }
        tabIcon("↓", true) { openDownloads() }
        tabIcon("×", false) { setContentView(root); applySystemBarInsets(root) }
        page.addView(tabsBar)
        page.addView(View(this).apply { setBackgroundColor(Color.rgb(55, 55, 55)) },
            LinearLayout.LayoutParams(-1, dp(1)))
        page.addView(TextView(this).apply {
            text = "AZKTEK Downloads"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(24), dp(28), dp(20), dp(22))
        })
        val directory = getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: filesDir
        val files = directory.listFiles()?.filter { it.isFile && !it.name.endsWith(".part") }?.sortedByDescending { it.lastModified() } ?: emptyList()
        val usedBytes = files.sumOf { it.length() }
        val usedLabel = String.format(Locale.US, "%.2f MB", usedBytes / (1024.0 * 1024.0))
        page.addView(TextView(this).apply {
            text = "$usedLabel downloaded · Stored by AZKTEK"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(dp(24), dp(12), dp(20), dp(18))
        })
        page.addView(View(this).apply { setBackgroundColor(Color.rgb(55, 55, 55)) },
            LinearLayout.LayoutParams(-1, dp(1)))
        if (files.isEmpty()) {
            val empty = FrameLayout(this)
            empty.addView(TextView(this).apply {
                text = "Your AZKTEK downloads will appear here"
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(24), 0, dp(24), 0)
                setTextColor(Color.rgb(225, 225, 228))
            }, FrameLayout.LayoutParams(-1, -1))
            page.addView(empty, LinearLayout.LayoutParams(-1, 0, 1f))
        } else {
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            files.forEach { file ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(24), dp(12), dp(18), dp(12))
                    setOnClickListener {
                        try {
                            web.loadUrl(Uri.fromFile(file).toString())
                            setContentView(root)
                            applySystemBarInsets(root)
                        } catch (_: Exception) {
                            Toast.makeText(this@MainActivity, "Can't open this file in the browser", Toast.LENGTH_SHORT).show()
                        }
                    }
                    setOnLongClickListener {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(file.name)
                            .setItems(arrayOf("Open", "Delete")) { _, choice ->
                                if (choice == 0) {
                                    web.loadUrl(Uri.fromFile(file).toString())
                                    setContentView(root)
                                    applySystemBarInsets(root)
                                } else {
                                    file.delete()
                                    openDownloads()
                                }
                            }.show()
                        true
                    }
                }
                row.addView(TextView(this).apply {
                    text = file.name
                    textSize = 16f
                    setTextColor(Color.WHITE)
                })
                row.addView(TextView(this).apply {
                    text = String.format(Locale.US, "%.1f KB · Downloaded", file.length() / 1024.0)
                    textSize = 12f
                    setTextColor(Color.LTGRAY)
                })
                list.addView(row, LinearLayout.LayoutParams(-1, dp(68)))
                list.addView(View(this).apply { setBackgroundColor(Color.rgb(45, 45, 45)) },
                    LinearLayout.LayoutParams(-1, dp(1)))
            }
            page.addView(ScrollView(this).apply { addView(list) },
                LinearLayout.LayoutParams(-1, 0, 1f))
        }
        setContentView(page)
        applySystemBarInsets(page)
        window.statusBarColor = Color.rgb(18, 18, 18)
        window.navigationBarColor = Color.rgb(18, 18, 18)
    }
'''
s = s[:start] + method + s[end:]
p.write_text(s, encoding="utf-8")
print("Replaced Android DownloadManager with AZKTEK-owned HTTP downloader and in-app downloads list.")
