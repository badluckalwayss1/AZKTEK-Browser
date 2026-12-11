from pathlib import Path

manifest = Path("app/src/main/AndroidManifest.xml")
xml = manifest.read_text(encoding="utf-8")
old = 'android:usesCleartextTraffic="false"'
new = 'android:usesCleartextTraffic="true"'
if old in xml:
    xml = xml.replace(old, new, 1)
elif new not in xml:
    raise SystemExit("Could not find usesCleartextTraffic setting in AndroidManifest.xml")
manifest.write_text(xml, encoding="utf-8")

source_path = Path("app/src/main/java/com/azktek/browser/MainActivity.kt")
source = source_path.read_text(encoding="utf-8")
old_listener = '''            setDownloadListener { url, _, contentDisposition, mime, _ ->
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
new_listener = '''            setDownloadListener { url, userAgent, contentDisposition, mime, contentLength ->
                try {
                    val downloadUri = Uri.parse(url)
                    if (downloadUri.scheme != "http" && downloadUri.scheme != "https") {
                        Toast.makeText(this@MainActivity, "Only HTTP/HTTPS downloads are supported", Toast.LENGTH_LONG).show()
                        return@setDownloadListener
                    }
                    val req = DownloadManager.Request(downloadUri)
                    if (!mime.isNullOrBlank()) req.setMimeType(mime)
                    val cookies = CookieManager.getInstance().getCookie(url)
                    if (!cookies.isNullOrBlank()) req.addRequestHeader("Cookie", cookies)
                    if (!userAgent.isNullOrBlank()) req.addRequestHeader("User-Agent", userAgent)
                    val referer = web.url
                    if (!referer.isNullOrBlank()) req.addRequestHeader("Referer", referer)
                    req.setTitle(URLUtil.guessFileName(url, contentDisposition, mime))
                    req.setDescription("Downloading from AZKTEK Browser")
                    req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    req.setAllowedOverMetered(true)
                    req.setAllowedOverRoaming(true)
                    (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                    Toast.makeText(this@MainActivity, "Download started", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "Download failed to start: ${e.localizedMessage ?: "unknown error"}", Toast.LENGTH_LONG).show()
                }
            }'''
if old_listener in source:
    source = source.replace(old_listener, new_listener, 1)
elif new_listener not in source:
    raise SystemExit("Could not find existing WebView download listener; refusing partial update")
source_path.write_text(source, encoding="utf-8")
print("Enabled HTTP cleartext for local HTTP servers and improved HTTP/HTTPS downloads.")
