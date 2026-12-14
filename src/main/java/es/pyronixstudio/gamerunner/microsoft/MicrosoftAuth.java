package es.pyronixstudio.gamerunner.microsoft;

import com.microsoft.aad.msal4j.IAccount;
import com.microsoft.aad.msal4j.IAuthenticationResult;
import com.microsoft.aad.msal4j.ITokenCacheAccessAspect;
import com.microsoft.aad.msal4j.InteractiveRequestParameters;
import com.microsoft.aad.msal4j.Prompt;
import com.microsoft.aad.msal4j.PublicClientApplication;
import com.microsoft.aad.msal4j.SilentParameters;
import com.microsoft.aad.msal4jextensions.PersistenceSettings;
import com.microsoft.aad.msal4jextensions.PersistenceTokenCacheAccessAspect;
import es.pyronixstudio.gamerunner.Rutas;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

public class MicrosoftAuth implements IAuth<String> {

    private final PublicClientApplication app;
    private final URI redirectUri;
    private final InteractiveRequestParameters parameters;

    public MicrosoftAuth() throws Exception {
        Path cacheDir = Path.of(System.getProperty("user.home"), ".pyronixstudio", "msal");
        Files.createDirectories(cacheDir);

        PersistenceSettings settings = PersistenceSettings.builder("msal_cache", cacheDir)
                .setMacKeychain("PyronixLauncher", "MicrosoftAuthCache")
                .setLinuxKeyring(null,
                        "pyronix.launcher",
                        "MSAL cache",
                        "app",
                        "pyronix-launcher",
                        "account",
                        "msal")
                .setLockRetry(1000, 50)
                .build();

        ITokenCacheAccessAspect persistenceAspect = new PersistenceTokenCacheAccessAspect(settings);
        this.redirectUri = URI.create(Rutas.REDIRECT_URL);
        this.app = PublicClientApplication.builder(Rutas.CLIENT_ID)
                .authority("https://login.microsoftonline.com/consumers")
                .setTokenCacheAccessAspect(persistenceAspect)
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
                } catch (Exception ignored) {
                }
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
}
