package com.adventure_long;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class ShieldComponents {
	private ShieldComponents() { }
	public static final DataComponentType<ItemStack> BOUND_TALISMAN = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE, Adventure_long.id("bound_talisman"),
		DataComponentType.<ItemStack>builder().persistent(ItemStack.CODEC)
			.networkSynchronized(ItemStack.STREAM_CODEC).build());
	public static void register() { }
}
