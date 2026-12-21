package com.virtualapplications.play;

import android.content.ContentResolver;
import android.net.Uri;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/**
 * Streaming inspection for imported game images.
 * EICAR is a test signature only; this is not a complete antivirus engine.
 */
public final class BasicVirusScanner {
    private static final String TAG = "UltimateFileScanner";
    private static final long MAX_SCAN_BYTES = 64L * 1024L * 1024L * 1024L;
    private static final byte[] EICAR =
        "X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!$H+H*"
            .getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    private static final int[] PREFIX = buildPrefixTable();

    public enum Result { CLEAN, DETECTED, ERROR, TOO_LARGE, EMPTY }

    public static final class ScanReport {
        public final Result result;
        public final long bytesScanned;
        public final String sha256;
        private ScanReport(Result result, long bytesScanned, String sha256) {
            this.result = result;
            this.bytesScanned = bytesScanned;
            this.sha256 = sha256;
        }
    }

    private BasicVirusScanner() {}

    public static Result scan(ContentResolver resolver, Uri uri) {
        return scanDetailed(resolver, uri).result;
    }

    /** Streams large files; read errors and oversized inputs are never clean. */
    public static ScanReport scanDetailed(ContentResolver resolver, Uri uri) {
        if (resolver == null || uri == null) return new ScanReport(Result.ERROR, 0L, null);
        long total = 0L;
        int matched = 0;
        boolean threatDetected = false;
        final MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException error) {
            return new ScanReport(Result.ERROR, 0L, null);
        }

        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null) return new ScanReport(Result.ERROR, 0L, null);
            byte[] buffer = new byte[64 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                // Some custom/provider streams may make no progress on a bulk read.
                // Fall back to a single-byte read so the scanner cannot spin forever.
                if (count == 0) {
                    int single = input.read();
                    if (single == -1) break;
                    buffer[0] = (byte) single;
                    count = 1;
                }
                total += count;
                if (total > MAX_SCAN_BYTES) return new ScanReport(Result.TOO_LARGE, total, null);
                digest.update(buffer, 0, count);
                for (int i = 0; i < count; i++) {
                    byte value = buffer[i];
                    while (matched > 0 && value != EICAR[matched]) matched = PREFIX[matched - 1];
                    if (value == EICAR[matched] && ++matched == EICAR.length) {
                        threatDetected = true;
                        matched = PREFIX[matched - 1];
                    }
                }
            }
            if (total == 0L) {
                Log.w(TAG, "Arquivo vazio: não pode ser validado como imagem de jogo.");
                return new ScanReport(Result.EMPTY, 0L, toHex(digest.digest()));
            }
            if (threatDetected) {
                Log.w(TAG, "Assinatura de teste EICAR detectada.");
            }
            return new ScanReport(threatDetected ? Result.DETECTED : Result.CLEAN,
                    total, toHex(digest.digest()));
        } catch (IOException | SecurityException error) {
            Log.e(TAG, "Falha ao inspecionar arquivo; bloqueio preventivo.", error);
            return new ScanReport(Result.ERROR, total, null);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) out.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        return out.toString();
    }

    private static int[] buildPrefixTable() {
        int[] prefix = new int[EICAR.length];
        int matched = 0;
        for (int i = 1; i < EICAR.length; i++) {
            while (matched > 0 && EICAR[i] != EICAR[matched]) matched = prefix[matched - 1];
            if (EICAR[i] == EICAR[matched]) matched++;
            prefix[i] = matched;
        }
        return prefix;
    }
}
