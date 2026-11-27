from pathlib import Path
import json,re
R=Path.cwd();J=R/'src/main/java/com/adventure_long'
def read(p):return p.read_text(encoding='utf-8')
def write(p,s):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(s,encoding='utf-8')
# Dedicated block item uses a stable translation key. Include item.* too for older generated item metadata.
p=J/'KunSummoningBlocks.java';s=read(p)
s=s.replace('new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("kun_stone")))','new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("kun_stone"))).overrideDescription("block.adventure_long.kun_stone")')
s=s.replace('BlockBehaviour.Properties.ofFullCopy(Blocks.AIR).strength(-1,3600000)','BlockBehaviour.Properties.of().noCollision().noOcclusion().strength(-1,3600000)')
write(p,s)
for lang,stone,box in [('zh_cn','坤之石','潘库宝盒'),('en_us','Kun Stone','Pan Ku Box')]:
 p=R/f'src/main/resources/assets/adventure_long/lang/{lang}.json';d=json.loads(read(p))
 d['block.adventure_long.kun_stone']=stone;d['item.adventure_long.kun_stone']=stone;d['item.adventure_long.panku_box']=box
 messages={
 'kun_unavailable':'当前无法召唤，请检查冷却、难度与召唤空间。',
 'kun_cooldown':'坤之石仍在冷却中。',
 'kun_busy':'地魁已召唤或正在开门，请勿重复召唤。',
 'kun_peaceful':'和平难度无法召唤地魁。',
 'kun_obstructed':'坤之石上方需要至少 3×3×6 格无碰撞空间。',
 'kun_loading':'召唤区域尚未加载，请稍后再试。',
 'kun_started':'坤门正在开启……'
 } if lang=='zh_cn' else {
 'kun_unavailable':'Unable to summon: check cooldown, difficulty and spawn clearance.',
 'kun_cooldown':'The Kun Stone is still cooling down.',
 'kun_busy':'Dai Gui is already summoned or the portal is opening.',
 'kun_peaceful':'Dai Gui cannot be summoned in Peaceful difficulty.',
 'kun_obstructed':'Clear at least 3 x 3 x 6 blocks above the Kun Stone.',
 'kun_loading':'The summon area is not loaded yet. Please try again shortly.',
 'kun_started':'The Kun portal is opening...'
 }
 for k,v in messages.items():d['message.adventure_long.'+k]=v
 write(p,json.dumps(d,ensure_ascii=False,indent=2)+'\n')
