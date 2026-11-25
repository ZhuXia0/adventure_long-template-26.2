package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.FormNetworking;
import com.adventure_long.MonkeyAbility;
import com.adventure_long.SnakeAbility;
import com.adventure_long.TalismanItems;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.Bat;

public final class MonkeyFormClient {
	private record Model(EntityType<?> type, LivingEntity entity) { }
	private static final WeakHashMap<AbstractClientPlayer, Model> MODELS = new WeakHashMap<>();
	private static final WeakHashMap<AbstractClientPlayer, EntityType<?>> SIZED = new WeakHashMap<>();
	private static final Set<EntityType<?>> FAILED = Collections.newSetFromMap(new IdentityHashMap<>());
	private static final AtomicInteger MODEL_IDS = new AtomicInteger(-2);
	private static EntityType<?> lastLocalForm;

	private MonkeyFormClient() { }

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(FormNetworking.Open.TYPE, (payload, context) -> {
			var client = context.client();
			client.execute(() -> {
				if (client.player != null && !GoatCamera.active()
					&& (client.player.getMainHandItem().is(TalismanItems.MONKEY_TALISMAN)
						|| client.player.getOffhandItem().is(TalismanItems.MONKEY_TALISMAN)))
					client.gui.setScreen(new MonkeyFormScreen());
			});
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			MODELS.clear();
			SIZED.clear();
			FAILED.clear();
			lastLocalForm = null;
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level != null) for (var player : client.level.players()) {
				var current = MonkeyAbility.form(player);
				var previous = current == null ? SIZED.remove(player) : SIZED.put(player, current);
				if (previous != current) player.refreshDimensions();
			}
			var type = client.player == null ? null : MonkeyAbility.form(client.player);
			if (type != null && lastLocalForm == null && !GoatCamera.active()
				&& client.options.getCameraType().isFirstPerson()) {
				client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			}
			lastLocalForm = type;
		});
	}

	static LivingEntity createModel(EntityType<?> type, int age) {
		var level = Minecraft.getInstance().level;
		if (level == null || !(type.create(level, EntitySpawnReason.COMMAND) instanceof LivingEntity living)) return null;
		// Keep these models off the world entity list. Item rendering still needs a valid ID.
		living.setId(MODEL_IDS.getAndAdd(-16));
		living.setOldPosAndRot();
		living.tickCount = age;
		// Detached models never run Bat.tick(), which normally starts this animation.
		if (living instanceof Bat bat) {
			bat.setResting(false);
			bat.flyAnimationState.start(age);
		}
		return living;
	}

	private static void report(EntityType<?> type, RuntimeException exception) {
		if (FAILED.add(type)) Adventure_long.LOGGER.warn("Could not render monkey form {}", type, exception);
	}

	private static LivingEntity model(AbstractClientPlayer player, EntityType<?> type) {
		var model = MODELS.get(player);
		if (model == null || model.type() != type || model.entity().level() != player.level()) {
			var entity = createModel(type, player.tickCount);
			if (entity == null) return null;
			model = new Model(type, entity);
			MODELS.put(player, model);
		}
		var entity = model.entity();
		entity.setPos(player.position());
		entity.setYRot(player.getYRot());
		entity.setXRot(player.getXRot());
		entity.setYHeadRot(player.getYHeadRot());
		entity.yHeadRotO = player.yHeadRotO;
		entity.yBodyRot = player.yBodyRot;
		entity.yBodyRotO = player.yBodyRotO;
		entity.setOldPosAndRot(player.oldPosition(), player.yRotO, player.xRotO);
		entity.tickCount = player.tickCount;
		entity.hurtTime = player.hurtTime;
		entity.setInvisible(player.isInvisible());
		entity.setOnGround(player.onGround());
		entity.setSwimming(player.isSwimming());
		entity.setDeltaMovement(player.getDeltaMovement());
		if (entity instanceof Mob mob) mob.setAggressive(player.isUsingItem());
		for (var slot : EquipmentSlot.values()) {
			var stack = player.getItemBySlot(slot);
			if (entity.getItemBySlot(slot) != stack) entity.setItemSlot(slot, stack);
		}
		return entity;
	}

	public static LivingEntity inventoryModel(LivingEntity original) {
		if (!(original instanceof AbstractClientPlayer player)) return original;
		var type = MonkeyAbility.form(player);
		if (type == null || SnakeAbility.hidesEquipment(player) || FAILED.contains(type)) return original;
		try {
			var entity = model(player, type);
			return entity == null ? original : entity;
		} catch (RuntimeException exception) {
			report(type, exception);
			return original;
		}
	}

	public static EntityRenderState extract(EntityRenderDispatcher dispatcher, AbstractClientPlayer player,
		EntityRenderState base, float partialTick) {
		var type = MonkeyAbility.form(player);
		if (type == null) { MODELS.remove(player); return base; }
		if (SnakeAbility.hidesEquipment(player) || FAILED.contains(type)) return base;
		try {
			var entity = model(player, type);
			if (entity == null) return base;
			var morphed = dispatcher.extractEntity(entity, partialTick);
			morphed.nameTag = base.nameTag;
			morphed.scoreText = base.scoreText;
			morphed.nameTagAttachment = base.nameTagAttachment;
			morphed.outlineColor = base.outlineColor;
			morphed.displayFireAnimation = base.displayFireAnimation;
			morphed.passengerOffset = base.passengerOffset;
			morphed.lightCoords = base.lightCoords;
			morphed.shadowPieces.clear();
			morphed.shadowPieces.addAll(base.shadowPieces);
			morphed.shadowRadius = base.shadowRadius;
			if (morphed instanceof LivingEntityRenderState state && base instanceof LivingEntityRenderState body) {
				state.walkAnimationPos = body.walkAnimationPos;
				state.walkAnimationSpeed = body.walkAnimationSpeed;
				state.isInvisibleToPlayer = body.isInvisibleToPlayer;
				state.scale *= player.getScale();
			}
			return morphed;
		} catch (RuntimeException exception) {
			report(type, exception);
			return base;
		}
	}
}
