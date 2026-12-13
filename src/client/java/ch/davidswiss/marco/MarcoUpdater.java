package ch.davidswiss.marco;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.jar.JarFile;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MarcoUpdater {
    private static final String MODRINTH_PROJECT = "RMz1NTaS";
    private static final String MODRINTH_VERSIONS_API =
            "https://api.modrinth.com/v2/project/" + MODRINTH_PROJECT + "/version";
    private static final String MINECRAFT_VERSION = "26.3";
    private static final AtomicBoolean CHECK_STARTED = new AtomicBoolean(false);
    private static volatile String status = "Checking Modrinth for updates...";

    private MarcoUpdater() {}

    public static void checkForUpdates() {
        if (!CHECK_STARTED.compareAndSet(false, true)) return;
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
            status = "Auto-update is currently supported on Windows only.";
            CHECK_STARTED.set(false);
            return;
        }

        status = "Checking Modrinth for BagelClient updates...";
        Thread thread = new Thread(() -> {
            try {
                checkAndStage();
            } finally {
                CHECK_STARTED.set(false);
            }
        }, "BagelClient-modrinth-update-check");
        thread.setDaemon(true);
        thread.start();
    }

    public static String status() {
        return status;
    }

    private static void checkAndStage() {
        try {
            HttpClient http = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();

            HttpRequest request = HttpRequest.newBuilder(URI.create(MODRINTH_VERSIONS_API))
                    .timeout(Duration.ofSeconds(20))
                    .header("User-Agent", "David-Swiss/BagelClient/1.4.1")
                    .header("Accept", "application/json")
                    .GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                throw new IOException("Modrinth project '" + MODRINTH_PROJECT + "' was not found. Check the project ID or publication status.");
            }
            if (response.statusCode() != 200) {
                throw new IOException("Modrinth returned HTTP " + response.statusCode());
            }

            String currentVersion = FabricLoader.getInstance().getModContainer("marco")
                    .orElseThrow().getMetadata().getVersion().getFriendlyString();

            JsonArray versions = JsonParser.parseString(response.body()).getAsJsonArray();
            JsonObject latest = null;
            for (int i = 0; i < versions.size(); i++) {
                JsonObject candidate = versions.get(i).getAsJsonObject();
                if (contains(candidate.getAsJsonArray("loaders"), "fabric")
                        && contains(candidate.getAsJsonArray("game_versions"), MINECRAFT_VERSION)) {
                    latest = candidate;
                    break;
                }
            }

            if (latest == null) {
                status = "No Fabric release for Minecraft " + MINECRAFT_VERSION + " was found on Modrinth.";
                return;
            }

            String latestVersion = latest.get("version_number").getAsString();
            if (compareVersions(latestVersion, currentVersion) <= 0) {
                status = "BagelClient is up to date (" + currentVersion + ").";
                return;
            }

            JsonArray files = latest.getAsJsonArray("files");
            JsonObject selected = null;
            for (int i = 0; i < files.size(); i++) {
                JsonObject file = files.get(i).getAsJsonObject();
                if (file.has("primary") && file.get("primary").getAsBoolean()) {
                    selected = file;
                    break;
                }
            }
            if (selected == null && !files.isEmpty()) selected = files.get(0).getAsJsonObject();
            if (selected == null) throw new IOException("The Modrinth version has no downloadable file.");

            String downloadUrl = selected.get("url").getAsString();
            URI assetUri = URI.create(downloadUrl);
            if (!"https".equalsIgnoreCase(assetUri.getScheme())
                    || !"cdn.modrinth.com".equalsIgnoreCase(assetUri.getHost())) {
                throw new IOException("Unexpected Modrinth download host.");
            }

            status = "BagelClient " + latestVersion + " found on Modrinth. Downloading...";
            HttpRequest download = HttpRequest.newBuilder(assetUri)
                    .timeout(Duration.ofMinutes(3))
                    .header("User-Agent", "David-Swiss/BagelClient/1.4.1")
                    .GET().build();
            HttpResponse<byte[]> file = http.send(download, HttpResponse.BodyHandlers.ofByteArray());
            if (file.statusCode() != 200) {
                throw new IOException("Modrinth download failed: HTTP " + file.statusCode());
            }

            Path currentJar = Path.of(MarcoUpdater.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI()).toAbsolutePath();
            if (!Files.isRegularFile(currentJar)
                    || !currentJar.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")) {
                throw new IOException("Could not locate the installed BagelClient JAR.");
            }

            String expectedSha512 = selected.getAsJsonObject("hashes").get("sha512").getAsString();
            String actualSha512 = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-512").digest(file.body()));
            if (!actualSha512.equalsIgnoreCase(expectedSha512)) {
                throw new IOException("SHA-512 verification failed; update was not installed.");
            }

            Path staging = currentJar.getParent().resolve(".marco-update");
            Files.createDirectories(staging);
            Path stagedJar = staging.resolve("BagelClient-" + latestVersion + ".jar");
            Files.write(stagedJar, file.body());

            try (JarFile ignored = new JarFile(stagedJar.toFile())) {
                // Validate that the downloaded archive is a readable JAR.
            } catch (Exception invalidJar) {
                Files.deleteIfExists(stagedJar);
                throw new IOException("The downloaded file is not a valid JAR.", invalidJar);
            }

            status = "BagelClient " + latestVersion + " verified. It will install after Minecraft closes.";
            Path script = FabricLoader.getInstance().getConfigDir().resolve("marco-install-update.ps1");
            String ps = """
                    param([int]$GamePid, [string]$Staged, [string]$Target)
                    for ($i = 0; $i -lt 90; $i++) {
                      if (-not (Get-Process -Id $GamePid -ErrorAction SilentlyContinue)) { break }
                      Start-Sleep -Seconds 2
                    }
                    if (Get-Process -Id $GamePid -ErrorAction SilentlyContinue) { exit 2 }
                    for ($i = 0; $i -lt 15; $i++) {
                      try {
                        Copy-Item -LiteralPath $Staged -Destination $Target -Force -ErrorAction Stop
                        Remove-Item -LiteralPath $Staged -Force -ErrorAction SilentlyContinue
                        exit 0
                      } catch { Start-Sleep -Seconds 2 }
                    }
                    exit 3
                    """;
            Files.writeString(script, ps);
            new ProcessBuilder("powershell.exe", "-NoProfile", "-WindowStyle", "Hidden",
                    "-ExecutionPolicy", "Bypass", "-File", script.toString(),
                    Long.toString(ProcessHandle.current().pid()), stagedJar.toString(), currentJar.toString())
                    .start();

        } catch (Exception error) {
            status = "Modrinth update check failed: " + error.getMessage();
        }
    }

    private static boolean contains(JsonArray values, String expected) {
        if (values == null) return false;
        for (int i = 0; i < values.size(); i++) {
            if (expected.equalsIgnoreCase(values.get(i).getAsString())) return true;
        }
        return false;
    }

    private static int compareVersions(String left, String right) {
        String[] a = left.split("[^0-9]+");
        String[] b = right.split("[^0-9]+");
        int count = Math.max(a.length, b.length);
        for (int i = 0; i < count; i++) {
            long av = i < a.length && !a[i].isEmpty() ? Long.parseLong(a[i]) : 0;
            long bv = i < b.length && !b[i].isEmpty() ? Long.parseLong(b[i]) : 0;
            if (av != bv) return Long.compare(av, bv);
        }
        return 0;
    }
}
