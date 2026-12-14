package es.pyronixstudio.gamerunner;

import com.joel.EasyHttpClient;
import es.pyronixstudio.gamerunner.microsoft.AuthManager;
import es.pyronixstudio.gamerunner.microsoft.MinecraftSession;

import java.util.HashMap;
import java.util.Map;

public class MinecraftLaunch {
    public static final Map<String, String> argumentos = new HashMap<>();
    public static EasyHttpClient client = new EasyHttpClient();
    public static final OS OS = new OS();

    public static void main(String[] args) {
        for (int i = 0; i < args.length; i += 2) {
            String clave = args[i];
            if (!clave.startsWith("--")) {
                continue;
            }
            String valor = args[i + 1];
            argumentos.put(clave.substring(2), valor);
        }
        try {
            new MinecraftLaunch().init();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void init() {
        MinecraftSession session = null;
        if (Rutas.OFFLINE) {
            new MinecraftVersionsManager().init(null);
            return;
        }
        session = new AuthManager().startAuth();
        if (session == null) {
            System.err.println("No se pudo iniciar sesion con Microsoft");
            return;
        }
        new MinecraftVersionsManager().init(session);
    }
}
