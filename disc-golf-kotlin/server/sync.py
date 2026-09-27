#!/usr/bin/env python3
"""
Tiny multi-device sync server for the Disc Golf app.

It stores ONE canonical BackupData blob per group and does nothing but auth + a version
compare-and-set (CAS). ALL merge logic lives in the Android client; this server only
serializes concurrent writes so two phones can never clobber each other. Because the
client merge is commutative + idempotent, the CAS-retry loop always converges.

Stdlib only (no pip dependencies). Designed to run inside the official `python:3.12-slim`
image with this file and a data directory bind-mounted:  python /app/sync.py

Endpoints (all require  Authorization: Bearer <token>  and  X-Group: <groupId>):
  GET  /sync    -> 200 {"version": <int>, "blob": <obj|null>}
  POST /sync     body {"baseVersion": <int>, "blob": <obj>}
                -> 200 {"ok": true,  "version": <int>, "blob": <obj>}   on CAS success
                -> 409 {"ok": false, "version": <int>, "blob": <obj>}   if baseVersion is stale
  GET  /health  -> 200 "ok"   (no auth; for TrueNAS liveness checks)

Environment:
  GROUP_TOKENS    "group1:token1,group2:token2"   (required, >=1 entry)
  DATA_DIR        directory for the group files     (default ./data)
  PORT            listen port                        (default 8090)
  MAX_BODY_BYTES  reject larger POST bodies          (default 5000000)
  HISTORY_KEEP    pre-write snapshots to retain      (default 10)
"""

import hmac
import json
import os
import sys
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

# flock guards across processes/replicas; the per-group threading lock already serializes
# within this single process. fcntl is Unix-only, so degrade to a no-op elsewhere (Windows
# dev boxes) where the in-process lock is sufficient for a single container.
try:
    import fcntl

    def _flock_ex(f):
        fcntl.flock(f, fcntl.LOCK_EX)

    def _flock_un(f):
        fcntl.flock(f, fcntl.LOCK_UN)
except ImportError:  # pragma: no cover
    def _flock_ex(f):
        pass

    def _flock_un(f):
        pass


DATA_DIR = os.environ.get("DATA_DIR", "./data")
PORT = int(os.environ.get("PORT", "8090"))
MAX_BODY_BYTES = int(os.environ.get("MAX_BODY_BYTES", "5000000"))
HISTORY_KEEP = int(os.environ.get("HISTORY_KEEP", "10"))


def _parse_tokens(raw):
    out = {}
    for pair in raw.split(","):
        pair = pair.strip()
        if not pair:
            continue
        if ":" not in pair:
            raise ValueError("GROUP_TOKENS entries must be 'group:token'")
        gid, tok = pair.split(":", 1)
        out[gid.strip()] = tok.strip()
    return out


GROUP_TOKENS = _parse_tokens(os.environ.get("GROUP_TOKENS", ""))

# One lock per group id; _locks_guard protects the dict itself.
_locks_guard = threading.Lock()
_locks = {}


def _group_lock(gid):
    with _locks_guard:
        lk = _locks.get(gid)
        if lk is None:
            lk = threading.Lock()
            _locks[gid] = lk
        return lk


def _safe_group(gid):
    # group ids become filenames — allow a conservative charset only.
    return bool(gid) and gid not in (".", "..") and all(c.isalnum() or c in "-_." for c in gid)


def _group_path(gid):
    return os.path.join(DATA_DIR, gid + ".json")


def _read_group(gid):
    path = _group_path(gid)
    if not os.path.exists(path):
        return {"version": 0, "blob": None}
    try:
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        # Unreadable/corrupt file: treat as empty rather than wedging the group.
        return {"version": 0, "blob": None}


def _valid_blob(blob):
    # The server is schema-agnostic; it only sanity-checks that this looks like a real
    # BackupData object (an int schema >= 1) so random junk can't overwrite a group.
    return isinstance(blob, dict) and isinstance(blob.get("schema"), int) and blob["schema"] >= 1


