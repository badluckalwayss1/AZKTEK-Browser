# Gemini AI backend for AZKTEK Browser

This Cloudflare Worker securely connects AZKTEK Browser to Google's Gemini API. The Gemini API key stays in a Cloudflare Worker secret and is never embedded in the Android APK.

## Deploy with Cloudflare Workers

1. Open Google AI Studio and create a Gemini API key: https://aistudio.google.com/apikey
2. Create a Cloudflare account and create a Worker.
3. Paste the contents of `worker.js` into the Worker editor and deploy it.
4. In Worker Settings → Variables and Secrets, add these secrets:
   - `GEMINI_API_KEY`: your Google Gemini API key.
   - `AZKTEK_APP_TOKEN`: a long random app access token you create.
5. Optionally add the variable `GEMINI_MODEL`. The default is `gemini-2.5-flash`; choose a model enabled for your Gemini API key if needed.
6. Copy the Worker URL and add `/chat`, for example `https://your-worker.workers.dev/chat`.
7. Open Gemini AI in AZKTEK Browser, tap Settings, and enter the HTTPS Worker URL and the same app access token.

## Request contract

The Android app sends a POST JSON request containing the message, selected language, optional current webpage URL/text, and recent conversation history. The Worker converts assistant turns to Gemini's `model` role and sends a `generateContent` request to Google's Gemini API.

The app sends `Authorization: Bearer <AZKTEK_APP_TOKEN>`. The Worker verifies this token before using the server-side `GEMINI_API_KEY`.

## Security notes

- Never put `GEMINI_API_KEY` in Android source code, resources, BuildConfig, or the APK.
- Treat the app token as a basic access gate, not a permanent secret. Mobile app tokens can be extracted.
- Configure Cloudflare rate limiting and usage alerts before sharing the app publicly. Rotate the app token if abuse is suspected.
- Gemini API usage and quotas are governed by Google AI Studio / Google AI API terms and billing settings.
- Voice recognition and spoken replies continue to use Android's speech services; Gemini handles the AI text conversation.
