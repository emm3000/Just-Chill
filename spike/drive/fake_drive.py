"""A pretend Drive for the debug build: python3 fake_drive.py, then curl localhost:8209/mode/<name>.

ok       answers at once
slow     takes the upload and answers 40 seconds later
revoked  answers 401 once, then goes back to ok
full     answers the 403 of an account with no space
broken   answers a read with half of the copy
"""
import json
import re
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

files = {}
mode = ["ok"]


class Drive(BaseHTTPRequestHandler):
    def answer(self, status, body=b""):
        self.send_response(status)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def refuse(self, status, reason, message):
        error = {"errors": [{"domain": "global", "reason": reason, "message": message}], "code": status, "message": message}
        self.answer(status, json.dumps({"error": error}).encode())

    def revoked(self):
        if mode[0] != "revoked":
            return False
        mode[0] = "ok"
        self.refuse(401, "authError", "Invalid Credentials")
        return True

    def do_POST(self):
        body = self.rfile.read(int(self.headers["Content-Length"]))
        if self.revoked():
            return
        if mode[0] == "full":
            self.refuse(403, "storageQuotaExceeded", "The user's Drive storage quota has been exceeded.")
            return
        if mode[0] == "slow":
            time.sleep(40)
        name = re.search(rb'"name":"([^"]+)"', body).group(1).decode()
        content = body.split(b"application/gzip\r\n\r\n", 1)[1].rsplit(b"\r\n--", 1)[0]
        files[str(len(files) + 1)] = (name, content)
        self.answer(200, b'{"id":"x"}')

    def do_GET(self):
        if self.path.startswith("/mode/"):
            mode[0] = self.path.split("/")[2]
            self.answer(200, mode[0].encode())
            return
        if self.revoked():
            return
        if "alt=media" in self.path:
            content = files[self.path.split("/")[4].split("?")[0]][1]
            self.answer(200, content[: len(content) // 2] if mode[0] == "broken" else content)
            return
        listed = [{"id": key, "name": name, "size": str(len(content))} for key, (name, content) in reversed(files.items())]
        self.answer(200, json.dumps({"files": listed}).encode())

    def do_DELETE(self):
        files.pop(self.path.split("/")[4])
        self.answer(204)


ThreadingHTTPServer(("127.0.0.1", 8209), Drive).serve_forever()
