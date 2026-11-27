package com.adventure_long;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;

/** Persistent, server-authoritative bandolier selection state. */
public final class BandolierComponents {
	private BandolierComponents() { }
	public static final DataComponentType<Integer> SELECTED_SLOT = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE, Adventure_long.id("bandolier_selected_slot"),
		DataComponentType.<Integer>builder().persistent(Codec.INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT).build());
	public static void register() { }
}
