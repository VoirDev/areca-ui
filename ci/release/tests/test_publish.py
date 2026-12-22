"""Tests `publish-github-packages` against a local HTTP server standing in for the registry."""

import contextlib
import hashlib
import http.server
import io
import pathlib
import tempfile
import threading
import time
import unittest

from scripts import load

script = load("publish-github-packages")


class FakeRegistry(http.server.ThreadingHTTPServer):
    """Serves what was PUT. `fail` maps a method and path to the statuses it answers with first."""

    daemon_threads = True

    def __init__(self):
        self.files, self.fail, self.puts = {}, {}, []
        self.delay = 0
        self.active = self.most_active = 0
        self.lock = threading.Lock()
        super().__init__(("127.0.0.1", 0), Handler)


class Handler(http.server.BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def answer(self, status, body=b""):
        self.send_response(status)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def handle_request(self, act):
        server, path = self.server, self.path[1:]
        body = self.rfile.read(int(self.headers.get("Content-Length") or 0))
        with server.lock:
            server.active += 1
            server.most_active = max(server.most_active, server.active)
        time.sleep(server.delay)
        with server.lock:
            server.active -= 1
            planned = server.fail.get((self.command, path))
            status = planned.pop(0) if planned else None
        if not self.headers.get("Authorization"):
            return self.answer(401)
        if status == "lost":  # The upload lands, but its answer does not arrive.
            server.files[path] = body
            self.close_connection = True
            return None
        if status:
            return self.answer(status, b"planned failure")
        return act(server, path, body)

    def do_GET(self):
        def act(server, path, _):
            if path in server.files:
                self.answer(200, server.files[path])
            else:
                self.answer(404)
        self.handle_request(act)

    def do_PUT(self):
        def act(server, path, body):
            if path in server.files:
                return self.answer(409)
            server.files[path] = body
            server.puts.append(path)
            return self.answer(201)
        self.handle_request(act)


class PublishTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.artifacts = pathlib.Path(directory.name)
        self.expected = {}
        for component in range(10):
            for suffix in ("pom", "jar", "module"):
                path = f"dev/voir/areca/c{component}/1.2.3/c{component}-1.2.3.{suffix}"
                self.expected[path] = f"{component} {suffix}".encode()
                file = self.artifacts / "maven" / path
                file.parent.mkdir(parents=True, exist_ok=True)
                file.write_bytes(self.expected[path])
        (self.artifacts / "VERSION").write_text("1.2.3\n")
        (self.artifacts / "SHA256SUMS").write_text(
            "".join(f"{hashlib.sha256(body).hexdigest()}  maven/{path}\n" for path, body in self.expected.items())
        )
        self.server = FakeRegistry()
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        self.addCleanup(self.server.server_close)
        self.addCleanup(self.server.shutdown)
        self.first = next(iter(self.expected))

    def publish(self, version="1.2.3"):
        url = f"http://127.0.0.1:{self.server.server_port}"
        registry = script.Registry(url, "actor", "token", retry_delay=0.01)
        with contextlib.redirect_stdout(io.StringIO()):
            return script.publish(self.artifacts, version, registry)

    def test_uploads_every_file_side_by_side(self):
        self.server.delay = 0.02
        self.assertEqual(self.publish(), (30, 0))
        self.assertEqual(self.server.files, self.expected)
        self.assertGreater(self.server.most_active, 1)
        self.assertLessEqual(self.server.most_active, script.PARALLEL_COMPONENTS)

    def test_rerun_completes_a_partial_upload(self):
        self.server.files = dict(list(self.expected.items())[:12])
        self.assertEqual(self.publish(), (18, 12))
        self.assertEqual(self.server.files, self.expected)

    def test_never_overwrites_different_content(self):
        self.server.files[self.first] = b"other"
        with self.assertRaisesRegex(script.PublishError, "different content"):
            self.publish()
        self.assertEqual(self.server.files[self.first], b"other")

    def test_retries_a_registry_failure(self):
        self.server.fail = {("GET", self.first): [503], ("PUT", self.first): [502, 429]}
        self.assertEqual(self.publish(), (30, 0))

    def test_an_upload_whose_answer_was_lost_is_not_sent_again(self):
        self.server.fail = {("PUT", self.first): ["lost"]}
        self.assertEqual(self.publish(), (29, 1))
        self.assertNotIn(self.first, self.server.puts)

    def test_gives_up_on_a_lasting_failure(self):
        self.server.fail = {("PUT", self.first): [500] * 50}
        with self.assertRaisesRegex(script.PublishError, "failed 5 times"):
            self.publish()

    def test_a_refusal_is_not_retried(self):
        self.server.fail = {("PUT", self.first): [403]}
        with self.assertRaisesRegex(script.PublishError, "HTTP 403: planned failure"):
            self.publish()

    def test_rejects_artifacts_that_changed(self):
        (self.artifacts / "maven" / self.first).write_bytes(b"changed")
        with self.assertRaisesRegex(script.PublishError, "kept checksum"):
            self.publish()
        self.assertEqual(self.server.files, {})

    def test_rejects_another_version_and_unlisted_files(self):
        with self.assertRaisesRegex(script.PublishError, "not 1.2.4"):
            self.publish("1.2.4")
        (self.artifacts / "maven/extra").write_bytes(b"")
        with self.assertRaisesRegex(script.PublishError, "30 files, but 31"):
            self.publish()


if __name__ == "__main__":
    unittest.main()
