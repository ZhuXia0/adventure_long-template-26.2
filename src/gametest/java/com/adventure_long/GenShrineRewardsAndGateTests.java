package com.adventure_long;

import java.util.HashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GenShrineRewardsAndGateTests {
    @GameTest(maxTicks=20)
    public void everyShrineChestHasAbundantVariedFood(GameTestHelper test){
        var table=test.getLevel().getServer().reloadableRegistries().getLootTable(
            ResourceKey.create(Registries.LOOT_TABLE,Adventure_long.id("chests/gen_shrine")));
        var params=new LootParams.Builder(test.getLevel()).withParameter(LootContextParams.ORIGIN,
            test.absoluteVec(new Vec3(3,2,3))).create(LootContextParamSets.CHEST);
        var varieties=new HashSet<Object>();
        for(int seed=1;seed<=200;seed++){
            var stacks=table.getRandomItems(params,seed*9173L);var perChest=new HashSet<Object>();int count=0;
            for(var stack:stacks)if(stack.has(DataComponents.FOOD)){
                perChest.add(stack.getItem());varieties.add(stack.getItem());count+=stack.getCount();
                test.assertTrue(stack.getCount()<=stack.getMaxStackSize(),"Food reward stacks must be legal");
            }
            test.assertTrue(perChest.size()>=8,"Every chest must have at least eight distinct food types");
            test.assertTrue(count>=98,"Every chest must have at least 98 food items, seed="+seed+", found="+count);
            test.assertTrue(stacks.size()<=27,"Supplies must fit in a single chest");
        }
        test.assertTrue(varieties.size()>=18,"All 18 food varieties must be reachable");test.succeed();
    }

    @GameTest(structure="adventure_long_test:arena",maxTicks=15,skyAccess=true)
    public void portalSharesBossCenterAndClosesFromSpawnClock(GameTestHelper test) throws Exception {
        var level=test.getLevel();BlockPos core=test.absolutePos(new BlockPos(88,16,88));
        var record=new PoKongSavedData.Record(level.dimension().identifier().toString(),core);
        var transform=net.minecraft.nbt.TagParser.parseCompoundFully(PoKongSummonGate.transformation(PoKongSummonGate.WIDTH));
        var scale=transform.read("scale",com.mojang.serialization.Codec.FLOAT.listOf()).orElseThrow();
        var translation=transform.read("translation",com.mojang.serialization.Codec.FLOAT.listOf()).orElseThrow();
        var rotation=transform.read("left_rotation",com.mojang.serialization.Codec.FLOAT.listOf()).orElseThrow();
        test.assertTrue(Math.abs(translation.get(0)+scale.get(0)/2)<.0001
            &&Math.abs(translation.get(2)+scale.get(2)/2)<.0001,"The portal must stay centered on the boss throughout scaling");
        test.assertTrue(rotation.get(0)==0&&rotation.get(1)==0&&rotation.get(2)==0&&rotation.get(3)==1,
            "Portal must stand upright; no 90 degree Z rotation");
        test.assertTrue(Math.abs(scale.get(0)-6.2)<.001&&Math.abs(scale.get(1)-8.2)<.001,
            "Portal width/height must fit Po Kong instead of becoming a sideways seven-block plane");
        PoKongSummonGate.tick(level,record,56);
        var bounds=new AABB(core).inflate(12);
        var displays=level.getEntitiesOfClass(Display.BlockDisplay.class,bounds,e->e.getBlockState().is(PoKongContent.GEN_DOOR));
        test.assertTrue(displays.size()==1,"Exactly one gate must be created");
        test.assertTrue(displays.getFirst().position().distanceToSqr(new Vec3(core.getX()+.5,core.getY()+1,core.getZ()+.5))<.0001,
            "Portal entity origin must equal the exact boss spawn position");
        record.phase=PoKongSavedData.Phase.ACTIVE;record.changedAt=level.getGameTime()-31;
        var saved=PoKongSavedData.get(level.getServer());saved.records.put(record.id,record);saved.setDirty();
        test.runAfterDelay(4,()->{
            test.assertTrue(level.getEntitiesOfClass(Display.BlockDisplay.class,bounds,e->e.getBlockState().is(PoKongContent.GEN_DOOR)).isEmpty(),
                "Gate must close 32 ticks after spawn; must not subtract the opening delay again");
            test.assertTrue(record.gateClosed,"Completed closure must persist, avoiding leaked gates on reload");
            saved.records.remove(record.id);saved.setDirty();test.succeed();
        });
    }
}
