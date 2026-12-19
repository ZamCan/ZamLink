# Release checks

The delivered packages are development builds. The following matrix distinguishes automated evidence from the checks needed before public distribution.

| Check | Automated coverage | Before public release |
| --- | --- | --- |
| Pairing | Code comparison, wrong or early approval, TLS loopback, timeouts for held keys, input allowlist | Compare two physical devices over Wi-Fi and hotspot, test client isolation and radio loss |
| Authority | Decline, switch twice, clear image and input, disconnect and reconnect | Repeat during a real presentation, active game and file transfer |
| Desktop | JDK builds, protocol tests, X11 pointer and keyboard, JPEG capture, HTTP origin and token checks, two browser sizes | Verify actual Windows and macOS desktops, Linux X11, unusual keyboard layouts and permission denial |
| Android | APK signature check, separate instrumentation for home, Game Studio, Android Keystore pairing and reversal | Install on actual Samsung and other devices. Check IME selection, lock, rotation, media projection and foreground service controls |
| Bluetooth | Report descriptor and mapping implementation | Validate HID pairing, loss, unpairing and held-key release on each supported OS and multiple phone manufacturers |
| Motion | Simulated dead zone, left and right, neutral, stale samples, pedals and flight mappings | Measure sensor drift, input latency, temperature, power and compatibility with actual games |
| Distribution | Archives, test signature and build recipes | Independent security and privacy review, protected Android release identity, Windows signing and store review |

## Device test sequence

1. On a private Wi-Fi network compare codes, decline once and then reconnect. Ensure the previous code cannot grant access. Try manually entering the receiver address.
2. Type in a disposable text document. Release a held key by ending the session, changing roles and interrupting Wi-Fi. Verify that no keystroke continues afterward.
3. Request a screen share and deny it. Confirm the viewer receives no image. Start a new request and approve. Stop sharing without ending input, then end the session. Check for leftover frames.
4. Test a Swahili message in Exchange, an empty file, an 8 MiB file and an oversize rejection. Check file bytes on both sides. Confirm that receiving alone creates no permanent file.
5. On Android, use a normal editor with the selected ZamLink keyboard. Try a password field with disposable content. Test screen lock, Bluetooth disconnect and refusal of the screen capture dialog.
6. Practice tilt controls locally, then pair and steer with the game focused on the receiving computer. Verify both landscape orientations and avoid using the home screen or private documents as a game target.

Record the device model, operating system, connection method, result and observed measurements. Keep private screen contents, pairing codes and signing credentials out of published logs.

The [file checksums](0.1.0-beta.1.sha256) identify the four beta artifacts delivered for this test. A fresh build may differ, especially if the signing identity changes.
