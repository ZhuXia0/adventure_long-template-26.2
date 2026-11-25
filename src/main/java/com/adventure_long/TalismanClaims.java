package com.adventure_long;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

final class TalismanClaims extends SavedData {
	private static final Codec<TalismanClaims> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.STRING.listOf().optionalFieldOf("claimedTalismans", List.of()).forGetter(TalismanClaims::ids),
		Codec.BOOL.optionalFieldOf("dragonReset", false).forGetter(data -> data.dragonReset)
	).apply(instance, TalismanClaims::new));
	private static final SavedDataType<TalismanClaims> TYPE = new SavedDataType<>(
		Adventure_long.id("talisman_claims"), () -> new TalismanClaims(List.of(), false), CODEC,
		DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	private final EnumSet<TalismanHunt.Node> claimed = EnumSet.noneOf(TalismanHunt.Node.class);
	private final EnumSet<TalismanHunt.Node> spawning = EnumSet.noneOf(TalismanHunt.Node.class);
	private boolean dragonReset;

	private TalismanClaims(List<String> ids, boolean dragonReset) {
		for (var node : TalismanHunt.Node.values()) if (ids.contains(node.id())) claimed.add(node);
		this.dragonReset = dragonReset;
	}

	static TalismanClaims get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	private List<String> ids() { return claimed.stream().map(TalismanHunt.Node::id).toList(); }
	boolean dragonReset() { return dragonReset; }

	int mask() {
		int mask = 0;
		for (var node : claimed) mask |= 1 << node.ordinal();
		return mask;
	}

	boolean begin(TalismanHunt.Node node) { return !claimed.contains(node) && spawning.add(node); }
	void finish(TalismanHunt.Node node, boolean added) {
		spawning.remove(node);
		if (!added) return;
		claimed.add(node);
		if (node == TalismanHunt.Node.DRAGON) dragonReset = false;
		setDirty();
	}

	boolean reset(TalismanHunt.Node node) {
		if (!claimed.remove(node)) return false;
		if (node == TalismanHunt.Node.DRAGON) dragonReset = true;
		setDirty();
		return true;
	}
}
