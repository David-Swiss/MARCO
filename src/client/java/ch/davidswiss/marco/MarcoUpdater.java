package ch.davidswiss.marco;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.jar.JarFile;

public final class MarcoUpdater {
    private static final String RELEASE_API = "https://api.github.com/repos/David-Swiss/MARCO/releases/latest";
    private static final AtomicBoolean CHECK_STARTED = new AtomicBoolean(false);
    private static volatile String status = "Checking for updates...";

    private MarcoUpdater() {}

    public static void checkForUpdates() {
        if (!CHECK_STARTED.compareAndSet(false, true)) return;
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
            status = "Auto-update is supported on Windows only.";
            return;
        }

        status = "Checking GitHub for updates...";
        Thread thread = new Thread(() -> {
            try {
                checkAndStage();
            } finally {
                CHECK_STARTED.set(false);
            }
        }, "MARCO-update-check");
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

            HttpRequest request = HttpRequest.newBuilder(URI.create(RELEASE_API))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "MARCO-Minecraft-Client")
                    .GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IOException("GitHub returned HTTP " + response.statusCode());

            JsonObject release = JsonParser.parseString(response.body()).getAsJsonObject();
            String tag = release.get("tag_name").getAsString();
            String latestVersion = tag.startsWith("v") ? tag.substring(1) : tag;
            String currentVersion = FabricLoader.getInstance().getModContainer("marco")
                    .orElseThrow().getMetadata().getVersion().getFriendlyString();

            if (compareVersions(latestVersion, currentVersion) <= 0) {
                status = "MARCO is up to date (" + currentVersion + ").";
                return;
            }

            JsonArray assets = release.getAsJsonArray("assets");
            JsonObject selected = null;
            for (int i = 0; i < assets.size(); i++) {
                JsonObject asset = assets.get(i).getAsJsonObject();
                String name = asset.get("name").getAsString();
                if (name.equals("MARCO-" + latestVersion + ".jar")) {
                    selected = asset;
                    break;
                }
            }
            if (selected == null) throw new IOException("Release has no MARCO-" + latestVersion + ".jar asset");

            String downloadUrl = selected.get("browser_download_url").getAsString();
            URI assetUri = URI.create(downloadUrl);
            if (!"https".equalsIgnoreCase(assetUri.getScheme()) || !"github.com".equalsIgnoreCase(assetUri.getHost())) {
                throw new IOException("Unexpected release download host");
            }

            status = "Update " + latestVersion + " found. Downloading MARCO.jar...";
            HttpRequest download = HttpRequest.newBuilder(assetUri)
                    .timeout(Duration.ofMinutes(3))
                    .header("User-Agent", "MARCO-Minecraft-Client")
                    .GET().build();
            HttpResponse<byte[]> file = http.send(download, HttpResponse.BodyHandlers.ofByteArray());
            if (file.statusCode() != 200) throw new IOException("Download failed: HTTP " + file.statusCode());

            status = "Download complete. Verifying JAR and SHA-256...";
            Path currentJar = Path.of(MarcoUpdater.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI()).toAbsolutePath();
            if (!Files.isRegularFile(currentJar) || !currentJar.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")) {
                throw new IOException("Could not locate the installed MARCO JAR");
            }

            Path mods = currentJar.getParent();
            Path staging = mods.resolve(".marco-update");
            Files.createDirectories(staging);
            Path stagedJar = staging.resolve("MARCO-" + latestVersion + ".jar");
            Files.write(stagedJar, file.body());

            try (JarFile ignored = new JarFile(stagedJar.toFile())) {
                // Opening the archive verifies that the downloaded file is a readable JAR.
            } catch (Exception invalidJar) {
                Files.deleteIfExists(stagedJar);
                throw new IOException("Downloaded file is not a valid JAR", invalidJar);
            }

            String expectedDigest = selected.has("digest") && !selected.get("digest").isJsonNull()
                    ? selected.get("digest").getAsString() : "";
            if (!expectedDigest.startsWith("sha256:")) {
                Files.deleteIfExists(stagedJar);
                throw new IOException("Release asset has no SHA-256 digest; refusing an unverified update");
            }
            String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file.body()));
            if (!actual.equalsIgnoreCase(expectedDigest.substring("sha256:".length()))) {
                Files.deleteIfExists(stagedJar);
                throw new IOException("SHA-256 verification failed");
            }

            status = "MARCO " + latestVersion + " verified. Preparing installation...";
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

            status = "Ready: MARCO " + latestVersion + " will install after Minecraft closes.";

        } catch (Exception error) {
            status = "Update check failed: " + error.getMessage();
        }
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
