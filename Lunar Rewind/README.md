# LunarRewind (Fabric 1.21.11)

A Fabric 1.21.11 client-side video rewind prototype.

## Features
- Rolling rewind of the last 15 seconds (3-60).
- Manual recording of any length, buffered on disk.
- MP4 export in the background, with a chat message when saved.
- Real-time playback speed even when the game lags.

## Limitations
- Video only: no game audio or microphone.
- Records the rendered picture, not the world, so there is no free replay camera.
- The encoder is pure Java, so exporting long or high-resolution videos takes a while.

## Build
1. Install JDK 21 and make sure JAVA_HOME points to it.
2. In this folder run `gradlew.bat build` (Windows) or `./gradlew build`.
3. Use `build/libs/lunarrewind-1.0.0.jar` (not the `-sources` jar).
4. Put it in your `mods` folder together with Fabric API.

## Controls
- F8: start/stop manual recording (stopping saves it).
- F9: save the recent rewind window.
- F10: enable/disable automatic rewind.

## Configuration
`config/lunarrewind.properties`, edited while Minecraft is closed:
- `autoRewind=true`
- `rewindSeconds=15` (3-60)
- `captureFps=10` (1-20)
- `maxHeight=720` (240-2160)

Videos are written to `<game directory>/LunarRewind/`.

## Target versions
- Minecraft: 1.21.11
- Yarn mappings: 1.21.11+build.6
- Fabric Loader: 0.18.6
- Fabric API: 0.141.3+1.21.11
- Java: 21
