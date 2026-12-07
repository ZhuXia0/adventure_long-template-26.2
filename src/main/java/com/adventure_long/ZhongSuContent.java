package com.adventure_long;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ZhongSuContent {
    public static final Block ZHEN_DOOR=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("zhen_door"),
        new Block(BlockBehaviour.Properties.of().noCollision().noOcclusion().strength(-1,3600000).lightLevel(s->15)
            .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id("zhen_door")))));
    public static final EntityType<ZhongSuEntity> ZHONG_SU=Registry.register(BuiltInRegistries.ENTITY_TYPE,Adventure_long.id("zhong_su"),
        EntityType.Builder.of(ZhongSuEntity::new,MobCategory.MONSTER).fireImmune().sized(2.3f,4).eyeHeight(3.5f).clientTrackingRange(16)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,Adventure_long.id("zhong_su"))));
    private static Item material(String name){return Registry.register(BuiltInRegistries.ITEM,Adventure_long.id(name),
        new Item(new Item.Properties().fireResistant().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id(name)))));}
    public static final Item CORE=material("zhong_su_core"),CONDUCTIVE_ARMOR=material("zhong_su_conductive_armor"),ZHEN_SHARD=material("zhen_stone_shard");
    public static void register(){FabricDefaultAttributeRegistry.register(ZHONG_SU,ZhongSuEntity.attributes());ZhongSuSummoning.register();}
    private ZhongSuContent() { }
}
