package es.pyronixstudio.gamerunner.microsoft;

public class AuthManager {
    //Minecraft token need -> MSToken -> XBOXLiveToken -> XSTSToken and XUI -> MinecraftToken :D -> Check licence -> Now can open the game!
    //Very important Step if User dont Own Minecraft we CANT LAUNCH THE GAME we need to ensure that user own the game its very important
    public void startAuth(){
        try{
            System.out.println("Intentando Obtener Token de Microsoft");
            String microsoftToken = new MicrosoftAuth().auth();
            System.out.println("Ahora vamos a intentar a partir de MicrosoftToken obtener XBOX Live token");
            XboxLive.XboxLiveResponse xboxLive = new XboxLive(microsoftToken).auth();
            System.out.println("Bien.. Ahora vamos a obtener el XSTS token y XUI");
            XSTS.XSTSResponse xboxXSTS = new XSTS(xboxLive).auth();
            System.out.println("Ya casi! Ahora vamos a obtener el Minecraft Access Token");
            MinecraftAuth.MinecraftAuthResponse mc = new MinecraftAuth(xboxXSTS).auth();
            System.out.println("Bien! Ahora solo nos falta comprobar que tiene Minecraft Comprado");

        }catch (Exception e){
            e.printStackTrace();
        }
    }

}
