package com.virtualapplications.play;

/** Pure fail-closed policy for the Linux /proc status TracerPid field. */
final class TracerPidPolicy {
    private TracerPidPolicy() {}

    /**
     * Returns true when tracing is present or cannot be ruled out.
     * Missing, malformed, negative, or null status is treated as unsafe.
     */
    static boolean isTraced(String status) {
        if (status == null) return true;
        for (String line : status.split("\\R")) {
            if (!line.startsWith("TracerPid:")) continue;
            String value = line.substring("TracerPid:".length()).trim();
            try {
                int pid = Integer.parseInt(value);
                return pid < 0 || pid > 0;
            } catch (NumberFormatException error) {
                return true;
            }
        }
        return true;
    }
}
