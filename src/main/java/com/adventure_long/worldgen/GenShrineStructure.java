package com.adventure_long.worldgen;

import com.adventure_long.Adventure_long;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/** A woodland shrine, more frequent in cherry groves, for summoning Po Kong. */
public final class GenShrineStructure extends Structure {
    public static final MapCodec<GenShrineStructure> CODEC = simpleCodec(GenShrineStructure::new);
    public static final StructureType<GenShrineStructure> TYPE = () -> CODEC;
    public static final StructurePieceType PIECE = (context, tag) -> new GenShrinePiece(context.structureTemplateManager(), tag);

    public GenShrineStructure(StructureSettings settings) { super(settings); }

    public static float generationChance(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        if(biome.is(Biomes.CHERRY_GROVE))return 1.0f;
        if(biome.is(Biomes.FOREST)||biome.is(Biomes.BIRCH_FOREST)||biome.is(Biomes.FLOWER_FOREST)
            ||biome.is(Biomes.DARK_FOREST)||biome.is(Biomes.OLD_GROWTH_BIRCH_FOREST))return 0.85f;
        return 0;
    }

    public static void register() {
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Adventure_long.id("gen_shrine"), TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Adventure_long.id("gen_shrine_piece"), PIECE);
    }

    public static void addPieces(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager manager,
            BlockPos center, Rotation rotation, StructurePiecesBuilder builder) {
        builder.addPiece(new GenShrinePiece(manager, center, rotation));
    }

    @Override public net.minecraft.world.level.levelgen.structure.StructureStart generate(
            net.minecraft.core.Holder<Structure> holder, ResourceKey<Level> dimension,
            net.minecraft.core.RegistryAccess registries, net.minecraft.world.level.chunk.ChunkGenerator generator,
            net.minecraft.world.level.biome.BiomeSource biomes, net.minecraft.world.level.levelgen.RandomState random,
            net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates, long seed,
            net.minecraft.world.level.ChunkPos chunk, int references, net.minecraft.world.level.LevelHeightAccessor height,
            java.util.function.Predicate<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> validBiome) {
        if (!dimension.equals(Level.OVERWORLD)) return net.minecraft.world.level.levelgen.structure.StructureStart.INVALID_START;
        return super.generate(holder, dimension, registries, generator, biomes, random, templates, seed, chunk,
                references, height, validBiome);
    }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        int y = context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState()) - 1;
        if (y < context.chunkGenerator().getSeaLevel() || y + 20 >= context.heightAccessor().getMaxY()) return Optional.empty();
        Rotation rotation = Rotation.getRandom(context.random());
        var sampler = context.randomState().sampler();
        var anchorBiome=context.biomeSource().getNoiseBiome(x >> 2,y >> 2,z >> 2,sampler);
        float chance=generationChance(anchorBiome);
        if(chance<=0||chance<1&&context.random().nextFloat()>=chance)return Optional.empty();
        int suitable = 0;
        for (int dx : new int[] {-36, -18, 0, 18, 36}) for (int dz : new int[] {-30, -15, 0, 15, 30}) {
            BlockPos offset = new BlockPos(dx, 0, dz).rotate(rotation);
            int sx = x + offset.getX(), sz = z + offset.getZ();
            int surface = context.chunkGenerator().getBaseHeight(sx, sz, Heightmap.Types.WORLD_SURFACE_WG,
                    context.heightAccessor(), context.randomState()) - 1;
            var column = context.chunkGenerator().getBaseColumn(sx, sz, context.heightAccessor(), context.randomState());
            if (Math.abs(surface - y) <= 32 && column.getBlock(surface).getFluidState().isEmpty()) suitable++;
        }
        // The anchor must be in an eligible forest, but the compound may span its edge or a hillside.
        // A small number of dry nearby samples is enough to reject mostly-water/void locations.
        if (suitable < 8) return Optional.empty();
        BlockPos center = new BlockPos(x, y, z);
        return Optional.of(new GenerationStub(center, builder -> addPieces(context.structureTemplateManager(), center, rotation, builder)));
    }

    @Override public StructureType<?> type() { return TYPE; }
}
