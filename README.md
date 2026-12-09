# Magic Paper

A handwriting-first AI companion exclusively for Viwoods e-ink tablets.

**Supported and tested model: Viwoods AiPaper Mini.** This app depends on Viwoods firmware. Other Viwoods models have not been verified.

Inspired by a Redditor's post, I built Magic Paper to help my daughter practise her handwriting through conversations, drawings and games. Write on the page with the pen and pause to receive a handwritten AI response.

## Demo

[![Magic Paper: handwritten conversations, pencil sketches and tic-tac-toe](docs/magic-paper-demo.jpg)](https://www.youtube.com/watch?v=AFOfqX38Pco)

[Watch the demo on YouTube](https://www.youtube.com/watch?v=AFOfqX38Pco)

## Features

- Handwritten conversations with automatic language detection.
- Pencil sketches, charts, formulas and drawing annotations.
- Tic-tac-toe, hangman and 20 Questions.
- Grid, ruled and graph paper backgrounds.
- Handwriting fonts, size matching and ink settings.
- Viwoods fast pen input and pen eraser support.
- Family content checks. Requests stop when the safety check is unavailable.

## Install and configure

Download [MagicPaper-0.18.35.apk](https://github.com/daxx2k/MagicPaper/raw/refs/heads/main/downloads/MagicPaper-0.18.35.apk) and install it on a supported Viwoods tablet. Open the folded page corner for Settings and enter your own OpenAI API key. API usage is billed to your OpenAI account. The key requires access to the models and moderation endpoint used by the app.

APK SHA-256: `04ce7a4419a546540fef84ebdce8efdbfbac692c31af2b3edfbf505b5f408c4c`.

The public build uses manual API key entry. Personal PC provisioning has been removed.

Handwriting/page images, conversation context and drawing requests are sent to OpenAI to provide AI features. Review the source and your provider settings before use with children. Content filters can make mistakes. Adult supervision is recommended.

Viwoods fast ink depends on tablet firmware interfaces. Compatibility with other Android tablets has not been verified.

## Build on Windows

Requirements:
- JDK 21 with JAVA_HOME configured.
- Android SDK with ANDROID_HOME configured, Build Tools 35.0.0 and Android 33 platform.
- PowerShell.

Run powershell -ExecutionPolicy Bypass -File .\build.ps1

The script creates a local development signing key and writes MagicPencil.apk. Keep the generated keystore private. A build signed with your own key may require uninstalling an existing version signed by another key. Back up any pages you need before uninstalling.

## Verification

After building, set JSON_JAR to a local copy of org.json json-20240303.jar and run powershell -ExecutionPolicy Bypass -File .\tools\Test-NotebookDrawing.ps1

The active tablet entry point is in LatencyProbe/src. The main application sources are in src.

## Publication

This source snapshot is based on version 0.18.35. It excludes private signing keys, personal provisioning, local API configuration, recordings and development archives.

