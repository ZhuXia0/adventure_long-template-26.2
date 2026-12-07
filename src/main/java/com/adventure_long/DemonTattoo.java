package com.adventure_long;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

/** Preserves the actual leggings stack and maintains three owned, loot-free guards. */
public final class DemonTattoo {
    public static final DataComponentType<Boolean> APPLIED=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Adventure_long.id("demon_tattoo"),
        DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    private static final AttachmentType<Boolean> ACTIVE=AttachmentRegistry.createPersistent(Adventure_long.id("tattoo_guard_active"),Codec.BOOL);
    public static final Item ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("demon_tattoo"),
        new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("demon_tattoo")))));
    public static boolean leggings(ItemStack stack){var e=stack.get(DataComponents.EQUIPPABLE);return e!=null&&e.slot()==EquipmentSlot.LEGS;}
    public static boolean wearing(net.minecraft.world.entity.player.Player player){return player.getItemBySlot(EquipmentSlot.LEGS).getOrDefault(APPLIED,false);}
    public static ItemStack apply(ItemStack leggings){
        var result=leggings.copyWithCount(1);result.set(APPLIED,true);
        var lore=result.getOrDefault(DataComponents.LORE,net.minecraft.world.item.component.ItemLore.EMPTY);
        var lines=new java.util.ArrayList<Component>(lore.lines());lines.add(Component.translatable("tooltip.adventure_long.tattoo_leggings"));
        result.set(DataComponents.LORE,new net.minecraft.world.item.component.ItemLore(lines));return result;
    }
    public static void register(){
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity,source,base,taken,blocked)->{
            if(entity instanceof ServerPlayer player&&player.isAlive()&&taken>0&&!blocked&&wearing(player)
                &&source.getEntity() instanceof LivingEntity attacker&&attacker!=player
                &&!(attacker instanceof ShadowNinjaEntity guard&&player.getUUID().equals(guard.guardOwner()))){
                attacked(player,attacker);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server->{if(server.getTickCount()%10==0)reconcile(server);});
    }
    static void attacked(ServerPlayer player,LivingEntity attacker){
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER,100,0));
        player.setAttached(ACTIVE,true);reconcile(player.level().getServer());
        for(var mob:player.level().getEntitiesOfClass(ShadowNinjaEntity.class,player.getBoundingBox().inflate(64),
            g->player.getUUID().equals(g.guardOwner())))if(attacker!=mob&&mob.canAttack(attacker))mob.setTarget(attacker);
    }
    static void reconcile(net.minecraft.server.MinecraftServer server){
        var guards=new java.util.HashMap<java.util.UUID,java.util.Map<Integer,ShadowNinjaEntity>>();
        for(var level:server.getAllLevels())for(var entity:level.getAllEntities())if(entity instanceof ShadowNinjaEntity guard&&guard.guardOwner()!=null){
            var owner=owner(level,guard.guardOwner());
            if(owner==null){guard.discard();continue;}
            if(!owner.isAlive()||owner.isSpectator()||!wearing(owner)||owner.level()!=level){guard.discard();continue;}
            if(!guard.isAlive())continue;
            var slots=guards.computeIfAbsent(owner.getUUID(),k->new java.util.HashMap<>());
            if(slots.putIfAbsent(guard.guardSlot(),guard)!=null)guard.discard();
        }
        var players=new java.util.LinkedHashSet<ServerPlayer>(server.getPlayerList().getPlayers());
        for(var level:server.getAllLevels())players.addAll(level.players());
        for(var player:players){
            if(!wearing(player)||!player.isAlive()||player.isSpectator()){player.removeAttached(ACTIVE);continue;}
            if(!Boolean.TRUE.equals(player.getAttached(ACTIVE)))continue;
            var slots=guards.computeIfAbsent(player.getUUID(),k->new java.util.HashMap<>());
            for(int slot=0;slot<3;slot++)if(!slots.containsKey(slot)){
                var guard=spawnGuard(player,slot);if(guard!=null)slots.put(slot,guard);
            }
        }
    }
    static ServerPlayer owner(ServerLevel level,java.util.UUID id){
        var player=level.getServer().getPlayerList().getPlayer(id);
        if(player!=null)return player;
        return level.getPlayerByUUID(id) instanceof ServerPlayer p?p:null;
    }
    static ShadowNinjaEntity spawnGuard(ServerPlayer player,int slot){
        var level=player.level();Vec3 f=player.getLookAngle().multiply(1,0,1).normalize();if(f.lengthSqr()<.1)f=new Vec3(0,0,1);
        Vec3 left=new Vec3(f.z,0,-f.x);Vec3 desired=player.position().add((slot==0?f:slot==1?left:left.scale(-1)).scale(2));
        var guard=ShadowNinjaContent.NINJA.create(level,EntitySpawnReason.TRIGGERED);if(guard==null)return null;
        for(int radius=0;radius<=3;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++)for(int dy=2;dy>=-3;dy--){
            if(radius>0&&Math.max(Math.abs(dx),Math.abs(dz))!=radius)continue;
            var feet=net.minecraft.core.BlockPos.containing(desired).offset(dx,dy,dz);
            if(!level.hasChunkAt(feet)||!level.getBlockState(feet.below()).isSolid()||!level.getFluidState(feet).isEmpty())continue;
            Vec3 p=Vec3.atBottomCenterOf(feet);
            if(!level.noCollision(guard,guard.getDimensions(guard.getPose()).makeBoundingBox(p.x,p.y,p.z)))continue;
            guard.setPos(p);guard.setGuard(player.getUUID(),slot);guard.setYRot(player.getYRot());
            if(level.addFreshEntity(guard)){guard.emerge(level);return guard;}
        }
        return null;
    }
    private DemonTattoo(){}
}
