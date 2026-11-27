package com.adventure_long.worldgen;

import com.adventure_long.Adventure_long;
import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

public final class KunPalaceStructure extends Structure {
    public static final MapCodec<KunPalaceStructure> CODEC = simpleCodec(KunPalaceStructure::new);
    public static final StructureType<KunPalaceStructure> TYPE = () -> CODEC;
    public static final StructurePieceType PIECE = (context, tag) -> new KunPalacePiece(context.structureTemplateManager(), tag);
    public static final String[] TEMPLATES = {"00_void", "01_ground", "02_core", "03_ruins",
            "04_courtyard", "05_halls", "06_gate", "07_walls"};
    public KunPalaceStructure(StructureSettings settings) { super(settings); }
    public static void register() {
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Adventure_long.id("kun_palace"), TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Adventure_long.id("kun_palace_piece"), PIECE);
    }
    public static void addPieces(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager manager,
            BlockPos center, Rotation rotation, StructurePiecesBuilder builder) {
        for (String name : TEMPLATES) builder.addPiece(new KunPalacePiece(manager, name, center, rotation));
    }
    @Override public net.minecraft.world.level.levelgen.structure.StructureStart generate(
            net.minecraft.core.Holder<Structure> holder,ResourceKey<net.minecraft.world.level.Level> dimension,
            net.minecraft.core.RegistryAccess registries,net.minecraft.world.level.chunk.ChunkGenerator generator,
            net.minecraft.world.level.biome.BiomeSource biomes,net.minecraft.world.level.levelgen.RandomState random,
            net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates,long seed,
            net.minecraft.world.level.ChunkPos chunk,int references,net.minecraft.world.level.LevelHeightAccessor height,
            java.util.function.Predicate<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> validBiome) {
        if(!dimension.equals(net.minecraft.world.level.Level.OVERWORLD))
            return net.minecraft.world.level.levelgen.structure.StructureStart.INVALID_START;
        return super.generate(holder,dimension,registries,generator,biomes,random,templates,seed,chunk,references,height,validBiome);
    }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // Conservatively reserve space around pyramid candidate chunks without loading neighbouring chunks.
        var pyramids=context.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).get(
                ResourceKey.create(Registries.STRUCTURE_SET,Identifier.withDefaultNamespace("desert_pyramids")));
        if(pyramids.isPresent() && pyramids.get().value().placement() instanceof RandomSpreadStructurePlacement spread) {
            for(int rx=-1;rx<=1;rx++)for(int rz=-1;rz<=1;rz++) {
                var candidate=spread.getPotentialStructureChunk(context.seed(),context.chunkPos().x()+rx*spread.spacing(),context.chunkPos().z()+rz*spread.spacing());
                if(Math.abs(candidate.x()-context.chunkPos().x())<=2 && Math.abs(candidate.z()-context.chunkPos().z())<=2)return Optional.empty();
            }
        }
        int x=context.chunkPos().getMiddleBlockX(),z=context.chunkPos().getMiddleBlockZ();
        Rotation rotation=Rotation.getRandom(context.random());
        int y=height(context,x,z)-1;
        if(y<context.chunkGenerator().getSeaLevel() || y-12<context.heightAccessor().getMinY()
                || y+24>=context.heightAccessor().getMaxY())return Optional.empty();
        var centerColumn=context.chunkGenerator().getBaseColumn(x,z,context.heightAccessor(),context.randomState());
        if(!centerColumn.getBlock(y).getFluidState().isEmpty())return Optional.empty();
        // The summon core belongs to the desert. Avoid requiring a perfectly level 145x105
        // rectangle inside desert: normal dunes and nearby caves made almost every site fail.
        if(!context.biomeSource().getNoiseBiome(x>>2,y>>2,z>>2,context.randomState().sampler()).is(Biomes.DESERT))
            return Optional.empty();
        int dryDesert=0,total=0;
        for(int dx:new int[]{-64,-32,0,32,64})for(int dz:new int[]{-44,-22,0,22,44}) {
            BlockPos offset=new BlockPos(dx,0,dz).rotate(rotation);
            int sx=x+offset.getX(),sz=z+offset.getZ(),surface=height(context,sx,sz)-1;
            total++;
            var column=context.chunkGenerator().getBaseColumn(sx,sz,context.heightAccessor(),context.randomState());
            if(Math.abs(surface-y)<=32 && column.getBlock(surface).getFluidState().isEmpty()
                    && context.biomeSource().getNoiseBiome(sx>>2,surface>>2,sz>>2,context.randomState().sampler()).is(Biomes.DESERT))dryDesert++;
        }
        // Keep the compound predominantly in desert without demanding a rare perfectly flat biome rectangle.
        if(dryDesert*5<total*3)return Optional.empty();
        BlockPos center = new BlockPos(x,y,z);
        return Optional.of(new GenerationStub(center,builder -> addPieces(context.structureTemplateManager(),center,rotation,builder)));
    }
    private static int height(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,c.heightAccessor(),c.randomState());
    }
    @Override public StructureType<?> type() { return TYPE; }
}