def _snapshot(gid, prev_version):
    """Copy the current group file into <gid>.history/ before overwriting it."""
    path = _group_path(gid)
    if not os.path.exists(path):
        return
    hist_dir = os.path.join(DATA_DIR, gid + ".history")
    try:
        os.makedirs(hist_dir, exist_ok=True)
        # zero-pad so lexicographic sort == numeric order for pruning
        dst = os.path.join(hist_dir, "v%012d.json" % int(prev_version))
        with open(path, "r", encoding="utf-8") as src, open(dst, "w", encoding="utf-8") as out:
            out.write(src.read())
        snaps = sorted(os.listdir(hist_dir))
        for old in snaps[:-HISTORY_KEEP] if HISTORY_KEEP > 0 else snaps:
            try:
                os.remove(os.path.join(hist_dir, old))
            except OSError:
                pass
    except Exception:
        # snapshots are best-effort; never block a write on them
        pass


def _write_group(gid, state, prev_version):
    os.makedirs(DATA_DIR, exist_ok=True)
    _snapshot(gid, prev_version)
    path = _group_path(gid)
    tmp = path + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(state, f, separators=(",", ":"))
        f.flush()
        os.fsync(f.fileno())
    os.replace(tmp, path)


def _const_eq(a, b):
    return hmac.compare_digest(a or "", b or "")


class Handler(BaseHTTPRequestHandler):
    server_version = "DiscGolfSync/1.0"
    protocol_version = "HTTP/1.1"

    def _send(self, code, obj=None, text=None):
        body = (text if text is not None else json.dumps(obj or {})).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "text/plain" if text is not None else "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _auth(self):
        gid = self.headers.get("X-Group", "")
        auth = self.headers.get("Authorization", "")
        token = auth[7:] if auth.startswith("Bearer ") else ""
        if not _safe_group(gid):
            self._send(400, {"error": "bad group"})
            return None
        expected = GROUP_TOKENS.get(gid)
        if expected is None or not _const_eq(token, expected):
            self._send(401, {"error": "unauthorized"})
            return None
        return gid

    def do_GET(self):
        if self.path == "/health":
            self._send(200, text="ok")
            return
        if self.path != "/sync":
            self._send(404, {"error": "not found"})
            return
        gid = self._auth()
        if gid is None:
            return
        with _group_lock(gid):
            state = _read_group(gid)
        self._send(200, {"version": state.get("version", 0), "blob": state.get("blob")})

    def do_POST(self):
        if self.path != "/sync":
            self._send(404, {"error": "not found"})
            return
        gid = self._auth()
        if gid is None:
            return
        try:
            length = int(self.headers.get("Content-Length", "0") or "0")
        except ValueError:
            length = 0
        if length <= 0 or length > MAX_BODY_BYTES:
            self._send(413, {"error": "bad size"})
            return
        raw = self.rfile.read(length)
        try:
            payload = json.loads(raw)
            base_version = int(payload["baseVersion"])
            blob = payload["blob"]
        except Exception:
            self._send(400, {"error": "bad body"})
            return
        if not _valid_blob(blob):
            self._send(400, {"error": "bad blob"})
            return

        with _group_lock(gid):
            os.makedirs(DATA_DIR, exist_ok=True)
            lock_path = _group_path(gid) + ".lock"
            with open(lock_path, "w") as lf:
                _flock_ex(lf)
                try:
                    state = _read_group(gid)
                    cur = state.get("version", 0)
                    if base_version != cur:
                        # Someone else wrote first — client re-GETs, re-merges, retries.
                        self._send(409, {"ok": False, "version": cur, "blob": state.get("blob")})
                        return
                    new_state = {"version": cur + 1, "blob": blob}
                    _write_group(gid, new_state, cur)
                    self._send(200, {"ok": True, "version": new_state["version"], "blob": blob})
                finally:
                    _flock_un(lf)

    def log_message(self, *args):
        pass  # keep stdout quiet


def main():
    if not GROUP_TOKENS:
        sys.stderr.write("FATAL: set GROUP_TOKENS=\"group:token[,group2:token2]\"\n")
        sys.exit(2)
    os.makedirs(DATA_DIR, exist_ok=True)
    server = ThreadingHTTPServer(("0.0.0.0", PORT), Handler)
    sys.stdout.write(
        "Disc Golf sync server on :%d  data=%s  groups=%s\n"
        % (PORT, os.path.abspath(DATA_DIR), ",".join(sorted(GROUP_TOKENS)))
    )
    sys.stdout.flush()
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        server.shutdown()


if __name__ == "__main__":
    main()
