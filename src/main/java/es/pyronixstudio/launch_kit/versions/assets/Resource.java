package es.pyronixstudio.launch_kit.versions.assets;

import es.pyronixstudio.launch_kit.DownloadHelper;
import es.pyronixstudio.launch_kit.HashUtil;
import es.pyronixstudio.launch_kit.Rutas;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.Asset;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class Resource {

    private static final List<AssetLocationResolver> LOCATION_RESOLVERS = List.of(
            new LegacyAssetLocationResolver(),
            new DefaultAssetLocationResolver()
    );

    public static Resource of(Asset asset) {
        return new Resource(asset);
    }

    public static boolean checkAll(List<Asset> assets, boolean mapToResources, int maxWorkers) {
        if (assets == null || assets.isEmpty()) {
            return true;
        }
        int workers = Math.min(Math.max(1, maxWorkers), assets.size());
        ExecutorService executor = Executors.newFixedThreadPool(workers);
        int total = assets.size();
        try {
            AtomicInteger checked = new AtomicInteger();
            List<CompletableFuture<Asset>> checkFutures = assets.stream()
                    .map(asset -> CompletableFuture.supplyAsync(() -> {
                        try {
                            boolean needed = of(asset).needsDownload(mapToResources);
                            return needed ? asset : null;
                        } catch (Exception e) {
                            System.err.println("Fallo verificando asset: " + asset.partialUrl);
                            e.printStackTrace();
                            return asset;
                        } finally {
                            int current = checked.incrementAndGet();
                            System.out.printf("Checking assets %s / %s (%s)%n", current, total, asset.partialUrl);
                        }
                    }, executor))
                    .toList();

            List<Asset> missing = checkFutures.stream()
                    .map(CompletableFuture::join)
                    .filter(Objects::nonNull)
                    .toList();

            if (missing.isEmpty()) {
                return true;
            }

            AtomicInteger downloaded = new AtomicInteger();
            ThreadLocal<Integer> workerId = ThreadLocal.withInitial(() -> {
                String name = Thread.currentThread().getName();
                int dash = name.lastIndexOf('-');
                if (dash >= 0 && dash + 1 < name.length()) {
                    try {
                        return Integer.parseInt(name.substring(dash + 1)) + 1;
                    } catch (NumberFormatException ignored) {
                    }
                }
                return (int) (Thread.currentThread().getId() % 1000);
            });
            int missingTotal = missing.size();
            List<CompletableFuture<Boolean>> downloadFutures = missing.stream()
                    .map(asset -> CompletableFuture.supplyAsync(() -> {
                        int index = downloaded.incrementAndGet();
                        try {
                            of(asset).download(mapToResources, index, missingTotal, workerId.get());
                            return true;
                        } catch (Exception e) {
                            System.err.println("Fallo descargando asset: " + asset.partialUrl);
                            e.printStackTrace();
                            return false;
                        }
                    }, executor))
                    .toList();

            boolean ok = true;
            for (CompletableFuture<Boolean> future : downloadFutures) {
                if (!future.join()) {
                    ok = false;
                }
            }
            return ok;
        } finally {
            executor.shutdown();
        }
    }

    private final Asset asset;

    public Resource(Asset asset) {
        this.asset = asset;
    }

    public void check(boolean old) {
        Path path = resolvePath(old);
        if (path == null) {
            return;
        }
        File fichero = path.toFile();
        if (needsDownload(fichero)) {
            download(path, asset.partialUrl);
        }
    }

    private boolean needsDownload(boolean old) {
        Path path = resolvePath(old);
        if (path == null) {
            return false;
        }
        return needsDownload(path.toFile());
    }

    private boolean needsDownload(File fichero) {
        return !fichero.exists() || !HashUtil.sha1(fichero).equals(asset.hash);
    }

    private void download(boolean old) {
        Path path = resolvePath(old);
        if (path == null) {
            return;
        }
        download(path, asset.partialUrl);
    }

    private void download(boolean old, int index, int total, int worker) {
        Path path = resolvePath(old);
        if (path == null) {
            return;
        }
        download(path, String.format("[worker %s] (%s/%s) %s", worker, index, total, asset.partialUrl));
    }

    private void download(Path path) {
        download(path, asset.partialUrl);
    }

    private void download(Path path, String displayName) {
        File fichero = path.toFile();
        File parent = fichero.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        DownloadHelper.download(Rutas.URL_RESOURCES.apply(asset.hash), path, displayName);
    }

    private Path resolvePath(boolean mapToResources) {
        for (AssetLocationResolver resolver : LOCATION_RESOLVERS) {
            Path path = resolver.resolve(asset, mapToResources);
            if (path != null) {
                return path;
            }
        }
        return null;
    }
}
