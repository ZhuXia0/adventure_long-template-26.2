from pathlib import Path
import json,re,random,zipfile,math
from PIL import Image,ImageDraw
R=Path.cwd();J=R/'src/main/java/com/adventure_long'
def read(p):return p.read_text(encoding='utf-8')
def write(p,s):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(s,encoding='utf-8')
def replace(p,old,new):
 s=read(p)
 if old not in s:raise RuntimeError('Missing edit target in '+str(p)+': '+old[:90])
 write(p,s.replace(old,new))
write(J/'KunSummoningBlocks.java',r'''package com.adventure_long;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Element-specific summon stone and non-colliding visual-only door model. */
public final class KunSummoningBlocks {
    private KunSummoningBlocks() {}
    public static final Block KUN_STONE=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("kun_stone"),
        new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT)
            .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id("kun_stone")))));
    public static final Item KUN_STONE_ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("kun_stone"),
        new BlockItem(KUN_STONE,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("kun_stone")))));
    public static final Block KUN_DOOR=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("kun_door"),
        new Block(BlockBehaviour.Properties.of().noCollission().noOcclusion().strength(-1,3600000).lightLevel(s->15)
            .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id("kun_door")))));
    public static void register() {}
}
''')
replace(J/'Adventure_long.java','PankuBoxItem.register();','KunSummoningBlocks.register();\n\t\tPankuBoxItem.register();')
p=J/'TalismanCreativeTab.java';s=read(p)
m=re.search(r'(\w+)\.accept\(PankuBoxItem\.ITEM\);',s)
if not m:raise RuntimeError('Creative tab item target missing')
s=s[:m.end()]+'\n\t\t\t\t'+m[1]+'.accept(KunSummoningBlocks.KUN_STONE_ITEM);'+s[m.end():];write(p,s)
replace(J/'PankuBoxItem.java','!context.getLevel().getBlockState(context.getClickedPos()).is(Blocks.LODESTONE)',
'!(context.getLevel().getBlockState(context.getClickedPos()).is(KunSummoningBlocks.KUN_STONE) || context.getLevel().getBlockState(context.getClickedPos()).is(Blocks.LODESTONE))')
p=J/'arena/KunArenaRecord.java'
replace(p,'public boolean deathConfirmed;','public boolean deathConfirmed, kunStoneMigrated;')
replace(p,'t.putInt("schema",1);','t.putInt("schema",2);t.putBoolean("kunStoneMigrated",kunStoneMigrated);')
replace(p,'r.phase=Phase.valueOf','r.kunStoneMigrated=t.getBooleanOr("kunStoneMigrated",false);\n        r.phase=Phase.valueOf')
p=J/'arena/KunArenaManager.java';s=read(p).replace('Blocks.LODESTONE','KunSummoningBlocks.KUN_STONE')
needle='    public static boolean activate(ServerLevel level,BlockPos center,Player player) {'
migration=r'''    private static void migrateCore(ServerLevel level,KunArenaRecord a) {
        if(a.kunStoneMigrated || !level.hasChunk(a.center.getX()>>4,a.center.getZ()>>4))return;
        if(level.getBlockState(a.center).is(Blocks.LODESTONE))
            level.setBlock(a.center,KunSummoningBlocks.KUN_STONE.defaultBlockState(),3);
        a.changes.replaceAll((pos,c)->new KunArenaRecord.Change(
            c.before().is(Blocks.LODESTONE)?KunSummoningBlocks.KUN_STONE.defaultBlockState():c.before(),
            c.placed().is(Blocks.LODESTONE)?KunSummoningBlocks.KUN_STONE.defaultBlockState():c.placed()));
        a.kunStoneMigrated=true;dirty(level);
    }
'''
assert needle in s;s=s.replace(needle,migration+needle)
s=s.replace('if(a==null)return false;\n        if(player.isSpectator()', 'if(a==null)return false;\n        migrateCore(level,a);\n        if(player.isSpectator()')
s=s.replace('if(level==null)continue;\n            // Dormant','if(level==null)continue;\n            migrateCore(level,a);\n            // Dormant')
s=s.replace('case OPENING -> {\n                    if(a.ticks%20==0)', 'case OPENING -> {\n                    KunSummonPortal.open(level,a,a.ticks);\n                    if(a.ticks%20==0)')
s=s.replace('case ACTIVE -> {\n', 'case ACTIVE -> {\n                    KunSummonPortal.afterSpawn(level,a,a.ticks++);\n')
s=s.replace('case SUSPENDED -> {\n','case SUSPENDED -> {\n                    KunSummonPortal.remove(level,a);\n')
s=s.replace('private static void reset(ServerLevel level,KunArenaRecord a) {\n','private static void reset(ServerLevel level,KunArenaRecord a) {\n        KunSummonPortal.remove(level,a);\n')
assert 'KunSummonPortal.open' in s and 'migrateCore(level,a);' in s
write(p,s)
write(J/'arena/KunSummonPortal.java',r'''package com.adventure_long.arena;

import java.util.Locale;
import net.minecraft.server.level.ServerLevel;

/** One native block display; native interpolation opens a slit into a textured plane.
 * Summon provenance stays in SavedData; the visual model has no collision or AI.
 */
public final class KunSummonPortal {
    private KunSummonPortal() {}
    private static String tag(KunArenaRecord a) {return "al_kun_gate_"+a.id.toString().replace("-","");}
    private static String selector(KunArenaRecord a) {return "@e[type=minecraft:block_display,tag="+tag(a)+"]";}
    private static void command(ServerLevel level,String cmd) {
        level.getServer().getCommands().performPrefixedCommand(
            level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),cmd);
    }
    private static String transform(KunArenaRecord a,double width) {
        double angle=switch(a.rotation) {
            case CLOCKWISE_90 -> -Math.PI/2;
            case CLOCKWISE_180 -> Math.PI;
            case COUNTERCLOCKWISE_90 -> Math.PI/2;
            default -> 0;
        };
        double x=-width/2,z=-0.5,tx=x*Math.cos(angle)+z*Math.sin(angle),tz=-x*Math.sin(angle)+z*Math.cos(angle);
        return String.format(Locale.ROOT,
            "{translation:[%.5ff,0.0f,%.5ff],left_rotation:[0.0f,%.5ff,0.0f,%.5ff],scale:[%.5ff,6.5f,1.0f],right_rotation:[0.0f,0.0f,0.0f,1.0f]}",
            tx,tz,Math.sin(angle/2),Math.cos(angle/2),width);
    }
    private static void frame(ServerLevel level,KunArenaRecord a,double width) {
        String selector=selector(a);
        String position=String.format(Locale.ROOT,"%.3f %.3f %.3f",a.center.getX()+0.5,a.center.getY()+1.0,a.center.getZ()+0.5);
        command(level,"execute unless entity "+selector+" run summon minecraft:block_display "+position+
            " {Tags:[\""+tag(a)+"\"],block_state:{Name:\"adventure_long:kun_door\"},brightness:{block:15,sky:15},view_range:1.0f,shadow_radius:0.0f,interpolation_duration:4,transformation:"+transform(a,width)+"}");
        command(level,"execute as "+selector+" run data merge entity @s {start_interpolation:0,interpolation_duration:4,transformation:"+transform(a,width)+"}");
    }
    public static void open(ServerLevel level,KunArenaRecord a,int tick) {
        if(tick%4!=0)return;
        double t=Math.clamp((tick-16)/40.0,0.0,1.0);
        frame(level,a,0.055+5.145*t*t*(3-2*t));
    }
    public static void afterSpawn(ServerLevel level,KunArenaRecord a,int tick) {
        if(tick<16) {
            if(tick%4==0)frame(level,a,5.2);
        } else if(tick<32) {
            if(tick%4==0)frame(level,a,Math.max(0.055,5.2*(32-tick)/16.0));
        } else if(tick==32)remove(level,a);
    }
    public static void remove(ServerLevel level,KunArenaRecord a) {
        command(level,"kill "+selector(a));
    }
}
''')
A=R/'src/main/resources/assets/adventure_long'
def js(p,obj):write(p,json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
js(A/'blockstates/kun_stone.json',{'variants':{'':{'model':'adventure_long:block/kun_stone'}}})
js(A/'models/block/kun_stone.json',{'parent':'minecraft:block/cube_bottom_top','textures':{
 'side':'minecraft:block/dirt','bottom':'minecraft:block/dirt','top':'adventure_long:block/kun_stone_top'}})
js(A/'models/item/kun_stone.json',{'parent':'adventure_long:block/kun_stone'})
js(A/'items/kun_stone.json',{'model':{'type':'minecraft:model','model':'adventure_long:item/kun_stone'}})
js(A/'blockstates/kun_door.json',{'variants':{'':{'model':'adventure_long:block/kun_door'}}})
js(A/'models/block/kun_door.json',{'textures':{'particle':'adventure_long:block/kun_door','gate':'adventure_long:block/kun_door'},
 'elements':[{'from':[0,0,7.9],'to':[16,16,8.1],'shade':False,'faces':{
  'north':{'texture':'#gate','uv':[0,0,16,16]},'south':{'texture':'#gate','uv':[0,0,16,16]},
  'west':{'texture':'#gate','uv':[0,0,0.5,16]},'east':{'texture':'#gate','uv':[15.5,0,16,16]}}}]})
texture=A/'textures/block';texture.mkdir(parents=True,exist_ok=True)
dirt=None
for jar in (R.parent/'.gradle-local/caches/fabric-loom/26.2').glob('*.jar'):
 try:
  with zipfile.ZipFile(jar) as z:
   name='assets/minecraft/textures/block/dirt.png'
   if name in z.namelist():
    import io
    dirt=Image.open(io.BytesIO(z.read(name))).convert('RGB').resize((32,32),Image.Resampling.NEAREST)
    break
 except (OSError,zipfile.BadZipFile):pass
if dirt is None:
 rng=random.Random(64728);dirt=Image.new('RGB',(32,32))
 for y in range(32):
  for x in range(32):
   n=rng.randrange(-18,19);dirt.putpixel((x,y),(132+n,95+n,63+n))
draw=ImageDraw.Draw(dirt)
for y in (5,14,23):
 for x1,x2 in ((4,13),(18,27)):draw.rectangle((x1,y,x2,y+3),fill=(40,30,20))
dirt.save(texture/'kun_stone_top.png')
W,H,F=64,96,24
sheet=Image.new('RGB',(W,H*F))
for f in range(F):
 im=Image.new('RGB',(W,H));pix=im.load();phase=f*math.tau/F
 for y in range(H):
  for x in range(W):
   xx=(x-31.5)/27;yy=(y-48)/40;r=(xx*xx+yy*yy)**.5;ang=math.atan2(yy,xx)
   wave=(math.sin(r*17-ang*2-phase)+1)/2;core=max(0,1-r*2.8)
   pix[x,y]=(int(160+90*wave),int(20+115*wave+35*core),int(3+12*wave))
 dr=ImageDraw.Draw(im)
 dr.rectangle((0,0,63,95),outline='#75ee45',width=2)
 dr.rectangle((2,2,61,93),outline='#173f22',width=4)
 dr.rectangle((6,7,57,89),outline='#73d64d',width=1)
 for x in (4,59):dr.line((x,6,x+(-2 if x<32 else 2),1),fill='#b2f15b',width=2)
 for yy in (3,91):dr.line((11,yy,52,yy),fill='#4da43e',width=1)
 for yy in (2,4,6):
  dr.line((27,yy,30,yy),fill='#a2d963');dr.line((33,yy,36,yy),fill='#a2d963')
 sheet.paste(im,(0,f*H))
sheet.save(texture/'kun_door.png')
js(texture/'kun_door.png.mcmeta',{'animation':{'frametime':2,'width':W,'height':H,'interpolate':True}})
for lang,title in [('zh_cn','坤之石'),('en_us','Kun Stone')]:
 p=A/f'lang/{lang}.json';obj=json.loads(read(p));obj['block.adventure_long.kun_stone']=title
 obj['block.adventure_long.kun_door']='坤门幻象' if lang=='zh_cn' else 'Kun Portal';js(p,obj)
D=R/'src/main/resources/data'
js(D/'adventure_long/loot_table/blocks/kun_stone.json',{'type':'minecraft:block','pools':[{
 'rolls':1,'entries':[{'type':'minecraft:item','name':'adventure_long:kun_stone'}],
 'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
p=D/'minecraft/tags/block/mineable/shovel.json';obj=json.loads(read(p)) if p.exists() else {'replace':False,'values':[]}
if 'adventure_long:kun_stone' not in obj['values']:obj['values'].append('adventure_long:kun_stone')
js(p,obj)
p=R/'tools/build_kun_palace_templates.py'
replace(p,"'minecraft:'+name","name if ':' in name else 'minecraft:'+name")
replace(p,"put(1,0,0,0,'lodestone')","put(1,0,0,0,'adventure_long:kun_stone')")
p=R/'src/gametest/java/com/adventure_long/KunArenaTests.java';s=read(p).replace('Blocks.LODESTONE','KunSummoningBlocks.KUN_STONE')
needle='        t.runAtTickTime(100,()->{\n            var a=record(t,center);t.assertTrue(a.phase==KunArenaRecord.Phase.ACTIVE'
insert='''        t.runAtTickTime(15,()->{
            var a=record(t,center);
            t.assertTrue(!level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class,KunArenaManager.bounds(a)).isEmpty(),"Opening portal display was not created");
        });
'''
assert needle in s;s=s.replace(needle,insert+needle,1)
needle='            t.assertTrue(a.bossUuid==null,"Boss UUID was not cleared after confirmed death");'
assert needle in s;s=s.replace(needle,needle+'''
            t.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class,KunArenaManager.bounds(a)).isEmpty(),"Portal display leaked after battle");
''',1)
needle='            t.assertTrue(KunArenaManager.activate(level,center,player),"First activation failed");'
assert needle in s;s=s.replace(needle,'''            level.setBlock(center,Blocks.LODESTONE.defaultBlockState(),3);
            record(t,center).kunStoneMigrated=false;
'''+needle,1);write(p,s)
for path in [R/'README.md',R/'docs/KUN_PALACE.md']:
 s=read(path).replace('磁石','坤之石')
 s=s.replace('约 4 秒开场后召唤地魁','先出现发光竖线，再向两侧展开为橙红色旋涡门面；约 4 秒后召唤地魁')
 write(path,s)
p=R/'docs/KUN_PALACE.md'
write(p,read(p)+'''
## 坤之石与开门动画

专属注册方块 ID：adventure_long:kun_stone。侧面和底面为原版泥土，顶面为泥土底色上的三组断线坤卦（☷），不写汉字。创造栏有对应方块物品，可使用 give 命令；任意放下的石头不会绕过地宫登记生成 Boss。

旧地宫中心磁石在相关区块加载后迁移为坤之石，旧存档待恢复的磁石日志也同步迁移。石头点击后消失，冷却结束并满足再次召唤条件才恢复。

门先出现为竖直细线，平滑向两侧展宽，形成绿色边框与橙红色循环旋涡门面；地魁出生时短暂保留，然后合拢消失。使用单个原生 block_display 和动画纹理，门面没有碰撞，不承担召唤控制。无需新增前置；客户端观感尚未人工验收。
''')
print('Implemented Kun Stone, legacy migration, portal display animation and regression checks.')

