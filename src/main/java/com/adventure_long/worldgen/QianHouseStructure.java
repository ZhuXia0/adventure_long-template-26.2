package com.adventure_long.worldgen;

import com.adventure_long.Adventure_long;
import com.adventure_long.HsiWuContent;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import java.util.function.Predicate;

public final class QianHouseStructure extends Structure {
    private static final MapCodec<QianHouseStructure> CODEC = simpleCodec(QianHouseStructure::new);
    private static final StructureType<QianHouseStructure> TYPE = () -> CODEC;
    private static final StructurePieceType PIECE = (context, tag) -> new CloudIsland(context.structureTemplateManager(), tag);

    public QianHouseStructure(StructureSettings settings) { super(settings); }

    public static void register() {
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Adventure_long.id("qian_house"), TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Adventure_long.id("qian_cloud_island"), PIECE);
    }

    @Override public StructureStart generate(Holder<Structure> holder, ResourceKey<Level> dimension,
            RegistryAccess registries, ChunkGenerator generator, BiomeSource biomes, RandomState random,
            StructureTemplateManager templates, long seed, ChunkPos chunk, int references,
            LevelHeightAccessor height, Predicate<Holder<Biome>> validBiome) {
        if (!dimension.equals(Level.OVERWORLD)) return StructureStart.INVALID_START;
        return super.generate(holder, dimension, registries, generator, biomes, random, templates,
                seed, chunk, references, height, validBiome);
    }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int highest = 0;
        for (int dx = -30; dx <= 30; dx += 10) {
            for (int dz = -30; dz <= 30; dz += 10) {
                int surface = context.chunkGenerator().getBaseHeight(x + dx, z + dz, Heightmap.Types.WORLD_SURFACE_WG,
                        context.heightAccessor(), context.randomState());
                highest = Math.max(highest, surface);
            }
        }
        int y = Math.max(144, highest + 47) + context.random().nextInt(15);
        if (y + 25 >= context.heightAccessor().getMaxY()) return Optional.empty();
        BlockPos center = new BlockPos(x, y, z);
        Rotation rotation = Rotation.getRandom(context.random());
        return Optional.of(new GenerationStub(center, builder ->
                builder.addPiece(new CloudIsland(context.structureTemplateManager(), center, rotation))));
    }

    @Override public StructureType<?> type() { return TYPE; }

    private static final class CloudIsland extends TemplateStructurePiece {
        private static final BlockPos PIVOT = new BlockPos(29, 8, 20);
        private static final String TEMPLATE = "adventure_long:qian_house/main";

        CloudIsland(StructureTemplateManager manager, BlockPos center, Rotation rotation) {
            super(PIECE, 0, manager, Adventure_long.id("qian_house/main"), TEMPLATE,
                    settings(rotation), center.subtract(PIVOT));
        }

        CloudIsland(StructureTemplateManager manager, CompoundTag tag) {
            super(PIECE, tag, manager,
                    id -> settings(Rotation.valueOf(tag.getStringOr("QianRotation", "NONE"))));
        }

        private static StructurePlaceSettings settings(Rotation rotation) {
            return new StructurePlaceSettings().setRotation(rotation).setRotationPivot(PIVOT).setIgnoreEntities(true)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
        }

        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            super.addAdditionalSaveData(context, tag);
            tag.putString("QianRotation", getRotation().name());
        }

        @Override protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level,
                RandomSource random, BoundingBox box) {
            if (!name.equals("qian_collection") || !box.isInside(pos)) return;
            var frame = new ItemFrame(level.getLevel(), pos, getRotation().rotate(Direction.EAST));
            frame.setSilent(true);
            frame.setItem(new ItemStack(HsiWuContent.COLLECTION), false);
            frame.setSilent(false);
            // The template supplies the backing wall. ItemFrame.survives() queries the live
            // level and can wait for this same chunk while the worldgen worker is placing it.
            level.addFreshEntity(frame);
        }
    }
}
