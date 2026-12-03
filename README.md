# ChatUI-A73

Native Jetpack Compose chat frontend for the AlphaCode Android/Termux GUI bridge.

## Persian typography

- Bundles Vazirmatn Regular, Medium, and Bold locally in the APK; no internet download is needed at runtime.
- Applies Vazirmatn as the app-wide Compose default font family.
- Includes the SIL Open Font License 1.1 at `app/src/main/res/font/OFL-Vazirmatn.txt`.
- Font source: [Vazirmatn](https://github.com/rastikerdar/vazirmatn), version v33.003.

## Current integration

- Native Compose chat screen (not an echo/demo response).
- Authenticated connection to AlphaCode's local HTTP/WebSocket GUI bridge.
- Reads the per-launch token from `GET /config`; the token is not stored in the app or repository.
- Sends prompts and polls the AlphaCode companion session for live replies.
- The app only accepts loopback bridge addresses (`127.0.0.1` / `localhost`).

## Run on the Galaxy A73

1. Start AlphaCode in Termux:
   ```sh
   alphacode gui --web
   ```
2. Keep the Termux process running. The GUI server must be listening on the phone's loopback interface (default port 19731).
3. Open ChatUI-A73 and keep the server address as `http://127.0.0.1:19731`.
4. Enter an existing project directory visible to Termux, for example `/data/data/com.termux/files/home/projects`. Use a real project folder, not the Termux home directory itself.
5. Tap **اتصال به AlphaCode** and send a prompt.

If AlphaCode chooses a different port, update the server address in the app. If the project path does not exist, create/select a valid folder first.

## Important platform boundary

Android apps are sandboxed separately. This app connects to the AlphaCode GUI server; it does not install or launch the Termux binary by itself. Start AlphaCode in Termux before connecting. The desktop AlphaCode installation is independent and is not modified.

## Build

GitHub Actions builds a debug APK and publishes it as the `ChatUI-A73-debug` artifact when the Android CI workflow succeeds.
