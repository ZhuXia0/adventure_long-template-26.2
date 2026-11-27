from pathlib import Path
import re,json
R=Path.cwd();J=R/'src/main/java/com/adventure_long';C=R/'src/client/java/com/adventure_long/client'
def w(p,s):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(s,encoding='utf-8')
def r(p):return p.read_text(encoding='utf-8')
w(J/'PankuMechanismBlock.java',r'''package com.adventure_long;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import java.util.Set;

public final class PankuMechanismBlock extends BaseEntityBlock {
    public static final PankuMechanismBlock BLOCK=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("panku_mechanism"),
        new PankuMechanismBlock(BlockBehaviour.Properties.of().strength(2.0F).noOcclusion()
            .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id("panku_mechanism")))));
    public static final BlockEntityType<PankuMechanismEntity> TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Adventure_long.id("panku_mechanism"),new BlockEntityType<>(PankuMechanismEntity::new,Set.of(BLOCK)));
    private static final MapCodec<PankuMechanismBlock> CODEC=simpleCodec(PankuMechanismBlock::new);
    private PankuMechanismBlock(Properties p){super(p);}
    public static void register(){}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new PankuMechanismEntity(pos,state);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level.getBlockEntity(pos) instanceof PankuMechanismEntity box){
            if(!level.isClientSide())box.turn(player.isShiftKeyDown()?-1:1);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        return type==TYPE?(world,pos,block,entity)->((PankuMechanismEntity)entity).tick():null;
    }
}
''')
w(J/'PankuMechanismEntity.java',r'''package com.adventure_long;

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
    @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);targetStep=in.getIntOr("TurnStep",0);angle=targetStep*45.0F;previousAngle=angle;}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
''')
p=J/'Adventure_long.java';s=r(p);s=s.replace('PankuBoxItem.register();','PankuBoxItem.register();\n\t\tPankuMechanismBlock.register();');w(p,s)
# Sneak-use the box on a normal block to place the rotating mechanism. Normal Kun Stone use still summons.
p=J/'PankuBoxItem.java';s=r(p);needle='''        if(context.getPlayer()==null)return InteractionResult.PASS;'''
assert needle in s;s=s.replace(needle,needle+'''
        if(context.getHand()==InteractionHand.MAIN_HAND && context.getPlayer().isShiftKeyDown()
                && !isCore(context.getLevel(),context.getClickedPos())){
            var pos=context.getClickedPos().relative(context.getClickedFace());
            if(context.getLevel().getBlockState(pos).canBeReplaced()){
                if(context.getLevel() instanceof ServerLevel server){
                    if(server.setBlock(pos,PankuMechanismBlock.BLOCK.defaultBlockState(),3)
                            && !context.getPlayer().isCreative())context.getItemInHand().shrink(1);
                }
                return InteractionResult.SUCCESS;
            }
        }
''');w(p,s)
A=R/'src/main/resources/assets/adventure_long';D=R/'src/main/resources/data/adventure_long'
def js(p,obj):w(p,json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
js(A/'blockstates/panku_mechanism.json',{'variants':{'':{'model':'adventure_long:block/panku_mechanism'}}})
js(A/'models/block/panku_mechanism.json',{'textures':{'particle':'adventure_long:block/panku_box'},'elements':[]})
js(D/'loot_table/blocks/panku_mechanism.json',{'type':'minecraft:block','pools':[{'rolls':1,'conditions':[{'condition':'minecraft:survives_explosion'}],'entries':[{'type':'minecraft:item','name':'adventure_long:panku_box'}]}]})
for lang,name in [('zh_cn','潘库宝盒机关'),('en_us','Pan Ku Box Mechanism')]:
 p=A/f'lang/{lang}.json';d=json.loads(r(p));d['block.adventure_long.panku_mechanism']=name;js(p,d)
print('Integrated placeable rotating block entity and retained Kun Stone summon route.')

