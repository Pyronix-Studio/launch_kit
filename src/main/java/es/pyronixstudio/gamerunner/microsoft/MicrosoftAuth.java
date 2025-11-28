package es.pyronixstudio.gamerunner.microsoft;

import com.microsoft.aad.msal4j.IAccount;
import com.microsoft.aad.msal4j.IAuthenticationResult;
import com.microsoft.aad.msal4j.ITokenCacheAccessAspect;
import com.microsoft.aad.msal4j.ITokenCacheAccessContext;
import com.microsoft.aad.msal4j.InteractiveRequestParameters;
import com.microsoft.aad.msal4j.Prompt;
import com.microsoft.aad.msal4j.PublicClientApplication;
import com.microsoft.aad.msal4j.SilentParameters;
import es.pyronixstudio.gamerunner.Rutas;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

public class MicrosoftAuth implements IAuth {

    private final PublicClientApplication app;
    private final URI redirectUri;
    private final InteractiveRequestParameters parameters;
    private final Path userHome = Path.of(System.getProperty("user.home"));
    private final Path pyronixStudioHomeFolder = userHome.resolve(".pyronixstudio");
    private final File cacheFile = pyronixStudioHomeFolder.resolve("msal_cache.enc").toFile();
    private final File keyFile = pyronixStudioHomeFolder.resolve("msal_cache.key").toFile();

    private final SecretKey secretKey;

    public MicrosoftAuth() throws Exception {
        // Crear carpeta si no existe
        cacheFile.getParentFile().mkdirs();

        // Cargar o generar clave
        if (keyFile.exists()) {
            byte[] keyBytes = Files.readAllBytes(keyFile.toPath());
            secretKey = new SecretKeySpec(keyBytes, "AES");
        } else {
            KeyGenerator kg = KeyGenerator.getInstance("AES");
            kg.init(128);
            secretKey = kg.generateKey();
            Files.write(keyFile.toPath(), secretKey.getEncoded());
        }
        this.redirectUri = URI.create(Rutas.REDIRECT_URL);

        this.app = PublicClientApplication.builder(Rutas.CLIENT_ID)
                .authority("https://login.microsoftonline.com/consumers")
                .setTokenCacheAccessAspect(new SecureTokenCacheAspect())
                .build();

        this.parameters = InteractiveRequestParameters.builder(redirectUri)
                .prompt(Prompt.SELECT_ACCOUNT)
                .scopes(Rutas.SCOPES)
                .build();
    }

    @Override
    public String auth() {
        try {
            IAuthenticationResult result = null;
            for (IAccount account : app.getAccounts().join()) {
                try {
                    SilentParameters silent = SilentParameters.builder(Rutas.SCOPES, account).build();
                    result = app.acquireTokenSilently(silent).join();
                } catch (Exception ignored) {}
            }
            if (result == null) {
                result = app.acquireToken(parameters).join();
            }
            return result.accessToken();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private class SecureTokenCacheAspect implements ITokenCacheAccessAspect {

        @Override
        public void beforeCacheAccess(ITokenCacheAccessContext context) {
            try {
                if (cacheFile.exists()) {
                    byte[] all = Files.readAllBytes(cacheFile.toPath());
                    byte[] iv = new byte[12];
                    byte[] cipherText = new byte[all.length - 12];
                    System.arraycopy(all, 0, iv, 0, 12);
                    System.arraycopy(all, 12, cipherText, 0, cipherText.length);

                    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                    cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));
                    byte[] decrypted = cipher.doFinal(cipherText);
                    context.tokenCache().deserialize(new String(decrypted));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public void afterCacheAccess(ITokenCacheAccessContext context) {
            if (!context.hasCacheChanged()) return;
            try {
                String serialized = context.tokenCache().serialize();
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                byte[] iv = new byte[12];
                new SecureRandom().nextBytes(iv);
                cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));
                byte[] encrypted = cipher.doFinal(serialized.getBytes());

                byte[] combined = new byte[iv.length + encrypted.length];
                System.arraycopy(iv, 0, combined, 0, iv.length);
                System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);
                Files.write(cacheFile.toPath(), combined);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
