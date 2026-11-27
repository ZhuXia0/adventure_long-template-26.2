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
        System.out.println("GeckoLib baked Dai Gui geometry and " + animations.getAsJsonObject("animations").size() + " animations successfully.");
    }
}
