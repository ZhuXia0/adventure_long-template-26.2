package com.adventure_long;

import com.adventure_long.arena.*;
import com.adventure_long.worldgen.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.phys.Vec3;

public final class KunArenaTests {
    private static BlockPos build(GameTestHelper t,Rotation rotation) {
        var level=t.getLevel();BlockPos center=t.absolutePos(new BlockPos(88,16,88));
        var builder=new StructurePiecesBuilder();KunPalaceStructure.addPieces(level.getStructureManager(),center,rotation,builder);
        var box=new BoundingBox(center.getX()-72,center.getY()-12,center.getZ()-72,center.getX()+72,center.getY()+24,center.getZ()+72);
        for(var p:builder.build().pieces())p.postProcess(level,level.structureManager(),level.getChunkSource().getGenerator(),
                net.minecraft.util.RandomSource.create(42),box,new ChunkPos(center.getX()>>4,center.getZ()>>4),center);
        return center;
    }
    private static KunArenaRecord record(GameTestHelper t,BlockPos center) {
        return KunArenaManager.nearest(t.getLevel(),center);
    }
    @GameTest(structure="adventure_long_test:arena",maxTicks=260,skyAccess=true)
    public void activateOnceThenResetWithoutOverwritingPlayerBlocks(GameTestHelper t) {
        BlockPos center=build(t,Rotation.NONE);var level=t.getLevel();
        var player=t.makeMockPlayer(GameType.SURVIVAL);player.setPos(Vec3.atBottomCenterOf(center.above()));
        t.runAtTickTime(5,()->{
            t.assertTrue(record(t,center)!=null,"Structure markers were not registered");
            t.assertTrue(KunArenaManager.loaded(level,record(t,center)),"Test arena chunks are not entity ticking");
            level.setBlock(center,Blocks.LODESTONE.defaultBlockState(),3);
            record(t,center).kunStoneMigrated=false;
            t.assertTrue(KunArenaManager.activate(level,center,player),"First activation failed");
            t.assertTrue(level.getBlockState(center).isAir(),"Core must disappear immediately on click");
            t.assertFalse(KunArenaManager.activate(level,center,player),"Second activation was not rejected");
        });
        t.runAtTickTime(15,()->{
            var a=record(t,center);
            t.assertTrue(!level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class,KunArenaManager.bounds(a)).isEmpty(),"Opening portal display was not created");
        });
        t.runAtTickTime(100,()->{
            var a=record(t,center);t.assertTrue(a.phase==KunArenaRecord.Phase.ACTIVE,"Arena never became ACTIVE: "+a.phase);
            t.assertTrue(level.getBlockState(center).isAir(),"Core reappeared before the battle ended");
            var bosses=level.getEntitiesOfClass(DaiGuiEntity.class,KunArenaManager.bounds(a),b->a.id.equals(b.arenaId()));
            t.assertTrue(bosses.size()==1,"Expected exactly one bound Boss");
            var boss=bosses.getFirst();boss.setNoAi(true);
            boss.setPos(Vec3.atBottomCenterOf(center.offset(25,1,0)));
            // A later player edit to an animated tile must survive reset.
            level.setBlock(a.at(-3,0,-5),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
            boss.hurtServer(level,boss.damageSources().genericKill(),DaiGuiEntity.MAX_HEALTH*2);
        });
        t.runAtTickTime(125,()->checkCorpseSave(t,center,true));
        t.runAtTickTime(140,()->checkCorpseSave(t,center,false));
        t.runAtTickTime(160,()->{
            var a=record(t,center);t.assertTrue(a.phase==KunArenaRecord.Phase.COOLDOWN,"Death did not finish reset: "+a.phase);
            t.assertTrue(level.getBlockState(a.at(-3,0,-5)).is(Blocks.DIAMOND_BLOCK),"Reset overwrote a player edit");
            t.assertTrue(level.getBlockState(center).isAir(),"Core reappeared during cooldown");
            t.assertTrue(a.bossUuid==null,"Boss UUID was not cleared after confirmed death");
            t.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class,KunArenaManager.bounds(a)).isEmpty(),"Portal display leaked after battle");

            t.assertTrue(KunArenaRecord.load(a.save()).changes.containsKey(center),"Core restoration was not saved through cooldown");
            t.assertFalse(KunArenaManager.activate(level,center,player),"Cooldown allowed a summon");
            a.cooldownUntil=level.getGameTime()+5;
        });
        t.runAtTickTime(164,()->{
            t.assertTrue(level.getBlockState(center).isAir(),"Core appeared before cooldown expired");
            level.setBlock(center.above(2),Blocks.STONE.defaultBlockState(),3);
        });
        t.runAtTickTime(166,()->{
            t.assertTrue(record(t,center).phase==KunArenaRecord.Phase.COOLDOWN && level.getBlockState(center).isAir(),"Obstructed spawn restored the core");
            level.setBlock(center.above(2),Blocks.AIR.defaultBlockState(),3);
            // Skylight propagation after removing the obstruction is asynchronous.
            t.succeedWhen(()->{
                var a=record(t,center);
                t.assertTrue(a.phase==KunArenaRecord.Phase.DORMANT && level.getBlockState(center).is(KunSummoningBlocks.KUN_STONE),
                        "Ready core was not restored: "+a.phase+" time="+level.getGameTime()+" until="+a.cooldownUntil+" sky="+level.canSeeSky(center.above()));
                t.assertTrue(KunArenaManager.activate(level,center,player),"Restored core could not summon again");
                t.assertTrue(level.getBlockState(center).isAir(),"Second summon did not hide core");
            });
        });
    }
    private static void checkCorpseSave(GameTestHelper t,BlockPos center,boolean hasPendingDrops) {
        var a=record(t,center);var boss=(DaiGuiEntity)t.getLevel().getEntity(a.bossUuid);
        var output=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,t.getLevel().registryAccess());
        boss.saveWithoutId(output);var tag=output.buildResult();
        t.assertTrue(!tag.getListOrEmpty("KunPendingDrops").isEmpty()==hasPendingDrops,"Death drops were not committed at the impact tick");
        var copy=DaiGuiContent.DAI_GUI.create(t.getLevel(),net.minecraft.world.entity.EntitySpawnReason.LOAD);
        copy.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,t.getLevel().registryAccess(),tag));
        t.assertTrue(copy.state()==DaiGuiEntity.State.DEATH && copy.deathTime==boss.deathTime && copy.deathTime>0,"Corpse save lost death progress");
        var roundTrip=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,t.getLevel().registryAccess());
        copy.saveWithoutId(roundTrip);
        t.assertTrue(tag.getListOrEmpty("KunPendingDrops").equals(roundTrip.buildResult().getListOrEmpty("KunPendingDrops")),"Corpse save lost pending drops");
    }
    @GameTest(structure="adventure_long_test:arena",maxTicks=50,skyAccess=true)
    public void rotatedTemplatesAndPersistentJournal(GameTestHelper t) {
        BlockPos center=build(t,Rotation.CLOCKWISE_90);
        t.runAtTickTime(5,()->{
            var a=record(t,center);t.assertTrue(a!=null && a.generatedMask==a.fullMask(),"Incomplete generation mask");
            t.assertTrue(KunArenaManager.intact(t.getLevel(),a),"Rotated core or exits are incorrect");
            checkRooms(t,a);
            t.assertTrue(t.getLevel().getBlockState(a.at(-3,0,-5)).is(Blocks.SMOOTH_STONE),"Rotation did not move trigram");
            for(var p:BlockPos.betweenClosed(center.offset(-18,-8,-18),center.offset(18,8,18)))
                t.assertFalse(t.getLevel().getBlockState(p).is(Blocks.STRUCTURE_BLOCK),"DATA marker leaked into world");
            a.phase=KunArenaRecord.Phase.OPENING;a.ticks=37;a.encounter=UUID.randomUUID();a.bossUuid=UUID.randomUUID();
            a.changes.put(center,new KunArenaRecord.Change(KunSummoningBlocks.KUN_STONE.defaultBlockState(),Blocks.AIR.defaultBlockState()));
            var loaded=KunArenaRecord.load(a.save());
            t.assertTrue(loaded.id.equals(a.id) && loaded.bossUuid.equals(a.bossUuid) && loaded.ticks==37
                    && loaded.changes.get(center).before().is(KunSummoningBlocks.KUN_STONE),"Arena journal did not round-trip");
            var data=KunArenaSavedData.get(t.getLevel().getServer());
            var encoded=KunArenaSavedData.CODEC.encodeStart(NbtOps.INSTANCE,data).getOrThrow();
            var decoded=KunArenaSavedData.CODEC.parse(NbtOps.INSTANCE,encoded).getOrThrow();
            t.assertTrue(decoded.arenas.containsKey(a.id),"World SavedData codec lost arena");
            a.phase=KunArenaRecord.Phase.DORMANT;a.changes.clear();t.succeed();
        });
    }
    @GameTest(structure="adventure_long_test:arena",maxTicks=150,skyAccess=true)
    public void missingBossSuspendsInsteadOfDuplicating(GameTestHelper t) {
        BlockPos center=build(t,Rotation.COUNTERCLOCKWISE_90);
        var player=t.makeMockPlayer(GameType.SURVIVAL);player.setPos(Vec3.atBottomCenterOf(center.above()));
        t.runAtTickTime(5,()->t.assertTrue(KunArenaManager.activate(t.getLevel(),center,player),"Activation failed"));
        t.runAtTickTime(100,()->{
            var a=record(t,center);t.assertTrue(a.phase==KunArenaRecord.Phase.ACTIVE,"No active encounter");
            t.getLevel().getEntity(a.bossUuid).discard();
        });
        t.runAtTickTime(120,()->{
            var a=record(t,center);t.assertTrue(a.phase==KunArenaRecord.Phase.SUSPENDED,"Missing UUID did not suspend");
            t.assertTrue(t.getLevel().getEntitiesOfClass(DaiGuiEntity.class,KunArenaManager.bounds(a),b->a.id.equals(b.arenaId())).isEmpty(),"Missing Boss was duplicated");
            t.assertFalse(KunArenaManager.activate(t.getLevel(),center,player),"Suspended arena reactivated");t.succeed();
        });
    }
    @GameTest(structure="adventure_long_test:arena",maxTicks=50,skyAccess=true)
    public void bossCanLeavePalaceAndSourceSurvivesSave(GameTestHelper t) {
        BlockPos center=build(t,Rotation.CLOCKWISE_180);
        t.runAtTickTime(5,()->{
            var a=record(t,center);a.encounter=UUID.randomUUID();a.bossUuid=UUID.randomUUID();a.phase=KunArenaRecord.Phase.ACTIVE;
            var boss=DaiGuiContent.DAI_GUI.create(t.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            boss.setUUID(a.bossUuid);boss.setSummonSource(a.id,a.encounter);boss.setPos(Vec3.atBottomCenterOf(center.offset(25,1,0)));
            t.getLevel().addFreshEntity(boss);
        });
        t.runAtTickTime(10,()->{
            var a=record(t,center);var boss=(DaiGuiEntity)t.getLevel().getEntity(a.bossUuid);
            t.assertTrue(boss!=null && Math.abs(boss.getX()-center.getX())>20,"Boss was pulled back to its summoning location");
            var output=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,t.getLevel().registryAccess());
            boss.saveWithoutId(output);
            var copy=DaiGuiContent.DAI_GUI.create(t.getLevel(),net.minecraft.world.entity.EntitySpawnReason.LOAD);
            copy.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,t.getLevel().registryAccess(),output.buildResult()));
            t.assertTrue(a.id.equals(copy.arenaId()) && a.encounter.equals(copy.encounterId()) && copy.getUUID().equals(boss.getUUID()),"Entity binding did not survive save/load");
            boss.discard();a.phase=KunArenaRecord.Phase.DORMANT;t.succeed();
        });
    }

    @GameTest(maxTicks=50)
    public void naturalNoiseGenerationAcceptsDesertAndRejectsPlains(GameTestHelper t) {
        var level=t.getLevel();var registries=level.registryAccess();
        var structure=registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,Adventure_long.id("kun_palace"))).value();
        var settings=registries.lookupOrThrow(net.minecraft.core.registries.Registries.NOISE_SETTINGS)
                .getOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD);
        var noise=net.minecraft.world.level.levelgen.RandomState.create(registries,net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD,42);
        var biomes=registries.lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
        var desert=new net.minecraft.world.level.biome.FixedBiomeSource(biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.DESERT));
        var generator=new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(desert,settings);
        var height=net.minecraft.world.level.LevelHeightAccessor.create(-64,384);
        net.minecraft.world.level.ChunkPos accepted=null;
        for(int i=0;i<512;i++) {
            var chunk=new ChunkPos(i*7,i*11);
            var context=new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(registries,generator,desert,noise,level.getStructureManager(),42,chunk,height,b->true);
            var point=structure.findValidGenerationPoint(context);
            if(point.isPresent()){accepted=chunk;break;}
        }
        t.assertTrue(accepted!=null,"No valid desert terrain found in 512 real noise candidates");
        var holder=registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,Adventure_long.id("kun_palace")));
        var start=structure.generate(holder,net.minecraft.world.level.Level.OVERWORLD,registries,generator,desert,noise,
                level.getStructureManager(),42,accepted,0,height,b->true);
        t.assertTrue(start.isValid() && start.getPieces().size()==8,"Natural generation did not create eight template pieces");
        t.assertFalse(structure.generate(holder,net.minecraft.world.level.Level.NETHER,registries,generator,desert,noise,
                level.getStructureManager(),42,accepted,0,height,b->true).isValid(),"Desert in another dimension generated a palace");
        var plains=new net.minecraft.world.level.biome.FixedBiomeSource(biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS));
        var plainsGenerator=new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(plains,settings);
        t.assertTrue(structure.findValidGenerationPoint(new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(
                registries,plainsGenerator,plains,noise,level.getStructureManager(),42,accepted,height,b->true)).isEmpty(),"Palace accepted plains");
        t.succeed();
    }
    private static void checkRooms(GameTestHelper t,KunArenaRecord a) {
        // Local spawner/chest coordinates exported by the deterministic building generator.
        int[][] cages={{0,1,-37},{-33,1,-37},{33,1,-37},{-55,1,0},{55,1,0},
                {-55,1,-32},{55,1,-32},{-55,1,32},{55,1,32},{-30,1,34},{30,1,34},{-31,1,0},{31,1,0},{0,1,42}};
        int[][] chests={{11,1,-42},{-26,1,-40},{40,1,-40},{-59,1,-11},{59,1,11},
                {-58,1,-38},{58,1,-26},{-58,1,26},{58,1,38},{-38,1,37},{22,1,37},{-33,1,-5},{33,1,5},{-9,1,44}};
        String[] mobs={"wither_skeleton","stray","bogged","skeleton","parched","zombie","husk",
                "bogged","stray","husk","zombie","parched","skeleton","wither_skeleton"};
        // Temporarily satisfy vanilla's player-range query without registering a network player
        // or changing entity-ticking chunks for the concurrently running combat tests.
        var player=(net.minecraft.server.level.ServerPlayer)t.makeMockServerPlayer(GameType.SURVIVAL);
        var checked=new HashSet<String>();
        t.getLevel().players().add(player);
        try {
        for(int i=0;i<cages.length;i++) {
            var p=a.at(cages[i][0],cages[i][1],cages[i][2]);
            t.assertTrue(t.getLevel().getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity,"Room missing spawner "+i);
            var spawner=(net.minecraft.world.level.block.entity.SpawnerBlockEntity)t.getLevel().getBlockEntity(p);
            var data=spawner.saveWithoutMetadata(t.getLevel().registryAccess());
            t.assertTrue(data.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id","").equals("minecraft:"+mobs[i]),"Wrong spawner entity in room "+i+": "+data);
            t.assertTrue(data.getCompoundOrEmpty("SpawnData").contains("custom_spawn_rules"),"Indoor variants need custom spawn rules");
            if(checked.add(mobs[i])) {
                player.setPos(Vec3.atBottomCenterOf(p.offset(2,0,1)));
                String expected="minecraft:"+mobs[i];boolean spawned=false;
                for(int attempt=0;attempt<20 && !spawned;attempt++) {
                    data.putShort("Delay",(short)0);
                    spawner.getSpawner().load(t.getLevel(),p,net.minecraft.world.level.storage.TagValueInput.create(
                            net.minecraft.util.ProblemReporter.DISCARDING,t.getLevel().registryAccess(),data));
                    spawner.getSpawner().serverTick(t.getLevel(),p);
                    spawned=!t.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,new net.minecraft.world.phys.AABB(p).inflate(6),
                            e->net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals(expected)).isEmpty();
                }
                t.assertTrue(spawned,"Indoor spawner could not spawn "+expected);
                for(var mob:t.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,new net.minecraft.world.phys.AABB(p).inflate(6),
                        e->net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals(expected)))mob.discard();
            }
            var c=a.at(chests[i][0],chests[i][1],chests[i][2]);
            t.assertTrue(t.getLevel().getBlockEntity(c) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity,"Room missing chest "+i+" at "+c);
            var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)t.getLevel().getBlockEntity(c);
            t.assertTrue(chest.getLootTable()!=null && chest.getLootTable().identifier().toString().equals("adventure_long:chests/kun_palace/"+mobs[i]),"Wrong room loot table "+i);
            // Actually open generated loot: an unresolved or invalid table must not silently pass.
            chest.unpackLootTable(null);
            t.assertFalse(chest.isEmpty(),"Room loot table produced no loot "+i);
        }
        } finally { t.getLevel().players().remove(player); }
        int cageCount=0,chestCount=0;
        for(var p:BlockPos.betweenClosed(a.center.offset(-72,0,-72),a.center.offset(72,2,72))) {
            var block=t.getLevel().getBlockState(p);
            if(block.is(Blocks.SPAWNER))cageCount++;
            if(block.is(Blocks.CHEST))chestCount++;
        }
        t.assertTrue(cageCount==14 && chestCount==14,"Expected exactly one spawner and chest per house: "+cageCount+"/"+chestCount);
    }
    @GameTest(structure="adventure_long_test:arena",maxTicks=240,skyAccess=true)
    public void placedKunStoneUsesRealCallbackAndRestoresAfterCooldown(GameTestHelper t) {
        var level=t.getLevel();var center=t.absolutePos(new BlockPos(88,16,88));
        for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++) {
            level.setBlock(center.offset(x,0,z),Blocks.SANDSTONE.defaultBlockState(),3);
            for(int y=1;y<=8;y++)level.setBlock(center.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        level.setBlock(center,KunSummoningBlocks.KUN_STONE.defaultBlockState(),3);
        var player=t.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(center.offset(0,1,2)));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(PankuBoxItem.ITEM));
        var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(center),net.minecraft.core.Direction.UP,center,false);
        t.runAtTickTime(5,()->{
            t.assertTrue(KunSummoningBlocks.KUN_STONE_ITEM.getDescriptionId().equals("block.adventure_long.kun_stone"),"Kun Stone description is not the translated block name");
            var callback=net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker();
            level.setBlock(center.above(2),Blocks.STONE.defaultBlockState(),3);
            t.assertTrue(callback.interact(player,level,net.minecraft.world.InteractionHand.MAIN_HAND,hit)==net.minecraft.world.InteractionResult.FAIL,
                    "Obstructed stone must reject summon");
            t.assertTrue(level.getBlockState(center).is(KunSummoningBlocks.KUN_STONE),"Rejected use consumed the stone");
            level.setBlock(center.above(2),Blocks.AIR.defaultBlockState(),3);
            var response=callback.interact(player,level,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
            t.assertTrue(response.consumesAction() && response!=net.minecraft.world.InteractionResult.FAIL,"Real Fabric right-click callback rejected standalone stone");
            t.assertTrue(level.getBlockState(center).isAir(),"Clicked stone did not disappear");
            t.assertTrue(player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND).getCount()==1,"Box was consumed");
        });
        t.runAtTickTime(15,()->{
            t.assertTrue(!level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class,
                    KunArenaManager.bounds(record(t,center))).isEmpty(),"Standalone stone never opened a portal");
        });
        t.runAtTickTime(100,()->{
            var a=record(t,center);t.assertTrue(a!=null && a.phase==KunArenaRecord.Phase.ACTIVE,"Standalone stone did not summon Dai Gui");
            var boss=(DaiGuiEntity)level.getEntity(a.bossUuid);
            t.assertTrue(boss!=null,"Summoned Boss UUID is missing");
            boss.setNoAi(true);boss.hurtServer(level,boss.damageSources().genericKill(),DaiGuiEntity.MAX_HEALTH*2);
        });
        t.runAtTickTime(160,()->{
            var a=record(t,center);
            t.assertTrue(a.phase==KunArenaRecord.Phase.COOLDOWN && level.getBlockState(center).isAir(),"Stone returned before cooldown");
            t.assertTrue(level.getBlockState(center.offset(2,0,0)).is(Blocks.SANDSTONE),"Standalone opening changed surrounding player terrain");
            a.cooldownUntil=level.getGameTime()+3;
        });
        t.runAtTickTime(170,()->{
            t.assertTrue(record(t,center).phase==KunArenaRecord.Phase.DORMANT && level.getBlockState(center).is(KunSummoningBlocks.KUN_STONE),
                    "Standalone summon stone was not restored when ready");
            t.succeed();
        });
    }

}
