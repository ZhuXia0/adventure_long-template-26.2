package com.adventure_long;

import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/** Passive traits only; the player's attributes and combat actions stay their own. */
public final class MonkeyTraits {
	private MonkeyTraits() { }

	public static boolean breathesUnderwater(EntityType<?> type) {
		return type != null && type.builtInRegistryHolder().is(EntityTypeTags.CAN_BREATHE_UNDER_WATER);
	}

	public static boolean burnsInSun(EntityType<?> type) {
		return type != null && type.builtInRegistryHolder().is(EntityTypeTags.BURN_IN_DAYLIGHT);
	}

	public static boolean sensitiveToWater(EntityType<?> type) {
		return type == EntityTypes.BLAZE || type == EntityTypes.ENDERMAN || type == EntityTypes.STRIDER
			|| type == EntityTypes.SNOW_GOLEM;
	}

	public static boolean swimsFast(EntityType<?> type) { return type == EntityTypes.DOLPHIN; }

	public static boolean immuneToFalling(EntityType<?> type) {
		return type != null && type.builtInRegistryHolder().is(EntityTypeTags.FALL_DAMAGE_IMMUNE);
	}

	public static boolean immuneToFreezing(EntityType<?> type) {
		return type != null && type.builtInRegistryHolder().is(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES);
	}

	public static boolean climbsWalls(EntityType<?> type) {
		return type == EntityTypes.SPIDER || type == EntityTypes.CAVE_SPIDER;
	}

	public static boolean walksOnLava(EntityType<?> type) { return type == EntityTypes.STRIDER; }
}
