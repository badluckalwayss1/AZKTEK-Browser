from pathlib import Path

# The wallpaper gallery and full-screen background rendering are implemented
# directly in MainActivity.kt. Keep this workflow step as a validation guard so
# older generated patches cannot overwrite the working implementation.
source = Path("app/src/main/java/com/azktek/browser/MainActivity.kt").read_text(encoding="utf-8")
required = (
    "private fun showBackgroundGallery()",
    "private fun showWallpaperPreview(",
    "private fun wallpaperDrawable(",
    "root.background = wallpaperDrawable(",
    "background:transparent!important",
)
missing = [marker for marker in required if marker not in source]
if missing:
    raise SystemExit("Wallpaper gallery implementation is incomplete: " + ", ".join(missing))
print("Full-screen wallpaper gallery is present; no generated patch needed.")
