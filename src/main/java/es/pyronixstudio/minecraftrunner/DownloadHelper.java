package es.pyronixstudio.minecraftrunner;

import com.joel.EasyBodyHandler;
import com.joel.EasyHttpRequest;
import com.joel.EasyHttpResponse;

import java.io.File;
import java.nio.file.Path;

public class DownloadHelper {

    public static File download(String url, Path destination) {
        return download(url, destination, destination.getFileName().toString());
    }

    public static File download(String url, Path destination, String nameConsole) {
        System.out.printf("Downloading... %s%n", nameConsole);
        try {
            EasyHttpRequest request = EasyHttpRequest.newBuilder().url(url).build();
            EasyHttpResponse<File> response = MinecraftLaunch.client.send(request, EasyBodyHandler.ofDownloadFile(destination));
            try {
                Thread.sleep(100L);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            if (response.getStatusCode() == 200)
                return response.body();
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
