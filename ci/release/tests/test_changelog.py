"""Tests `changelog`."""

import unittest

from scripts import load

script = load("changelog")

CHANGELOG = """# Changelog

## Unreleased

### Added

- **`Chip`** (foundation): a chip. [Usage](ui/foundation/README.md#chips)

## 1.2.0 - 2026-11-27

- **`Table`**: see [the docs](https://example.com/a) and [below](#x).
"""


class ChangelogTest(unittest.TestCase):
    def test_release_dates_the_unreleased_changes(self):
        released = script.release(CHANGELOG, "1.3.0", "2026-12-10")
        self.assertIn("## Unreleased\n\n## 1.3.0 - 2026-12-10\n\n### Added\n\n- **`Chip`**", released)
        self.assertIn("#chips)\n\n## 1.2.0 - 2026-11-27\n", released)
        self.assertEqual(released.replace("## 1.3.0 - 2026-12-10\n\n", "", 1), CHANGELOG)

    def test_release_of_a_first_section(self):
        text = "# Changelog\n\n## Unreleased\n\n- A change.\n"
        self.assertEqual(
            script.release(text, "1.0.0", "2026-01-01"),
            "# Changelog\n\n## Unreleased\n\n## 1.0.0 - 2026-01-01\n\n- A change.\n",
        )

    def test_nothing_to_release(self):
        empty = script.release(CHANGELOG, "1.3.0", "2026-12-10")
        with self.assertRaisesRegex(script.ChangelogError, "nothing to release"):
            script.release(empty, "1.3.1", "2026-12-11")

    def test_a_version_is_released_once(self):
        with self.assertRaisesRegex(script.ChangelogError, "already has a section"):
            script.release(CHANGELOG, "1.2.0", "2026-12-10")

    def test_notes_link_to_the_released_files(self):
        released = script.release(CHANGELOG, "1.3.0", "2026-12-10")
        self.assertIn("[Usage](https://h/blob/v1.3.0/ui/foundation/README.md#chips)",
                      script.notes(released, "1.3.0", "", "https://h/blob/v1.3.0"))
        self.assertIn("(https://h/standalone/icons/README.md)",
                      script.notes("## 1.0.0 - d\n- [Usage](README.md)\n", "1.0.0", "standalone/icons", "https://h"))
        self.assertEqual("- **`Table`**: see [the docs](https://example.com/a) and [below](#x).",
                         script.notes(released, "1.2.0", "", "https://h"))

    def test_notes_of_an_unknown_version(self):
        with self.assertRaisesRegex(script.ChangelogError, "0 sections for 1.2"):
            script.notes(CHANGELOG, "1.2", "", "https://h")


if __name__ == "__main__":
    unittest.main()
