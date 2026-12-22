# Shuttle Control 1.2
Upload the contents of this folder at the repository root. Commit to main, then run the Shuttle Control APK workflow in Codemagic. Download app-debug.apk from build artifacts.
Live robot reads the infrared counter only when the RDK X5 serves /count on port 8765 (JSON fields healthy, count, occupied). Open live controller opens the existing /drive route. The IR session starts at zero when the board script starts. Live battery remains unavailable until a hardware reading is integrated. Demo bin capacity is 30, as in v1.1.
