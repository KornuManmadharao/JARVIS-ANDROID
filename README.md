# JARVIS Android – expanded feature starter

This project is a mobile-only-buildable Android assistant starter. It includes a JARVIS interface, tap-to-talk speech recognition, Android TTS, app launching, contact picker + dialer confirmation, SMS composition, WhatsApp click-to-chat preparation, alarm handoff, scheduled reminder notifications, local audio picker, web search, flashlight toggle, battery/time conversational commands, and today's Android calendar events.

## Important honest limitations
1. Wake word: this project does NOT continuously listen for "Hey JARVIS". The microphone is activated by tapping the voice button. A production wake-word feature needs a compatible on-device wake-word model, foreground microphone service, notification, lifecycle handling, and device-specific testing.
2. AI conversation: this version has a local command interpreter and response templates, NOT a general-purpose LLM. It does not require an API key. A genuinely intelligent open-ended AI brain needs a local model/runtime or a remote model endpoint. A zero-cost remote API is not guaranteed to remain free.
3. Calls: uses Android's dialer (ACTION_DIAL); the user presses Call. It does not place calls silently.
4. SMS and WhatsApp: prepares a message and opens the relevant app; the user reviews and sends it. WhatsApp needs a full international number.
5. Music: opens the Android audio picker; playback is handled by the selected player. This starter does not control third-party streaming accounts.
6. Settings: opens Android Settings and toggles flashlight. Android does not permit ordinary apps to change every protected setting.
7. Daily briefing: reads today's events from the Android calendar after READ_CALENDAR permission is granted. Tasks from third-party apps are not imported.
8. Reminders: schedules local notifications using AlarmManager. Battery optimization or manufacturer policies may affect delivery.
9. Automation: this version implements explicit command actions and scheduled reminders, not arbitrary background routines or unattended actions.
10. This project is a starter and must be compiled and tested on the target phone. No claim is made that every manufacturer-specific feature works identically.

## Build the APK using only your phone
1. Download and extract this ZIP on Android.
2. Sign in at https://github.com and create a repository named JARVIS-Android. A public repository is the simplest way to use GitHub-hosted runners within the free account allowance. Never upload passwords or API keys.
3. Upload all extracted files and folders, preserving their paths.
4. Open the repository's Actions tab.
5. Select "Build JARVIS APK" and choose "Run workflow", or push to main.
6. After a successful run, open the run and download the `JARVIS-debug-apk` artifact.
7. Extract the artifact and install `app-debug.apk`. Approve "Install unknown apps" for the browser/files app if Android asks.
8. Open JARVIS and grant microphone, notifications, calendar and camera permissions when needed.

## Toolchain
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- Kotlin 2.0.21
- JDK 17
- compileSdk 35 / minSdk 26 / targetSdk 35

## Next production upgrades
- Foreground-service wake-word detection with a verified on-device "Hey JARVIS" model.
- On-device LLM runtime and model selection based on phone storage/RAM/thermal limits.
- Robust contact resolution, permission rationale, persistent routines, boot handling and accessibility testing.
- Signed release APK and privacy/security review.
