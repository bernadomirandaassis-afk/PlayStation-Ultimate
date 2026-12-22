package com.virtualapplications.play;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Strict comparison for the pinned SHA-256 of the official release certificate. */
final class ReleaseSignerPolicy {
    private ReleaseSignerPolicy() {}

    static boolean matches(String expected, String actual) {
        if (expected == null || actual == null) return false;
        String normalized = expected.trim().toLowerCase(Locale.ROOT);
        String observed = actual.trim().toLowerCase(Locale.ROOT);
        if (!isSha256(normalized) || !isSha256(observed)) return false;
        return MessageDigest.isEqual(
            normalized.getBytes(StandardCharsets.US_ASCII),
            observed.getBytes(StandardCharsets.US_ASCII));
    }

    private static boolean isSha256(String value) {
        if (value.length() != 64) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) return false;
        }
        return true;
    }
}
