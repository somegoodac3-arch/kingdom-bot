# RallyMax E.V. Anywhere — server foundation

This is the first backend slice for the hybrid design: OPPO A12 can host the local API, while a secured HTTPS tunnel or cloud relay can make the same API reachable remotely. Android clients are not connected yet.

## What is included

- Device enrollment with a shared one-time enrollment code and unique per-device bearer tokens.
- Device heartbeat and online/offline status (90-second heartbeat window).
- Reports and diagnostic event storage in SQLite.
- Approved task queue with a server-side task allowlist.
- Task result reporting and a basic update-manifest endpoint.

The server does **not** execute phone actions. Each Android client must implement its own allowlisted handlers and Android permissions. Screen capture and game taps still need the device's active screen and user-granted permissions.

## Run on OPPO A12 with Termux

Install Python in Termux, then from this directory:

```sh
python -m venv .venv
. .venv/bin/activate
pip install -r requirements.txt
export EV_ENROLLMENT_CODE='replace-with-a-long-random-enrollment-code'
export EV_ADMIN_TOKEN='replace-with-a-different-long-random-admin-token'
uvicorn server:app --host 127.0.0.1 --port 8765
```

For LAN testing only, change the host to `0.0.0.0` and keep the phone on a trusted Wi-Fi network. Do not forward port 8765 directly to the public internet. Remote access must use HTTPS through a properly authenticated tunnel or reverse proxy. Keep the Termux process alive with Android's battery/background settings; Android may still stop it.

## Enroll devices

Send `POST /v1/devices/register` with JSON containing `device_id`, `name`, `role`, and `enrollment_code`. The response contains a unique `device_token`; save it securely because it is returned only once. Use that token as `Authorization: Bearer DEVICE_TOKEN` for all device endpoints.

## Admin task queue

Use `Authorization: Bearer EV_ADMIN_TOKEN` with `POST /v1/tasks`. A task must target a registered device, use an allowlisted task type, and set `approved: true`. Sensitive or destructive actions are deliberately not in the allowlist.

## API

- `GET /health`
- `POST /v1/devices/register`
- `POST /v1/heartbeat`
- `GET /v1/devices`
- `POST /v1/reports` and `GET /v1/reports`
- `POST /v1/tasks`, `GET /v1/tasks`, `POST /v1/tasks/{id}/result`
- `GET /v1/updates`

This is a foundation, not a finished remote-control system or an APK. The next implementation slice is the Android device client and the tablet dashboard integration.
