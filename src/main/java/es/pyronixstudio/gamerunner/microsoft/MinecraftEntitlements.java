package es.pyronixstudio.gamerunner.microsoft;

import com.google.gson.Gson;
import com.joel.EasyBodyHandler;
import com.joel.EasyHttpRequest;
import com.joel.EasyHttpResponse;
import es.pyronixstudio.gamerunner.MinecraftLaunch;

public class MinecraftEntitlements implements IAuth<Boolean> {

    private final String URL = "https://api.minecraftservices.com/entitlements/mcstore";
    private final Gson gson = new Gson();
    private final String minecraftAccessToken;

    public MinecraftEntitlements(String minecraftAccessToken) {
        this.minecraftAccessToken = minecraftAccessToken;
    }

    private static class EntitlementsResponse {
        Item[] items;
        String signature;
        String keyId;
    }

    private static class Item {
        String name;
        String signature;
    }

    @Override
    public Boolean auth() {
        if (minecraftAccessToken == null || minecraftAccessToken.isEmpty()) {
            return false;
        }
        try {
            EasyHttpRequest request = EasyHttpRequest.newBuilder()
                    .url(URL)
                    .header("Authorization", "Bearer " + minecraftAccessToken)
                    .GET()
                    .build();
            EasyHttpResponse<String> response = MinecraftLaunch.client.send(request, EasyBodyHandler.ofString());
            if (response.getStatusCode() != 200) {
                return false;
            }
            EntitlementsResponse entitlements = gson.fromJson(response.body(), EntitlementsResponse.class);
            if (entitlements == null || entitlements.items == null) {
                return false;
            }
            for (Item item : entitlements.items) {
                if (item == null || item.name == null) {
                    continue;
                }
                if ("product_minecraft".equals(item.name) || "game_minecraft".equals(item.name)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
