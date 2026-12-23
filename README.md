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
