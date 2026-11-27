package com.adventure_long;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

public final class TalismanAbilities {
	private TalismanAbilities() { }
	private static final Map<String, TalismanAbility> ACTIVE = Map.of(
		"pig_talisman", new PigAbility(), "dragon_talisman", new DragonAbility(), "rat_talisman", new RatAbility());
	private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();

	public static boolean hasActive(String id) { return ACTIVE.containsKey(id) || HandAbilities.active(id) != null; }

	public static InteractionResult use(String id, TalismanAbility.Context context) {
		TalismanAbility ability = ACTIVE.get(id);
		boolean usesHandLifecycle = ability == null;
		if (usesHandLifecycle) ability = HandAbilities.active(id);
		ServerPlayer player = context.player();
		if (GoatAbility.active(player)) return InteractionResult.PASS;
		var talisman = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Adventure_long.id(id));
		if (ability == null || player.level().isClientSide() || !TalismanContext.available(player, talisman)) return InteractionResult.PASS;
		if (usesHandLifecycle) {
			try {
				HandAbilities.reconcile(player);
				return ability.onUse(context);
			} catch (Exception exception) {
				Adventure_long.LOGGER.error("Talisman ability {} failed", id, exception);
				return InteractionResult.FAIL;
			}
		}
		// The Pig Talisman fires for as long as use is held; it has no ability or item cooldown.
		if (id.equals("pig_talisman")) {
			try { return ability.onUse(context); }
			catch (Exception exception) {
				Adventure_long.LOGGER.error("Talisman ability {} failed", id, exception);
				return InteractionResult.FAIL;
			}
		}
		long now = player.level().getGameTime();
		int cooldown = switch (id) {
			case "dragon_talisman" -> TalismanConfig.dragon.cooldownTicks();
			default -> TalismanConfig.rat.cooldownTicks();
		};
		Map<String, Long> byItem = COOLDOWNS.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>());
		if (now < byItem.getOrDefault(id, 0L)) {
			player.sendSystemMessage(Component.translatable("message.adventure_long.cooldown"), true);
			return InteractionResult.SUCCESS_SERVER;
		}
		InteractionResult result;
		try { result = ability.onUse(context); }
		catch (Exception exception) {
			Adventure_long.LOGGER.error("Talisman ability {} failed", id, exception);
			return InteractionResult.FAIL;
		}
		if (result.consumesAction()) {
			byItem.put(id, now + cooldown);
			player.getCooldowns().addCooldown(TalismanContext.cooldownStack(player, talisman, context.hand()), cooldown);
		}
		return result;
	}
}
