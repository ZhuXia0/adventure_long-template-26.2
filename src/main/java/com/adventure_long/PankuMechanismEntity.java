package com.adventure_long;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;

public final class PankuMechanismEntity extends BlockEntity {
    private int targetStep;
    public float angle,previousAngle;
    public PankuMechanismEntity(BlockPos pos,BlockState state){super(PankuMechanismBlock.TYPE,pos,state);}
    public void turn(int direction){
        targetStep+=direction;setChanged();
        if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
    }
    public int selectedTrigram(){return Math.floorMod(targetStep,8);}
    public void tick(){
        previousAngle=angle;
        float goal=targetStep*45.0F;
        angle+=Math.clamp(goal-angle,-4.5F,4.5F);
    }
    @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);out.putInt("TurnStep",targetStep);}
    @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);targetStep=in.getIntOr("TurnStep",0);if(level==null || !level.isClientSide()){angle=targetStep*45.0F;previousAngle=angle;}}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
