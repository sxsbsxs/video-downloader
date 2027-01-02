package com.sxsbsxs.videodownloader.storage

/**
 * Legacy Java helper for cross-process file descriptor validation.
 */
public class LegacyFileValidator {
    public static boolean validatePath(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        return path.startsWith("/storage/") || path.startsWith("/data/");
    }
}
