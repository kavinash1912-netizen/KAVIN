# Shuttle Control 1.3
Upload contents at repository root, commit to main, and run the existing Codemagic APK workflow. Download app-debug.apk.

Live-only dashboard retains GET /count and existing /drive web controller on port 8765. Battery remains unavailable until hardware telemetry is integrated.

## New manual control backend contract (not present in v1.2 ZIP)
The RDK X5 service must implement POST /control on port 8765 with JSON fields action (manual, state, stop_all), direction (stop, forward, reverse, left, right), speed (0–100 percent), brush (boolean). Return HTTP 200 with {"ok":true} only after accepting the command. Manual must cancel autonomous mode and stop all motors. State must apply direction and brush independently, only in manual mode. Stop_all must cancel autonomous mode and stop drive and brush regardless of other fields. The app sends state heartbeats about every 200 ms while manual control is active. The board MUST enforce a watchdog (e.g. 500 ms from last valid state) that stops both motors and brush and disarms manual mode on timeout; reject state until a new manual command. Serialize commands on the board. Restrict access to trusted network and implement physical emergency stop. Do not test with wheels on ground or brush exposed until watchdog and physical stop are verified. App stop is a network request, not a safety-rated emergency stop.

Existing /drive behavior is unchanged; its own safety behavior must be verified separately. No board code was supplied, so motor integration is not verified. Android APK build and hardware testing have not been performed here.
