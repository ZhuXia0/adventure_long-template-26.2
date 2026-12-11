package com.adventure_long;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class BossRules {
    private static final TagKey<EntityType<?>> DEMONS =
            TagKey.create(Registries.ENTITY_TYPE, Adventure_long.id("demons"));
    private static final TagKey<EntityType<?>> BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("c", "bosses"));

    private BossRules() { }

    public static boolean isBoss(LivingEntity entity) {
        var type = entity.getType().builtInRegistryHolder();
        return type.is(DEMONS) || type.is(BOSSES)
                || entity.getType() == EntityTypes.ENDER_DRAGON || entity.getType() == EntityTypes.WITHER;
    }

    public static float scaleDamage(LivingEntity victim, DamageSource source, float damage) {
        var attacker = source.getEntity();
        if (!(victim instanceof Player) && !isBoss(victim) && attacker != victim
                && attacker != null && attacker.getType().builtInRegistryHolder().is(DEMONS)) {
            return damage * 3;
        }
        return damage;
    }
}
