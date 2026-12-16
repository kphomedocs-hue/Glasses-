package com.parkarsite.g1.diagnostics;

public final class DiagnosticSanitizerSelfTest {
    public static void main(String[] args) {
        String raw = """
                Device: AIMB-G1
                Bluetooth address: **:**:**:**:EE:FF
                password=supersecret
                Serial Number: G1-123456
                Service: de5bf728-d711-4e47-af26-65e3012a5dc7
                """;
        String clean = DiagnosticSanitizer.sanitize(raw);

        absent(clean, "**:**:**:**:EE:FF", "partial Bluetooth address");
        absent(clean, "supersecret", "password");
        absent(clean, "G1-123456", "serial");
        present(clean, "Bluetooth address: <redacted>", "Bluetooth address redaction");
        present(clean, "de5bf728-d711-4e47-af26-65e3012a5dc7", "protocol UUID retained");

        for(String sensitive:new String[]{"\"SSID\": \"private network\"", "private.MP4",
                "private@example.invalid", "10.0.0.15", "02_44_00_00_12_99", "/storage/emulated/0/private",
                "a b/private.JPG", "'TOKEN'='private value'"}) {
            String masked=DiagnosticSanitizer.sanitize(sensitive);
            absent(masked,sensitive,"unmasked line");
            absent(masked,"private","partial value leaked");
        }

        System.out.println("PASS diagnostics sanitizer");
    }

    private static void absent(String value, String needle, String what) {
        if (value.contains(needle)) throw new AssertionError(what + " was not redacted");
    }

    private static void present(String value, String needle, String what) {
        if (!value.contains(needle)) throw new AssertionError(what + " missing");
    }
}
