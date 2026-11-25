
package com.adventure_long;

import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class SnakeAbility implements TalismanAbility {
	private static final AttachmentType<Boolean> HIDE = AttachmentRegistry.create(Adventure_long.id("snake_hide_equipment"),
		builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
	private static final Map<ServerPlayer, Integer> BROKEN_UNTIL = new IdentityHashMap<>();
	private static final Map<ServerPlayer, MobEffectInstance> OWNED = new IdentityHashMap<>();

	@Override public Mode mode() { return Mode.PASSIVE; }
	@Override public InteractionResult onUse(Context context) { return InteractionResult.PASS; }
	@Override public void onGain(ServerPlayer player) { conceal(player); }

	@Override public void onLose(ServerPlayer player) {
		BROKEN_UNTIL.remove(player);
		reveal(player);
	}

	public static boolean hidesEquipment(Entity entity) {
		return entity.getAttachedOrElse(HIDE, false);
	}

	public static boolean ownsEffect(ServerPlayer player, MobEffectInstance effect) {
		return effect != null && OWNED.get(player) == effect;
	}

	private static void conceal(ServerPlayer player) {
		if (!player.hasEffect(MobEffects.INVISIBILITY)) {
			var effect = new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, true, false, false);
			if (player.addEffect(effect) && player.getEffect(MobEffects.INVISIBILITY) == effect) OWNED.put(player, effect);
		}
		if (TalismanConfig.snake.hideEquipment() && !hidesEquipment(player)) player.setAttached(HIDE, true);
	}

	private static void reveal(ServerPlayer player) {
		yieldToExternalEffect(player);
		player.removeAttached(HIDE);
	}

	// Let a potion/command install its own effect rather than merge into our infinite one.
	public static void yieldToExternalEffect(ServerPlayer player) {
		var effect = OWNED.remove(player);
		if (effect != null && player.getEffect(MobEffects.INVISIBILITY) == effect) player.removeEffect(MobEffects.INVISIBILITY);
	}

	private static void breakInvisibility(ServerPlayer player) {
		if (!HandAbilities.Held.SNAKE.heldBy(player) || BROKEN_UNTIL.containsKey(player)) return;
		BROKEN_UNTIL.put(player, player.tickCount + TalismanConfig.snake.breakTicks());
		reveal(player);
		var at = player.position();
		AbilityEffects.send(player.level(), AbilityEffects.SNAKE_BREAK, at, at);
		HandAbilities.message(player, "invisibility_broken");
	}

	static void tick(ServerPlayer player) {
		if (!HandAbilities.Held.SNAKE.heldBy(player)) return;
		var until = BROKEN_UNTIL.get(player);
		if (until != null) {
			if (player.tickCount < until) return;
			BROKEN_UNTIL.remove(player);
		}
		var cfg = TalismanConfig.snake;
		if ((cfg.breakOnWater() && player.isInWater())
			|| (cfg.breakOnRain() && (player.level().isRainingAt(player.blockPosition())
				|| player.level().isRainingAt(net.minecraft.core.BlockPos.containing(player.getX(), player.getY() + player.getBbHeight(), player.getZ()))))) {
			breakInvisibility(player);
		} else if (until != null || !player.hasEffect(MobEffects.INVISIBILITY)) conceal(player);
	}

	static void damage(ServerPlayer player, DamageSource source) {
		if (TalismanConfig.snake.breakOnDamage() && (TalismanConfig.pvpEnabled || !(source.getEntity() instanceof Player)))
			breakInvisibility(player);
	}

	public static void splash(ServerPlayer player) {
		HandAbilities.guard(HandAbilities.Held.SNAKE, () -> {
			if (TalismanConfig.snake.breakOnSplashPotion()) breakInvisibility(player);
		});
	}
}
