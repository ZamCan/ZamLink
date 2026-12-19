# ZamLink architecture

The Android app and the Java desktop program share the same Link, Lan, Secure and Keys classes. The interface ships inside both packages and uses local HTML, CSS and JavaScript. This supersedes the initial Flutter and Rust proposal.

## Device boundary

Android runs the bundled assets in a WebView. It blocks network loading, external navigation and file URLs. Its narrow bridge talks to the local Link instance. An optional input method only commits text when the paired keyboard is visible in an eligible editor. It skips password variations, locked screens and the app's own fields. The keyboard never reads the field. Android screen sharing uses a foreground service and the system capture dialog. A notification includes Disconnect. Screen lock ends the session. The Android Bluetooth HID Device path uses a chosen, bonded host and reports keyboard and relative pointer events independently of Wi-Fi.

Windows, Linux and macOS share a desktop JAR. The desktop runs its control interface on a random loopback port. The bootstrap token stays in the URL fragment until the tab moves it to session storage. Requests require a matching Host, Origin and token. The UI clears the fragment. Do not share the link or give browser extensions access. An AWT window offers an always-on-top disconnect button while receiving. Keyboard and mouse events use Java Robot, which requires desktop privileges. The application disables desktop injection and capture when Wayland or a headless environment is detected. The desktop process exits when the local UI stops checking in.

## Pairing

1. The user presses Receive. The device listens for one private IPv4 peer on TCP 42886 and sends UDP broadcast advertisements on port 42886 for up to two minutes. Discovery advertises a device label and port. Treat names and discovery results as untrusted. Manual address entry works independently.
2. The initiating device negotiates TLS 1.3. The server has a local self-signed EC identity from Android Keystore or JDK keytool. The desktop deletes the temporary PKCS12 after loading it. The client accepts a provisional self-signed certificate on this socket only. There is no public CA or automatic device trust.
3. Both endpoints send protocol version, a fresh 32-byte random value, display label, platform and supported input type. Both display 12 hex digits from SHA-256 of the encoded server certificate and the ordered random values. Compare all groups on the devices in person. The controller confirms first. The receiver then authorizes control. Before both confirmations the protocol rejects commands and content. A mismatched code must be rejected. This flow still needs independent security review.
4. The initiating device starts as controller. A switch request pauses input, releases held actions and requires the current controller to agree. Only then do both sides advance the role epoch, clear video and exchange roles. A declined request keeps the original roles. A timed-out request disconnects. Input, approval and video from a previous epoch cannot grant authority.

## Data and lifecycle

Each direction contains ordered packets with a type, role epoch, strictly increasing sequence number, payload length and bounded data. Commands are typed pointer actions, an allowlist of keyboard events or text. There is no remote shell command endpoint. Full desktop input can still operate applications with the signed-in person's rights. Use only trusted computers, people and networks.

A bounded queue protects control traffic. A single replaceable frame slot keeps the latest JPEG instead of building an unbounded video backlog. A frame already being written and a file in transit can still delay input because the stream is ordered. Quality controls change compression, capture intervals and desktop resolution. Android sets the capture size when a share starts or resizes. Only the receiving owner grants a screen request. Ends, switches and disconnects clear any cached frame. The peer could still record a shared display.

Text exchange uses explicit Send and Copy. A user chooses a file, sends up to 8 MiB and the recipient chooses whether to save it. There is one outstanding file in each direction. Network drops clear the in-memory session. Neither side can browse the other's storage. Files and notes are not scanned for malware.

Game Studio normalizes rotation-vector or gravity readings, with an accelerometer fallback. Android compensates for display rotation. The controls apply neutral calibration, smoothing, inversion and a dead zone. Input is mapped to keyboard presses or relative mouse movement. Buttons release on gesture cancellation, loss of focus, stale sensor readings, timeout, role change or disconnect. The engine does not install a virtual gamepad driver.

## Distribution

All runtime assets ship locally. There is no login, telemetry, external font fetch, relay or hosted backend. The mobile package uses Android system components. The desktop packages carry a Java runtime, so desktop downloads include its size. macOS currently uses the portable JAR with an existing desktop JDK.
