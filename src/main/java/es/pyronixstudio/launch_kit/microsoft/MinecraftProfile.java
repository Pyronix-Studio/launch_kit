package es.pyronixstudio.launch_kit.microsoft;

import com.google.gson.Gson;
import com.joel.EasyBodyHandler;
import com.joel.EasyHttpRequest;
import com.joel.EasyHttpResponse;
import es.pyronixstudio.launch_kit.MinecraftLaunch;

import java.util.UUID;

public class MinecraftProfile implements IAuth<MinecraftProfile.ProfileResponse> {

    private final String URL = "https://api.minecraftservices.com/minecraft/profile";
    private final Gson gson = new Gson();
    private final String minecraftAccessToken;

    public MinecraftProfile(String minecraftAccessToken) {
        this.minecraftAccessToken = minecraftAccessToken;
    }

    public static class ProfileResponse {
        public String id;
        public String name;
    }

    @Override
    public ProfileResponse auth() {
        if (minecraftAccessToken == null || minecraftAccessToken.isEmpty()) {
            return null;
        }
        try {
            EasyHttpRequest request = EasyHttpRequest.newBuilder()
                    .url(URL)
                    .header("Authorization", "Bearer " + minecraftAccessToken)
                    .GET()
                    .build();
            EasyHttpResponse<String> response = MinecraftLaunch.client.send(request, EasyBodyHandler.ofString());
            if (response.getStatusCode() != 200) {
                return null;
            }
            return gson.fromJson(response.body(), ProfileResponse.class);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static UUID parseUndashedUuid(String value) {
        if (value == null || value.length() != 32) {
            return null;
        }
        String formatted = value.replaceFirst(
                "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)",
                "$1-$2-$3-$4-$5"
        );
        return UUID.fromString(formatted);
    }
}
