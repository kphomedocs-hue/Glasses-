"""Offline negative cases for the discovery report checker."""
import unittest
from validate_g1_report import EXPECTED, analyze, sanitize


class ReportTest(unittest.TestCase):
    def test_private_data(self):
        for raw in ('"SSID": "private network"', '02_44_00_00_12_99', '10.0.0.1',
                    'private@example.invalid', 'private.MP4', 'file:/private',
                    'path with spaces/private.JPG', "'token'='private value'"):
            with self.subTest(raw=raw):
                clean, findings = sanitize(raw)
                self.assertTrue(findings)
                self.assertNotIn(raw, clean)
                self.assertNotIn('private', clean)

    def test_complete_uuid_required(self):
        for key, value in EXPECTED.items():
            self.assertTrue(analyze(sanitize(value.upper())[0])["expected"][key])
            self.assertFalse(analyze(value + "0")["expected"][key])


if __name__ == "__main__":
    unittest.main()
