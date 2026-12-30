# Play in Kodi

Finds playlists, video files and subtitles on web pages and plays them on a [Kodi](https://kodi.tv) device in your local network.

There are two versions:

- **Userscript** for iPhone and desktop browsers
- **Android app**: a small browser with a "play in Kodi" button

## Userscript

Works in Safari on iPhone and in desktop browsers with [Tampermonkey](https://www.tampermonkey.net).

### Install

1. Install Tampermonkey. On iPhone, turn it on in Safari's extension settings and allow it on **all websites**, otherwise it can't see embedded players.
2. Open **[play-in-kodi.user.js](https://raw.githubusercontent.com/Untiy16/PlayInKodi/main/userscript/play-in-kodi.user.js)** and confirm the installation. If Tampermonkey doesn't offer to install it, paste the code into a new script.

### Use

1. Open a page with a video and press play. A green **▶ Kodi** button appears when a video is found.
2. On the first tap, enter your Kodi devices, one per line:

   ```
   192.168.1.10:8080 Living room
   192.168.1.11:8080 Bedroom
   ```

3. Tap **Test** to check the connection, then **Save**.
4. Tap **▶ Kodi** again. If there are several videos, subtitles or devices, choose which to use.

To change the devices later, use **Kodi devices** in the Tampermonkey menu.

**No button?** Set `DEBUG` to `true` in the script. A grey **K** button then shows what the script sees on the page.

## Android app

Requires Android 9 or newer. Open the project in Android Studio, then build and install it on your device.

Add your Kodi devices in **Preferences → Kodi API URL**, in the same format as above. The app also has bookmarks, browsing history, a desktop mode and an option to ignore direct video files.

## Kodi setup

In Kodi, go to **Settings → Services → Control** and turn on **Allow remote control via HTTP**. The port shown there is the one to use in the device address.

Password-protected Kodi servers are not supported, so only use this on a network you trust.

## Supported files

| Type | Extensions |
|---|---|
| Playlists | `m3u`, `m3u8` |
| Videos | `mp4`, `mov`, `avi`, `wmv`, `mkv`, `webm`, `flv` |
| Subtitles | `vtt`, `srt`, `ass` |

Protected (DRM) streams and videos that need a login or special request headers may not play in Kodi.
