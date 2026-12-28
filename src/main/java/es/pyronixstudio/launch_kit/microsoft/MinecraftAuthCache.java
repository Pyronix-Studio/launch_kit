package es.pyronixstudio.launch_kit.microsoft;

import com.github.javakeyring.Keyring;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import es.pyronixstudio.launch_kit.Rutas;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

public final class MinecraftAuthCache {

    private static final String SERVICE = "PyronixStudio.LaunchKit";
    private static final String ACCOUNT = "Mc-Key";

    private static final int NONCE_SIZE = 12;
    private static final int TAG_SIZE = 128;

    private static final Gson GSON = new GsonBuilder()
            .disableHtmlEscaping()
            .create();

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final Path CACHE_FILE = getCachePath();

    private MinecraftAuthCache() {
    }

    private static Path getCachePath() {
        return Rutas.AUTH_CACHE_FILE;
    }

    private static SecretKey getEncryptionKey() throws Exception {
        try (Keyring keyring = Keyring.create()) {
            String encodedKey;

            try {
                encodedKey = keyring.getPassword(SERVICE, ACCOUNT);
            } catch (Exception e) {
                // No crear una clave nueva si ya existe una caché.
                if (Files.exists(CACHE_FILE)) {
                    throw new IllegalStateException(
                            "No se pudo recuperar la clave de cifrado existente.",
                            e
                    );
                }

                KeyGenerator generator = KeyGenerator.getInstance("AES");
                generator.init(256);

                SecretKey generatedKey = generator.generateKey();

                encodedKey = Base64.getEncoder()
                        .encodeToString(generatedKey.getEncoded());

                keyring.setPassword(SERVICE, ACCOUNT, encodedKey);
            }

            byte[] keyBytes = Base64.getDecoder().decode(encodedKey);

            if (keyBytes.length != 32) {
                throw new IllegalStateException(
                        "La clave AES almacenada no tiene un tamaño válido."
                );
            }

            return new SecretKeySpec(keyBytes, "AES");
        }
    }

    private static String encrypt(String value) throws Exception {
        SecretKey key = getEncryptionKey();

        byte[] nonce = new byte[NONCE_SIZE];
        RANDOM.nextBytes(nonce);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

        cipher.init(
                Cipher.ENCRYPT_MODE,
                key,
                new GCMParameterSpec(TAG_SIZE, nonce)
        );

        byte[] encrypted = cipher.doFinal(
                value.getBytes(StandardCharsets.UTF_8)
        );

        byte[] result = new byte[nonce.length + encrypted.length];

        System.arraycopy(nonce, 0, result, 0, nonce.length);
        System.arraycopy(
                encrypted,
                0,
                result,
                nonce.length,
                encrypted.length
        );

        return Base64.getEncoder().encodeToString(result);
    }

    private static String decrypt(String value) throws Exception {
        byte[] data = Base64.getDecoder().decode(value);

        if (data.length < NONCE_SIZE + (TAG_SIZE / 8)) {
            throw new IllegalArgumentException("Datos cifrados inválidos.");
        }

        byte[] nonce = new byte[NONCE_SIZE];
        byte[] encrypted = new byte[data.length - NONCE_SIZE];

        System.arraycopy(data, 0, nonce, 0, NONCE_SIZE);
        System.arraycopy(
                data,
                NONCE_SIZE,
                encrypted,
                0,
                encrypted.length
        );

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

        cipher.init(
                Cipher.DECRYPT_MODE,
                getEncryptionKey(),
                new GCMParameterSpec(TAG_SIZE, nonce)
        );

        return new String(
                cipher.doFinal(encrypted),
                StandardCharsets.UTF_8
        );
    }

    private static class CachedAuth {

        String username;
        String[] roles;

        String name;
        String uuid;

        String access_tokenEnc;
        String token_type;

        int expires_in;
        long expires_at;
    }

    public static void save(
            MinecraftAuth.MinecraftAuthResponse response,
            MinecraftProfile.ProfileResponse profile
    ) throws Exception {

        if (response == null ||
                response.access_token == null ||
                profile == null ||
                profile.id == null ||
                profile.name == null) {
            return;
        }

        CachedAuth cached = new CachedAuth();

        cached.username = response.username;
        cached.roles = response.roles;

        cached.name = profile.name;
        cached.uuid = profile.id;

        cached.access_tokenEnc = encrypt(response.access_token);
        cached.token_type = response.token_type;

        cached.expires_in = response.expires_in;
        cached.expires_at = System.currentTimeMillis()
                + (response.expires_in * 1000L);

        Files.createDirectories(CACHE_FILE.getParent());

        Path temporaryFile = Files.createTempFile(
                CACHE_FILE.getParent(),
                "auth-",
                ".tmp"
        );

        try {
            Files.writeString(
                    temporaryFile,
                    GSON.toJson(cached),
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE
            );

            try {
                Files.move(
                        temporaryFile,
                        CACHE_FILE,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING
                );
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(
                        temporaryFile,
                        CACHE_FILE,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private static CachedAuth getCachedData() throws Exception {
        if (!Files.exists(CACHE_FILE)) {
            return null;
        }

        CachedAuth cached = GSON.fromJson(
                Files.readString(CACHE_FILE),
                CachedAuth.class
        );

        if (cached == null ||
                cached.access_tokenEnc == null ||
                cached.name == null ||
                cached.uuid == null ||
                cached.expires_at <= 0) {
            return null;
        }

        if (System.currentTimeMillis() >= cached.expires_at - 120_000L) {
            Files.deleteIfExists(CACHE_FILE);
            return null;
        }

        return cached;
    }


    public static MinecraftSession getCachedSession() {
        try {
            CachedAuth cached = getCachedData();

            if (cached == null) {
                return null;
            }

            UUID uuid = MinecraftProfile.parseUndashedUuid(cached.uuid);

            if (uuid == null) {
                return null;
            }

            String accessToken = decrypt(cached.access_tokenEnc);

            return new MinecraftSession(
                    accessToken,
                    cached.name,
                    uuid
            );

        } catch (Exception e) {
            return null;
        }
    }

    public static void clear() throws Exception {
        Files.deleteIfExists(CACHE_FILE);

        try (Keyring keyring = Keyring.create()) {
            keyring.deletePassword(SERVICE, ACCOUNT);
        }
    }
}