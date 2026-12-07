package com.adventure_long;

import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;

public final class ShadowNinjaContent {
    public static final EntityType<ShadowNinjaEntity> NINJA=Registry.register(BuiltInRegistries.ENTITY_TYPE,Adventure_long.id("shadow_ninja"),
        EntityType.Builder.of(ShadowNinjaEntity::new,MobCategory.MONSTER).sized(.6f,1.95f).eyeHeight(1.74f).clientTrackingRange(8)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,Adventure_long.id("shadow_ninja"))));
    public static final EntityType<ShurikenEntity> SHURIKEN_ENTITY=Registry.register(BuiltInRegistries.ENTITY_TYPE,Adventure_long.id("shadow_shuriken"),
        EntityType.Builder.<ShurikenEntity>of(ShurikenEntity::new,MobCategory.MISC).sized(.25f,.25f).clientTrackingRange(4).updateInterval(1)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,Adventure_long.id("shadow_shuriken"))));
    public static final Item SHURIKEN=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("shadow_shuriken"),
        new ShurikenItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("shadow_shuriken")))));
    public static final Item SPAWN_EGG=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("shadow_ninja_spawn_egg"),
        new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("shadow_ninja_spawn_egg")))){
            @Override public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx){
                if(!(ctx.getLevel() instanceof net.minecraft.server.level.ServerLevel level))return net.minecraft.world.InteractionResult.SUCCESS;
                var mob=NINJA.create(level,EntitySpawnReason.SPAWN_ITEM_USE);if(mob==null)return net.minecraft.world.InteractionResult.FAIL;
                var p=ctx.getClickedPos().relative(ctx.getClickedFace());mob.setPos(p.getX()+.5,p.getY(),p.getZ()+.5);
                if(!level.noCollision(mob)||!level.addFreshEntity(mob))return net.minecraft.world.InteractionResult.FAIL;
                if(ctx.getPlayer()!=null&&!ctx.getPlayer().isCreative())ctx.getItemInHand().shrink(1);
                return net.minecraft.world.InteractionResult.SUCCESS;
            }
        });
    public static void register(){
        ShadowNinjaSounds.register();
        FabricDefaultAttributeRegistry.register(NINJA,ShadowNinjaEntity.attributes());
        com.adventure_long.mixin.SpawnPlacementsInvoker.adventureLong$register(NINJA,SpawnPlacementTypes.ON_GROUND,
            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules);
        // Vanilla overworld endermen have weight10, group1..4; copy that same spawn-table entry.
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(),MobCategory.MONSTER,NINJA,10,1,4);
    }
    private ShadowNinjaContent(){}
}
