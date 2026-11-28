import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import java.nio.file.Files;
import java.nio.file.Path;

/** Run with ./gradlew verifyDaiGuiResources: exercises the real GeckoLib JSON baker. */
public final class DaiGuiAssetCheck {
    public static void main(String[] args) throws Exception {
        Path assets = Path.of(args[0], "src/main/resources/assets/adventure_long/geckolib");
        var loader = new GeckoLibGsonLoader();
        var id = Identifier.fromNamespaceAndPath("adventure_long", "entity/dai_gui");
        JsonObject geometry = JsonParser.parseString(Files.readString(assets.resolve("models/entity/dai_gui.geo.json"))).getAsJsonObject();
        JsonObject animations = JsonParser.parseString(Files.readString(assets.resolve("animations/entity/dai_gui.animation.json"))).getAsJsonObject();
        var model = loader.bakeGeckoLibModelFile(id, geometry);
        var baked = loader.bakeGeckoLibAnimationsFile(id, animations, MathParser.createWithDeduplication());
        if (model == null || baked == null) throw new AssertionError("GeckoLib returned empty baked resources");
        var active=new java.util.ArrayList<JsonObject>();
        for(var value:geometry.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")){
            var bone=value.getAsJsonObject();
            if(bone.get("name").getAsString().startsWith("surface_")||!bone.has("cubes"))continue;
            for(var cube:bone.getAsJsonArray("cubes"))active.add(cube.getAsJsonObject());
        }
        for(int i=0;i<active.size();i++)for(int j=i+1;j<active.size();j++)for(int axis=0;axis<3;axis++)for(int end=0;end<2;end++){
            var a=active.get(i);var b=active.get(j);
            double ap=a.getAsJsonArray("origin").get(axis).getAsDouble()+end*a.getAsJsonArray("size").get(axis).getAsDouble();
            double bp=b.getAsJsonArray("origin").get(axis).getAsDouble()+end*b.getAsJsonArray("size").get(axis).getAsDouble();
            if(Math.abs(ap-bp)>.000001)continue;
            boolean overlap=true;
            for(int k=0;k<3;k++)if(k!=axis){
                double alo=a.getAsJsonArray("origin").get(k).getAsDouble(),blo=b.getAsJsonArray("origin").get(k).getAsDouble();
                double ahi=alo+a.getAsJsonArray("size").get(k).getAsDouble(),bhi=blo+b.getAsJsonArray("size").get(k).getAsDouble();
                if(Math.min(ahi,bhi)-Math.max(alo,blo)<=.00001)overlap=false;
            }
            if(overlap)throw new AssertionError("Dai Gui coplanar outward surfaces: "+i+", "+j+", axis="+axis);
        }
        System.out.println("GeckoLib baked Dai Gui geometry and " + animations.getAsJsonObject("animations").size() + " animations successfully.");
        System.out.println("Checked active Dai Gui volumes for coplanar depth conflicts; burrow-only surface horns retained.");
    }
}
