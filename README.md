# Shuttle Control
Extract the ZIP and place its contents at the root of your Git repository. In Codemagic add the repository as an Android app, choose the Shuttle Control APK workflow and start a build. Download app-debug.apk from the successful build's artifacts and install it on Android. The cloud build requires no Android Studio installation on the laptop.

MainActivity.java defines the native dashboard and movement controls. Battery and bin controls in demo mode change sample values locally. The capacity target is 30.

For live control use the existing Group 4 ShuttleRobotGateway package on the RDK X5. Join its trusted private Wi-Fi and enter the X5 IPv4 address. The app opens the gateway's live dashboard inside the same Android application. Live measurements and motor actuation require configured sensors and working motor firmware. Press Android Back to return to the native dashboard.
