# AZKTEK AI backend

This Worker is the secure bridge between AZKTEK Browser and the OpenAI Responses API. The OpenAI API key is stored as a Cloudflare Worker secret and is never embedded in the Android APK.

## Deploy with Cloudflare Workers

1. Create a Cloudflare account and create a new Worker.
2. Paste the contents of `worker.js` into the Worker editor and deploy it.
3. In the Worker settings, add these secrets:
   - `OPENAI_API_KEY`: your OpenAI API key (keep it private).
   - `AZKTEK_APP_TOKEN`: create a long random token used by the app to authenticate.
4. Optionally add the variable `OPENAI_MODEL` with a model available to your API account. The default is `gpt-6.2-astra`.
5. Copy the Worker URL and add `/chat`, for example `https://your-worker.workers.dev/chat`.
6. In AZKTEK AI, tap Settings and enter that HTTPS URL and the same app token.

## Request contract

POST JSON:
```json
{
  "message": "Summarize this page",
  "language": "English",
  "pageUrl": "https://example.com",
  "pageText": "Visible text extracted from the open page",
  "messages": [
    { "role": "user", "content": "Hello" }
  ]
}
```

The app sends `Authorization: Bearer <AZKTEK_APP_TOKEN>`. The Worker verifies this token before using the server-side OpenAI key.

## Important security notes

- Never put `OPENAI_API_KEY` in Android source code, resources, BuildConfig, or the APK.
- Treat the app token as a basic access gate, not a permanent secret. Mobile app tokens can be extracted.
- Configure Cloudflare rate limiting and usage alerts before sharing the app publicly. Rotate the app token if abuse is suspected.
- OpenAI API usage is billed separately from ChatGPT subscriptions.
