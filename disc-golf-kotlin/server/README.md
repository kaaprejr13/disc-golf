# Disc Golf sync server

A ~200-line, **stdlib-only** Python server that lets a few friends sync the Disc Golf app
across their phones. It stores one canonical backup blob per group and does nothing but
authenticate and a version **compare-and-set** — all the actual merging happens on the
phones. Runs as an official `python:3.12-slim` container with this file bind-mounted, so
there's **no image to build**.

## What it does

- `GET /sync` → returns `{version, blob}` for your group.
- `POST /sync` with `{baseVersion, blob}` → if `baseVersion` matches the stored version it
  writes atomically and bumps the version; otherwise returns `409` with the current state
  (the app then re-merges and retries). The server never merges.
- `GET /health` → `ok` (for TrueNAS health checks).

Every request needs two headers: `Authorization: Bearer <token>` and `X-Group: <groupId>`.

## Data layout (under `DATA_DIR`)

```
<groupId>.json            { "version": N, "blob": <BackupData> }   ← canonical state
<groupId>.history/        v000000000001.json, …                    ← last 10 pre-write copies (undo)
<groupId>.json.lock       advisory lock file
```

Back up by including `DATA_DIR` in your existing TrueNAS periodic snapshot/replication task.
You can also fix data by hand: stop nothing, edit `<groupId>.json` (bump `version` by 1), save.

## Configuration (env vars)

| Var | Default | Notes |
|-----|---------|-------|
| `GROUP_TOKENS` | — (required) | `groupId:token` pairs, comma-separated. Pick a long random token. |
| `DATA_DIR` | `./data` | Where group files live. Mount this to a host path on TrueNAS. |
| `PORT` | `8090` | Listen port inside the container. |
| `MAX_BODY_BYTES` | `5000000` | Reject larger uploads. |
| `HISTORY_KEEP` | `10` | Pre-write snapshots to retain per group. |
| `MIN_APP_VERSION` | unset | Reject pushes from older app builds (e.g. `1.2`) with HTTP 426. See `RELEASE.md`. |

Each request logs one line (method, group, status, app version, data version; never the token). An unchanged push does not bump the version. An unreadable group file now returns 503 instead of being treated as empty; restore from `<groupId>.history/`. Tests: `python -m unittest test_sync`.

## Deploy on TrueNAS SCALE (Custom App)

1. On the host create a dataset/dir, e.g. `/mnt/tank/apps/discgolf-sync/` with `app/` and
   `data/` subfolders. Put `sync.py` in `app/`. Make `data/` writable by the apps user
   (e.g. `chown 568:568 data`).
2. **Apps → Discover Apps → Custom App** (or *Install via YAML*). Set:
   - **Image**: `python` repository, tag `3.12-slim`.
   - **Command / Args**: `python` `/app/sync.py`.
   - **Host Path Volumes**: `…/discgolf-sync/app` → `/app` (read-only);
     `…/discgolf-sync/data` → `/data` (read-write).
   - **Environment**: `GROUP_TOKENS=ljubljana:<long-random-token>`, `DATA_DIR=/data`,
     `PORT=8090`.
   - **Port**: publish container `8090` (e.g. node port `30090`).
   - **Resources**: 0.25 CPU / 128Mi is plenty.
3. Make sure Tailscale is running on the TrueNAS so phones reach it privately. The app's
   server URL becomes the box's MagicDNS name, e.g. `http://truenas.<tailnet>.ts.net:30090`.

### docker-compose (Dockge / Portainer / local)

```yaml
services:
  discgolf-sync:
    image: python:3.12-slim
    command: ["python", "/app/sync.py"]
    environment:
      GROUP_TOKENS: "ljubljana:CHANGE-ME-long-random"
      DATA_DIR: "/data"
      PORT: "8090"
    volumes:
      - ./app:/app:ro
      - ./data:/data
    ports:
      - "30090:8090"
    restart: unless-stopped
```

## Smoke test

```bash
TOK=CHANGE-ME-long-random
BASE=http://localhost:30090
curl -s -H "Authorization: Bearer $TOK" -H "X-Group: ljubljana" $BASE/sync
# -> {"version": 0, "blob": null}

curl -s -X POST -H "Authorization: Bearer $TOK" -H "X-Group: ljubljana" \
  -d '{"baseVersion":0,"blob":{"schema":6,"players":["Ann"]}}' $BASE/sync
# -> {"ok": true, "version": 1, "blob": {...}}

curl -s -X POST -H "Authorization: Bearer $TOK" -H "X-Group: ljubljana" \
  -d '{"baseVersion":0,"blob":{"schema":6}}' $BASE/sync
# -> 409 {"ok": false, "version": 1, "blob": {...}}   (stale baseVersion)
```
