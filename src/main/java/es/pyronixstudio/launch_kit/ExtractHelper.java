package es.pyronixstudio.launch_kit;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ExtractHelper {

    public static void extraerJar(File jarFile, File outputDir)  {
        if (!outputDir.exists()) {
            outputDir.mkdirs();
            outputDir.getParentFile().mkdirs();
        }
        System.out.printf("Extracting... %s%n",jarFile.getName());
        try (ZipInputStream zip = new ZipInputStream(new FileInputStream(jarFile))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    String fileName = new File(entry.getName()).getName();
                    File outFile = new File(outputDir, fileName);
                    if(outFile.exists())
                        continue;
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        byte[] buffer = new byte[4096];
                        int len;
                        while ((len = zip.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                        }
                    }
                }
                zip.closeEntry();
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
