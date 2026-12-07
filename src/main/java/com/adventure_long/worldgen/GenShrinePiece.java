package com.adventure_long.worldgen;

import com.adventure_long.Adventure_long;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class GenShrinePiece extends TemplateStructurePiece {
    private static final BlockPos PIVOT = new BlockPos(42, 8, 36);
    private static final int[][] PLATFORM_POSTS = {
        {26, 23}, {41, 23}, {57, 23}, {26, 35}, {41, 35}, {57, 35},
        {26, 48}, {41, 48}, {57, 48},
        {10, 27}, {19, 27}, {10, 34}, {19, 34},
        {64, 27}, {73, 27}, {64, 34}, {73, 34}
    };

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
        for (int[] post : PLATFORM_POSTS)
            for (int dx = 0; dx < 2; dx++)
                for (int dz = 0; dz < 2; dz++)
                    placeSupport(level, box, post[0] + dx, post[1] + dz);
        for (int z = 7; z <= 65; z += 4) {
            if (z >= 22 && z <= 50) continue;
            placeSupport(level, box, 40, z);
            placeSupport(level, box, 44, z);
        }
        for (int x = 8; x <= 76; x += 4) {
            if (x >= 25 && x <= 59) continue;
            placeSupport(level, box, x, 38);
        }
    }

    private void placeSupport(WorldGenLevel level, BoundingBox box, int x, int z) {
        BlockPos floor = StructureTemplate
                .transform(new BlockPos(x, PIVOT.getY(), z), placeSettings.getMirror(), getRotation(), PIVOT)
                .offset(templatePosition);
        if (!box.isInside(floor)) return;
        var floorState = level.getBlockState(floor);
        if (!floorState.isFaceSturdy(level, floor, Direction.DOWN)) return;

        var pos = floor.below().mutable();
        while (pos.getY() >= level.getMinY()) {
            var state = level.getBlockState(pos);
            if (state.hasBlockEntity()) break;
            if (!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)
                    && !state.liquid() && state.isFaceSturdy(level, pos, Direction.UP)) break;
            int depth = floor.getY() - pos.getY();
            var brick = depth == 1 ? Blocks.STONE_BRICKS
                    : (depth + x + z) % 7 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.COBBLESTONE;
            level.setBlock(pos, brick.defaultBlockState(), 2);
            pos.move(Direction.DOWN);
        }
    }
}
