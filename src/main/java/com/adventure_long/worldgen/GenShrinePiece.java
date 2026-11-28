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

public final class GenShrinePiece extends TemplateStructurePiece {
    private static final BlockPos PIVOT = new BlockPos(42, 8, 36);

    public GenShrinePiece(StructureTemplateManager manager, BlockPos center, Rotation rotation) {
        super(GenShrineStructure.PIECE, 0, manager, Adventure_long.id("gen_shrine/main"),
                "adventure_long:gen_shrine/main", settings(rotation), center.subtract(PIVOT));
    }

    public GenShrinePiece(StructureTemplateManager manager, CompoundTag tag) {
        super(GenShrineStructure.PIECE, tag, manager,
                id -> settings(Rotation.valueOf(tag.getStringOr("GenRot", "NONE"))));
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setRotationPivot(PIVOT).setIgnoreEntities(true)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
    }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("GenRot", getRotation().name());
    }

    @Override protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level,
            RandomSource random, BoundingBox box) {
        if (box.isInside(pos)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
    }

    @Override public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos reference) {
        // Place after vegetation decoration and remove any tree canopy/trunk grown into the shrine footprint.
        // Expand above the roof so overhanging cherry crowns cannot remain suspended over the compound.
        int clearTop = Math.min(level.getMaxY() - 1, box.maxY() + 16);
        for (int x = box.minX(); x <= box.maxX(); x++)
            for (int z = box.minZ(); z <= box.maxZ(); z++)
                for (int y = box.minY(); y <= clearTop; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    var state = level.getBlockState(pos);
                    if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)
                            || state.getBlock() instanceof net.minecraft.world.level.block.SaplingBlock)
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
        super.postProcess(level, structures, generator, random, box, chunk, reference);
    }
}
