package com.adventure_long;

import java.util.Optional;
import com.adventure_long.mixin.ImmortalEffectAccessor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/** Persist ownership so unequipping after a relog also removes infinite set effects. */
public final class ImmortalArmorEffects {
    private ImmortalArmorEffects() { }
    public record Previous(Optional<MobEffectInstance> effect, long since) {
        public static final Codec<Previous> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MobEffectInstance.CODEC.optionalFieldOf("effect").forGetter(Previous::effect),
            Codec.LONG.fieldOf("since").forGetter(Previous::since)
        ).apply(instance, Previous::new));
    }
    private static final AttachmentType<Previous> RESISTANCE = AttachmentRegistry.createPersistent(
        Adventure_long.id("immortal_resistance"), Previous.CODEC);
    private static final AttachmentType<Previous> JUMP = AttachmentRegistry.createPersistent(
        Adventure_long.id("immortal_jump"), Previous.CODEC);

    static void tick(Player player) {
        boolean full = ImmortalArmor.wearingFullSet(player);
        reconcile(player, MobEffects.RESISTANCE, 2, RESISTANCE, full);
        reconcile(player, MobEffects.JUMP_BOOST, 1, JUMP, full);
    }

    private static void reconcile(Player player, Holder<MobEffect> type, int amplifier,
        AttachmentType<Previous> key, boolean full) {
        var current = player.getEffect(type);
        var previous = player.getAttached(key);
        if (!full) {
            if (previous == null) return;
            player.removeAttached(key);
            if (current == null) return; // Milk has already cleared this effect.
            var clean = withoutSetEffect(current, amplifier);
            player.removeEffect(type);
            if (clean != null) player.addEffect(clean);
            long elapsed = Math.max(0, player.level().getGameTime() - previous.since());
            previous.effect().ifPresent(original -> {
                var remaining = age(original, elapsed);
                if (remaining != null) player.addEffect(remaining);
            });
            return;
        }
        if (current == null && previous != null) {
            player.removeAttached(key);
            previous = null;
        }
        // Respect stronger potion effects and pre-existing infinite effects.
        if (current != null && (current.getAmplifier() > amplifier
            || current.getAmplifier() == amplifier && current.isInfiniteDuration())) return;
        if (previous == null) player.setAttached(key, new Previous(
            Optional.ofNullable(copy(current)), player.level().getGameTime()));
        player.addEffect(new MobEffectInstance(type, MobEffectInstance.INFINITE_DURATION,
            amplifier, true, false, true));
    }

    private static MobEffectInstance hidden(MobEffectInstance effect) {
        return ((ImmortalEffectAccessor)(Object)effect).adventureLong$getHiddenEffect();
    }
    private static MobEffectInstance copy(MobEffectInstance effect) {
        return effect == null ? null : new MobEffectInstance(effect.getEffect(), effect.getDuration(),
            effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon(), copy(hidden(effect)));
    }
    private static MobEffectInstance age(MobEffectInstance effect, long elapsed) {
        if (effect == null) return null;
        int duration = effect.isInfiniteDuration() ? MobEffectInstance.INFINITE_DURATION
            : (int)Math.max(0, effect.getDuration() - elapsed);
        var next = age(hidden(effect), elapsed);
        return duration == 0 ? next : new MobEffectInstance(effect.getEffect(), duration, effect.getAmplifier(),
            effect.isAmbient(), effect.isVisible(), effect.showIcon(), next);
    }
    private static MobEffectInstance withoutSetEffect(MobEffectInstance effect, int amplifier) {
        if (effect == null) return null;
        var next = withoutSetEffect(hidden(effect), amplifier);
        // Potion updates can change ambient/particle flags on the same instance.
        // Ownership comes from the persistent attachment, not those mutable flags.
        if (effect.getAmplifier() == amplifier && effect.isInfiniteDuration()) return next;
        return new MobEffectInstance(effect.getEffect(), effect.getDuration(), effect.getAmplifier(),
            effect.isAmbient(), effect.isVisible(), effect.showIcon(), next);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerList().getPlayers()) tick(player);
        });
    }
}
