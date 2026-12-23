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
