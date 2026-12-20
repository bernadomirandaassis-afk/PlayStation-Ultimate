package com.virtualapplications.play;

import android.content.ContentResolver;
import android.net.Uri;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Lightweight in-app file check. This is NOT a full antivirus engine:
 * it detects the standard EICAR test signature in files being indexed.
 */
public final class BasicVirusScanner {
    public enum Result { CLEAN, DETECTED, ERROR }

    private static final byte[] SIGNATURE =
        "X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!$H+H*"
            .getBytes(StandardCharsets.US_ASCII);
    private static final int[] PREFIX = buildPrefixTable();

    private BasicVirusScanner() {}

    public static Result scan(ContentResolver resolver, Uri uri) {
        if (resolver == null || uri == null) return Result.ERROR;

        int matched = 0;
        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null) return Result.ERROR;

            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                for (int i = 0; i < count; i++) {
                    byte value = buffer[i];
                    while (matched > 0 && value != SIGNATURE[matched]) {
                        matched = PREFIX[matched - 1];
                    }
                    if (value == SIGNATURE[matched]) {
                        matched++;
                        if (matched == SIGNATURE.length) return Result.DETECTED;
                    }
                }
            }
            return Result.CLEAN;
        } catch (IOException | SecurityException exception) {
            return Result.ERROR;
        }
    }

    private static int[] buildPrefixTable() {
        int[] prefix = new int[SIGNATURE.length];
        int matched = 0;
        for (int i = 1; i < SIGNATURE.length; i++) {
            while (matched > 0 && SIGNATURE[i] != SIGNATURE[matched]) {
                matched = prefix[matched - 1];
            }
            if (SIGNATURE[i] == SIGNATURE[matched]) matched++;
            prefix[i] = matched;
        }
        return prefix;
    }
}
