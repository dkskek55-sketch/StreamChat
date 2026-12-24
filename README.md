# StreamChat for Ornithe

A client-side Minecraft 1.8.9 Ornithe mod that combines TikTok LIVE, Twitch
IRC, and YouTube Live Chat in a draggable glass-style HUD.

## Build

Use JDK 25 and run:

```sh
./gradlew build
```

The remapped mod jar is written to `build/libs/`. GitHub Actions builds the jar
and publishes it as the `streamchat-jar` workflow artifact.

## Use

- Press **I** to open StreamChat settings. Enter a channel or URL and use the
  platform button to connect or disconnect.
- Use `/streamchat tt <handle-or-url>`, `/streamchat tw <channel-or-url>`,
  `/streamchat yt <video-url>`, or `/streamchat toggle` to show/hide the HUD.
- Drag the HUD while the settings screen is open. Use the HUD controls to set
  message count, fade time, scale, color, background opacity, and glass highlight.
- All network connections run away from the render thread. Messages are kept
  in a bounded thread-safe queue and drawn by the client.

TikTok LIVE uses TikTokLiveJava. Twitch uses anonymous IRC over WebSocket.
YouTube Live Chat uses YouTube's undocumented Innertube endpoint; Google can
change or restrict it at any time.

### OneConfig limitation

OneConfig's published Minecraft 1.8.9 artifact is the Fabric build
(`oneconfig-1.8.fabric`); there is no published 1.8.9 Fabric/Ornithe artifact.
Ornithe is a Fabric-loader ecosystem, so loading the Fabric OneConfig artifact
or extending its `BasicHud` is not a compatible option. This project therefore
provides the requested settings and movable HUD natively for Ornithe rather
than shipping a jar that cannot load. The `I` key and client commands provide
the same controls without OneConfig. The liquid-glass panel is drawn with the
Minecraft 1.8.9 OpenGL renderer rather than OneConfig's `NanoVGHelper`.

Minecraft 1.8.9 itself is an old Java target. The project is built by JDK 25,
while mod source is emitted as Java 8 bytecode; TikTokLiveJava currently uses
Java 16 bytecode, so the shaded TikTok integration requires a Java 16+ runtime.

## Configuration

Settings are stored in `config/streamchat.properties`. Connections are not
automatically started on launch; this avoids unexpected network activity.
