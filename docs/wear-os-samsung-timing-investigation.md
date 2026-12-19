# Wear OS screen-off timing investigation

## Current interaction design (November 25 revision)

Pattern selection starts immediately regardless of battery exemption or settings
support. Troubleshooting is optional under Help at the bottom of the pattern list.
Supported watches offer settings with the battery tradeoff explained; unsupported
watches omit that button. Neither the absence of a setting nor exemption status
is treated as evidence of reliable or unreliable timing.

An actual timer execution gap of at least ten seconds sets a session warning.
It is shown only in the interactive timer screen, not ambient mode, and offers
View timer (dismiss) or Troubleshoot. The session continues; no settings open
automatically. Dismissal is retained in the engine through pause/resume and UI
recreation, with no repeat warning in that session. A new session resets it.
Deliberate paused time is excluded. The notice says cues *may* have been delayed
and does not assert that sleep or battery optimization caused the interruption.

This replaces the start-time permission screen described in the investigation
history below. It is a usability change, not a confirmed Samsung timing fix.

Validation: all seven timer unit tests pass, including threshold/dismissal/new-session
behavior and excluding deliberate pauses while retaining warnings through
completion. Signed release assembly, release vital lint, and debug lint pass
(the previously documented direct-exemption BatteryLife warning remains).

Grant confirmed the immediate-start and optional Help interactions on Pixel
Watch 4. Always-on display was enabled during prior wrist-down checks, so those
must not be treated as proof of fully-dark-screen behavior. On November 25,
Grant passed the final fully-dark-screen test with Always-on Display disabled:
after starting the timer, returning to the watch face and lowering his wrist,
all cues worked with the screen off. Reopening PulseTimer showed the completed
timer. ADB was disconnected for this test. This validates the local Pixel Watch
candidate; it does not establish that the Samsung issue is fixed.

Prepared signed 1.0.8 (version code 10) for the existing Wear OS closed test.
Release bundle and release lint passed. Bundle SHA-256:
`ac47a1bf44af14679568a1430ca84bafcf39a9673707eb2e6399574bd1e22dc9`.
Submitted version 1.0.8 (10) to the existing Wear OS closed-testing track on
November 25. Play Console confirmed “Changes in review” for this release, with
automated quick checks still running. Publication is not yet confirmed.
Sent Manuel a further Bugfed message naming 1.0.8 (10), asking him to wait for
availability and verify the installed version. Clarified that both comparison
runs should return to the watch face and use a fully dark display, with ADB
disconnected; restore the display preference afterward. Message delivery was
verified in his November 22 daily-report thread.

Sent Manuel a direct Bugfed follow-up on November 25 explaining the sleep
evidence and requesting two runs on the same new version: baseline first, then
changing only battery exemption if the watch exposes a working setting and he
chooses to grant it. Asked for cue times, wake time, interruption notice, setting
availability, and filtered logs via Bugfed support. No confirmed fix was claimed.

## November 25: Samsung log and targeted change

Bugfed support forwarded Manuel's filtered log on November 25. Between start
and wake, elapsed realtime advanced 206,470 ms while uptime advanced 29,860 ms:
the watch spent about 176,610 ms asleep. A timer tick was delayed 180,180 ms.
The reported wake lock was held; battery exemption was false and idle was true
at the delayed tick. This establishes CPU sleep, not merely missing audio.
The three audio starts afterward are consistent with the existing three-repeat
completion signal; they do not establish that three separate milestones fired.

The targeted change adds a user-initiated battery-exemption request with a
screen-off cue explanation, actual system-state recheck, denial/unsupported
firmware handling, and a Start anyway option. It is shown before a new timer
when not exempt and is also available at the bottom of the pattern list.
No exemption is silently granted. Existing sessions and saved patterns remain.

Rationale: Android documents that Doze ignores partial wake locks but allows
them for exempt apps. PulseTimer's core function is frequent, offline timed
cues, sometimes seconds apart. FCM cannot deliver these offline; allow-while-idle
alarms are limited to once per nine minutes. A direct exemption request is
limited to cases where power management adversely affects core functionality:
https://developer.android.com/training/monitoring-device-state/doze-standby .
This implementation fits that rationale, but does not guarantee Play approval
or that all vendor-specific restrictions are removed.
Android lint flags the direct request with its generic BatteryLife policy warning.
The core-function justification above is intentional; the warning is not suppressed.

