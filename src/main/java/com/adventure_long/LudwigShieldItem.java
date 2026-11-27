package com.adventure_long;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class LudwigShieldItem extends ShieldItem {
	public static final int DURABILITY = 1000;
	public static final Item REPAIR_MATERIAL = Items.GOLD_INGOT;
	public static final Set<Item> ALLOWED_TALISMANS = Set.of(TalismanItems.ROOSTER_TALISMAN);
	private static final Identifier ID = Adventure_long.id("ludwig_golden_shield");
	public static final LudwigShieldItem ITEM = Registry.register(BuiltInRegistries.ITEM, ID,
		new LudwigShieldItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ID))
			.durability(DURABILITY).enchantable(1).repairable(REPAIR_MATERIAL)
			.equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.OFFHAND)
			// Copying Items.SHIELD.components() here would read a holder that is not bound yet
			// (item components are only bound after every initializer ran), which crashed the
			// server resource reload and left world creation hanging. Rebuild the vanilla numbers
			// instead, taking the damage-type tag from the initializer's lookup provider.
			.delayedComponent(DataComponents.BLOCKS_ATTACKS, provider -> new BlocksAttacks(
				0.25F, 1.0F,
				List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
				new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
				Optional.of(provider.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
				Optional.of(SoundEvents.SHIELD_BLOCK),
				Optional.of(SoundEvents.SHIELD_BREAK)))
			.component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)));

	private LudwigShieldItem(Properties properties) { super(properties); }
	public static void register() { }

	public static boolean holdsRooster(ItemStack stack) {
		return stack.is(ITEM) && stack.get(ShieldComponents.BOUND_TALISMAN) instanceof ItemStack bound
			&& bound.is(TalismanItems.ROOSTER_TALISMAN) && bound.getCount() == 1;
	}

	@Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
		Consumer<Component> output, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, output, flag);
		ItemStack bound = stack.get(ShieldComponents.BOUND_TALISMAN);
		output.accept(bound == null || bound.isEmpty()
			? Component.translatable("tooltip.adventure_long.shield_unbound")
			: Component.translatable("tooltip.adventure_long.shield_bound", bound.getHoverName()));
	}

	@Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player.isShiftKeyDown() && holdsRooster(player.getItemInHand(hand))) {
			if (level.isClientSide()) return InteractionResult.SUCCESS;
			if (player instanceof ServerPlayer server) {
				boolean shieldDisabled = server.getCooldowns().isOnCooldown(player.getItemInHand(hand));
				var result = HandAbilities.Held.ROOSTER.ability.onUse(new TalismanAbility.Context(server, hand, null));
				if (result.consumesAction()) {
					// RoosterAbility owns its own sixty tick ability timer. Its item cooldown
					// must not disable the shield's normal blocking action.
					if (!shieldDisabled) server.getCooldowns().removeCooldown(
						server.getCooldowns().getCooldownGroup(player.getItemInHand(hand)));
					return result;
				}
			}
		}
		return super.use(level, player, hand);
	}

	/** Moves the component stack out exactly once before the carrier is discarded. */
	public static void release(ItemStack shield, ServerLevel level, Vec3 position) {
		if (!shield.is(ITEM)) return;
		ItemStack bound = shield.remove(ShieldComponents.BOUND_TALISMAN);
		if (bound == null || bound.isEmpty()) return;
		level.addFreshEntity(new ItemEntity(level, position.x, position.y + 0.15, position.z, bound));
	}

	@Override public void onDestroyed(ItemEntity entity) {
		if (entity.level() instanceof ServerLevel server) release(entity.getItem(), server, entity.position());
		super.onDestroyed(entity);
	}
	// TODO: 后续扩展其他符咒与盾牌组合
}
