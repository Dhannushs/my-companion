# Mira Android app — first native build

This repository keeps the existing `index.html` prototype unchanged and adds a native Android project under `android/`.

## Build

A GitHub Actions workflow builds a debug APK on every push that changes `android/**`, or manually through Actions → Build Mira Android APK → Run workflow.

The artifact is named `mira-debug-apk`. Download the APK from the successful workflow run's Artifacts section and install it on an Android device (you may need to allow installs from your browser).

## Current scope

This is an initial native UI build. It includes:
- Android app shell and conversation screen
- Locally persisted conversation history and character settings
- Editable character name and personality notes
- Optional Android text-to-speech replies

Not yet implemented: a local LLM/AI engine, real conversational generation, voice input, photorealistic avatar, multiple character profiles, app lock, and backup/restore. The current reply is a clearly labelled placeholder; it is not an AI response.

The app does not upload chat content to a server. Local data is stored in app-private preferences.


## Tavi neural voice integration (in progress)

The Android app now supports a configurable HTTPS speech endpoint and plays WAV audio returned by the private voice service. It uses the selected **Tavi** voice with a friendly delivery style. If no endpoint is configured, the app falls back to Android TextToSpeech.

### Voice service

A small Flask service is in `voice-service/`. It calls the Gemini 3.8 Flash TTS model server-side so the Google API key is not packaged in the APK.

Deploy the folder as a Cloud Run service and configure these environment variables using Secret Manager:
- `GEMINI_API_KEY`: Gemini API key for the speech model.
- `MIRA_ACCESS_TOKEN`: a long random bearer token used by the app to authenticate to the service.

Set a request limit / budget alert on the Google API project. The service also caps each text request at 1,200 characters and applies a basic per-instance rate limit. For production, add Firebase App Check or stronger identity-based authentication and a shared rate limiter.

After deploying, copy the HTTPS `/speak` URL and the access token into Mira's **Tavi voice connection** fields. Do not put the Gemini API key in the app.

The Gemini API subscription and Google AI Pro subscription are separate: API billing/quota rules apply to speech requests. Check current pricing and quota before enabling paid usage.


## Mira website / PWA

The root `index.html` is now the main web prototype. It can be installed from a compatible Android browser as a Progressive Web App (PWA), so normal UI revisions can be deployed without rebuilding an APK.

Current web prototype:
- Responsive mobile-first Mira interface and stylised temporary avatar
- Local browser chat history and character/personality settings
- Optional browser speech synthesis
- Optional local model inference through WebLLM/WebGPU (model download is large and device/browser support varies)
- PWA manifest, install prompt, and a basic offline app shell

Important:
- This repository is private, but the website is **not deployed yet**. A private GitHub repository does not automatically make a deployed website private.
- We will choose hosting with access protection before publishing a live URL, rather than accidentally exposing Mira publicly.
- The PWA shell can open offline after it has been cached, but loading the AI model and any online voice service still requires network access.
- The existing Android project is retained as a fallback; routine web UI changes will not require an APK rebuild.
