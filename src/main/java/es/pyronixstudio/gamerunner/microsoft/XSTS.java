package es.pyronixstudio.gamerunner.microsoft;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.joel.EasyBodyHandler;
import com.joel.EasyHttpRequest;
import com.joel.EasyHttpResponse;
import es.pyronixstudio.gamerunner.MinecraftLaunch;

public class XSTS implements IAuth<XSTS.XSTSResponse> {

    private final XboxLive.XboxLiveResponse xboxResponse;
    private final Gson gson = new GsonBuilder().disableHtmlEscaping().create();
    private final String URL = "https://xsts.auth.xboxlive.com/xsts/authorize";

    public XSTS(XboxLive.XboxLiveResponse xboxResponse) {
        this.xboxResponse = xboxResponse;
    }

    public static class XSTSRequesJson {


        public XSTSRequesJson.Properties Properties;
        public String RelyingParty = "rp://api.minecraftservices.com/";
        public String TokenType = "JWT";

        public XSTSRequesJson(String userToken) {
            this.Properties = new Properties();
            this.Properties.UserTokens = new String[]{userToken};
        }

        public static class Properties {
            public String SandboxId = "RETAIL";
            public String[] UserTokens;
        }


    }

    public class XSTSResponse {

        public String IssueInstant;
        public String NotAfter;
        public String Token;
        public XSTSResponse.DisplayClaims DisplayClaims;

        public static class DisplayClaims {
            public Xui[] xui;

            public static class Xui {
                public String uhs;
            }
        }
    }

    @Override
    public XSTSResponse auth() {
        if (xboxResponse == null)
            return null;
        try {
            XSTS.XSTSRequesJson requesJson = new XSTSRequesJson(xboxResponse.Token);
            String json = gson.toJson(requesJson);

            EasyHttpRequest request = EasyHttpRequest.newBuilder()
                    .url(URL)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(EasyBodyHandler.fromString(json))
                    .build();
            EasyHttpResponse<String> response = MinecraftLaunch.client.send(request, EasyBodyHandler.ofString());

            String bodyResponse = response.body();
            if (response.getStatusCode() != 200)
                return null;
            XSTS.XSTSResponse xstsResponse = gson.fromJson(bodyResponse, XSTS.XSTSResponse.class);
            return xstsResponse;
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }
}
