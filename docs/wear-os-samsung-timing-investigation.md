# Wear OS screen-off timing investigation, November 20, 2026

## Evidence and limits

Manuel confirmed 1.0.6 on Galaxy Ultra 2, One UI 9 / Wear OS 7. Foreground sound and vibration work; both arrive on waking after the second cue was due. Repeated daily reports through November 20 agree. Ahmard says sound now works on Galaxy Watch 5 Pro, but has not separately confirmed version and screen-off results. No Galaxy Ultra 2 logs or local reproduction are available yet.

The service is started and bound, enters foreground, and acquires a partial wake lock before starting the timer. Leaving the activity does not stop a running service. Timer and signal coroutines use the main dispatcher. The tick uses elapsedRealtime, so a suspended process catches up on waking and emits overdue cues. This matches the report but does not establish whether CPU sleep, main-thread delay, or output suppression caused it.

Android Doze can ignore wake locks: https://developer.android.com/training/monitoring-device-state/doze-standby . A foreground service is not proof of uninterrupted execution. Moving the dispatcher alone would not prevent CPU suspension. Do not add an exemption request or switch to alarms without confirming the cause and assessing permission, cadence, and battery implications.

The existing four-hour wake-lock timeout is a separate long-session limitation; it cannot explain a three-minute failure. No timer scheduling behavior changed in this investigation.

## Focused diagnostic capture

The current source adds PulseTimerPower log entries at timer start and execution gaps over two seconds, including elapsed realtime, uptime, held wake-lock status, interactive/idle/power-save state, and battery exemption. Existing PulseTimerEngine warnings report tick gaps; PulseTimerSignal reports audio start success and alarm volume. Logs are local logcat only. State after waking may no longer reflect the state during suspension.

Ask Bugfed whether Manuel or a technically equipped backup tester can use wireless ADB. Do not require a factory reset. Wear OS setup: https://developer.android.com/training/wearables/get-started/debugging . After installing the diagnostic build, run the same three-minute test and record the actual wake time and cue observations.

Immediately afterward, with the correct watch selected, collect only app diagnostic tags:

```sh
adb -s WATCH_SERIAL logcat -d -v threadtime PulseTimerEngine:V PulseTimerPower:V PulseTimerSignal:V '*:S' > pulsetimer-timing.txt
```

Do not clear logcat first or request a full-device bug report by default. Wireless debugging can affect power behavior: reproduce once disconnected, reconnect after the failure, and collect the buffered logs promptly. Attach the text file through Bugfed if supported; otherwise ask support for their attachment route. Do not send raw system-wide logs, account information, or unrelated device data.

Compare the change in elapsedRealtime with uptime between start and a delayed tick. A large difference supports device sleep; a tick gap without that difference points toward scheduling/main-thread delay. If no tick gap occurs but output is late, investigate signal delivery instead. Request a Samsung comparison test to avoid generalizing one device result.

## Saved-pattern fix

Save now awaits DataStore completion before navigation, disables repeated submission, and shows a retryable error. A stable ID is retained for new patterns and preset copies. After the persisted row reaches the list collector, the list scrolls to its sorted position. Recency/preset/name ordering is unchanged. This addresses the observed save/navigation race and discoverability, but the tester's intermittent failure has not been reproduced locally.

## Validation

Debug assembly and Android lint passed on November 20. Signed release assembly and release vital lint also passed, and the signed APK updated the Pixel Watch 4 without clearing saved patterns.

Grant confirmed the new-pattern checks on November 20: immediate visibility, only one copy after repeated Save taps, and persistence after reopening. On November 22, Grant confirmed editing Practice into Workshop with a four-minute duration and copying Talk into a two-minute Talk (Custom) both passed. Saved rows automatically came into view, edits persisted, no duplicate was created, and the original preset remained unchanged.

Storage-failure handling has not been fault-injected. Samsung diagnosis and Bugfed tester retest remain outstanding. These checks validate the saved-pattern changes on Pixel Watch 4, not a fix for the Galaxy Ultra 2 timing issue.
