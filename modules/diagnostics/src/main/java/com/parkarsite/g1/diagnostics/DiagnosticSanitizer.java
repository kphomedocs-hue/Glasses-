package com.parkarsite.g1.diagnostics;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure redaction helper for reports intended to leave the user's phone. */
public final class DiagnosticSanitizer {
    private static final Pattern MAC = Pattern.compile(
            "(?i)(?<![0-9a-f])(?:[0-9a-f]{2}[:_-]){5}[0-9a-f]{2}(?![0-9a-f])");
    private static final Pattern SECRET_FIELD = Pattern.compile(
            "(?i)\\b(password|passphrase|psk|token|secret|ssid|bssid|serial(?:[ _-]+number)?|bluetooth[ _-]+address)[\"']?[ \\t]*[:=][^\\r\\n]*");
    private static final Pattern PRIVATE_LINE = Pattern.compile(
            "(?im)^(?=[^\\r\\n]*(?:@|\\.(?:jpe?g|mp4|opus)\\b|/storage/|/data/user/|file:/|(?<!\\d)(?:\\d{1,3}\\.){3}\\d{1,3}(?!\\d)))[^\\r\\n]*");

    private DiagnosticSanitizer() {}

    public static String sanitize(String text) {
        if (text == null || text.isEmpty()) return text == null ? "" : text;
        String out = MAC.matcher(text).replaceAll("<masked-mac>");
        Matcher m = SECRET_FIELD.matcher(out);
        StringBuffer b = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(b, Matcher.quoteReplacement(m.group(1) + ": <redacted>"));
        }
        m.appendTail(b);
        return PRIVATE_LINE.matcher(b).replaceAll("<redacted>");
    }
}
