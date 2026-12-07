package com.adventure_long.worldgen;

import com.adventure_long.Adventure_long;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/** Badlands castle, calibrated against the forest shrine's eligible biome coverage per seed. */
public final class XunCastleStructure extends Structure {
    public static final int SPACING=16,SHRINE_SPACING=80;
    public static final MapCodec<XunCastleStructure> CODEC=simpleCodec(XunCastleStructure::new);
    public static final StructureType<XunCastleStructure> TYPE=()->CODEC;
    public static final StructurePieceType PIECE=(context,tag)->new XunCastlePiece(context.structureTemplateManager(),tag);
    private static final Map<BiomeSource,Map<Long,Double>> CHANCES=new WeakHashMap<>();
    public XunCastleStructure(StructureSettings settings){super(settings);}
    public static boolean eligible(Holder<Biome> biome){return biome.is(Biomes.BADLANDS)||biome.is(Biomes.ERODED_BADLANDS)||biome.is(Biomes.WOODED_BADLANDS);}
    public static double calibratedChance(double forestWeighted,int badlands){
        if(badlands<=0||forestWeighted<=0)return 1;
        return Math.clamp((double)SPACING*SPACING/(SHRINE_SPACING*SHRINE_SPACING)*forestWeighted/badlands,0,1);
    }
    private static double chance(GenerationContext context){
        synchronized(CHANCES){return CHANCES.computeIfAbsent(context.biomeSource(),source->new java.util.HashMap<>())
            .computeIfAbsent(context.seed(),seed->{
                var rng=net.minecraft.util.RandomSource.create(seed^0x58554E434153544CL);
                double forests=0;int badlands=0;
                // Broad fixed sample, not generated chunks; computed once per biome-source/seed.
                for(int i=0;i<8192;i++){
                    int x=rng.nextInt(262144)-131072,z=rng.nextInt(262144)-131072;
                    var biome=context.biomeSource().getNoiseBiome(x>>2,20,z>>2,context.randomState().sampler());
                    forests+=GenShrineStructure.generationChance(biome);if(eligible(biome))badlands++;
                }
                return calibratedChance(forests,badlands);
            });}
    }
    public static void register(){
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE,Adventure_long.id("xun_castle"),TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE,Adventure_long.id("xun_castle_piece"),PIECE);
    }
    public static void addPieces(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager manager,
            BlockPos center,Rotation rotation,StructurePiecesBuilder builder){builder.addPiece(new XunCastlePiece(manager,center,rotation));}
    @Override public net.minecraft.world.level.levelgen.structure.StructureStart generate(Holder<Structure> holder,ResourceKey<Level> dimension,
            net.minecraft.core.RegistryAccess registries,net.minecraft.world.level.chunk.ChunkGenerator generator,BiomeSource biomes,
            net.minecraft.world.level.levelgen.RandomState random,net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates,
            long seed,net.minecraft.world.level.ChunkPos chunk,int references,net.minecraft.world.level.LevelHeightAccessor height,
            java.util.function.Predicate<Holder<Biome>> validBiome){
        if(!dimension.equals(Level.OVERWORLD))return net.minecraft.world.level.levelgen.structure.StructureStart.INVALID_START;
        return super.generate(holder,dimension,registries,generator,biomes,random,templates,seed,chunk,references,height,validBiome);
    }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext context){
        int x=context.chunkPos().getMiddleBlockX(),z=context.chunkPos().getMiddleBlockZ();
        int y=context.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,context.heightAccessor(),context.randomState())-1;
        if(y<context.chunkGenerator().getSeaLevel()||y+46>=context.heightAccessor().getMaxY())return Optional.empty();
        var biome=context.biomeSource().getNoiseBiome(x>>2,y>>2,z>>2,context.randomState().sampler());
        if(!eligible(biome)||context.random().nextDouble()>=chance(context))return Optional.empty();
        int suitable=0;
        for(int dx:new int[]{-36,-18,0,18,36})for(int dz:new int[]{-36,-18,0,18,36}){
            int surface=context.chunkGenerator().getBaseHeight(x+dx,z+dz,Heightmap.Types.WORLD_SURFACE_WG,context.heightAccessor(),context.randomState())-1;
            var column=context.chunkGenerator().getBaseColumn(x+dx,z+dz,context.heightAccessor(),context.randomState());
            if(Math.abs(surface-y)<=32&&column.getBlock(surface).getFluidState().isEmpty())suitable++;
        }
        if(suitable<8)return Optional.empty();
        BlockPos center=new BlockPos(x,y,z);Rotation rotation=Rotation.getRandom(context.random());
        return Optional.of(new GenerationStub(center,builder->addPieces(context.structureTemplateManager(),center,rotation,builder)));
    }
    @Override public StructureType<?> type(){return TYPE;}
}
