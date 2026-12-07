package com.adventure_long.worldgen;

import com.adventure_long.Adventure_long;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class XunCastlePiece extends TemplateStructurePiece {
    public static final BlockPos PIVOT=new BlockPos(40,8,40);
    public XunCastlePiece(StructureTemplateManager manager,BlockPos center,Rotation rotation){
        super(XunCastleStructure.PIECE,0,manager,Adventure_long.id("xun_castle/main"),"adventure_long:xun_castle/main",
            settings(rotation),center.subtract(PIVOT));
    }
    public XunCastlePiece(StructureTemplateManager manager,CompoundTag tag){
        super(XunCastleStructure.PIECE,tag,manager,id->settings(Rotation.valueOf(tag.getStringOr("XunRot","NONE"))));
    }
    private static StructurePlaceSettings settings(Rotation rotation){return new StructurePlaceSettings().setRotation(rotation)
        .setRotationPivot(PIVOT).setIgnoreEntities(true).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);}
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag){
        super.addAdditionalSaveData(context,tag);tag.putString("XunRot",getRotation().name());}
    @Override protected void handleDataMarker(String name,BlockPos pos,ServerLevelAccessor level,RandomSource random,BoundingBox box){
        if(box.isInside(pos))level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);}
    @Override public void postProcess(WorldGenLevel level,StructureManager structures,ChunkGenerator generator,RandomSource random,
            BoundingBox box,ChunkPos chunk,BlockPos reference){
        super.postProcess(level,structures,generator,random,box,chunk,reference);
        // Extend the solid plinth into exposed gullies so badlands placement does not leave a floating castle.
        var bounds=getBoundingBox();
        for(int x=Math.max(box.minX(),bounds.minX());x<=Math.min(box.maxX(),bounds.maxX());x++)
            for(int z=Math.max(box.minZ(),bounds.minZ());z<=Math.min(box.maxZ(),bounds.maxZ());z++){
                int y=bounds.minY()-1;
                for(int depth=0;depth<48&&y>level.getMinY();depth++,y--){
                    BlockPos p=new BlockPos(x,y,z);var state=level.getBlockState(p);
                    if(!state.isAir()&&!state.canBeReplaced()&&state.getFluidState().isEmpty())break;
                    level.setBlock(p,Blocks.SANDSTONE.defaultBlockState(),2);
                }
            }
    }
}
