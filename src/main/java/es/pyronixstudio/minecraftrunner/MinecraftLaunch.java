package es.pyronixstudio.minecraftrunner;

import com.joel.EasyHttpClient;

import java.util.HashMap;
import java.util.Map;

public class MinecraftLaunch {
    public static final Map<String, String> argumentos = new HashMap<>();
    public static EasyHttpClient client = new EasyHttpClient();
    public static final OS OS = new OS();



    public static void main(String[] args) {
       for(int i = 0; i < args.length ; i+=2){
           String clave = args[i];
           if(!clave.startsWith("--"))
               continue;
           String valor = args[i+1];
           argumentos.put(clave.substring(2), valor);
       }
        try {
            new MinecraftLaunch().init();
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    private void init(){
      new MinecraftVersionsManager().init();

    }


}
