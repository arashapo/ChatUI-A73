# ChatUI-A73

Native Jetpack Compose chat frontend for the AlphaCode Android/Termux GUI bridge.

## Persian typography

- Bundles Vazirmatn Regular, Medium, and Bold locally in the APK; no internet download is needed at runtime.
- Applies Vazirmatn as the app-wide Compose default font family.
- Includes the SIL Open Font License 1.1 at `app/src/main/assets/OFL-Vazirmatn.txt`.
- Font source: [Vazirmatn](https://github.com/rastikerdar/vazirmatn), version v33.003.

## Start AlphaCode from ChatUI-A73

The app can ask Termux to start the existing AlphaCode executable using Termux's official RUN_COMMAND interface. The user must tap the launch button and grant Termux command permission; this is not a hidden background launch.

One-time Termux setup:

1. In Termux, open the settings file:
   ```sh
   nano ~/.termux/termux.properties
   ```
2. Add this line, save, and exit:
   ```properties
   allow-external-apps=true
   ```
3. Reload settings:
   ```sh
   termux-reload-settings
   ```
4. In Android Settings, open **Apps → ChatUI-A73 → Permissions → Additional permissions** and allow **Run commands in Termux environment** (wording may vary).
5. If Android does not bring the terminal to the foreground automatically, open Termux from the notification. The optional **Display over other apps** permission for Termux can help with Android's background-activity restrictions.

The launcher expects the executable at:
`/data/data/com.termux/files/home/alphacode/alphacode`

It starts:
```sh
~/alphacode/alphacode gui --web
```
using the project directory entered in the app as its working directory. Keep Termux installed and do not move the AlphaCode executable from that path unless the app code is updated.

## Connection

- Default local bridge: `http://127.0.0.1:19731`.
- The app reads the per-launch token from `GET /config`; the token is not stored in the app or repository.
- Prompts are sent over AlphaCode's authenticated local WebSocket bridge.
- The app only accepts loopback bridge addresses (`127.0.0.1` / `localhost`).

## Important security and platform notes

- Termux's `allow-external-apps=true` setting permits authorized external apps with the RUN_COMMAND permission to execute commands in Termux. Grant that permission only to apps you trust.
- ChatUI-A73 exposes a fixed AlphaCode launch action; it does not provide a general shell-command editor.
- Android may require the user to tap the Termux notification to show the terminal session.
- The desktop AlphaCode installation is independent and is not modified.

## Build

GitHub Actions builds a debug APK and publishes it as the `ChatUI-A73-debug` artifact when the Android CI workflow succeeds.
