package com.nimbusclient.launcher.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.function.LongConsumer;

/** Shared HTTP download + checksum-verify helper used by the Minecraft and Fabric installers. */
public final class Downloads {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private Downloads() {
    }

    public static String get(String url) throws IOException {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build();
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IOException("HTTP " + response.statusCode() + " fetching " + url);
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while fetching " + url, e);
        }
    }

    /**
     * Downloads {@code url} to {@code dest} unless a file already there matches
     * {@code expectedSha1} (pass null to skip verification for endpoints that
     * don't publish one). Returns true if a download actually happened.
     */
    public static boolean downloadIfNeeded(String url, Path dest, String expectedSha1, LongConsumer bytesDownloaded) throws IOException {
        return downloadIfNeeded(url, dest, expectedSha1, "SHA-1", bytesDownloaded);
    }

    /** Same as above but lets the caller pick the digest algorithm (e.g. "SHA-512" for modpack manifests). */
    public static boolean downloadIfNeeded(String url, Path dest, String expectedHash, String algorithm, LongConsumer bytesDownloaded) throws IOException {
        if (Files.isRegularFile(dest) && (expectedHash == null || hashMatches(dest, expectedHash, algorithm))) {
            return false;
        }
        Files.createDirectories(dest.getParent());
        Path tmp = dest.resolveSibling(dest.getFileName() + ".part");

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(5)).GET().build();
            HttpResponse<java.io.InputStream> response = HTTP.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() / 100 != 2) {
                throw new IOException("HTTP " + response.statusCode() + " downloading " + url);
            }
            try (java.io.InputStream in = response.body();
                 java.io.OutputStream out = Files.newOutputStream(tmp)) {
                byte[] buffer = new byte[1 << 16];
                long total = 0;
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    total += read;
                    if (bytesDownloaded != null) {
                        bytesDownloaded.accept(total);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Files.deleteIfExists(tmp);
            throw new IOException("Interrupted while downloading " + url, e);
        } catch (IOException e) {
            Files.deleteIfExists(tmp);
            throw e;
        }

        if (expectedHash != null && !hashMatches(tmp, expectedHash, algorithm)) {
            Files.deleteIfExists(tmp);
            throw new IOException("Checksum mismatch downloading " + url);
        }
        Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
        return true;
    }

    public static String hashOf(Path file, String algorithm) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            try (var in = Files.newInputStream(file)) {
                byte[] buffer = new byte[1 << 16];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    private static boolean hashMatches(Path file, String expectedHex, String algorithm) {
        try {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            try (var in = Files.newInputStream(file)) {
                byte[] buffer = new byte[1 << 16];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            String actual = HexFormat.of().formatHex(digest.digest());
            return actual.equalsIgnoreCase(expectedHex);
        } catch (IOException | NoSuchAlgorithmException e) {
            return false;
        }
    }
}
