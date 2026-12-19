# ZamLink

ZamCan Nexus · Instant Apps · 0.1.0 beta 1

Use a phone or computer as a wireless keyboard, touchpad or game controller. Share the receiving screen on request. Exchange text and files in either direction. The app uses local networking and needs no account or server subscription.

**Test build.** Use a trusted private network. Grant input only to someone you would trust with your physical keyboard. A connected controller can interact with other apps on the receiving desktop.

## Start a session

1. Extract the whole Windows or Linux archive. Open **ZamLink.exe** on Windows or **ZamLink** on Linux. A local browser tab opens. Keep it open. The desktop editions include a Java runtime. Android uses the system WebView.
2. Put both devices on the same Wi-Fi or hotspot. On the device to be controlled, select **Receive**. On the controller, select **Find devices** and choose the receiver. If discovery is unavailable, enter its private IPv4 address.
3. Compare all three groups of the code on the two displays. If they differ, cancel. The initiator confirms first. The other person chooses **Allow connection**.
4. For reversal, the receiver taps **Request control**. The controller taps **Allow & switch**. Pending approvals pause input. The switch releases held keys and turns off any screen stream.
5. For screen viewing, choose **Screen → Request screen** on the controller. The receiver chooses **Share screen** and accepts any operating system prompts. On phone or desktop, **End** revokes the session. The receiving desktop also has a separate red stop button.

### Bluetooth without a desktop installation

On a compatible Android phone, choose **Bluetooth**, grant Nearby devices access and make the phone discoverable. Pair from the host's Bluetooth settings, confirm its pairing prompt, return to ZamLink, refresh the device list and select the paired host. Leave ZamLink in the foreground. This path sends HID keyboard and pointer reports. Device and host support varies. Use a Wi-Fi session to share a screen, send files or switch roles.

## Platform scope

| Device | Control another device over Wi-Fi | Receive Wi-Fi input | Share a screen | Bluetooth |
| --- | --- | --- | --- | --- |
| Android 10+ | Touch, keyboard, motion | Optional ZamLink keyboard in eligible text fields | MediaProjection consent | HID sender if supported, OS host if supported |
| Windows x64 | Browser controls | Desktop keyboard and mouse | Primary display | OS HID host |
| Linux x64 with X11 | Browser controls | Desktop keyboard and mouse with XTEST | Primary display | OS HID host |
| Linux Wayland | Browser controls | Disabled | Disabled | OS HID host |
| macOS with a desktop JDK 21 | Portable Java build | Requires Accessibility permission | Requires Screen Recording permission | OS HID host |

The macOS connection option uses `java -jar ZamLink.jar`. A dedicated Mac installer is deferred. No platform has been certified for every hardware combination. The desktop app uses the default browser on the same machine. Never share its private loopback URL with anyone. On Windows, restrict any firewall approval to private networks. The receiver uses TCP 42886 and announces its label on UDP 42886. Guest networks may isolate clients.

Android Wi-Fi receivers can enable **ZamLink · Paired keyboard** in Android keyboard settings. In the destination app select that keyboard and focus a normal text field. Switch back to the regular keyboard afterward. The feature cannot remotely tap around Android, automate permission dialogs or type into password fields.

## Controls

- **Touchpad** supports one-finger motion, tapping, left, middle and right buttons, dragging, two-finger scroll and an Android air mouse.
- **Keyboard** sends typed text, shortcuts, function keys and navigation keys. For desktop and Bluetooth typing, use a US keyboard layout. Use Exchange for multilingual text.
- **Game Studio** provides Racing, Classic, Flight, Action and Custom profiles. Select Racing, hold the phone upright in landscape, tap Tilt and use the pedals. Recenter in a comfortable position. Adjust motion and bindings under Calibration. Tilt throttle is optional. The profiles use keyboard or pointer mapping. Games that require analog controllers or reject synthetic input may be incompatible.
- **Screen** streams JPEG frames with three quality levels. Tap a shared desktop frame to click. Video has no audio. No 60 FPS claim has been validated.
- **Exchange** sends text manually and transfers one file of up to 8 MiB per direction at a time. Save a copy before clearing a file or ending the connection.
- **Remote** sends media and presentation shortcuts to the focused player or slide application and has a timer.

## Build and run tests

Use JDK 21 on Linux or macOS for development. The desktop source compiles for Java 17 or newer. No Gradle project or package download is needed for the app itself.

```sh
scripts/desktop.sh
java -jar dist/ZamLink.jar
scripts/test.sh
xvfb-run -a scripts/test.sh desktop
npm install --no-save --ignore-scripts playwright@1.57.0
npx playwright install --only-shell chromium
xvfb-run -a scripts/ui-test.sh
```

The desktop integration test moves the pointer and types in a temporary window. **Run it inside a disposable virtual display.** Browser tests launch two application instances and use loopback. Sensor tests supply synthetic measurements. The Android instrumentation package is separate from the distributed APK.

For Android, set `ANDROID_HOME` to an SDK with platform 36, build tools 36.0.0 and platform tools. Install zip and JDK 21. Run `scripts/android.sh` to create and verify a local test APK. Run `scripts/android-test.sh` only inside a disposable emulator. For release builds set `SIGNING_STORE` to a privately stored PKCS12 file with a single signing identity and `SIGNING_PASS` in the protected build environment. Keep the key outside this repository. Never use the development key for store releases.

For Linux, run `scripts/package.sh linux` with an x64 desktop JDK 21. For Windows, use Go on Linux and set `WINDOWS_JRE_ZIP` to the [Temurin Windows x64 JRE archive](https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jre_x64_windows_hotspot_21.0.13.1_2.zip). Run `scripts/package.sh windows`. The script checks the archive digest before extracting. The Windows launcher is a native executable. Both desktop archives include the runtime license files. [Temurin sources and notices](https://github.com/adoptium/temurin21-binaries/releases/tag/jdk-21.0.13.1%2B2).

## Release status

[Architecture and consent flow](docs/ARCHITECTURE.md) · [Privacy](docs/PRIVACY.md) · [Release checks](docs/RELEASE.md) · [Verification runs](https://github.com/ZamCan/ZamLink/actions/workflows/verify.yml)
