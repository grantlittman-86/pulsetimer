# Wear OS regression checks

Use a clean round emulator and a physical watch. Record OS, screen width, notification permission and build for each run. Include a compact round display (about 183 dp) and a larger display. Never clear a tester's saved patterns.

1. Launch PulseTimer, allow notifications, and scroll the pattern list both ways. The edge indicator should track the list and reach both ends.
2. Open New Pattern. Set a one-minute limit. Scroll through Repeating Signal to Save. Check the indicator, save, and verify that the saved row comes into view.
3. Open Screen-off troubleshooting. Check the indicator follows scrolling and Back returns to the list. If a timing interruption occurs, check its scrolling notice too.
4. Start a timed preset. Go Home and tap the PulseTimer symbol on the watch face. Verify the same timer reopens with elapsed time preserved.
5. Pause, return Home, open Recents and tap the Paused chip. Time must still be paused. Resume and repeat with the Running chip. Check both button labels and the pattern name fit.
6. Stop. Verify the watch-face symbol and active status disappear. An ordinary recent-app entry may remain.
7. Start the saved one-minute pattern. Go Home and let it finish. Verify the active symbol and status disappear. Open the app and confirm completion, then dismiss it. Start another timer.
8. On a separate clean emulator run, decline notifications. Verify timer controls still work and relaunch does not prompt repeatedly. System notification shortcuts may be unavailable.
9. Before uploading, check the highest version code in Play Console and all tracks containing the affected bundle. Confirm intended countries and device exclusions.
