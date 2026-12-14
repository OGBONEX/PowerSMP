package me.ogbonex.powersmp;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.jar.JarFile;

/**
 * Checks the official PowerSMP GitHub Releases page and stages verified updates
 * for Paper to install during the next server startup.
 */
final class UpdateChecker {
    private static final String RELEASE_API =
            "https://api.github.com/repos/OGBONEX/PowerSMP/releases/latest";
    private static final String ASSET_NAME = "PowerSMP-[0-9A-Za-z._-]+\\.jar";
    private static final int MAX_JAR_BYTES = 30 * 1024 * 1024;

    private final JavaPlugin plugin;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(12))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    UpdateChecker(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    void checkForUpdates() {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, this::check);
    }

    private void check() {
        try {
            HttpRequest.Builder apiRequest = HttpRequest.newBuilder(URI.create(RELEASE_API))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "PowerSMP-AutoUpdater");
            String token = System.getenv("POWERSMP_GITHUB_TOKEN");
            if (token != null && !token.isBlank()) {
                apiRequest.header("Authorization", "Bearer " + token.trim());
            }

            HttpResponse<String> releaseResponse = client.send(
                    apiRequest.GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (releaseResponse.statusCode() == 404) {
                plugin.getLogger().info("No published PowerSMP release was found; skipping update check.");
                return;
            }
            if (releaseResponse.statusCode() != 200) {
                plugin.getLogger().warning("Update check failed: GitHub returned HTTP "
                        + releaseResponse.statusCode() + ".");
                return;
            }

            String releaseJson = releaseResponse.body();
            String tag = jsonString(releaseJson, "tag_name");
            Version latest = Version.parse(tag);
            Version installed = Version.parse(plugin.getDescription().getVersion());
            if (latest == null) {
                plugin.getLogger().warning("Latest GitHub release has an invalid version tag: " + tag);
                return;
            }
            if (installed == null) {
                plugin.getLogger().warning("Installed PowerSMP version is not valid semantic versioning.");
                return;
            }
            if (latest.compareTo(installed) <= 0) {
                plugin.getLogger().info("PowerSMP is up to date (v" + installed + ").");
                return;
            }

            Asset asset = findPluginAsset(releaseJson);
            if (asset == null) {
                plugin.getLogger().warning("PowerSMP v" + latest
                        + " is available, but its PowerSMP-<version>.jar release asset is missing.");
                return;
            }
            if (asset.sha256() == null || !asset.sha256().matches("(?i)[0-9a-f]{64}")) {
                plugin.getLogger().warning("Update skipped: GitHub did not provide a valid SHA-256 digest.");
                return;
            }
            URI downloadUri = URI.create(asset.downloadUrl());
            if (!"https".equalsIgnoreCase(downloadUri.getScheme())
                    || !"github.com".equalsIgnoreCase(downloadUri.getHost())
                    || !downloadUri.getPath().startsWith("/OGBONEX/PowerSMP/releases/download/")) {
                plugin.getLogger().warning("Update skipped: release asset URL was not an expected GitHub URL.");
                return;
            }

            HttpRequest downloadRequest = HttpRequest.newBuilder(downloadUri)
                    .timeout(Duration.ofSeconds(60))
                    .header("User-Agent", "PowerSMP-AutoUpdater")
                    .GET()
                    .build();
            HttpResponse<InputStream> downloadResponse = client.send(
                    downloadRequest, HttpResponse.BodyHandlers.ofInputStream());
            if (downloadResponse.statusCode() != 200) {
                try (InputStream ignored = downloadResponse.body()) {
                    // Close the response body before returning.
                }
                plugin.getLogger().warning("Update download failed: HTTP "
                        + downloadResponse.statusCode() + ".");
                return;
            }

            byte[] jarBytes;
            try (InputStream stream = downloadResponse.body()) {
                jarBytes = stream.readNBytes(MAX_JAR_BYTES + 1);
            }
            if (jarBytes.length < 4 || jarBytes.length > MAX_JAR_BYTES
                    || jarBytes[0] != 'P' || jarBytes[1] != 'K') {
                plugin.getLogger().warning("Update skipped: downloaded file is not a valid-sized JAR archive.");
                return;
            }

            String actualDigest = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(jarBytes));
            if (!actualDigest.equalsIgnoreCase(asset.sha256())) {
                plugin.getLogger().warning("Update skipped: SHA-256 verification failed.");
                return;
            }

            Path updateDirectory = plugin.getDataFolder().getParentFile().toPath().resolve("update");
            Files.createDirectories(updateDirectory);
            Path temporaryFile = Files.createTempFile(updateDirectory, "powersmp-", ".part");
            try {
                Files.write(temporaryFile, jarBytes);
                verifyPluginJar(temporaryFile, latest.toString());

                Path stagedFile = updateDirectory.resolve("PowerSMP-" + latest + ".jar");
                Files.move(temporaryFile, stagedFile, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
                plugin.getLogger().info("Verified PowerSMP v" + latest
                        + " and staged it in plugins/update/. Restart the server to install it.");
            } finally {
                Files.deleteIfExists(temporaryFile);
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("Automatic update check failed safely: "
                    + exception.getClass().getSimpleName() + ": " + exception.getMessage());
        }
    }

    private static Asset findPluginAsset(String releaseJson) {
        Matcher nameMatcher = Pattern.compile("\\\"name\\\"\\s*:\\s*\\\"(" + ASSET_NAME + ")\\\"")
                .matcher(releaseJson);
        if (!nameMatcher.find()) {
            return null;
        }

        int objectStart = releaseJson.lastIndexOf('{', nameMatcher.start());
        if (objectStart < 0) {
            return null;
        }
        int objectEnd = findObjectEnd(releaseJson, objectStart);
        if (objectEnd < 0) {
            return null;
        }

        String assetJson = releaseJson.substring(objectStart, objectEnd + 1);
        String url = jsonString(assetJson, "browser_download_url");
        String digest = jsonString(assetJson, "digest");
        if (url == null || digest == null || !digest.toLowerCase().startsWith("sha256:")) {
            return null;
        }
        return new Asset(url, digest.substring("sha256:".length()));
    }

    private static int findObjectEnd(String json, int start) {
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (inString) {
                if (escaped) escaped = false;
                else if (c == '\\\\') escaped = true;
                else if (c == '"') inString = false;
                continue;
            }
            if (c == '"') inString = true;
            else if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return i;
        }
        return -1;
    }

    private static String jsonString(String json, String key) {
        Pattern pattern = Pattern.compile("\\\"" + Pattern.quote(key)
                + "\\\"\\s*:\\s*\\\"((?:\\\\\\\\.|[^\\\"\\\\])*)\\\"");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) return null;
        return matcher.group(1).replace("\\\\/", "/")
                .replace("\\\\u0026", "&")
                .replace("\\\\u003d", "=")
                .replace("\\\\u002f", "/")
                .replace("\\\\\"", "\\\"")
                .replace("\\\\\\\\", "\\\\");
    }

    private static void verifyPluginJar(Path jarPath, String expectedVersion) throws Exception {
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            var descriptor = jar.getJarEntry("plugin.yml");
            if (descriptor == null) {
                throw new IllegalArgumentException("Downloaded archive does not contain plugin.yml.");
            }
            String yaml;
            try (InputStream input = jar.getInputStream(descriptor)) {
                yaml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
            if (!Pattern.compile("(?m)^name:\\s*['\\\"]?PowerSMP['\\\"]?\\s*$").matcher(yaml).find()) {
                throw new IllegalArgumentException("Downloaded plugin identity did not match PowerSMP.");
            }
            Matcher versionMatcher = Pattern.compile("(?m)^version:\\s*['\\\"]?([^'\\\"\\s]+)")
                    .matcher(yaml);
            if (!versionMatcher.find() || !expectedVersion.equals(versionMatcher.group(1))) {
                throw new IllegalArgumentException("Downloaded JAR version does not match release tag v"
                        + expectedVersion + ".");
            }
        }
    }

    private record Asset(String downloadUrl, String sha256) { }

    private record Version(int major, int minor, int patch) implements Comparable<Version> {
        private static Version parse(String raw) {
            if (raw == null) return null;
            Matcher matcher = Pattern.compile("^v?(\\d+)\\.(\\d+)\\.(\\d+)$")
                    .matcher(raw.trim());
            if (!matcher.matches()) return null;
            try {
                return new Version(Integer.parseInt(matcher.group(1)),
                        Integer.parseInt(matcher.group(2)),
                        Integer.parseInt(matcher.group(3)));
            } catch (NumberFormatException exception) {
                return null;
            }
        }

        @Override
        public int compareTo(Version other) {
            int result = Integer.compare(major, other.major);
            if (result == 0) result = Integer.compare(minor, other.minor);
            if (result == 0) result = Integer.compare(patch, other.patch);
            return result;
        }

        @Override
        public String toString() {
            return major + "." + minor + "." + patch;
        }
    }
}
