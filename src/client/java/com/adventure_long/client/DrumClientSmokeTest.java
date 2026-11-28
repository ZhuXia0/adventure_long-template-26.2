package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.DrumDemonChiItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Opt-in real-client regression check; never enabled in an ordinary launch. */
final class DrumClientSmokeTest {
    private static boolean finished;
    static void register(){
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(finished||client.gui.overlay()!=null||client.gui.screen()==null)return;
            if(client.getModelManager()==null)return;
            var provider=GeoRenderProvider.of(DrumDemonChiItem.ITEM);
            var renderer=provider.getGeoItemRenderer();
            if(renderer==null||renderer!=provider.getGeoItemRenderer())
                throw new AssertionError("Drum renderer must initialize lazily and retain one instance");
            // 26.2 item components are bound when joining a world; do not make
            // ItemStacks at the title screen. Check the loaded model graph here.
            if(client.getModelManager().getItemModel(Adventure_long.id("drum_demon_chi"))==null)
                throw new AssertionError("Drum item model failed to load");
            finished=true;
            Adventure_long.LOGGER.info("CLIENT_SMOKE_PASS: client startup, completed resource reload, lazy drum renderer and loaded item model.");
            client.stop();
        });
    }
}