Power management now releases the partial wake lock on pause, stop, and after
the completion sequence finishes, and reacquires it on resume. A two-minute
lease renewed every minute replaces the silent four-hour expiry for open-ended
sessions. Stopping cancels queued signal repeats. Ongoing Activity is a return
affordance, not an execution guarantee. No battery-saver settings are changed.

Required hardware validation: verify permission acceptance and denial, run a
three-minute screen-off test (minute one, minute two, completion), pause/resume,
stop during completion, and inspect wake-lock release. Compare forced Doze with
and without exemption, restoring device idle state afterward. A Samsung retest
with the permission granted remains required before calling this issue resolved.

November 25 validation: all five JVM timer tests passed (minute cues/completion,
pause/resume timing, cancellation during completion, cancellation of milestone
repeats, and open-ended timing beyond four hours). Signed release assembly,
release vital lint, and debug lint completed successfully; the BatteryLife warning
above remains. The signed local candidate installed successfully over the existing
app on Grant's Pixel Watch 4 without uninstalling it. It still reports 1.0.7 (9)
and has not been uploaded to Play; a future testing release needs a new version
code. Screen-off cue tests are pending.

Grant found Open settings did nothing on Pixel Watch 4. Device inspection showed
both battery settings intents resolve to
`com.google.android.clockwork.settings.FakeSettingsActivity`. Launching this
placeholder does not throw, so exception-based fallback was insufficient.
The UI now checks resolved activities (with scoped package-visibility queries),
excludes the placeholder, and explains unavailable settings without offering a
dead-end button. It does not claim a grant or direct users to an unverified
companion-app route. Samsung settings support remains unverified. The exemption
approach is therefore conditional, not a general Wear OS timing fix; do not ship
it as a confirmed resolution based solely on Pixel Watch regression tests.

The sections below preserve the November 20 investigation and saved-pattern
validation history; the lack of logs mentioned there has since been resolved.

## November 20: evidence and limits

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

## December 3: Ultra2 lab diagnostics and controlled comparison preparation

The first RTL session (SM-L715F_KR3, Android 17 / One UI 9) confirmed OS
vibration requests at approximately 60 and 120 seconds. After display dozing,
a 16,090 ms execution gap appeared and the foreground service's partial wake
lock was DISABLED. At the captured state, standard device idle, low-power
standby, and global force-disable were false; the UID was active/state 4.
Elapsed and uptime were equal at that gap: it does not establish CPU sleep,
unlike Manuel's earlier logs. The completion request was absent in the capture.
The lab watch was off-body and charging, with a temporary forced-idle/unplug
experiment followed by restoration. This is not an isolated reproduction of
normal on-wrist use and does not establish the specific Samsung disabling rule.

Added local-only diagnostic logging (no scheduling behavior changes):
- API 33+ WakeLockStateListener reports actual enabled/disabled callbacks.
  Callback delivery can itself be delayed; its timestamp is receipt time.
- Engine reports interval/milestone/countdown/completion scheduled and actual
  dispatch times, relative to active session time (deliberate pauses excluded).
- SignalExecutor reports each vibration request after issuing the API call.
  Neither request logging nor callback receipt proves physical output.
- Logs include no saved pattern names or IDs.

Validation: all eight JVM tests passed, including delayed cue dispatch across
pause/resume and completion waiting for a previous cue. Signed release APK and
release vital lint passed. This diagnostic APK retains 1.0.8 (10) for lab-only
installation; it has not been uploaded to Play.

Next controlled matrix on one Ultra2/firmware/build:
1. Simulate worn using Samsung's OFFBODY_DETECTOR force_set=1. Simulate battery
   unplug. Confirm reported sensor/system states; do not assume broadcast
   success alone proves the override. Run three-minute/one-minute cues with
   normal screen-off and no forced idle or battery allowlist change.
2. Same conditions with force_set=2 (not worn); repeat and compare dispatch,
   vibration history, disabled-lock events, and elapsed-vs-uptime gaps.
3. If time permits, repeat worn run to check reproducibility. Test forced Doze
   separately only after the normal comparison, with state/timestamps recorded.
Restore force_set=0, deviceidle unforce, battery reset, and changed display
settings. Capture state before/during/after each run. The remote lab cannot
substitute for tactile/audio validation on a physically worn device.

Samsung override reference:
https://developer.samsung.com/sdp/blog/en/2023/06/14/detect-when-a-galaxy-watch-is-being-worn
Wake-lock callback reference:
https://developer.android.com/reference/android/os/PowerManager.WakeLockStateListener
