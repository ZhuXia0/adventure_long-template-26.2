
package com.adventure_long;

import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

public final class HandAbilities {
	private HandAbilities() { }

	enum Held {
		OX(new OxAbility(), () -> TalismanItems.OX_TALISMAN, () -> TalismanConfig.ox.enabled()),
		RABBIT(new RabbitAbility(), () -> TalismanItems.RABBIT_TALISMAN, () -> TalismanConfig.rabbit.enabled()),
		SNAKE(new SnakeAbility(), () -> TalismanItems.SNAKE_TALISMAN, () -> TalismanConfig.snake.enabled()),
		ROOSTER(new RoosterAbility(), () -> TalismanItems.ROOSTER_TALISMAN, () -> TalismanConfig.rooster.enabled()),
		HORSE(new HorseAbility(), () -> TalismanItems.HORSE_TALISMAN, () -> true),
		DOG(new DogAbility(), () -> TalismanItems.DOG_TALISMAN, () -> true),
		GOAT(new GoatAbility(), () -> TalismanItems.GOAT_TALISMAN, () -> true),
		MONKEY(new MonkeyAbility(), () -> TalismanItems.MONKEY_TALISMAN, () -> true);

		final TalismanAbility ability;
		final Supplier<Item> item;
		final BooleanSupplier enabled;
		Held(TalismanAbility ability, Supplier<Item> item, BooleanSupplier enabled) {
			this.ability = ability;
			this.item = item;
			this.enabled = enabled;
		}
		boolean heldBy(Player player) {
			return player.isAlive() && !player.isSpectator() && enabled.getAsBoolean()
				&& (player.getMainHandItem().is(item.get()) || player.getOffhandItem().is(item.get())
					|| this == ROOSTER && (LudwigShieldItem.holdsRooster(player.getMainHandItem())
						|| LudwigShieldItem.holdsRooster(player.getOffhandItem())));
		}
	}

	private record Hands(ServerLevel level, EnumSet<Held> held) { }
	private static final Map<ServerPlayer, Hands> HANDS = new IdentityHashMap<>();

	static TalismanAbility active(String id) {
		return switch (id) {
			case "ox_talisman" -> Held.OX.ability;
			case "rabbit_talisman" -> Held.RABBIT.ability;
			case "rooster_talisman" -> Held.ROOSTER.ability;
			case "goat_talisman" -> Held.GOAT.ability;
			case "monkey_talisman" -> Held.MONKEY.ability;
			default -> null;
		};
	}

	static void reconcile(ServerPlayer player) {
		Hands previous = HANDS.get(player);
		if (previous != null && previous.level != player.level()) {
			clear(player, false);
			previous = null;
		}
		EnumSet<Held> current = EnumSet.noneOf(Held.class);
		for (Held type : Held.values()) if (type.heldBy(player)) current.add(type);
		EnumSet<Held> old = previous == null ? EnumSet.noneOf(Held.class) : previous.held;
		if (current.isEmpty()) HANDS.remove(player);
		else HANDS.put(player, new Hands(player.level(), current));
		for (Held type : old) if (!current.contains(type)) guard(type, () -> type.ability.onLose(player));
		for (Held type : current) if (!old.contains(type)) guard(type, () -> type.ability.onGain(player));
	}

	private static void clear(ServerPlayer player, boolean leaving) {
		Hands old = HANDS.remove(player);
		if (old != null) for (Held type : old.held) guard(type, () -> type.ability.onLose(player));
		guard(Held.RABBIT, () -> RabbitAbility.clear(player, leaving));
		guard(Held.OX, () -> OxAbility.clear(player, leaving));
		guard(Held.ROOSTER, () -> RoosterAbility.clear(player, leaving));
		guard(Held.MONKEY, () -> MonkeyAbility.clear(player));
	}

	public static void beforeDimensionChange(ServerPlayer player) { clear(player, false); }
	public static void afterModeChange(ServerPlayer player) {
		reconcile(player);
		guard(Held.ROOSTER, () -> RoosterAbility.reconcileFlight(player));
	}

	static void guard(Held type, Runnable work) {
		try { work.run(); }
		catch (Exception exception) { Adventure_long.LOGGER.error("Talisman {} event failed", type, exception); }
	}

	static void message(ServerPlayer player, String key) {
		player.sendSystemMessage(Component.translatable("message.adventure_long." + key), true);
	}

	static void register() {
		ServerTickEvents.START_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				reconcile(player);
				guard(Held.OX, () -> OxAbility.tick(player));
				guard(Held.RABBIT, () -> RabbitAbility.tick(player));
				guard(Held.SNAKE, () -> SnakeAbility.tick(player));
				guard(Held.ROOSTER, () -> RoosterAbility.tick(player));
				guard(Held.HORSE, () -> HorseAbility.tick(player));
				guard(Held.GOAT, () -> GoatAbility.tick(player));
				guard(Held.MONKEY, () -> MonkeyAbility.tick(player));
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> clear(player, true));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) clear(player, true);
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer player && taken > 0 && !blocked) {
				guard(Held.SNAKE, () -> SnakeAbility.damage(player, source));
				guard(Held.GOAT, () -> GoatAbility.stop(player));
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
			!(entity instanceof ServerPlayer player)
				|| (!RabbitAbility.protects(player, source) && !RoosterAbility.protects(player, source) && !MonkeyAbility.fireproof(player, source)));
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			guard(Held.OX, () -> OxAbility.unload(entity));
			guard(Held.ROOSTER, () -> RoosterAbility.unload(entity));
		});
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (player.isSpectator()) return InteractionResult.PASS;
			if (target instanceof ItemFrame) return InteractionResult.PASS;
			if (player.isShiftKeyDown() && LudwigShieldItem.holdsRooster(player.getItemInHand(hand)))
				return LudwigShieldItem.ITEM.use(level, player, hand);
			if (player.getItemInHand(hand).is(TalismanItems.PIG_TALISMAN))
				return TalismanItems.PIG_TALISMAN.use(level, player, hand);
			String id = player.getItemInHand(hand).is(TalismanItems.OX_TALISMAN) ? "ox_talisman"
				: player.getItemInHand(hand).is(TalismanItems.ROOSTER_TALISMAN) ? "rooster_talisman" : null;
			if (id == null) return InteractionResult.PASS;
			if (level.isClientSide()) return InteractionResult.SUCCESS;
			if (id.equals("ox_talisman") && player instanceof ServerPlayer serverPlayer)
				return OxAbility.lift(serverPlayer, hit);
			return player instanceof ServerPlayer serverPlayer
				? TalismanAbilities.use(id, new TalismanAbility.Context(serverPlayer, hand, null))
				: InteractionResult.PASS;
		});
	}
}
