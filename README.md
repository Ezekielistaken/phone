# Phone Mod (Fabric, Minecraft 1.21.11)

**Status: Stage 1 source, not yet compiled or tested in game.**

## Build and install
1. With JDK 21: `./gradlew build` (Windows: `gradlew.bat build`).
   Or push this folder to GitHub and download the jar from the Actions tab.
2. Put `build/libs/phonemod-1.0.0.jar` (not a sources jar) and Fabric API in `.minecraft/mods`.
3. In a world, press Right Shift. Drag the phone by its top bar.

## Planned architecture (Stages 2-6)
- Client mod <-> own backend over TLS WebSocket; no Minecraft server packets.
- Login: the client joins a one-time server ID through Mojang's session service and the
  backend verifies it with `hasJoined`, so accounts are keyed by UUID. The access token
  never goes to our backend.
- Backend: one server process plus a database (SQLite for testing, PostgreSQL in production).
- Voice: Opus audio. WebRTC needs a native library per OS plus a TURN server (coturn).
- Character video: send pose, skin and equipment data and render it live on the receiver.
  Much lighter than video, but the surroundings are not shown.

## Limitations
- Webcam needs native libraries. The OS or launcher may block camera/microphone access.
- Cross-server features need the backend hosted somewhere public.
- While the phone is open the game keeps running, but the mouse and keys control the phone.

## Done (source written)
Keybind and rebinding, open/close animation, raised-arm pose (own view only), hand switch,
home screen, clock/date, battery icon, wallpapers, UI scale, dragging, saved settings.

## Remaining
- Stage 1: 3D phone model in the hand, first-person hand view
- Stage 2: contacts, friend requests, messages, groups, typing indicator, history
- Stage 3: backend, login, presence, reconnection, notifications, privacy and blocking
- Stage 4: voice calls, ringtone, device and volume settings, recent calls
- Stage 5: webcam and character video
- Stage 6: polish, optimisation, testing
