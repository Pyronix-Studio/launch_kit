package es.pyronixstudio.launch_kit;

import com.joel.EasyHttpClient;
import es.pyronixstudio.launch_kit.microsoft.AuthManager;
import es.pyronixstudio.launch_kit.microsoft.MinecraftSession;

import java.util.HashMap;
import java.util.Map;

public class MinecraftLaunch {
    public static final Map<String, String> argumentos = new HashMap<>();
    public static EasyHttpClient client = new EasyHttpClient();
    public static final OS OS = new OS();

    public static void main(String[] args) {
        for (int i = 0; i < args.length;) {
            String clave = args[i];

            if (!clave.startsWith("--")) {
                i++;
                continue;
            }

            StringBuilder valor = new StringBuilder();

            i++;

            while (i < args.length && !args[i].startsWith("--")) {
                if (!valor.isEmpty()) {
                    valor.append(" ");
                }

                valor.append(args[i]);
                i++;
            }

            argumentos.put(clave.substring(2), valor.toString());
        }
        try {
            new MinecraftLaunch().init();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void init() {
        MinecraftSession session = new AuthManager().startAuth();
        if (session == null) {
            System.err.println("No se pudo iniciar sesion con Microsoft");
            return;
        }
        new MinecraftVersionsManager().init(session);
    }
}
