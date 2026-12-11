package com.adventure_long;

import com.mojang.math.OctahedralGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumMap;
import java.util.Map;

public final class PankuMechanismEntity extends BlockEntity {
    private static final int TURN_TICKS = 10;

    private final Map<PankuTarget, BlockPos> knownLocations = new EnumMap<>(PankuTarget.class);
    private final PankuCorners corners = new PankuCorners();
    private int rightStep;
    private int downQuarterTurn;
    private int facingStep;
    private boolean facingSelected;
    private long turnEndsAt;
    private boolean lastTurnDown;
    private int turningCornerMask;
    private boolean searching;
    private BlockPos location;

    public PankuMechanismEntity(BlockPos pos, BlockState state) {
        super(PankuMechanismBlock.TYPE, pos, state);
    }

    public boolean isTurning() {
        return level != null && level.getGameTime() < turnEndsAt;
    }

    boolean canTurn(boolean down) {
        return !isTurning() && (down ? rightStep % 2 == 0 : downQuarterTurn % 2 == 0);
    }

    void turn(ServerLevel server, boolean down, Player player) {
        if (down) {
            if (!facingSelected) {
                double dx = player.getX() - (worldPosition.getX() + 0.5);
                double dz = player.getZ() - (worldPosition.getZ() + 0.5);
                facingStep = Math.floorMod((int) Math.floor(
                        (Math.toDegrees(Math.atan2(dx, dz)) + 45) / 90), 4);
                facingSelected = true;
            }
            downQuarterTurn = (downQuarterTurn + 1) % 4;
            turningCornerMask = corners.turn(false, facingStep);
        } else {
            rightStep = (rightStep + 1) % 8;
            turningCornerMask = rightStep % 2 == 0
                    ? corners.turn(true, facingStep)
                    : corners.layerMask(true, facingStep);
        }
        lastTurnDown = down;
        turnEndsAt = server.getGameTime() + TURN_TICKS;
        var target = target();
        location = null;
        searching = target != null && !target.isReserved() && server.dimension() == Level.OVERWORLD;
        sync(server);
    }

    public PankuTarget target() {
        return PankuTarget.at(rightStep, Math.floorMod(downQuarterTurn, 4));
    }

    public BlockPos location() {
        return location;
    }

    public boolean isSearching() {
        return searching;
    }

    public int facingStep() {
        return facingStep;
    }

    public OctahedralGroup[] cornerOrientations() {
        return corners.snapshot();
    }

    public int turningCornerMask() {
        return turningCornerMask;
    }

    public boolean isTurningDown() {
        return lastTurnDown;
    }

    public boolean isHalfHorizontalTurn() {
        return !lastTurnDown && rightStep % 2 != 0;
    }

    public float animationProgress(float partialTick) {
        return 1.0F - remainingTurn(partialTick);
    }

    private float remainingTurn(float partialTick) {
        if (level == null) return 0;
        return Math.clamp((turnEndsAt - level.getGameTime() - partialTick) / TURN_TICKS, 0.0F, 1.0F);
    }

    void tick(ServerLevel server) {
        if (!searching || isTurning()) return;
        searching = false;
        var target = target();
        if (target != null && !target.isReserved() && server.dimension() == Level.OVERWORLD) {
            location = knownLocations.computeIfAbsent(target, slot -> slot.locate(server, worldPosition));
        }
        sync(server);
    }

    private void sync(ServerLevel server) {
        setChanged();
        server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("TurnStep", rightStep);
        out.putIntArray("CornerOrientations", corners.save());
        out.putInt("TurningCornerMask", turningCornerMask);
        out.putInt("DownQuarterTurn", downQuarterTurn);
        out.putInt("FacingStep", facingStep);
        out.putBoolean("FacingSelected", facingSelected);
        out.putLong("TurnEndsAt", turnEndsAt);
        out.putBoolean("LastTurnDown", lastTurnDown);
        out.putBoolean("Searching", searching);
        out.storeNullable("Location", BlockPos.CODEC, location);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        rightStep = Math.floorMod(in.getIntOr("TurnStep", 0), 8);
        downQuarterTurn = Math.floorMod(in.getIntOr("DownQuarterTurn", in.getIntOr("DownQuarterStep",
                Math.floorDiv(in.getIntOr("DownHalfStep", in.getIntOr("DownStep", 0) * 2), 2))), 4);
        facingStep = Math.floorMod(in.getIntOr("FacingStep", 0), 4);
        facingSelected = in.getBooleanOr("FacingSelected", false);
        turnEndsAt = in.getLongOr("TurnEndsAt", 0);
        lastTurnDown = in.getBooleanOr("LastTurnDown", false);
        turningCornerMask = in.getIntOr("TurningCornerMask", 0);
        if (!corners.load(in.getIntArray("CornerOrientations").orElseGet(() -> new int[0]))) {
            for (int i = 0; i < rightStep / 2; i++) corners.turn(true, facingStep);
            for (int i = 0; i < downQuarterTurn; i++) corners.turn(false, facingStep);
            // Older saves only recorded the two angles, with yaw applied before the front turn.
            if (rightStep % 2 != 0 && downQuarterTurn % 2 != 0) rightStep &= ~1;
            turnEndsAt = 0;
        }
        searching = in.getBooleanOr("Searching", false);
        location = in.read("Location", BlockPos.CODEC).orElse(null);
        var target = target();
        if (location != null && target != null && (level == null || !level.isClientSide())) {
            knownLocations.put(target, location);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