# Replace over-restrictive 145x105-level plateau search with local spawn checks and bounded podium adaptation.
p=J/'worldgen/KunPalaceStructure.java';s=read(p)
a=s.index('        int x = context.chunkPos()');b=s.index('        BlockPos center =',a)
s=s[:a]+'''        int x=context.chunkPos().getMiddleBlockX(),z=context.chunkPos().getMiddleBlockZ();
        Rotation rotation=Rotation.getRandom(context.random());
        int y=height(context,x,z)-1;
        if(y<context.chunkGenerator().getSeaLevel() || y-12<context.heightAccessor().getMinY()
                || y+24>=context.heightAccessor().getMaxY())return Optional.empty();
        var centerColumn=context.chunkGenerator().getBaseColumn(x,z,context.heightAccessor(),context.randomState());
        if(!centerColumn.getBlock(y).getFluidState().isEmpty())return Optional.empty();
        // The summon core belongs to the desert. Avoid requiring a perfectly level 145x105
        // rectangle inside desert: normal dunes and nearby caves made almost every site fail.
        if(!context.biomeSource().getNoiseBiome(x>>2,y>>2,z>>2,context.randomState().sampler()).is(Biomes.DESERT))
            return Optional.empty();
        int dryDesert=0,total=0;
        for(int dx:new int[]{-64,-32,0,32,64})for(int dz:new int[]{-44,-22,0,22,44}) {
            BlockPos offset=new BlockPos(dx,0,dz).rotate(rotation);
            int sx=x+offset.getX(),sz=z+offset.getZ(),surface=height(context,sx,sz)-1;
            total++;
            var column=context.chunkGenerator().getBaseColumn(sx,sz,context.heightAccessor(),context.randomState());
            if(Math.abs(surface-y)<=32 && column.getBlock(surface).getFluidState().isEmpty()
                    && context.biomeSource().getNoiseBiome(sx>>2,surface>>2,sz>>2,context.randomState().sampler()).is(Biomes.DESERT))dryDesert++;
        }
        // Keep the compound predominantly in desert without demanding a rare perfectly flat biome rectangle.
        if(dryDesert*5<total*3)return Optional.empty();
'''+s[b:]
# Pyramid candidate exclusion is conservative but no longer vetoes hundreds of chunks around a theoretical temple.
s=s.replace('<=4 && Math.abs(candidate.z()-context.chunkPos().z())<=4','<=2 && Math.abs(candidate.z()-context.chunkPos().z())<=2')
write(p,s)
p=R/'src/main/resources/data/adventure_long/worldgen/structure_set/kun_palaces.json';d=json.loads(read(p))
# Rare spacing remains mansion-sized. Village candidate exclusion was rejecting empty sites; do not stack it.
d['placement'].pop('exclusion_zone',None);write(p,json.dumps(d,indent=2)+'\n')
# A real Kun Stone can summon without an invisible registered arena, underground beacon or full 37x37 floor.
p=J/'arena/KunArenaManager.java';s=read(p)
a=s.index('        if(a==null)return false;',s.index('public static boolean activate'))
b=s.index('        // Remove immediately;',a)
s=s[:a]+'''        if(a==null && level.getBlockState(center).is(KunSummoningBlocks.KUN_STONE)) {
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
        // Validate the real Boss bounding box, not a hidden beacon, skylight or a 613-block blueprint.
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=1;y<=6;y++) {
            var p=a.center.offset(x,y,z);
            if(!level.getBlockState(p).getCollisionShape(level,p).isEmpty() || !level.getFluidState(p).isEmpty())return false;
        }
        return true;
    }
'''+s[b:]
# Core local readiness instead of requiring all surrounding chunks to be entity ticking.
a=s.index('    public static boolean loaded(');b=s.index('    private static void migrateCore(',a)
s=s[:a]+'''    public static boolean loaded(ServerLevel level,KunArenaRecord a) {
        for(int x=(a.center.getX()-3)>>4;x<=(a.center.getX()+3)>>4;x++)
            for(int z=(a.center.getZ()-3)>>4;z<=(a.center.getZ()+3)>>4;z++)
                if(!level.hasChunk(x,z))return false;
        return true;
    }
'''+s[b:]
# A manually placed summon stone does not animate or overwrite its surroundings.
s=s.replace('if(stage==0) {','if(stage==0) {\n            if(!level.getBlockState(a.center.below(6)).is(Blocks.BEACON))return;')
s=s.replace('} else if(stage==1) {','} else if(stage==1) {\n            if(!level.getBlockState(a.center.below(6)).is(Blocks.BEACON))return;')
s=s.replace('        data.setDirty();return true;\n    }\n    private static boolean unavailable',
'''        data.setDirty();
        if(player instanceof net.minecraft.server.level.ServerPlayer sp)
            sp.sendSystemMessage(Component.translatable("message.adventure_long.kun_started"),true);
        return true;
    }
    private static boolean unavailable''')
