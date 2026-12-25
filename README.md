# v1.3 — Smooth neural voice playback

- The existing Kokoro neural English model and pronunciation handling are retained.
- Importing or opening a saved quiz starts preparing its narration while the app stays open. Start Quiz waits for every enabled question/answer clip before entering the playback screen. The preparation dialog reports progress and allows canceling auto-start; already-running preparation can continue for reuse.
- Prepared PCM clips are held in memory, with best-effort IndexedDB persistence across sessions (up to 120 stored clips). Cache keys include voice, speed, language and exact text. Same-quiz replay and browser/native export preparation share the completed narration; no generation inside the neural playback loop.
- The browser playback test used synthetic audio clips to verify the 20-clip preflight, 3-second countdown, next question, cached replay/export preparation, and voice change invalidation. Actual model inference, persistent browser storage after a real page reload, Android APK, and on-device export remain unverified in this environment. First-time neural model download and generation of new clips may still take time. Device Voice mode uses the platform speech engine and does not use this neural PCM cache.

# Knowledge360 Rapid Fire — Android source project

A Type B, no-options rapid-fire quiz creator. The visual design follows the supplied dark navy, electric-blue/purple, yellow and green concept. This is an Android Studio Java app with a bundled offline HTML interface in a WebView. No external web server, database, or subscription is needed for the quiz UI.

## Features
- Exactly 10 questions and 10 answer slots; no A/B/C/D choices.
- Default 3-second countdown starts after question narration finishes; answer reveal with ting, answer narration, automatic next question (optional manual mode).
- Paste question text, import UTF-8 TXT/CSV, or enter manually. Validation requires 10 complete pairs.
- Android TextToSpeech bridge, language selection (English, Hindi, Nepali), speech speed; offline voices depend on installed language packs and device engine.
- Saved local quizzes, theme presets, custom colors/fonts/sizes, drag-and-drop positions for question/timer/answer blocks, branding toggle, 9:16 / 16:9 / 1:1 ratio.
- Native MP4 exporter implementation using Android AVC/AAC encoders, synthesized voice and ting; saves through Android's document picker. Actual device encoder and TTS compatibility must be tested. Export re-renders the quiz rather than screen-recording it. The exported visual style is matched to the player, not pixel-identical.
- Browser preview works separately; browser video export does not capture spoken narration, only ting, and may use WebM or MP4 depending on browser support.

## Build an APK
1. Extract this archive. Open the `Knowledge360-Android` folder in Android Studio (JDK 17, Android SDK Platform 35, build tools 35.0.0).
2. Use Gradle 8.7 with Android Gradle Plugin 8.6.1; allow Android Studio to sync/download dependencies. No Gradle wrapper binary is included. If running a terminal with Gradle 8.7 installed, run `gradle :app:assembleDebug`.
3. In Android Studio select Build > Build Bundle(s) / APK(s) > Build APK(s), or use the terminal command above.
4. APK output: `app/build/outputs/apk/debug/app-debug.apk`. Transfer and install on Android 8.0 or later. This is a debug build; release distribution requires your own signing key.

Alternatively, push this folder to your own GitHub repository with Actions enabled. The included `.github/workflows/android.yml` builds the debug APK using Gradle 8.7; retrieve the APK from the workflow artifact. No repository has been created or deployed by this delivery.

## Question format
```
1. What is the capital of India?
Answer: New Delhi

2. Which is the largest planet?
Answer: Jupiter
```
Continue to exactly ten pairs. CSV accepts a header `Question,Answer` and two columns. Commas inside fields should be enclosed in quotes.

## Verification status
- Browser JavaScript syntax validated with Node.
- Browser UI tested with Chromium: sample import, incomplete import rejected, default timer 3 seconds, settings updated, design preview, all ten answers revealed in order, final result displayed. No JavaScript errors in that test. A shorter 1-second timer and muted speech/sound were used for the full playback test.
- Android SDK and Gradle are not available in the creation environment and external dependency downloads were blocked. Native Java code, APK build, Android device voices, file picker, and native MP4 encoder remain unverified. No APK is included.
- The supplied mockup is a visual target, not a pixel-perfect production asset. The UI was implemented with responsive CSS, and the Type A option shown in the concept was intentionally omitted, as requested.

## v1.1 audio changes
Auto selects the highest-ranked available voice, or select a specific voice and test it in Settings. Natural voice quality depends on the installed browser/Android TTS engine; online voices may require a connection. Countdown plays a short bell at every displayed second and a different chime at answer reveal. Separate toggles control both. Android bundles WAV sounds and mixes the same tones into MP4 export. Browser video export does not include speech synthesis narration. Android build/device verification remains required.

## v1.2 — neural English and embedded export audio
- English defaults to Neural English (Kokoro 82M q8, US female Heart, speed 0.95x). Other US/UK voices and the existing device engine are available in Settings. Common English quiz initialisms are expanded only for speech; the original question/answer text is unchanged.
- First neural use requires internet and a compatible modern browser/WebView with adequate memory to fetch the pinned JavaScript library and model. Synthesis runs on the device; no TTS API key is required. The model is not bundled. If loading fails, an error is displayed instead of silently reverting to a robotic voice. Device voices remain available for Hindi/Nepali and fallback playback. Browser export with device voice intentionally refuses to create a silent narration export; native Android can synthesize device speech to WAV.
- Browser export pre-generates each requested question/answer PCM buffer and schedules those buffers, countdown bells, and answer chimes on the same AudioContext clock as the video. The canvas stream and a dedicated audio track are passed to MediaRecorder. MP4/AAC or WebM/Opus is selected based on supported codecs; use a modern Chrome browser and keep the page visible. A silent system-screen recording is not needed.
- Native Android uses neural PCM buffers or device-generated WAV, mixes countdown/chime in the render timeline, encodes AAC with AVC video, and checks for a decodable, non-silent audio track before returning the output when sounds are enabled. The native playback and export use the louder bell settings. Chime precedes answer narration to keep the voice clear.
- Android now uses a local HTTPS asset origin for modern browser APIs and remote model loading. Quizzes saved in the old file-origin WebView might not transfer automatically; retain your original text before upgrading. The UI design, import format, 10 slots, default 3-second timer and customization remain.
- Model/library source: https://github.com/hexgrad/kokoro/blob/main/kokoro.js/README.md ; https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX . Model download and real Android build/device testing are blocked in this creation environment. APK not included. Neural pronunciation quality has not been verified by listening here.
