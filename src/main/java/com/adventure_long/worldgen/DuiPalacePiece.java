package com.adventure_long.worldgen;

import com.adventure_long.Adventure_long;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class DuiPalacePiece extends TemplateStructurePiece {
    private static final BlockPos PIVOT = new BlockPos(40, 8, 40);

    public DuiPalacePiece(StructureTemplateManager manager, BlockPos center, Rotation rotation) {
        super(DuiPalaceStructure.PIECE, 0, manager, Adventure_long.id("dui_palace/main"),
                "adventure_long:dui_palace/main", settings(rotation), center.subtract(PIVOT));
    }

    public DuiPalacePiece(StructureTemplateManager manager, CompoundTag tag) {
        super(DuiPalaceStructure.PIECE, tag, manager,
                id -> settings(Rotation.valueOf(tag.getStringOr("DuiRot", "NONE"))));
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setRotationPivot(PIVOT).setIgnoreEntities(true)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
    }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("DuiRot", getRotation().name());
    }

    @Override protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level,
            RandomSource random, BoundingBox box) {
        if (!box.isInside(pos)) return;
        if (name.equals("dui_elder_guardian")) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
            var guardian=net.minecraft.world.entity.EntityTypes.ELDER_GUARDIAN.create(level.getLevel(),
                net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
            if(guardian!=null){
                guardian.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
                guardian.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),
                    net.minecraft.world.entity.EntitySpawnReason.STRUCTURE,null);
                guardian.setPersistenceRequired();
                level.addFreshEntityWithPassengers(guardian);
            }
        } else level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
    }

    @Override public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos reference) {
        super.postProcess(level,structures,generator,random,box,chunk,reference);
        var bounds=getBoundingBox();
        for(int x=Math.max(bounds.minX(),box.minX());x<=Math.min(bounds.maxX(),box.maxX());x++)
            for(int z=Math.max(bounds.minZ(),box.minZ());z<=Math.min(bounds.maxZ(),box.maxZ());z++)
                for(int y=bounds.minY()-1,depth=0;depth<40&&y>level.getMinY();y--,depth++){
                    var p=new BlockPos(x,y,z);var state=level.getBlockState(p);
                    if(!state.isAir()&&state.getFluidState().isEmpty()&&!state.canBeReplaced())break;
                    level.setBlock(p,Blocks.PRISMARINE_BRICKS.defaultBlockState(),2);
                }
    }
}

