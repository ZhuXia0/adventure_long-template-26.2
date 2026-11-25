package com.adventure_long;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Vanilla use packets are C2S; every ability is revalidated on the server. */
public final class ActiveTalismanItem extends Item {
	private final String id;
	public ActiveTalismanItem(String id, Properties properties) { super(properties); this.id = id; }

	@Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (id.equals("rat_talisman")) return InteractionResult.PASS;
		if (id.equals("pig_talisman")) {
			if (!player.isAlive() || player.isSpectator()) return InteractionResult.PASS;
			// Vanilla retries ordinary item use while the key is held; the server times each shot.
			if (level.isClientSide()) return InteractionResult.CONSUME;
			if (!TalismanConfig.pig.enabled() || (player instanceof ServerPlayer server && GoatAbility.active(server)))
				return InteractionResult.FAIL;
			return activate(player, hand, null);
		}
		if (level.isClientSide()) return InteractionResult.SUCCESS;
		return activate(player, hand, null);
	}

	@Override public InteractionResult useOn(UseOnContext context) {
		if (!id.equals("rat_talisman")) return InteractionResult.PASS;
		if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;
		return activate(context.getPlayer(), context.getHand(),
			new net.minecraft.world.phys.BlockHitResult(context.getClickLocation(), context.getClickedFace(),
				context.getClickedPos(), false));
	}

	private InteractionResult activate(Player player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
		if (!(player instanceof ServerPlayer serverPlayer) || !player.getItemInHand(hand).is(this)) return InteractionResult.PASS;
		try {
			return TalismanAbilities.use(id, new TalismanAbility.Context(serverPlayer, hand, hit));
		} catch (Exception exception) {
			Adventure_long.LOGGER.error("Talisman ability {} failed", id, exception);
			return InteractionResult.FAIL;
		}
	}
}
