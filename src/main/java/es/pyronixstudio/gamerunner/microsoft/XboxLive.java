package es.pyronixstudio.gamerunner.microsoft;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.joel.EasyBodyHandler;
import com.joel.EasyHttpRequest;
import com.joel.EasyHttpResponse;
import es.pyronixstudio.gamerunner.MinecraftLaunch;

public class XboxLive implements IAuth<XboxLive.XboxLiveResponse> {

    private final String URL = "https://user.auth.xboxlive.com/user/authenticate";
    private final Gson gson = new GsonBuilder().disableHtmlEscaping().create();

    private static class XboxLiveRequestJson {
        public Properties Properties;
        public String RelyingParty;
        public String TokenType;

        private static class Properties {
            public String AuthMethod = "RPS";
            public String SiteName = "user.auth.xboxlive.com";
            public String RpsTicket;
        }
    }

    public static class XboxLiveResponse {
        public String IssueInstant;
        public String NotAfter;
        public String Token;
        public DisplayClaims DisplayClaims;

        public static class DisplayClaims {
            public Xui[] xui;
        }

        public static class Xui {
            public String uhs;
        }
    }

    private final String microsoftAccessToken;

    public XboxLive(String accessToken) {
        this.microsoftAccessToken = accessToken;
    }

    @Override
    public XboxLiveResponse auth() {
        if(microsoftAccessToken == null)
            return null;
        try {
            XboxLiveRequestJson requestJson = new XboxLiveRequestJson();
            requestJson.Properties = new XboxLiveRequestJson.Properties();
            requestJson.Properties.RpsTicket = "d=" + microsoftAccessToken;
            requestJson.RelyingParty = "http://auth.xboxlive.com";
            requestJson.TokenType = "JWT";
            String body = gson.toJson(requestJson);

            EasyHttpRequest request = EasyHttpRequest.newBuilder()
                    .url(URL)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(EasyBodyHandler.fromString(body))
                    .build();
            EasyHttpResponse<String> response = MinecraftLaunch.client.send(request, EasyBodyHandler.ofString());

            String bodyResponse = response.body();
            if(response.getStatusCode() != 200)
                return null;
            XboxLiveResponse xblResponse = gson.fromJson(bodyResponse, XboxLiveResponse.class);

            return xblResponse;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
