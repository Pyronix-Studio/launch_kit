package es.pyronixstudio.gamerunner.microsoft;

import java.util.UUID;

public class MinecraftSession {
    public final String accessToken;
    public final String username;
    public final UUID uuid;

    public MinecraftSession(String accessToken, String username, UUID uuid) {
        this.accessToken = accessToken;
        this.username = username;
        this.uuid = uuid;
    }
}