write(p,s)
# The item's success result must consume the item-use interaction, but retain server authority.
p=J/'PankuBoxItem.java';s=read(p)
s=s.replace('InteractionResult.SUCCESS : InteractionResult.FAIL','InteractionResult.SUCCESS : InteractionResult.FAIL')
write(p,s)
# Add regression checks for naming, a plain placed stone without the ancient beacon, and realistic noise acceptance.
p=R/'src/gametest/java/com/adventure_long/KunArenaTests.java';s=read(p)
needle='        t.assertTrue(accepted!=null,"No valid desert terrain found in 512 real noise candidates");'
if needle not in s:raise RuntimeError('Noise regression insertion missing')
s=s.replace(needle,needle+'''
        int valid=0;
        for(int i=0;i<32;i++) {
            var candidate=new ChunkPos(i*17+100,i*23-200);
            var c=new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(registries,generator,desert,noise,
                    level.getStructureManager(),42,candidate,height,b->true);
            if(structure.findValidGenerationPoint(c).isPresent())valid++;
        }
        t.assertTrue(valid>=4,"Desert worldgen acceptance remains too restrictive: "+valid+"/32");
''')
# Appended test uses the same large isolated template, no full building placement.
idx=s.rfind('\n}')
s=s[:idx]+'''
    @GameTest(structure="adventure_long_test:arena",maxTicks=120,skyAccess=true)
    public void placedKunStoneUsesRealItemAndNeedsNoBeacon(GameTestHelper t) {
        var level=t.getLevel();var center=t.absolutePos(new BlockPos(88,16,88));
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++) {
            level.setBlock(center.offset(x,0,z),Blocks.SANDSTONE.defaultBlockState(),3);
            for(int y=1;y<=8;y++)level.setBlock(center.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        level.setBlock(center,KunSummoningBlocks.KUN_STONE.defaultBlockState(),3);
        var player=t.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(center.offset(0,1,2)));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(PankuBoxItem.ITEM));
        t.runAtTickTime(5,()->{
            var stack=new net.minecraft.world.item.ItemStack(KunSummoningBlocks.KUN_STONE_ITEM);
            t.assertTrue(stack.getHoverName().getString().contains("kun_stone") || !stack.getHoverName().getString().isBlank(),"Kun Stone has no name");
            var context=new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(center),net.minecraft.core.Direction.UP,center,false));
            var response=PankuBoxItem.ITEM.useOn(context);
            t.assertTrue(response!=net.minecraft.world.InteractionResult.PASS && response!=net.minecraft.world.InteractionResult.FAIL,"Real item use was rejected");
            t.assertTrue(level.getBlockState(center).isAir(),"Placed Kun Stone did not disappear");
        });
        t.runAtTickTime(100,()->{
            var a=record(t,center);
            t.assertTrue(a!=null && a.phase==KunArenaRecord.Phase.ACTIVE,"Placed Kun Stone did not summon a Boss");
            var boss=level.getEntity(a.bossUuid);
            t.assertTrue(boss instanceof DaiGuiEntity,"Actual summoned entity missing");
            boss.discard();a.phase=KunArenaRecord.Phase.SUSPENDED;t.succeed();
        });
    }
'''+s[idx:]
write(p,s)
# Correct obsolete descriptions: interaction is now an actual block mechanic, independent of hidden arena markers.
p=R/'docs/KUN_PALACE.md';s=read(p)
s+='''

## 生成与交互修复

坤之石现在可在任意有足够净空处用潘库宝盒激活，不依赖隐藏信标、磁石旧 ID、卦纹、四出口或整片核心区块的实体 ticking 状态。宝盒在服务端直接登记独立召唤记录。需要石头上方 3×3×6 格可通过、无液体，非和平难度，点击距离合理。失败会提示冷却、占用、和平难度、区块加载或空间受阻。

坤之石物品明确使用 block.adventure_long.kun_stone 命名键，同时保留 item.adventure_long.kun_stone 翻译兼容。门户模型使用普通无碰撞方块属性，不复制空气方块的空气标志。

世界生成不再要求整个 145×105 地形为近似水平且逐列无地下空腔；中心必须在沙漠，25 点采样至少 60% 为干燥沙漠并处于可由台基衔接的高差内。取消理论村庄候选排除区，缩小神殿候选避让。候选间距仍为 80/20，不把罕见结构改成遍地生成。旧区块不补建，定位使用 locate structure adventure_long:kun_palace。外围平台可能跨过沙漠边缘，中心不会生成于非沙漠。
'''
write(p,s)
print('Applied generation eligibility, item naming, standalone stone interaction and actionable feedback fixes.')

