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

/** Copper industrial citadel generated on plains for Zhong Su. */
public final class ZhenCitadelStructure extends Structure {
    public static final MapCodec<ZhenCitadelStructure> CODEC = simpleCodec(ZhenCitadelStructure::new);
    public static final StructureType<ZhenCitadelStructure> TYPE = () -> CODEC;
    public static final StructurePieceType PIECE = (context, tag) -> new ZhenCitadelPiece(context.structureTemplateManager(), tag);

    public ZhenCitadelStructure(StructureSettings settings) { super(settings); }

    public static float generationChance(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        return biome.is(Biomes.PLAINS)?1:0;
    }

    public static void register() {
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Adventure_long.id("zhen_citadel"), TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Adventure_long.id("zhen_citadel_piece"), PIECE);
    }

    public static void addPieces(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager manager,
            BlockPos center, Rotation rotation, StructurePiecesBuilder builder) {
        builder.addPiece(new ZhenCitadelPiece(manager, center, rotation));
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
        int x=context.chunkPos().getMiddleBlockX(),z=context.chunkPos().getMiddleBlockZ();
        int y=context.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,context.heightAccessor(),context.randomState())-1;
        if(y<context.chunkGenerator().getSeaLevel()||y+52>=context.heightAccessor().getMaxY())return Optional.empty();
        var biome=context.biomeSource().getNoiseBiome(x>>2,y>>2,z>>2,context.randomState().sampler());
        if(generationChance(biome)<=0)return Optional.empty();
        for(int dx:new int[]{-32,0,32})for(int dz:new int[]{-32,0,32}){
            int height=context.chunkGenerator().getBaseHeight(x+dx,z+dz,Heightmap.Types.WORLD_SURFACE_WG,context.heightAccessor(),context.randomState())-1;
            var sample=context.biomeSource().getNoiseBiome((x+dx)>>2,height>>2,(z+dz)>>2,context.randomState().sampler());
            if(generationChance(sample)<=0||Math.abs(height-y)>12||height<context.chunkGenerator().getSeaLevel())return Optional.empty();
        }
        BlockPos center=new BlockPos(x,y,z);Rotation rotation=Rotation.getRandom(context.random());
        return Optional.of(new GenerationStub(center,builder->addPieces(context.structureTemplateManager(),center,rotation,builder)));
    }

    @Override public StructureType<?> type() { return TYPE; }
}

