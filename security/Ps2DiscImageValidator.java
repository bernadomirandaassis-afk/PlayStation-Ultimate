package com.virtualapplications.play;

import android.content.ContentResolver;
import android.net.Uri;
import java.io.IOException;
import java.io.InputStream;

/**
 * Conservative structural check for a raw ISO-9660 DVD image.
 * This checks file structure only; it is not malware detection.
 */
public final class Ps2DiscImageValidator {
    private static final long PVD_OFFSET = 16L * 2048L;
    private static final int SECTOR_SIZE = 2048;

    public enum Result { VALID_ISO9660, INVALID_OR_UNSUPPORTED, ERROR }

    private Ps2DiscImageValidator() {}

    public static Result validate(ContentResolver resolver, Uri uri) {
        if (resolver == null || uri == null) return Result.ERROR;
        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null) return Result.ERROR;
            long skipped = 0;
            while (skipped < PVD_OFFSET) {
                long count = input.skip(PVD_OFFSET - skipped);
                if (count > 0) {
                    skipped += count;
                } else {
                    if (input.read() == -1) return Result.INVALID_OR_UNSUPPORTED;
                    skipped++;
                }
            }

            byte[] descriptor = new byte[SECTOR_SIZE];
            int offset = 0;
            while (offset < descriptor.length) {
                int count = input.read(descriptor, offset, descriptor.length - offset);
                if (count < 0) return Result.INVALID_OR_UNSUPPORTED;
                if (count == 0) {
                    int value = input.read();
                    if (value < 0) return Result.INVALID_OR_UNSUPPORTED;
                    descriptor[offset++] = (byte) value;
                } else {
                    offset += count;
                }
            }

            if (descriptor[0] != 1 || descriptor[6] != 1) {
                return Result.INVALID_OR_UNSUPPORTED;
            }
            if (descriptor[1] != 'C' || descriptor[2] != 'D'
                    || descriptor[3] != '0' || descriptor[4] != '0'
                    || descriptor[5] != '1') {
                return Result.INVALID_OR_UNSUPPORTED;
            }

            long volumeBlocks = littleEndian32(descriptor, 80);
            int logicalBlockSize = (descriptor[128] & 0xff)
                    | ((descriptor[129] & 0xff) << 8);
            if (volumeBlocks <= 0 || logicalBlockSize != SECTOR_SIZE) {
                return Result.INVALID_OR_UNSUPPORTED;
            }
            return Result.VALID_ISO9660;
        } catch (IOException | SecurityException error) {
            return Result.ERROR;
        }
    }

    private static long littleEndian32(byte[] data, int offset) {
        return ((long) data[offset] & 0xff)
                | (((long) data[offset + 1] & 0xff) << 8)
                | (((long) data[offset + 2] & 0xff) << 16)
                | (((long) data[offset + 3] & 0xff) << 24);
    }
}
