"""Tests `prune-packages` against a local HTTP server standing in for the GitHub API."""

import contextlib
import http.server
import io
import json
import threading
import unittest
import urllib.parse

from scripts import load

script = load("prune-packages")


class FakeApi(http.server.BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def answer(self, status, body=b""):
        self.send_response(status)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        url = urllib.parse.urlsplit(self.path)
        query = urllib.parse.parse_qs(url.query)
        versions = self.server.packages.get(url.path.split("/")[-2])
        if versions is None:
            return self.answer(404)
        size, page = int(query["per_page"][0]), int(query["page"][0])
        items = [{"name": name, "id": number} for name, number in versions.items()]
        return self.answer(200, json.dumps(items[(page - 1) * size:page * size]).encode())

    def do_DELETE(self):
        *_, package, _, number = self.path.split("/")
        if package in self.server.locked:
            return self.answer(403)
        versions = self.server.packages[package]
        del versions[next(name for name, known in versions.items() if known == int(number))]
        return self.answer(204)


class ReplacedTest(unittest.TestCase):
    def test_the_last_patch_of_each_minor_stays(self):
        self.assertEqual(script.replaced(["1.0.1", "1.0.2"], ["1.0.2"]), ["1.0.1"])
        self.assertEqual(script.replaced(["1.0.2", "1.1.0", "1.1.1"], ["1.1.1"]), ["1.1.0"])

    def test_patches_compare_as_numbers(self):
        self.assertEqual(script.replaced(["1.0.9", "1.0.10", "1.0.11"], ["1.0.10"]), ["1.0.9"])

    def test_nothing_else_is_replaced(self):
        published = ["1.4.0-SNAPSHOT", "0.4.0", "1.3.0", "1.4.1", "1.4.2", "1.40.0", "2.4.0"]
        self.assertEqual(script.replaced(published, ["1.4.1"]), [])

    def test_an_unpublished_release_replaces_nothing(self):
        self.assertEqual(script.replaced(["1.4.0"], ["1.4.1"]), [])

    def test_several_releases(self):
        published = ["1.0.2", "1.0.3", "1.0.4", "1.1.0", "1.2.0", "1.3.0", "1.3.1"]
        self.assertEqual(
            script.replaced(published, ["1.0.4", "1.1.0", "1.2.0", "1.3.1"]), ["1.0.2", "1.0.3", "1.3.0"]
        )


class PruneTest(unittest.TestCase):
    def setUp(self):
        self.server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), FakeApi)
        self.server.locked = set()
        self.server.packages = {
            name: {"1.3.1": 1, "1.4.0": 2, "1.4.1": 3} for name in ("a.icons", "a.icons-jvm", "a.other")
        }
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        self.addCleanup(self.server.server_close)
        self.addCleanup(self.server.shutdown)

    def prune(self, names, released, dry_run=False):
        packages = script.Packages("org", "token", f"http://127.0.0.1:{self.server.server_port}")
        self.output = io.StringIO()
        with contextlib.redirect_stdout(self.output):
            return script.prune(packages, names, released, dry_run)

    def left(self, name):
        return list(self.server.packages[name])

    def test_deletes_in_the_named_packages_only(self):
        self.assertEqual(self.prune(["a.icons", "a.icons-jvm"], ["1.4.1"]), [])
        self.assertEqual(self.left("a.icons"), ["1.3.1", "1.4.1"])
        self.assertEqual(self.left("a.icons-jvm"), ["1.3.1", "1.4.1"])
        self.assertEqual(self.left("a.other"), ["1.3.1", "1.4.0", "1.4.1"])

    def test_a_dry_run_deletes_nothing(self):
        self.assertEqual(self.prune(["a.icons"], ["1.4.1"], dry_run=True), [])
        self.assertEqual(self.left("a.icons"), ["1.3.1", "1.4.0", "1.4.1"])
        self.assertIn("Would delete a.icons:1.4.0", self.output.getvalue())

    def test_a_refusal_is_reported_and_the_rest_goes_on(self):
        self.server.locked = {"a.icons"}
        failures = self.prune(["a.icons", "a.missing", "a.icons-jvm"], ["1.4.1"])
        self.assertEqual(len(failures), 2)
        self.assertIn("a.icons:1.4.0 cannot be deleted: HTTP Error 403", failures[0])
        self.assertEqual(self.left("a.icons-jvm"), ["1.3.1", "1.4.1"])

    def test_reads_every_page(self):
        self.server.packages["a.icons"] = {f"1.4.{patch}": patch + 1 for patch in range(250)}
        self.assertEqual(self.prune(["a.icons"], ["1.4.249"]), [])
        self.assertEqual(self.left("a.icons"), ["1.4.249"])


if __name__ == "__main__":
    unittest.main()
