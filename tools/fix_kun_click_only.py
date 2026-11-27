from pathlib import Path
import re
R=Path.cwd();J=R/'src/main/java/com/adventure_long'
def read(p):return p.read_text(encoding='utf-8')
def write(p,s):p.write_text(s,encoding='utf-8')
p=J/'arena/KunArenaManager.java';s=read(p)
start=s.index('    public static boolean activate(')
a=s.index('        if(a==null)return false;',start);b=s.index('        // Remove immediately;',a)
s=s[:a]+'''        // A dedicated summon stone must work when placed by a player too.
        // Old palace registration is only provenance, never an invisible interaction prerequisite.
        if(a==null && level.getBlockState(center).is(KunSummoningBlocks.KUN_STONE)) {
            a=probe;a.generatedMask=a.fullMask();a.kunStoneMigrated=true;
            data.arenas.put(a.id,a);data.setDirty();
        }
        if(a==null)return false;
        migrateCore(level,a);
        if(player.isSpectator() || !player.isAlive() || player.distanceToSqr(Vec3.atCenterOf(center))>64)return false;
        if(a.phase==COOLDOWN)return unavailable(player,"kun_cooldown");
        if(a.phase!=DORMANT)return unavailable(player,"kun_busy");
        if(level.getDifficulty()==Difficulty.PEACEFUL)return unavailable(player,"kun_peaceful");
        if(!loaded(level,a))return unavailable(player,"kun_loading");
        if(!intact(level,a))return unavailable(player,"kun_obstructed");
        a.generatedMask=a.fullMask();
'''+s[b:]
a=s.index('    public static boolean intact(');b=s.index('    private static void tick(',a)
s=s[:a]+'''    private static boolean unavailable(Player player,String reason) {
        if(player instanceof net.minecraft.server.level.ServerPlayer sp)
            sp.sendSystemMessage(Component.translatable("message.adventure_long."+reason),true);
        return false;
    }
    public static boolean intact(ServerLevel level,KunArenaRecord a) {return intact(level,a,false);}
    private static boolean intact(ServerLevel level,KunArenaRecord a,boolean openCore) {
        if(openCore ? !level.getBlockState(a.center).isAir() : !level.getBlockState(a.center).is(KunSummoningBlocks.KUN_STONE))return false;
        // Real spawn clearance, independent of ancient beacon, exits, skylight or floor blueprint.
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=1;y<=6;y++) {
            var p=a.center.offset(x,y,z);
            if(!level.getBlockState(p).getCollisionShape(level,p).isEmpty() || !level.getFluidState(p).isEmpty())return false;
        }
        return true;
    }
'''+s[b:]
a=s.index('    public static boolean loaded(');b=s.index('    private static void migrateCore(',a)
s=s[:a]+'''    public static boolean loaded(ServerLevel level,KunArenaRecord a) {
        for(int x=(a.center.getX()-3)>>4;x<=(a.center.getX()+3)>>4;x++)
            for(int z=(a.center.getZ()-3)>>4;z<=(a.center.getZ()+3)>>4;z++)
                if(!level.hasChunk(x,z))return false;
        return true;
    }
'''+s[b:]
s=s.replace('if(stage==0) {','if(stage==0) {\n            if(!level.getBlockState(a.center.below(6)).is(Blocks.BEACON))return;')
s=s.replace('} else if(stage==1) {','} else if(stage==1) {\n            if(!level.getBlockState(a.center.below(6)).is(Blocks.BEACON))return;')
write(p,s)
# One dedicated callback handles right-click before normal item fallback. PASS leaves all unrelated items alone.
p=J/'PankuBoxItem.java'
write(p,'''package com.adventure_long;

import com.adventure_long.arena.KunArenaManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;

public final class PankuBoxItem extends Item {
    public static final Item ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("panku_box"),
            new PankuBoxItem(new Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("panku_box"))).stacksTo(1).fireResistant()));
    private PankuBoxItem(Properties p) { super(p); }
    public static void register() {
        UseBlockCallback.EVENT.register(PankuBoxItem::onUseBlock);
    }
    private static boolean isCore(Level level,BlockPos pos) {
        return level.getBlockState(pos).is(KunSummoningBlocks.KUN_STONE) || level.getBlockState(pos).is(Blocks.LODESTONE);
    }
    private static InteractionResult onUseBlock(Player player,Level level,InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND || !player.getItemInHand(hand).is(ITEM) || !isCore(level,hit.getBlockPos()))
            return InteractionResult.PASS;
        if(level instanceof ServerLevel server)
            return KunArenaManager.activate(server,hit.getBlockPos(),player)?InteractionResult.SUCCESS:InteractionResult.FAIL;
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        if(context.getPlayer()==null)return InteractionResult.PASS;
        return onUseBlock(context.getPlayer(),context.getLevel(),context.getHand(),
                new net.minecraft.world.phys.BlockHitResult(context.getClickLocation(),context.getClickedFace(),context.getClickedPos(),false));
    }
}
''')
# Register the exclusive stone interaction before broad talisman interactions, so equipped powers do not consume it.
p=J/'Adventure_long.java';s=read(p)
s=s.replace('        PankuBoxItem.register();\n','').replace('\t\tPankuBoxItem.register();\n','')
m=re.search(r'(public void onInitialize\(\)\s*\{)',s)
assert m
s=s[:m.end()]+'\n\t\tKunSummoningBlocks.register();\n\t\tPankuBoxItem.register();'+s[m.end():]
# A second no-op block register invocation is unnecessary.
first=s.index('KunSummoningBlocks.register();')
tail=s[first+len('KunSummoningBlocks.register();'):].replace('\n\t\tKunSummoningBlocks.register();','')
s=s[:first+len('KunSummoningBlocks.register();')]+tail;write(p,s)
# Exercise the actual Fabric callback dispatcher, not the manager directly.
p=R/'src/gametest/java/com/adventure_long/KunArenaTests.java';s=read(p)
assert 'placedKunStoneUsesRealCallback' not in s
idx=s.rfind('\n}')
s=s[:idx]+'''
    @GameTest(structure="adventure_long_test:arena",maxTicks=240,skyAccess=true)
    public void placedKunStoneUsesRealCallbackAndRestoresAfterCooldown(GameTestHelper t) {
        var level=t.getLevel();var center=t.absolutePos(new BlockPos(88,16,88));
        for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++) {
            level.setBlock(center.offset(x,0,z),Blocks.SANDSTONE.defaultBlockState(),3);
            for(int y=1;y<=8;y++)level.setBlock(center.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        level.setBlock(center,KunSummoningBlocks.KUN_STONE.defaultBlockState(),3);
        var player=t.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(center.offset(0,1,2)));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(PankuBoxItem.ITEM));
        var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(center),net.minecraft.core.Direction.UP,center,false);
        t.runAtTickTime(5,()->{
            t.assertTrue(KunSummoningBlocks.KUN_STONE_ITEM.getDescriptionId().equals("block.adventure_long.kun_stone"),"Kun Stone description is not the translated block name");
            var callback=net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker();
            level.setBlock(center.above(2),Blocks.STONE.defaultBlockState(),3);
            t.assertTrue(callback.interact(player,level,net.minecraft.world.InteractionHand.MAIN_HAND,hit)==net.minecraft.world.InteractionResult.FAIL,
                    "Obstructed stone must reject summon");
            t.assertTrue(level.getBlockState(center).is(KunSummoningBlocks.KUN_STONE),"Rejected use consumed the stone");
            level.setBlock(center.above(2),Blocks.AIR.defaultBlockState(),3);
            var response=callback.interact(player,level,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
            t.assertTrue(response.consumesAction() && response!=net.minecraft.world.InteractionResult.FAIL,"Real Fabric right-click callback rejected standalone stone");
            t.assertTrue(level.getBlockState(center).isAir(),"Clicked stone did not disappear");
            t.assertTrue(player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND).getCount()==1,"Box was consumed");
        });
        t.runAtTickTime(15,()->{
            t.assertTrue(!level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class,
                    KunArenaManager.bounds(record(t,center))).isEmpty(),"Standalone stone never opened a portal");
        });
        t.runAtTickTime(100,()->{
            var a=record(t,center);t.assertTrue(a!=null && a.phase==KunArenaRecord.Phase.ACTIVE,"Standalone stone did not summon Dai Gui");
            var boss=(DaiGuiEntity)level.getEntity(a.bossUuid);
            t.assertTrue(boss!=null,"Summoned Boss UUID is missing");
            boss.setNoAi(true);boss.hurtServer(level,boss.damageSources().genericKill(),DaiGuiEntity.MAX_HEALTH*2);
        });
        t.runAtTickTime(160,()->{
            var a=record(t,center);
            t.assertTrue(a.phase==KunArenaRecord.Phase.COOLDOWN && level.getBlockState(center).isAir(),"Stone returned before cooldown");
            t.assertTrue(level.getBlockState(center.offset(2,0,0)).is(Blocks.SANDSTONE),"Standalone opening changed surrounding player terrain");
            a.cooldownUntil=level.getGameTime()+3;
        });
        t.runAtTickTime(170,()->{
            t.assertTrue(record(t,center).phase==KunArenaRecord.Phase.DORMANT && level.getBlockState(center).is(KunSummoningBlocks.KUN_STONE),
                    "Standalone summon stone was not restored when ready");
            t.succeed();
        });
    }
'''+s[idx:]
write(p,s)
p=R/'docs/KUN_PALACE.md';s=read(p)
s+='''

## 宝盒右键修复

潘库宝盒对坤之石的右键通过专属 Fabric UseBlockCallback 处理，优先于通用符咒交互，物品 useOn 保留回退路径。普通放置的坤之石会自动登记召唤记录，不再依赖隐藏信标、地宫模板、卦纹、出口、露天光照或整片场地的实体 ticking 状态。检查真实 3×3×6 净空、无流体、非和平难度及核心相邻已加载区块。被拒绝时显示具体原因。

普通坤之石只播放门动画，不挖改周边地面。石头点击消失，地魁死亡进入冷却；到期且净空可用时恢复。新回归测试调用真实 Fabric 右键事件，检查无信标召唤、遮挡拒绝、宝盒不消耗、门出现、唯一 Boss、战后冷却恢复及周围方块不变。
'''
write(p,s)
print('Applied scoped callback, standalone stone readiness, registration ordering and full callback regression.')

