package com.azktek.browser

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.*
import android.graphics.drawable.GradientDrawable
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Gemini AI chat screen. The API key stays on the configured backend, never in the APK.
 */
class AiAssistantActivity : Activity(), TextToSpeech.OnInitListener {
    private val bg = Color.rgb(12, 12, 16)
    private val panel = Color.rgb(30, 30, 38)
    private val accent = Color.rgb(151, 111, 255)
    private val prefs by lazy { getSharedPreferences("azktek", MODE_PRIVATE) }
    private lateinit var messages: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var language: Spinner
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speaking = false
    private val conversation = mutableListOf<Pair<String, String>>()
    private val voiceRequest = 761

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildScreen()
        if (prefs.getString("azktek_ai_endpoint", "").isNullOrBlank()) {
            endpointDialog()
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(12), dp(8))
            setBackgroundColor(Color.rgb(22, 22, 29))
        }
        val back = TextView(this).apply {
            text = "‹"; textSize = 32f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setOnClickListener { finish() }
        }
        header.addView(back, LinearLayout.LayoutParams(dp(42), dp(48)))
        header.addView(LinearLayout(this@AiAssistantActivity).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(this@AiAssistantActivity).apply {
                text = "Gemini AI"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            })
            addView(TextView(this@AiAssistantActivity).apply {
                text = "Voice assistant"; textSize = 11f; setTextColor(Color.LTGRAY)
            })
        }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(actionText("⚙") { endpointDialog() })
        header.addView(actionText("◖") { stopSpeaking() })
        header.addView(actionText("＋") { clearConversation() })
        root.addView(header)

        val intro = TextView(this).apply {
            text = "Hello! I'm Gemini AI. Ask me anything, or tap the microphone to talk."
            textSize = 14f; setTextColor(Color.rgb(218, 218, 228))
            setPadding(dp(16), dp(14), dp(16), dp(12))
        }
        root.addView(intro)

        scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        messages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(4), dp(12), dp(18))
        }
        scroll.addView(messages)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        language = Spinner(this).apply {
            adapter = ArrayAdapter(this@AiAssistantActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("English", "বাংলা", "Русский", "हिन्दी", "اردو"))
            setSelection(0)
        }
        val languageRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(2), dp(14), dp(2))
            addView(TextView(this@AiAssistantActivity).apply {
                text = "Voice language"; textSize = 12f; setTextColor(Color.LTGRAY)
            }, LinearLayout.LayoutParams(0, dp(38), 1f))
            addView(language, LinearLayout.LayoutParams(dp(145), dp(42)))
        }
        root.addView(languageRow)

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(10))
        }
        input = EditText(this).apply {
            hint = "Message Gemini AI"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            textSize = 15f; minLines = 1; maxLines = 4
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(dp(15), dp(10), dp(15), dp(10))
            background = rounded(panel, 24)
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) { sendCurrent(); true } else false
            }
        }
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        composer.addView(actionText("🎙") { startVoiceInput() })
        composer.addView(actionText("➤") { sendCurrent() })
        root.addView(composer)
        setContentView(root)
    }

    private fun actionText(label: String, action: () -> Unit) = TextView(this).apply {
        text = label; textSize = 22f; gravity = Gravity.CENTER; setTextColor(accent)
        setPadding(dp(10), dp(8), dp(10), dp(8)); setOnClickListener { action() }
    }

    private fun addBubble(text: String, user: Boolean) {
        val bubble = TextView(this).apply {
            this.text = text; textSize = 15f; setTextColor(Color.WHITE)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            background = rounded(if (user) Color.rgb(76, 57, 125) else panel, 18)
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (user) Gravity.END else Gravity.START
            setPadding(dp(4), dp(5), dp(4), dp(5))
            addView(bubble, LinearLayout.LayoutParams(-2, -2).apply { width = (resources.displayMetrics.widthPixels * .82f).toInt() })
        }
        messages.addView(row)
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun sendCurrent() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        input.setText("")
        sendMessage(text)
    }

    private fun sendMessage(text: String) {
        val endpoint = prefs.getString("azktek_ai_endpoint", "")?.trim().orEmpty()
        if (endpoint.isBlank()) { endpointDialog(); return }
        addBubble(text, true)
        conversation.add("user" to text)
        val pageUrl = intent.getStringExtra("page_url").orEmpty()
        val pageText = intent.getStringExtra("page_text").orEmpty()
        val languageName = language.selectedItem?.toString() ?: "English"
        addBubble("Thinking…", false)
        Thread {
            try {
                val payload = JSONObject().apply {
                    put("message", text)
                    put("language", languageName)
                    put("pageUrl", pageUrl)
                    put("pageText", pageText)
                    put("messages", JSONArray().apply {
                        conversation.takeLast(12).forEach { (role, content) ->
                            put(JSONObject().put("role", role).put("content", content))
                        }
                    })
                }
                val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 45000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Authorization", "Bearer " + prefs.getString("azktek_ai_token", "").orEmpty())
                }
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                connection.disconnect()
                if (code !in 200..299) throw IllegalStateException("Server returned HTTP $code")
                val reply = JSONObject(body).optString("reply").trim()
                if (reply.isBlank()) throw IllegalStateException("The AI server returned an empty answer")
                runOnUiThread {
                    messages.removeViewAt(messages.childCount - 1)
                    conversation.add("assistant" to reply)
                    addBubble(reply, false)
                    speak(reply)
                }
            } catch (error: Exception) {
                runOnUiThread {
                    if (messages.childCount > 0) messages.removeViewAt(messages.childCount - 1)
                    addBubble("I couldn't reach Gemini AI. Check your internet connection and backend URL. Details: ${error.message ?: "connection error"}", false)
                }
            }
        }.start()
    }

    private fun startVoiceInput() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLocale())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Gemini AI")
            }
            startActivityForResult(intent, voiceRequest)
        } catch (_: Exception) {
            Toast.makeText(this, "Speech recognition is unavailable on this device", Toast.LENGTH_LONG).show()
        }
    }

    private fun selectedLocale(): String = when (language.selectedItemPosition) {
        1 -> "bn-BD"; 2 -> "ru-RU"; 3 -> "hi-IN"; 4 -> "ur-PK"; else -> "en-US"
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == voiceRequest && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) sendMessage(spoken)
        }
    }

    private fun speak(text: String) {
        if (!ttsReady) return
        stopSpeaking()
        val locale = Locale.forLanguageTag(selectedLocale())
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = Locale.getDefault()
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "azktek-ai-reply")
        speaking = true
    }

    private fun stopSpeaking() {
        tts?.stop()
        speaking = false
    }

    private fun clearConversation() {
        conversation.clear()
        messages.removeAllViews()
        Toast.makeText(this, "Conversation cleared", Toast.LENGTH_SHORT).show()
    }

    private fun endpointDialog() {
        val urlField = EditText(this).apply {
            hint = "https://your-worker.example.workers.dev/chat"
            setText(prefs.getString("azktek_ai_endpoint", ""))
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel, 12)
        }
        val tokenField = EditText(this).apply {
            hint = "AZKTEK app access token"
            setText(prefs.getString("azktek_ai_token", ""))
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel, 12)
        }
        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(urlField)
            addView(Space(this@AiAssistantActivity), LinearLayout.LayoutParams(1, dp(10)))
            addView(tokenField)
        }
        AlertDialog.Builder(this)
            .setTitle("Connect Gemini AI")
            .setMessage("Enter your deployed secure AI backend URL and app token. Keep your Gemini API key on the backend server, never in this app.")
            .setView(fields)
            .setNegativeButton("Later", null)
            .setPositiveButton("Save") { _, _ ->
                val url = urlField.text.toString().trim()
                val token = tokenField.text.toString().trim()
                if (url.startsWith("https://") && token.isNotBlank()) {
                    prefs.edit()
                        .putString("azktek_ai_endpoint", url)
                        .putString("azktek_ai_token", token)
                        .apply()
                    Toast.makeText(this, "AI backend settings saved", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Enter a valid HTTPS URL and app token", Toast.LENGTH_LONG).show()
                }
            }.show()
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
    }

    override fun onDestroy() {
        stopSpeaking()
        tts?.shutdown()
        super.onDestroy()
    }
}
