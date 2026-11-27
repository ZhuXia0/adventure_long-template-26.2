package com.adventure_long;

import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.player.Player;

public final class MonkeyAbility implements TalismanAbility {
	public static final Identifier ORIGINAL = Adventure_long.id("original_form");
	private static final AttachmentType<Identifier> FORM = AttachmentRegistry.create(Adventure_long.id("monkey_form"),
		builder -> builder.syncWith(Identifier.STREAM_CODEC, AttachmentSyncPredicate.all()));
	private static final Set<String> FLYERS = Set.of("allay", "bat", "bee", "blaze", "breeze", "ender_dragon",
		"ghast", "happy_ghast", "parrot", "phantom", "vex", "wither");
	private static final Map<ServerPlayer, Integer> OPEN = new IdentityHashMap<>();
	private static final Map<ServerPlayer, Boolean> RETURNING = new IdentityHashMap<>();
	private static final int MENU_TIMEOUT = 20 * 120;

	@Override public Mode mode() { return Mode.ACTIVE; }

	public static List<EntityType<?>> forms() {
		return BuiltInRegistries.ENTITY_TYPE.stream().filter(MonkeyAbility::allowed)
			.sorted(Comparator.comparing(type -> BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath())).toList();
	}

	private static boolean allowed(EntityType<?> type) {
		return type != null && type.canSerialize() && DefaultAttributes.hasSupplier(type)
			&& "minecraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace());
	}

	public static boolean flies(EntityType<?> type) {
		return type != null && FLYERS.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath());
	}

	public static boolean burnsInSun(EntityType<?> type) { return MonkeyTraits.burnsInSun(type); }

	public static EntityType<?> form(Entity entity) {
		Identifier id = entity.getAttached(FORM);
		return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getValue(id);
	}

	/**
	 * True when {@code player} currently wears the same creature shape as {@code other}, which is what
	 * makes a morphed player read as a member of that species instead of a player-shaped target.
	 */
	public static boolean wearsFormOf(Player player, Entity other) {
		if (player == null || other == null || player == other) return false;
		var type = form(player);
		return type != null && type == other.getType();
	}

	public static EntityType<?> traitForm(Player player) {
		return player.isAlive() && !player.isSpectator()
			&& (player.getMainHandItem().is(TalismanItems.MONKEY_TALISMAN)
				|| player.getOffhandItem().is(TalismanItems.MONKEY_TALISMAN)) ? form(player) : null;
	}

	public static EntityDimensions dimensions(EntityType<?> type) {
		var dims = type.getDimensions();
		// Keep the player's passenger and hand attachment points usable in every form.
		return EntityDimensions.scalable(dims.width(), dims.height()).withEyeHeight(dims.eyeHeight());
	}

	private static boolean fits(ServerPlayer player, EntityDimensions dims) {
		var box = dims.scale(player.getScale()).makeBoundingBox(player.position()).deflate(1.0e-6);
		var level = player.level();
		return box.minY >= level.getMinY() && box.maxY <= level.getMaxY() + 1
			&& level.getWorldBorder().isWithinBounds(box) && level.noCollision(player, box);
	}

	private static void setForm(ServerPlayer player, Identifier id) {
		if (id == null) player.removeAttached(FORM);
		else player.setAttached(FORM, id);
		player.refreshDimensions();
		RoosterAbility.reconcileFlight(player);
		if (id != null) dropAggro(player);
	}

	/** Drops targets that a mob locked onto before the player put on this shape. */
	private static void dropAggro(ServerPlayer player) {
		var area = player.getBoundingBox().inflate(48.0);
		for (var mob : player.level().getEntitiesOfClass(Mob.class, area, mob -> mob.getTarget() == player)) {
			mob.setTarget(null);
		}
	}

	private static void restore(ServerPlayer player) {
		if (form(player) == null) {
			RETURNING.remove(player);
			return;
		}
		if (player.isAlive() && !player.isSpectator() && !fits(player, EntityDimensions.scalable(0.6f, 1.8f))) {
			if (RETURNING.put(player, true) == null) HandAbilities.message(player, "monkey_no_space");
			RoosterAbility.reconcileFlight(player);
			return;
		}
		RETURNING.remove(player);
		setForm(player, null);
	}

	static void clear(ServerPlayer player) {
		OPEN.remove(player);
		RETURNING.remove(player);
		if (form(player) != null) setForm(player, null);
	}

	static boolean grantsFlight(ServerPlayer player) {
		return !RETURNING.containsKey(player) && flies(traitForm(player));
	}

	public static boolean fireproof(ServerPlayer player, DamageSource source) {
		var type = form(player);
		return source.is(DamageTypeTags.IS_FIRE) && HandAbilities.Held.MONKEY.heldBy(player)
			&& resistsFire(type);
	}

	public static boolean resistsFire(EntityType<?> type) {
		return type != null && type.fireImmune();
	}

	public static boolean fireproof(Entity entity) {
		return entity instanceof Player player && resistsFire(traitForm(player));
	}

	@Override public InteractionResult onUse(Context context) {
		var player = context.player();
		if (!HandAbilities.Held.MONKEY.heldBy(player) || GoatAbility.active(player)) return InteractionResult.PASS;
		OPEN.put(player, player.tickCount + MENU_TIMEOUT);
		ServerPlayNetworking.send(player, new FormNetworking.Open());
		return InteractionResult.SUCCESS_SERVER;
	}

	static void select(ServerPlayer player, Identifier id) {
		Integer until = OPEN.remove(player);
		if (until == null || player.tickCount >= until || GoatAbility.active(player)
			|| !HandAbilities.Held.MONKEY.heldBy(player)) return;
		var type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
		if (id.equals(ORIGINAL)) restore(player);
		else if (allowed(type) && id.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type))) {
			if (!fits(player, dimensions(type))) {
				HandAbilities.message(player, "monkey_no_space");
				return;
			}
			RETURNING.remove(player);
			setForm(player, id);
		}
	}

	@Override public void onLose(ServerPlayer player) {
		OPEN.remove(player);
		restore(player);
	}

	static void tick(ServerPlayer player) {
		var until = OPEN.get(player);
		if (until != null && player.tickCount >= until) OPEN.remove(player);
		if (RETURNING.containsKey(player)) restore(player);
		var type = traitForm(player);
		if (type == null) return;
		if (fireproof(player)) {
			if (player.getRemainingFireTicks() > 0) player.clearFire();
		} else if (burnsInSun(type) && player.tickCount % 10 == 0 && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && !player.isInWaterOrRain()
			&& !player.isInPowderSnow && player.getLightLevelDependentMagicValue() > 0.5f
			&& player.level().environmentAttributes().getValue(EnvironmentAttributes.MONSTERS_BURN, player.position())
			&& player.level().canSeeSky(BlockPos.containing(player.getX(), player.getEyeY(), player.getZ()))) {
			player.igniteForSeconds(4);
		}
	}
}
