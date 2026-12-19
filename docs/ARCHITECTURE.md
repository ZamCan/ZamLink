# ZamLink
Universal offline-first device connectivity by ZamCan Nexus.

## Architecture
Flutter adaptive UI; Rust shared protocol and session core; native Android and Windows adapters first, Linux/macOS/iOS subject to platform capability. One installation supports both roles. Discovery via mDNS with QR/manual fallback; authenticated encrypted transport using established TLS libraries, explicit peer verification and ephemeral sessions. No mandatory cloud or accounts.

## Role switching
The initiator requests controller status; the receiving device explicitly approves. Exactly one controller per session. Reversal requires approval from the device that will become controlled. The session authority atomically increments an epoch, releases held keys/buttons, revokes old input authority and grants new authority. Reject stale epochs, replayed events and unauthorized capabilities. Disconnect revokes all permissions. Native OS consent remains mandatory.

## Engines
Discovery, transport, security, session, role switching, input, screen streaming, clipboard, file transfer, media, presentation, gamepad, adaptive quality, platform adapters and guard.

## UX
Home, Discover, Devices, Settings; session dashboard with role indicator, switch, emergency stop, touchpad, keyboard, screen, files and utilities. Dark/light themes, accessible adaptive layouts.

## Release gates
Unit and integration tests, encrypted pairing, negative authorization tests, physical Android/Windows input and screen tests, reconnect and role reversal tests, performance measurements, signed builds. No unsupported feature may be represented as working. All core features free. No remote internet access by default.
