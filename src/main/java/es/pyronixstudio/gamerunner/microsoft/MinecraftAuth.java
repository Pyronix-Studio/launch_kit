package es.pyronixstudio.gamerunner.microsoft;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.joel.EasyBodyHandler;
import com.joel.EasyHttpRequest;
import com.joel.EasyHttpResponse;
import es.pyronixstudio.gamerunner.MinecraftLaunch;

public class MinecraftAuth implements IAuth<MinecraftAuth.MinecraftAuthResponse> {

    private final String URL = "https://api.minecraftservices.com/authentication/login_with_xbox";
    private final Gson gson = new GsonBuilder().disableHtmlEscaping().create();

    private final XSTS.XSTSResponse xsts;

    public MinecraftAuth(XSTS.XSTSResponse xsts) {
        this.xsts = xsts;
    }

    private static class MinecraftAuthRequestJson {

        public String identityToken;

        private MinecraftAuthRequestJson(XSTS.XSTSResponse xstsResponse) {
            this.identityToken = String.format("XBL3.0 x=%s;%s", xstsResponse.DisplayClaims.xui[0].uhs, xstsResponse.Token);
        }

    }

    public static class MinecraftAuthResponse {
        public String username;
        public String[] roles;
        public String access_token;
        public String token_type;
        public int expires_in;
    }

    @Override
    public MinecraftAuthResponse auth() {
        if(xsts == null)
            return null;
        try {
            MinecraftAuthRequestJson requestJson = new MinecraftAuthRequestJson(xsts);
            String body = gson.toJson(requestJson);
            EasyHttpRequest request = EasyHttpRequest.newBuilder()
                    .url(URL)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(EasyBodyHandler.fromString(body))
                    .build();
            EasyHttpResponse<String> response = MinecraftLaunch.client.send(request, EasyBodyHandler.ofString());

            String bodyResponse = response.body();
            if (response.getStatusCode() != 200)
                return null;
            MinecraftAuth.MinecraftAuthResponse minecraftAuthResponse = gson.fromJson(bodyResponse, MinecraftAuth.MinecraftAuthResponse.class);
            System.out.println(minecraftAuthResponse.access_token + " " );
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}
