package es.pyronixstudio.launch_kit;

import com.google.common.util.concurrent.RateLimiter;

import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

public class DownloadHelper {

    private static final RateLimiter RATE_LIMITER = RateLimiter.create(9.0);
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public static File download(String url, Path destination) {
        return download(url, destination, destination.getFileName().toString());
    }

    public static File download(String url, Path destination, String nameConsole) {
        if(url == null)
            return null;
        try {
            Path parent = destination.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            RATE_LIMITER.acquire();
            System.out.printf("Downloading... %s%n", nameConsole);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .GET()
                    .timeout(Duration.ofSeconds(60))
                    .build();
            HttpResponse<Path> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofFile(destination));
            if (response.statusCode() == 200) {
                return destination.toFile();
            }
            Files.deleteIfExists(destination);
            System.err.printf("Download failed (%s): HTTP %s%n", nameConsole, response.statusCode());
            return null;
        } catch (Exception e) {
            try {
                Files.deleteIfExists(destination);
            } catch (Exception ignored) {
            }
            System.err.printf("Download failed (%s): %s%n", nameConsole, e.getMessage());
            return null;
        }
    }
}
