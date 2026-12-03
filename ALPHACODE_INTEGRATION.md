# AlphaCode Android integration

## Target

Keep the existing AlphaCode Rust engine installed and running in Termux on the Galaxy A73. The Android Compose app is intended to become its native chat client. The desktop installation is independent and must not be changed.

## Confirmed AlphaCode bridge

The AlphaCode source already contains a local GUI bridge:

- Start command documented by AlphaCode: `alphacode gui --web`.
- HTTP GUI host binds only to loopback, preferring ports `19731..19741`.
- `GET /config` returns the per-launch `wsToken`.
- WebSocket endpoint: `/ws?token=<wsToken>`.
- The token is regenerated at every launch. It must be fetched from the local `/config` endpoint; it must never be hard-coded or committed.
- The WebSocket protocol uses JSON messages. The existing official GUI sends `{"action":"subscribe"}`, `{"action":"prompt","request_id":"...","session_id":"...","prompt":"..."}`, and `{"action":"status","request_id":"...","session_id":"..."}`.

The official protocol implementation is in AlphaCode's `src/cli/gui/ui/src/services/bridge.ts` and `src/cli/gui/web.rs`.

## Android constraints

The Compose app and Termux are separate Android apps with separate sandboxes. A normal Android app cannot directly execute a binary stored in Termux's private app directory. Starting the engine from the UI therefore needs an explicit Termux integration (for example, Termux:RUN_COMMAND with its permission enabled), or the user must start the local GUI server in Termux first.

The app must not expose the AlphaCode bridge on the LAN. Keep it on loopback and preserve the per-launch token check. Do not store the token in source control.

## Implementation status

This document records the verified protocol and platform boundary. It is not a claim that the native Compose-to-AlphaCode adapter is complete. The remaining implementation must add:
1. A Termux launch/connection flow and clear disconnected state.
2. A native WebSocket client that obtains `wsToken` from `/config`.
3. Subscribe, prompt, status/streaming, cancel, model and input-response handling.
4. A real device build and end-to-end test on the Galaxy A73.

Until those steps pass, the chat UI must not display a simulated assistant answer as if it came from AlphaCode.
