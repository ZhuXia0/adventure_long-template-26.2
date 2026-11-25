package com.adventure_long;

import com.adventure_long.mixin.StructureTemplateLocation;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class TalismanHunt {
	private static final String HUNT_DROP = "adventure_long_hunt_drop";
	private TalismanHunt() { }

	public enum Node {
		RAT("chests/abandoned_mineshaft", "chests/simple_dungeon"),
		OX("chests/woodland_mansion"),
		TIGER,
		RABBIT("chests/desert_pyramid"),
		DRAGON,
		SNAKE,
		HORSE("chests/igloo_chest"),
		GOAT("chests/ancient_city"),
		MONKEY("chests/jungle_temple"),
		ROOSTER("chests/end_city_treasure"),
		DOG,
		PIG("chests/bastion_bridge", "chests/bastion_hoglin_stable", "chests/bastion_other", "chests/bastion_treasure");

		private final List<ResourceKey<LootTable>> tables;
		Node(String... tables) { this.tables = Arrays.stream(tables).map(TalismanHunt::lootKey).toList(); }
		public String id() { return name().toLowerCase(Locale.ROOT); }
		public String itemId() { return id() + "_talisman"; }
		Component itemName() { return Component.translatable("item.adventure_long." + itemId()); }
		boolean enabled() { return !TalismanConfig.disabledHuntNodes.contains(id()); }
	}

	private static final ResourceKey<LootTable> VAULT = lootKey("chests/trial_chambers/reward");
	private static final ResourceKey<LootTable> OMINOUS_VAULT = lootKey("chests/trial_chambers/reward_ominous");
	private static final Identifier SHIP = Identifier.withDefaultNamespace("end_city/ship");
	private static final class ItemIds {
		private static final Set<Identifier> ALL = Arrays.stream(Node.values())
			.map(node -> Adventure_long.id(node.itemId())).collect(Collectors.toUnmodifiableSet());
	}

	public static boolean isTalisman(ItemStack stack) {
		return ItemIds.ALL.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()));
	}

	private static ResourceKey<LootTable> lootKey(String path) {
		return ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(path));
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!(entity.level() instanceof ServerLevel level) || !level.getGameRules().get(GameRules.MOB_DROPS)) return;
			if (entity.getType() == EntityTypes.WITHER) {
				spawn(level, Node.DOG, entity.position());
			} else if (entity.getType() == EntityTypes.WITCH && entity.getLastHurtByPlayer() instanceof ServerPlayer player
				&& eligible(player) && inStructure(level, entity.blockPosition(), BuiltinStructures.SWAMP_HUT)) {
				spawn(level, Node.SNAKE, entity.position());
			}
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
			var reset = Commands.literal("reset").requires(source -> TalismanConfig.huntResetEnabled
				&& Commands.<CommandSourceStack>hasPermission(Commands.LEVEL_GAMEMASTERS).test(source));
			for (var node : Node.values()) {
				reset.then(Commands.literal(node.itemId()).executes(context -> {
					var source = context.getSource();
					if (!TalismanClaims.get(source.getServer()).reset(node)) {
						source.sendFailure(Component.translatable("message.adventure_long.talisman_reset_missing", node.itemName()));
						return 0;
					}
					source.sendSuccess(() -> Component.translatable("message.adventure_long.talisman_reset", node.itemName()), true);
					return 1;
				}));
			}
			dispatcher.register(Commands.literal("adventure_long").then(Commands.literal("talisman").then(reset)));
		});
	}

	private static boolean eligible(ServerPlayer player) { return !player.isCreative() && !player.isSpectator(); }

	/** Runs only after vanilla fills a real loot container, never on a generic table roll. */
	public static void chest(LootTable table, Container container, LootParams params) {
		if (!(params.contextMap().getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player)
			|| !eligible(player) || !(container instanceof ChestBlockEntity || container instanceof MinecartChest)) return;
		ServerLevel level = params.getLevel();
		var tables = level.getServer().reloadableRegistries();
		if (table == LootTable.EMPTY) return;
		for (var node : Node.values()) {
			if (!node.enabled() || node.tables.stream().noneMatch(key -> tables.getLootTable(key) == table)) continue;
			if (node == Node.ROOSTER && (!(container instanceof ChestBlockEntity chest)
				|| !shipChest(level, chest.getBlockPos()))) return;
			// Materialize the extra item next to the opener, so a full chest or pack cannot swallow it.
			spawn(level, node, player.position());
			return;
		}
	}

	private static boolean inStructure(ServerLevel level, BlockPos pos, ResourceKey<Structure> structure) {
		return level.structureManager().getStructureWithPieceAt(pos, holder -> holder.is(structure)).isValid();
	}

	private static boolean shipChest(ServerLevel level, BlockPos pos) {
		var city = level.structureManager().getStructureWithPieceAt(pos, holder -> holder.is(BuiltinStructures.END_CITY));
		if (!city.isValid()) return false;
		for (var piece : city.getPieces()) {
			if (piece instanceof TemplateStructurePiece template
				&& SHIP.equals(((StructureTemplateLocation) template).adventureLong$templateLocation())
				&& piece.getBoundingBox().isInside(pos)
				&& template.template().filterBlocks(template.templatePosition(), template.placeSettings().copy().setBoundingBox(null), Blocks.CHEST, true)
					.stream().anyMatch(chest -> chest.pos().equals(pos))) return true;
		}
		return false;
	}

	public static void vault(ServerLevel level, BlockPos pos, ResourceKey<LootTable> table, ServerPlayer player) {
		if (!eligible(player) || !(table.equals(VAULT) || table.equals(OMINOUS_VAULT))
			|| !inStructure(level, pos, BuiltinStructures.TRIAL_CHAMBERS)) return;
		spawn(level, Node.TIGER, Vec3.atBottomCenterOf(pos.above()).add(0, 0.2, 0));
	}

	public static void dragon(ServerLevel level, boolean first, Vec3 at) {
		if (!Node.DRAGON.enabled()) return;
		if (first || TalismanClaims.get(level.getServer()).dragonReset()) spawn(level, Node.DRAGON, at);
	}

	private static void spawn(ServerLevel level, Node node, Vec3 pos) {
		if (!node.enabled()) return;
		var claims = TalismanClaims.get(level.getServer());
		if (!claims.begin(node)) return;
		boolean added = false;
		try {
			var item = BuiltInRegistries.ITEM.getValue(Adventure_long.id(node.itemId()));
			var drop = new ItemEntity(level, pos.x, pos.y + 0.15, pos.z, new ItemStack(item));
			drop.addTag(HUNT_DROP);
			drop.setDefaultPickUpDelay();
			added = level.addFreshEntity(drop) && !drop.isRemoved();
		} finally {
			claims.finish(node, added);
		}
	}

	public static void pickedUp(ServerPlayer player, ItemEntity drop) {
		if (!eligible(player) || !drop.entityTags().contains(HUNT_DROP)) return;
		player.sendSystemMessage(Component.translatable("message.adventure_long.talisman_found", drop.getItem().getHoverName()), true);
	}
}
