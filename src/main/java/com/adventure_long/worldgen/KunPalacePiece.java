package com.adventure_long.worldgen;

import com.adventure_long.Adventure_long;
import com.adventure_long.arena.KunArenaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class KunPalacePiece extends TemplateStructurePiece {
    private static BlockPos pivot(String name) {
        return name.contains("04_courtyard") || name.contains("05_halls") || name.contains("06_gate") || name.contains("07_walls")
                ? new BlockPos(72,12,52) : new BlockPos(18,8,18);
    }
    public KunPalacePiece(StructureTemplateManager manager,String name,BlockPos center,Rotation rotation) {
        super(KunPalaceStructure.PIECE,0,manager,Adventure_long.id("kun_palace/"+name),
                "adventure_long:kun_palace/"+name,settings(rotation,name),center.subtract(pivot(name)));
    }
    public KunPalacePiece(StructureTemplateManager manager,CompoundTag tag) {
        super(KunPalaceStructure.PIECE,tag,manager,id -> settings(Rotation.valueOf(tag.getStringOr("KunRot","NONE")),id.toString()));
    }
    private static StructurePlaceSettings settings(Rotation rotation,String name) {
        return new StructurePlaceSettings().setRotation(rotation).setRotationPivot(pivot(name)).setIgnoreEntities(true)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
    }
    public BlockPos center() { return templatePosition.offset(pivot(templateName)); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag) {
        super.addAdditionalSaveData(context,tag);tag.putString("KunRot",getRotation().name());
    }
    @Override protected void handleDataMarker(String name,BlockPos pos,ServerLevelAccessor level,RandomSource random,BoundingBox box) {
        // Positions are already transformed by TemplateStructurePiece. Never rotate them a second time.
        if (name.startsWith("kun:") && box.isInside(pos)) level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
    }
    @Override public void postProcess(WorldGenLevel level,StructureManager structures,ChunkGenerator generator,
            RandomSource random,BoundingBox box,ChunkPos chunk,BlockPos reference) {
        // Do not write shared SavedData from a worldgen worker. The manager consumes this on the server thread.
        super.postProcess(level,structures,generator,random,box,chunk,reference);
        if (templateName.endsWith("03_ruins"))
            KunArenaManager.enqueue(level.getLevel(),center(),getRotation(),box);
    }
}
