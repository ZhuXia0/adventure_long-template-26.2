from pathlib import Path
import re
R=Path.cwd()
p=R/'src/main/java/com/adventure_long/PankuMechanismBlock.java';s=p.read_text(encoding='utf-8')
api=(R/'build/panku-model-api.txt').read_text(encoding='utf-8')
# Type constructor signatures are probed separately; unsupported direct construction is handled by reflection-free current builder below.
log=(R/'build/panku-check.log').read_text(encoding='utf-8')
if 'BlockEntityType' in log and ('private' in log or '访问' in log or '推断' in log or 'cannot infer' in log):
 s=s.replace('new BlockEntityType<>(PankuMechanismEntity::new,Set.of(BLOCK))',
  'net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(PankuMechanismEntity::new,BLOCK).build()')
p.write_text(s,encoding='utf-8')
p=R/'src/client/java/com/adventure_long/client/PankuMechanismRenderer.java';s=p.read_text(encoding='utf-8')
# Interfaces are machine extracted from the same runtime jar that compiles the mod.
signatures=[x.strip() for x in api.splitlines() if 'extractRenderState(' in x or 'void submit(' in x or 'submitModelPart(' in x]
for line in signatures:
 if 'extractRenderState(T, S, float, net.minecraft.world.phys.Vec3,' in line:
  tail=line.split('Vec3, ',1)[1].split(')')[0]
  s=re.sub(r'net\.minecraft\.client\.renderer\.feature\.ModelFeatureRenderer\.CrumblingOverlay overlay',tail.replace('$','.')+' overlay',s)
 if 'submitModelPart(' in line and 'java.util.function' not in line:
  pass
p.write_text(s,encoding='utf-8')
print('\n'.join(signatures[:10]))

