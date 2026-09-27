"""Stdlib tests for sync.py: run with  python -m unittest test_sync  (from this folder)."""

import http.client
import importlib
import json
import os
import shutil
import tempfile
import threading
import unittest
from http.server import ThreadingHTTPServer


def load_server(data_dir, min_app=""):
    os.environ["GROUP_TOKENS"] = "g1:secret"
    os.environ["DATA_DIR"] = data_dir
    os.environ["HISTORY_KEEP"] = "3"
    os.environ["MIN_APP_VERSION"] = min_app
    import sync
    return importlib.reload(sync)


class SyncServerTest(unittest.TestCase):
    def start(self, min_app=""):
        self.dir = tempfile.mkdtemp()
        self.sync = load_server(self.dir, min_app)
        self.httpd = ThreadingHTTPServer(("127.0.0.1", 0), self.sync.Handler)
        threading.Thread(target=self.httpd.serve_forever, daemon=True).start()
        self.port = self.httpd.server_address[1]

    def tearDown(self):
        self.httpd.shutdown()
        self.httpd.server_close()
        shutil.rmtree(self.dir, ignore_errors=True)

    def call(self, method, body=None, token="secret"):
        conn = http.client.HTTPConnection("127.0.0.1", self.port, timeout=5)
        headers = {"Authorization": "Bearer " + token, "X-Group": "g1", "Content-Type": "application/json"}
        conn.request(method, "/sync", body=json.dumps(body) if body is not None else None, headers=headers)
        resp = conn.getresponse()
        data = json.loads(resp.read() or b"{}")
        conn.close()
        return resp.status, data

    @staticmethod
    def blob(history, app="1.2"):
        return {"schema": 7, "appVersion": app, "history": history}

    def test_cas_write_then_stale_base_is_409(self):
        self.start()
        self.assertEqual(self.call("GET"), (200, {"version": 0, "blob": None}))
        status, data = self.call("POST", {"baseVersion": 0, "blob": self.blob([1])})
        self.assertEqual((status, data["version"]), (200, 1))
        status, data = self.call("POST", {"baseVersion": 0, "blob": self.blob([2])})
        self.assertEqual(status, 409)
        self.assertEqual(data["blob"]["history"], [1])

    def test_identical_blob_is_a_no_op(self):
        self.start()
        self.call("POST", {"baseVersion": 0, "blob": self.blob([1])})
        status, data = self.call("POST", {"baseVersion": 1, "blob": self.blob([1])})
        self.assertEqual((status, data["version"]), (200, 1))
        self.assertFalse(os.path.exists(os.path.join(self.dir, "g1.history", "v%012d.json" % 1)))

    def test_bad_token_is_401(self):
        self.start()
        self.assertEqual(self.call("GET", token="nope")[0], 401)

    def test_min_app_version_rejects_older_builds(self):
        self.start(min_app="1.2")
        self.assertEqual(self.call("POST", {"baseVersion": 0, "blob": self.blob([1], app="1.1")})[0], 426)
        self.assertEqual(self.call("POST", {"baseVersion": 0, "blob": self.blob([1], app="")})[0], 426)
        self.assertEqual(self.call("POST", {"baseVersion": 0, "blob": self.blob([1], app="1.10")})[0], 200)

    def test_unreadable_group_file_refuses_reads_and_writes(self):
        self.start()
        with open(os.path.join(self.dir, "g1.json"), "w", encoding="utf-8") as f:
            f.write("{not json")
        self.assertEqual(self.call("GET")[0], 503)
        self.assertEqual(self.call("POST", {"baseVersion": 0, "blob": self.blob([1])})[0], 503)
        with open(os.path.join(self.dir, "g1.json"), encoding="utf-8") as f:
            self.assertEqual(f.read(), "{not json")  # untouched


if __name__ == "__main__":
    unittest.main()
