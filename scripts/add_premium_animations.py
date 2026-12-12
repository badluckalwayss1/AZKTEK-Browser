from pathlib import Path

p = Path("app/src/main/java/com/azktek/browser/MainActivity.kt")
s = p.read_text(encoding="utf-8")

# Add polished, lightweight native transitions; no artificial APK padding.
if "private fun animateHomeEntrance()" not in s:
    marker = "    private fun showHome() {"
    method = '''    private fun animateHomeEntrance() {
        if (!::root.isInitialized) return
        for (index in 0 until root.childCount) {
            val child = root.getChildAt(index)
            child.animate().cancel()
            child.alpha = 0f
            child.translationY = dp(18).toFloat()
            child.scaleX = 0.985f
            child.scaleY = 0.985f
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(index * 65L)
                .setDuration(420L)
                .setInterpolator(android.view.animation.DecelerateInterpolator(1.7f))
                .start()
        }
        // A restrained breathing glow on the search bar makes the home screen feel alive.
        if (::searchRow.isInitialized) {
            searchRow.animate().cancel()
            searchRow.scaleX = 0.985f
            searchRow.animate().scaleX(1f).setDuration(650L)
                .setInterpolator(android.view.animation.OvershootInterpolator(0.8f)).start()
        }
    }

'''
    if marker not in s: raise SystemExit("showHome marker missing")
    s = s.replace(marker, method + marker, 1)

needle = '''        status.text = "Ready"
    }
    private fun navigate(raw: String) {'''
replacement = '''        status.text = "Ready"
        root.post { animateHomeEntrance() }
    }
    private fun navigate(raw: String) {'''
if "root.post { animateHomeEntrance() }" not in s:
    if needle not in s: raise SystemExit("showHome end marker missing")
    s = s.replace(needle, replacement, 1)

# Animate taps across the common TextView buttons without changing their behavior.
needle2 = '''            setOnClickListener { action() }
        }
    }
    private fun rounded'''
replacement2 = '''            setOnClickListener {
                animate().cancel()
                scaleX = 0.92f
                scaleY = 0.92f
                animate().scaleX(1f).scaleY(1f).setDuration(180L)
                    .setInterpolator(android.view.animation.OvershootInterpolator(2.2f)).start()
                action()
            }
        }
    }
    private fun rounded'''
if "OvershootInterpolator(2.2f)" not in s:
    if needle2 not in s: raise SystemExit("button click marker missing")
    s = s.replace(needle2, replacement2, 1)

p.write_text(s, encoding="utf-8")
print("Added staggered home entrance, animated search bar entrance, and springy toolbar taps.")
