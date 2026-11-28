package com.adventure_long;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

/** A real removable status effect; attribute modifiers expire with the effect. */
public final class ConfusionEffect extends MobEffect {
    public static final TagKey<EntityType<?>> IMMUNE=TagKey.create(Registries.ENTITY_TYPE,Adventure_long.id("immune_to_confusion"));
    private static final TagKey<EntityType<?>> BOSSES=TagKey.create(Registries.ENTITY_TYPE,Identifier.fromNamespaceAndPath("c","bosses"));
    public static final Holder<MobEffect> TYPE=Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
        Adventure_long.id("confusion"),new ConfusionEffect());

    private ConfusionEffect(){
        super(MobEffectCategory.HARMFUL,0x71519d);
        addAttributeModifier(Attributes.ATTACK_DAMAGE,Adventure_long.id("confusion_attack"),0.5,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.MOVEMENT_SPEED,Adventure_long.id("confusion_speed"),0.3,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
    public static boolean isBoss(LivingEntity entity){return entity.getType().builtInRegistryHolder().is(IMMUNE)||entity.getType().builtInRegistryHolder().is(BOSSES);}
    public static boolean active(LivingEntity entity){return entity.hasEffect(TYPE)&&!isBoss(entity)&&!(entity instanceof Player);}
    public static void register(){
        // Includes confused creeper blasts and ranged projectiles: players must
        // not be collateral targets of the induced fighting either.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity,source,amount)->
            !(entity instanceof Player&&source.getEntity() instanceof LivingEntity attacker&&active(attacker)));
    }

    public static LivingEntity enforceTarget(Mob mob){
        LivingEntity target=mob.getTarget();
        if(!validTarget(mob,target))target=null;
        if(target==null){
            double nearest=24*24;
            for(LivingEntity candidate:mob.level().getEntitiesOfClass(LivingEntity.class,mob.getBoundingBox().inflate(24),
                e->validTarget(mob,e))){
                double distance=mob.distanceToSqr(candidate);
                if(distance<nearest&&mob.hasLineOfSight(candidate)){target=candidate;nearest=distance;}
            }
        }
        if(mob.getTarget()!=target)mob.setTarget(target);
        if(mob.getLastHurtByMob() instanceof Player)mob.setLastHurtByMob(null);
        var brain=mob.getBrain();
        if(brain.checkMemory(MemoryModuleType.ATTACK_TARGET,MemoryStatus.REGISTERED))
            brain.setMemory(MemoryModuleType.ATTACK_TARGET,java.util.Optional.ofNullable(target));
        if(target!=null&&mob.getNavigation().isDone())mob.getNavigation().moveTo(target,1.1);
        return target;
    }
    private static boolean validTarget(Mob source,LivingEntity target){
        return target!=null&&target!=source&&target.isAlive()&&target.level()==source.level()
            &&!(target instanceof Player)&&!target.isSpectator()&&source.canAttack(target)
            &&source.distanceToSqr(target)<=24*24;
    }
    public static void releaseTarget(Mob mob,LivingEntity forced){
        if(mob.getTarget()==forced){mob.setTarget(null);mob.getNavigation().stop();}
        if(forced!=null&&mob.getBrain().isMemoryValue(MemoryModuleType.ATTACK_TARGET,forced))
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }
}
