/*
 * Copyright Clement Levallois 2021-2023
 * SPDX-License-Identifier: MIT
 */
package net.clementlevallois.stopwords;

/**
 *
 * @author LEVALLOIS
 */
public class ResourcePath {

    public static String returnRootResources() {
        String path = System.getProperty("umigon.static.files.dir");
        if (path != null && !path.trim().isEmpty()) {
            if (!path.endsWith("/") && !path.endsWith("\\")) {
                path += "/";
            }
            return path;
        }

        path = System.getenv("UMIGON_STATIC_FILES_DIR");
        if (path != null && !path.trim().isEmpty()) {
            if (!path.endsWith("/") && !path.endsWith("\\")) {
                path += "/";
            }
            return path;
        }

        // Fallback for local development
        return "umigon-static-files/";
    }
}