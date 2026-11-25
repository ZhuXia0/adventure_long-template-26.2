package com.adventure_long;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public interface TalismanAbility {
	enum Mode { ACTIVE, PASSIVE, PASSIVE_AND_ACTIVE }
	record Context(ServerPlayer player, InteractionHand hand, @Nullable BlockHitResult blockHit) { }
	Mode mode();
	InteractionResult onUse(Context context);
	default void onGain(ServerPlayer player) { }
	default void onLose(ServerPlayer player) { }
}
