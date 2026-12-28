package es.pyronixstudio.launch_kit.microsoft;

import java.util.UUID;

public class AuthManager {

    public MinecraftSession startAuth() {
        try {

            // Intentar recuperar la sesión cacheada.
            System.out.println("Comprobando sesión de Minecraft cacheada");
            MinecraftSession cached = MinecraftAuthCache.getCachedSession();
            if (cached != null) {
                System.out.println("Cuenta verificada: " + cached.username);
                return cached;
            }

            System.out.println("Intentando Obtener Token de Microsoft");
            String microsoftToken = new MicrosoftAuth().auth();
            if (microsoftToken == null) {
                System.err.println("No se pudo obtener el token de Microsoft");
                return null;
            }

            System.out.println("Ahora vamos a intentar a partir de MicrosoftToken obtener XBOX Live token");
            XboxLive.XboxLiveResponse xboxLive = new XboxLive(microsoftToken).auth();
            if (xboxLive == null) {
                System.err.println("No se pudo obtener el token de Xbox Live");
                return null;
            }

            System.out.println("Bien.. Ahora vamos a obtener el XSTS token y XUI");
            XSTS.XSTSResponse xboxXSTS = new XSTS(xboxLive).auth();
            if (xboxXSTS == null) {
                System.err.println("No se pudo obtener el token de XSTS");
                return null;
            }

            System.out.println("Ya casi! Ahora vamos a obtener el Minecraft Access Token");
            MinecraftAuth.MinecraftAuthResponse mc = new MinecraftAuth(xboxXSTS).auth();
            if (mc == null || mc.access_token == null) {
                System.err.println("No se pudo obtener el token de Minecraft");
                return null;
            }

            System.out.println("Bien! Ahora solo nos falta comprobar que tiene Minecraft Comprado");
            boolean ownsMinecraft = new MinecraftEntitlements(mc.access_token).auth();
            if (!ownsMinecraft) {
                System.err.println("La cuenta no tiene Minecraft comprado o no se pudo validar la licencia");
                return null;
            }

            MinecraftProfile.ProfileResponse profile = new MinecraftProfile(mc.access_token).auth();
            if (profile == null || profile.id == null || profile.name == null) {
                System.err.println("No se pudo obtener el perfil de Minecraft");
                return null;
            }

            UUID uuid = MinecraftProfile.parseUndashedUuid(profile.id);
            if (uuid == null) {
                System.err.println("El UUID del perfil de Minecraft no es valido");
                return null;
            }
            MinecraftAuthCache.save(mc, profile);
            System.out.println("Cuenta verificada: " + profile.name);
            return new MinecraftSession(mc.access_token, profile.name, uuid);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
