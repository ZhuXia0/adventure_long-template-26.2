package com.adventure_long;

import com.adventure_long.worldgen.GenShrineStructure;
import java.util.ArrayList;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class GenShrineTests {
    @GameTest(structure = "adventure_long_test:arena", maxTicks = 20)
    public void poKongHasReal1500HealthAndMigratesOldSaves(GameTestHelper test) {
        var level = test.getLevel();
        var boss = PoKongContent.PO_KONG.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        test.assertTrue(boss.getMaxHealth() == 1500 && boss.getHealth() == 1500,
                "New Po Kong must actually start with 1500 health");
        boss.hurtServer(level, boss.damageSources().generic(), 100);
        test.assertTrue(boss.getHealth() == 1400, "Damage must subtract from real 1500 health");
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
        boss.saveWithoutId(output);
        var copy = PoKongContent.PO_KONG.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
        copy.load(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
        test.assertTrue(copy.getMaxHealth() == 1500 && copy.getHealth() == 1400,
                "Save reload must retain the 1500 maximum and damage");
        boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);
        boss.setHealth(512);
        var legacy = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
        boss.saveWithoutId(legacy);
        copy.load(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), legacy.buildResult()));
        test.assertTrue(copy.getMaxHealth() == 1500 && copy.getHealth() == 750,
                "Old 1024-health saves must retain their remaining health fraction");
        var zombie = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level,
                net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        test.assertTrue(zombie.getMaxHealth() == 20, "Vanilla health defaults must remain unchanged");
        test.succeed();
    }

    @GameTest(structure = "adventure_long_test:arena", maxTicks = 220, skyAccess = true)
    public void idlePoKongStrollsAndImmediatelySwitchesToCombat(GameTestHelper test) {
        var level=test.getLevel();BlockPos origin=test.absolutePos(new BlockPos(88,16,88));
        for(int x=-22;x<=22;x++)for(int z=-22;z<=22;z++){
            level.setBlock(origin.offset(x,-1,z),Blocks.STONE.defaultBlockState(),3);
            for(int y=0;y<10;y++)level.setBlock(origin.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        var boss=PoKongContent.PO_KONG.create(level,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        boss.setPos(origin.getX()+.5,origin.getY(),origin.getZ()+.5);
        boss.setSummonData(null,net.minecraft.core.GlobalPos.of(level.dimension(),origin),java.util.List.of());
        boss.getRandom().setSeed(42);level.addFreshEntity(boss);
        Vec3 initial=boss.position();
        test.runAtTickTime(180,()->{
            test.assertTrue(boss.getTarget()==null&&boss.state()==PoKongEntity.State.IDLE,"Idle patrol must not require a combat target");
            test.assertTrue(boss.position().subtract(initial).horizontalDistanceSqr()>1,
                "An idle boss must actually stroll instead of remaining at its spawn point; position="+boss.position()+", "+boss.idleMovementDebug());
            var target=net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            target.setNoAi(true);target.setTarget(boss);target.setPos(boss.position().add(10,0,0));
            level.addFreshEntity(target);
            test.runAtTickTime(200,()->{
                test.assertTrue(boss.getTarget()==target&&boss.state()!=PoKongEntity.State.IDLE,
                    "A newly spotted enemy must preempt the idle patrol");
                target.discard();boss.discard();test.succeed();
            });
        });
    }

    @GameTest(structure = "adventure_long_test:arena", maxTicks = 170, skyAccess = true)
    public void poKongPursuesDistantTargetAndWalksOffOneBlockLedge(GameTestHelper test) {
        var level=test.getLevel();BlockPos origin=test.absolutePos(new BlockPos(8,4,8));
        for(int x=-5;x<=65;x++)for(int z=-5;z<=5;z++){
            for(int y=0;y<10;y++)level.setBlock(origin.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
            level.setBlock(origin.offset(x,-2,z),Blocks.STONE.defaultBlockState(),3);
            level.setBlock(origin.offset(x,-1,z),x<=4?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
        }
        var boss=PoKongContent.PO_KONG.create(level,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        boss.setPos(origin.getX()+.5,origin.getY(),origin.getZ()+.5);
        boss.setSummonData(null,net.minecraft.core.GlobalPos.of(level.dimension(),origin),java.util.List.of());
        var target=net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        target.setNoAi(true);target.setTarget(boss);
        target.setPos(origin.getX()+60.5,origin.getY()-1,origin.getZ()+.5);
        level.addFreshEntity(boss);level.addFreshEntity(target);
        test.runAtTickTime(45,()->test.assertTrue(boss.getTarget()==target,
            "Po Kong must acquire and keep a target well beyond the old 18-block bound"));
        test.runAtTickTime(150,()->{
            test.assertTrue(boss.getX()>origin.getX()+9,"Boss must walk across the ledge; position="+boss.position()+", state="+boss.state());
            test.assertTrue(boss.getY()<origin.getY()-.5,"Boss must step down onto the lower platform; position="+boss.position());
            boss.discard();target.discard();test.succeed();
        });
    }

    @GameTest(structure = "adventure_long_test:arena", maxTicks = 10, skyAccess = true)
    public void pursuitClearsWallsBeyondOldArenaButProtectsContainers(GameTestHelper test) {
        var level=test.getLevel();
        level.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING,true,level.getServer());
        BlockPos center=test.absolutePos(new BlockPos(8,4,8));
        var boss=PoKongContent.PO_KONG.create(level,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        boss.setSummonData(null,net.minecraft.core.GlobalPos.of(level.dimension(),center),java.util.List.of());
        boss.setPos(center.getX()+40.5,center.getY(),center.getZ()+.5);boss.setYRot(-90);
        BlockPos wall=center.offset(44,0,0),chest=wall.above();
        level.setBlock(wall,Blocks.STONE.defaultBlockState(),3);
        level.setBlock(chest,Blocks.CHEST.defaultBlockState(),3);
        boss.clearObstructingBlocks(level,null);
        test.assertTrue(level.getBlockState(wall).isAir(),"Pursuit must clear a blocking wall beyond radius 14");
        test.assertTrue(level.getBlockState(chest).is(Blocks.CHEST),"Pursuit must preserve containers");
        level.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING,false,level.getServer());
        level.setBlock(wall,Blocks.STONE.defaultBlockState(),3);boss.clearObstructingBlocks(level,null);
        test.assertTrue(level.getBlockState(wall).is(Blocks.STONE),"Pursuit must respect mobGriefing=false");
        level.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING,true,level.getServer());
        boss.discard();test.succeed();
    }

    @GameTest(structure = "adventure_long_test:arena", maxTicks = 10, skyAccess = true)
    public void obsidianPillarReplacesWaterAndStopsAtProtectedBlocks(GameTestHelper test) {
        var level=test.getLevel();
        BlockPos center=test.absolutePos(new BlockPos(88,16,88));
        var boss=PoKongContent.PO_KONG.create(level,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        test.assertTrue(boss!=null,"Boss must be registered");
        boss.setSummonData(null,net.minecraft.core.GlobalPos.of(level.dimension(),center),java.util.List.of());
        BlockPos base=center.offset(10,0,0);
        for(int y=1;y<=7;y++)level.setBlock(base.above(y),Blocks.AIR.defaultBlockState(),3);
        level.setBlock(base.above(),Blocks.WATER.defaultBlockState(),3);
        level.setBlock(base.above(4),Blocks.CHEST.defaultBlockState(),3);
        int height=boss.activateObsidianPillar(level,base);
        test.assertTrue(height==3,"Pillar must stop below a block entity");
        for(int y=1;y<=3;y++)test.assertTrue(level.getBlockState(base.above(y)).is(Blocks.OBSIDIAN),
            "Pillar must be solid obsidian, without water or bubbles");
        test.assertTrue(level.getBlockState(base.above(4)).is(Blocks.CHEST),"Chest must survive");
        test.assertTrue(boss.activateObsidianPillar(level,center)==0,"Central mechanism column must remain protected");
        boss.discard();test.succeed();
    }

    @GameTest(structure = "adventure_long_test:arena", maxTicks = 30, skyAccess = true)
    public void shrineHasSummonCoreFiveIndoorChestsThreeOutdoorChestsAndSmallMobs(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos center = test.absolutePos(new BlockPos(88, 16, 88));
        var pieces = new StructurePiecesBuilder();
        GenShrineStructure.addPieces(level.getStructureManager(), center, Rotation.CLOCKWISE_90, pieces);
        var box = new BoundingBox(center.getX() - 42, center.getY() - 8, center.getZ() - 36,
                center.getX() + 42, center.getY() + 22, center.getZ() + 36);
        // Simulate cherry vegetation that generated inside the shrine compound.
        BlockPos treeTrunk = center.offset(40, 20, 34);
        BlockPos treeCanopy = treeTrunk.above();
        level.setBlock(treeTrunk, Blocks.CHERRY_LOG.defaultBlockState(), 3);
        level.setBlock(treeCanopy, Blocks.CHERRY_LEAVES.defaultBlockState(), 3);
        for (var piece : pieces.build().pieces()) piece.postProcess(level, level.structureManager(),
                level.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(91), box,
                new ChunkPos(center.getX() >> 4, center.getZ() >> 4), center);

        test.runAtTickTime(5, () -> {
            test.assertTrue(level.getBlockState(center.offset(0, 4, 0)).is(PoKongContent.GEN_STONE),
                    "Shrine center must be Po Kong's Gen Stone summon block");
            test.assertTrue(level.getBlockState(treeTrunk).isAir() && level.getBlockState(treeCanopy).isAir(),
                    "Cherry trees inside the shrine footprint must be cleared before template placement");
            int inside = 0, outside = 0, spawners = 0, roofSlabs = 0;
            int carpets = 0, flowerPots = 0;
            var babyMobs = new ArrayList<String>();
            for (int x = center.getX() - 42; x <= center.getX() + 42; x++)
                for (int z = center.getZ() - 36; z <= center.getZ() + 36; z++)
                    for (int y = center.getY() - 8; y <= center.getY() + 22; y++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                            if (Math.abs(x - center.getX()) <= 16 && Math.abs(z - center.getZ()) <= 13) inside++;
                            else outside++;
                            var saved = chest.saveWithoutMetadata(level.registryAccess());
                            test.assertTrue(saved.getStringOr("LootTable", "").equals("adventure_long:chests/gen_shrine"),
                                    "Every shrine chest needs the shrine loot table");
                        }
                        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
                            spawners++;
                            var entity = spawner.saveWithoutMetadata(level.registryAccess())
                                    .getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity");
                            String id = entity.getStringOr("id", "");
                            if (id.equals("minecraft:zombie") || id.equals("minecraft:husk")) {
                                test.assertTrue(entity.getBooleanOr("IsBaby", false), "Zombie shrine spawners must be babies");
                                babyMobs.add(id);
                            }
                        }
                        var state = level.getBlockState(pos);
                        if(state.is(Blocks.DARK_OAK_SLAB)&&y>=center.getY()+5)roofSlabs++;
                        test.assertFalse(state.is(Blocks.DARK_PRISMARINE_STAIRS)||state.is(Blocks.DARK_PRISMARINE_SLAB),
                            "Shrine roof must use wooden slabs instead of prismarine");
                        if (state.toString().contains("red_carpet") || state.toString().contains("white_carpet")) carpets++;
                        if (state.is(Blocks.FLOWER_POT)) flowerPots++;
                        test.assertFalse(level.getBlockState(pos).is(Blocks.STRUCTURE_BLOCK), "Structure marker leaked into world");
                    }
            test.assertTrue(inside == 5, "Expected five interior chests, found " + inside);
            test.assertTrue(outside == 3, "Expected three courtyard chests, found " + outside);
            test.assertTrue(spawners == 4, "Expected four small monster spawners, found " + spawners);
            test.assertTrue(babyMobs.size() == 3, "Expected three baby zombie or husk spawners");
            test.assertTrue(roofSlabs > 100,"Main and auxiliary roofs must use dark oak slabs");
            test.assertTrue(carpets >= 20 && flowerPots == 4,
                    "The main hall must contain its ceremonial runner and offering decorations (carpets="
                            + carpets + ", flowerPots=" + flowerPots + ")");
            test.succeed();
        });
    }

    @GameTest(structure = "adventure_long_test:arena", maxTicks = 125, skyAccess = true)
    public void shrineCoreSummonsPoKongAtSummitWithFourBoundWells(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos center = test.absolutePos(new BlockPos(88, 16, 88));
        var pieces = new StructurePiecesBuilder();
        GenShrineStructure.addPieces(level.getStructureManager(), center, Rotation.NONE, pieces);
        var box = new BoundingBox(center.getX() - 42, center.getY() - 8, center.getZ() - 36,
                center.getX() + 42, center.getY() + 22, center.getZ() + 36);
        for (var piece : pieces.build().pieces()) piece.postProcess(level, level.structureManager(),
                level.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(92), box,
                new ChunkPos(center.getX() >> 4, center.getZ() >> 4), center);
        BlockPos core = center.above(4);
        var player = test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(center.above(5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PankuBoxItem.ITEM));
        test.runAtTickTime(5, () -> {
            var hit = new BlockHitResult(Vec3.atCenterOf(core), Direction.UP, core, false);
            var result = PankuBoxItem.ITEM.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            test.assertTrue(result.consumesAction(), "Right-clicking the shrine core with the Panku Box did not start Po Kong's summon");
            test.assertTrue(level.getBlockState(core).isAir(), "Summon must open by removing the Gen Stone");
        });
        test.runAtTickTime(100, () -> {
            var data = PoKongSavedData.get(level.getServer());
            var record = data.records.values().stream().filter(row -> row.core.equals(center.above(4))).findFirst().orElse(null);
            test.assertTrue(record != null && record.phase == PoKongSavedData.Phase.ACTIVE && record.battleReady,
                    "Summoning flow did not enter ACTIVE");
            var boss = level.getEntity(record.boss);
            test.assertTrue(boss instanceof PoKongEntity, "Summoning flow did not create Po Kong");
            var poKong = (PoKongEntity) boss;
            test.assertTrue(poKong.getMaxHealth() == PoKongEntity.MAX_HEALTH, "Po Kong health must match its registered maximum");
            test.assertTrue(poKong.getHealth() == 1500, "Summoned Po Kong must spawn at full 1500 health");
            test.assertTrue(poKong.getY() <= core.getY() + 1.0 && poKong.getY() >= center.getY(),
                    "Po Kong must spawn above the courtyard and settle within the summon platform");
            test.assertTrue(poKong.arenaCenter().pos().equals(center), "Po Kong battle origin is not the courtyard center");
            test.assertTrue(poKong.wells().size() == 4, "Summon did not bind all four gas wells");
            for (var well : poKong.wells()) {
                BlockPos pos = well.pos();
                test.assertTrue((pos.getX() == center.getX() && Math.abs(pos.getZ() - center.getZ()) == 10)
                        || (pos.getZ() == center.getZ() && Math.abs(pos.getX() - center.getX()) == 10),
                        "Bound well is not at a cardinal ten-block offset");
            }
            test.succeed();
        });
    }

    @GameTest(structure = "adventure_long_test:arena", maxTicks = 20)
    public void poKongBreaksBlocksBlockingItsOversizedBody(GameTestHelper test) {
        var level = test.getLevel();
        level.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING, true, level.getServer());
        BlockPos origin = test.absolutePos(new BlockPos(8, 1, 8));
        for (int x = -5; x <= 12; x++)
            for (int z = -5; z <= 5; z++)
                level.setBlock(origin.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
        BlockPos wall = origin.offset(4, 0, 0);
        for (int y = 0; y < 8; y++) level.setBlock(wall.above(y), Blocks.STONE.defaultBlockState(), 3);
        var boss = PoKongContent.PO_KONG.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        test.assertTrue(boss != null, "Could not create Po Kong for the obstruction test");
        boss.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        boss.setYRot(-90.0f);
        boss.setSummonData(java.util.UUID.randomUUID(), net.minecraft.core.GlobalPos.of(level.dimension(), origin),
                java.util.List.of());
        var target = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level,
                net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        test.assertTrue(target != null, "Could not create target for the obstruction test");
        target.setNoAi(true);
        target.setPos(origin.getX() + 10.5, origin.getY(), origin.getZ() + 0.5);
        boss.setTarget(target);
        test.assertTrue(level.addFreshEntity(boss), "Could not spawn Po Kong for the obstruction test");
        target.setTarget(boss);
        level.addFreshEntity(target);
        test.runAtTickTime(10, () -> {
            test.assertTrue(level.getBlockState(wall).isAir(),
                    "Po Kong must break solid blocks in its short forward path when mobGriefing is enabled; state="
                            + boss.state() + ", tick=" + boss.tickCount + ", position=" + boss.position()
                            + ", mobGriefing=" + level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING));
            test.assertTrue(boss.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) >= 1.0,
                    "Po Kong must have full knockback resistance");
            test.succeed();
        });
    }

    @GameTest(structure = "adventure_long_test:arena", maxTicks = 80)
    public void poKongUsesMountainCrashAtMidRange(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos origin = test.absolutePos(new BlockPos(8, 1, 8));
        for (int x = -5; x <= 15; x++)
            for (int z = -5; z <= 15; z++) level.setBlock(origin.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
        var boss = PoKongContent.PO_KONG.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        test.assertTrue(boss != null, "Could not create Po Kong for the skill test");
        boss.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        boss.setSummonData(java.util.UUID.randomUUID(), net.minecraft.core.GlobalPos.of(level.dimension(), origin),
                java.util.List.of());
        var target = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level,
                net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        test.assertTrue(target != null, "Could not create target for the skill test");
        target.setNoAi(true);
        target.setPos(origin.getX() + 8.5, origin.getY(), origin.getZ() + 8.5);
        boss.setTarget(target);
        test.assertTrue(level.addFreshEntity(boss), "Could not spawn Po Kong for the skill test");
        target.setTarget(boss);
        level.addFreshEntity(target);
        test.runAtTickTime(70, () -> {
            test.assertTrue(boss.skill() == PoKongEntity.Skill.MOUNTAIN_CRASH,
                    "Po Kong should use Mountain Crash against a mid-range target; skill=" + boss.skill()
                            + ", state=" + boss.state());
            test.succeed();
        });
    }

    @GameTest(structure = "adventure_long_test:arena", maxTicks = 80)
    public void poKongUsesBellowBlastAroundGasWells(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos origin = test.absolutePos(new BlockPos(8, 1, 8));
        for (int x = -5; x <= 15; x++)
            for (int z = -5; z <= 5; z++) level.setBlock(origin.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
        var boss = PoKongContent.PO_KONG.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        test.assertTrue(boss != null, "Could not create Po Kong for the Bellow test");
        boss.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        boss.setSummonData(java.util.UUID.randomUUID(), net.minecraft.core.GlobalPos.of(level.dimension(), origin),
                PoKongSummoning.wells(origin, level.dimension()));
        var target = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level,
                net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        test.assertTrue(target != null, "Could not create target for the Bellow test");
        target.setNoAi(true);
        target.setPos(origin.getX() + 10.5, origin.getY(), origin.getZ() + 0.5);
        boss.setTarget(target);
        test.assertTrue(level.addFreshEntity(boss), "Could not spawn Po Kong for the Bellow test");
        target.setTarget(boss);
        level.addFreshEntity(target);
        test.runAtTickTime(70, () -> {
            test.assertTrue(boss.skill() == PoKongEntity.Skill.BELLOW_BLAST,
                    "Po Kong should use Bellow Blast near an arena gas well; skill=" + boss.skill()
                            + ", state=" + boss.state());
            test.succeed();
        });
    }

    @GameTest(maxTicks = 50)
    public void naturalGenerationPrefersCherryAlsoAcceptsForestsAndUsesKunCadence(GameTestHelper test) {
        var level = test.getLevel();
        var registries = level.registryAccess();
        var structure = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                        Adventure_long.id("gen_shrine"))).value();
        var settings = registries.lookupOrThrow(net.minecraft.core.registries.Registries.NOISE_SETTINGS)
                .getOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD);
        var noise = net.minecraft.world.level.levelgen.RandomState.create(registries,
                net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD, 921);
        var biomes = registries.lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
        var forestBiome=biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.FOREST);
        test.assertTrue(GenShrineStructure.generationChance(forestBiome)==0.85f
            &&GenShrineStructure.generationChance(biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.CHERRY_GROVE))==1.0f,
            "Forests must retain 85% of Kun-cadence candidates while cherry groves retain all candidates");
        var biomeTag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME,
            Adventure_long.id("has_structure/gen_shrine"));
        test.assertTrue(forestBiome.is(biomeTag),"Runtime biome tag must include ordinary forests");
        test.assertFalse(net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(Adventure_long.id("po_kong_spawn_egg")),
            "Po Kong spawn egg must be removed from the item registry");
        var cherry = new net.minecraft.world.level.biome.FixedBiomeSource(biomes.getOrThrow(
                net.minecraft.world.level.biome.Biomes.CHERRY_GROVE));
        var generator = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(cherry, settings);
        var height = net.minecraft.world.level.LevelHeightAccessor.create(-64, 384);
        net.minecraft.world.level.ChunkPos accepted = null;
        for (int i = 0; i < 512; i++) {
            var chunk = new ChunkPos(i * 7, i * 11);
            var context = new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(registries,
                    generator, cherry, noise, level.getStructureManager(), 921, chunk, height, b -> true);
            if (structure.findValidGenerationPoint(context).isPresent()) { accepted = chunk; break; }
        }
        test.assertTrue(accepted != null, "No suitable cherry grove shrine site found in 512 terrain candidates");
        var placement = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
                .getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE_SET,
                        Adventure_long.id("gen_shrines"))).value().placement();
        test.assertTrue(placement instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement spread
                        && spread.spacing() == 80 && spread.separation() == 20,
                "Shrine structure frequency must match the mod's Kun Palace cadence");
        var holder = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                        Adventure_long.id("gen_shrine")));
        var start = structure.generate(holder, net.minecraft.world.level.Level.OVERWORLD, registries, generator, cherry,
                noise, level.getStructureManager(), 921, accepted, 0, height, b -> true);
        test.assertTrue(start.isValid() && start.getPieces().size() == 1, "Natural shrine generation did not create its compound template");
        var forest=new net.minecraft.world.level.biome.FixedBiomeSource(forestBiome);
        var forestGenerator=new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(forest,settings);
        boolean forestAccepted=false;
        for(int i=0;i<128;i++){
            var context=new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(registries,
                forestGenerator,forest,noise,level.getStructureManager(),921,new ChunkPos(i*7,i*11),height,b->true);
            if(structure.findValidGenerationPoint(context).isPresent()){forestAccepted=true;break;}
        }
        test.assertTrue(forestAccepted,"Natural generation must actually accept suitable ordinary forest terrain");
        var plains = new net.minecraft.world.level.biome.FixedBiomeSource(biomes.getOrThrow(
                net.minecraft.world.level.biome.Biomes.PLAINS));
        var plainsGenerator = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(plains, settings);
        test.assertTrue(structure.findValidGenerationPoint(new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(
                registries, plainsGenerator, plains, noise, level.getStructureManager(), 921, accepted, height, b -> true)).isEmpty(),
                "Shrine must reject plains outside the supported woodland biomes");
        test.assertFalse(structure.generate(holder, net.minecraft.world.level.Level.NETHER, registries, generator, cherry,
                noise, level.getStructureManager(), 921, accepted, 0, height, b -> true).isValid(),
                "Cherry grove shrine generated outside the Overworld");
        test.succeed();
    }
}
