import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import java.nio.file.Files;
import java.nio.file.Path;

/** Validates that Blockbench-exported Po Kong geometry and animation JSON bake in GeckoLib. */
public final class PoKongAssetCheck {
    public static void main(String[] args) throws Exception {
        Path assets = Path.of(args[0], "src/main/resources/assets/adventure_long/geckolib");
        Path modAssets = Path.of(args[0], "src/main/resources/assets/adventure_long");
        JsonObject gateModel = JsonParser.parseString(Files.readString(modAssets.resolve("models/block/gen_door.json"))).getAsJsonObject();
        String gateTexture = gateModel.getAsJsonObject("textures").get("all").getAsString();
        if (gateTexture.startsWith("adventure_long:")) gateTexture = gateTexture.substring("adventure_long:".length());
        Path gateTextureFile = modAssets.resolve("textures/" + gateTexture + ".png");
        if (!Files.isRegularFile(gateTextureFile)) throw new AssertionError("Gen Gate texture is missing: " + gateTextureFile);
        var loader = new GeckoLibGsonLoader();
        var id = Identifier.fromNamespaceAndPath("adventure_long", "entity/po_kong");
        JsonObject geometry = JsonParser.parseString(Files.readString(assets.resolve("models/entity/po_kong.geo.json"))).getAsJsonObject();
        JsonObject animations = JsonParser.parseString(Files.readString(assets.resolve("animations/entity/po_kong.animation.json"))).getAsJsonObject();
        var model = loader.bakeGeckoLibModelFile(id, geometry);
        var baked = loader.bakeGeckoLibAnimationsFile(id, animations, MathParser.createWithDeduplication());
        if (model == null || baked == null) throw new AssertionError("GeckoLib returned empty Po Kong resources");
        int bones = geometry.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject()
                .getAsJsonArray("bones").size();
        int actions = animations.getAsJsonObject("animations").size();
        if (bones < 18 || actions < 15) throw new AssertionError("Po Kong rig is incomplete: " + bones + " bones, " + actions + " animations");
        System.out.println("GeckoLib baked Po Kong geometry (" + bones + " bones) and " + actions + " animations.");
        var bb=JsonParser.parseString(Files.readString(Path.of(args[0],"docs/po_kong.bbmodel"))).getAsJsonObject();
        var elements=bb.getAsJsonArray("elements");JsonObject skull=null;
        for(var value:elements){var element=value.getAsJsonObject();if(element.get("name").getAsString().equals("head"))skull=element;}
        if(skull==null)throw new AssertionError("Po Kong skull is missing");
        for(var value:elements){
            var hair=value.getAsJsonObject();String name=hair.get("name").getAsString();
            if(!(name.startsWith("hair_")||name.startsWith("bun_")))continue;
            for(int axis=0;axis<3;axis++)for(String end:new String[]{"from","to"})for(String skullEnd:new String[]{"from","to"}){
                double h=hair.getAsJsonArray(end).get(axis).getAsDouble(),s=skull.getAsJsonArray(skullEnd).get(axis).getAsDouble();
                if(Math.abs(h-s)>0.00001)continue;
                boolean overlaps=true;
                for(int other=0;other<3;other++)if(other!=axis){
                    double lo=Math.max(hair.getAsJsonArray("from").get(other).getAsDouble(),skull.getAsJsonArray("from").get(other).getAsDouble());
                    double hi=Math.min(hair.getAsJsonArray("to").get(other).getAsDouble(),skull.getAsJsonArray("to").get(other).getAsDouble());
                    if(hi-lo<=0.00001)overlaps=false;
                }
                if(overlaps)throw new AssertionError("Hair/skin coplanar surface: "+name+", axis="+axis);
            }
        }
        var faceUv=skull.getAsJsonObject("faces").getAsJsonObject("north").getAsJsonArray("uv");
        double faceWidth=skull.getAsJsonArray("to").get(0).getAsDouble()-skull.getAsJsonArray("from").get(0).getAsDouble();
        if((faceUv.get(2).getAsDouble()-faceUv.get(0).getAsDouble())/faceWidth<4)
            throw new AssertionError("Face UV lost its four-texel detail density");
        System.out.println("Verified fine face UVs and no coplanar hair/skull surfaces.");
        var drumId=Identifier.fromNamespaceAndPath("adventure_long","item/drum_demon_chi");
        var drumGeo=JsonParser.parseString(Files.readString(assets.resolve("models/item/drum_demon_chi.geo.json"))).getAsJsonObject();
        var drumAnim=JsonParser.parseString(Files.readString(assets.resolve("animations/item/drum_demon_chi.animation.json"))).getAsJsonObject();
        if(loader.bakeGeckoLibModelFile(drumId,drumGeo)==null
            ||loader.bakeGeckoLibAnimationsFile(drumId,drumAnim,MathParser.createWithDeduplication())==null)
            throw new AssertionError("Drum model or beat animation failed to load");
        var icon=javax.imageio.ImageIO.read(modAssets.resolve("textures/item/drum_demon_chi.png").toFile());
        var flower=javax.imageio.ImageIO.read(modAssets.resolve("textures/item/flower_demon_chi.png").toFile());
        if(icon.getWidth()!=flower.getWidth()||icon.getHeight()!=flower.getHeight())throw new AssertionError("Drum/flower icon resolution mismatch");
        System.out.println("GeckoLib baked articulated drum and mallet with the beat animation; icon matches flower at "+icon.getWidth()+"px.");
    }
}
