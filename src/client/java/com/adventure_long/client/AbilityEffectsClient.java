package com.adventure_long.client;

import com.adventure_long.AbilityEffects;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

public final class AbilityEffectsClient {
	private AbilityEffectsClient() { }
	private static final net.minecraft.core.particles.DustParticleOptions YELLOW_BEAM =
		new net.minecraft.core.particles.DustParticleOptions(0xFFE44D, 0.8f);
	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(AbilityEffects.Effect.TYPE, (p, context) -> {
			var client = context.client();
			client.execute(() -> {
				if (client.level == null) return;
				Vec3 start = new Vec3(p.sx(), p.sy(), p.sz());
				Vec3 end = new Vec3(p.ex(), p.ey(), p.ez());
				if (p.kind() == AbilityEffects.LASER) {
					Vec3 direction = end.subtract(start).normalize();
					Vec3 side = new Vec3(-direction.z, 0, direction.x).normalize().scale(0.12);
					int steps = Math.min(100, Math.max(2, (int) (start.distanceTo(end) * 3)));
					for (int i = 0; i <= steps; i++) {
						Vec3 point = start.lerp(end, i / (double) steps);
						for (int beam : new int[] {-1, 1}) {
							Vec3 at = point.add(side.scale(beam));
							client.level.addParticle(YELLOW_BEAM, at.x, at.y, at.z, 0, 0, 0);
						}
					}
				} else {
					var particle = p.kind() == AbilityEffects.SNOW ? ParticleTypes.SNOWFLAKE
						: switch (p.kind()) {
							case AbilityEffects.IRON -> ParticleTypes.CRIT;
							case AbilityEffects.SPRINT -> ParticleTypes.CLOUD;
							case AbilityEffects.REWIND -> ParticleTypes.REVERSE_PORTAL;
							case AbilityEffects.SNAKE_BREAK -> ParticleTypes.SPLASH;
							case AbilityEffects.LIFT -> ParticleTypes.POOF;
							default -> ParticleTypes.FLAME;
						};
					if (p.kind() == AbilityEffects.SPRINT) {
						client.level.playLocalSound(end.x, end.y, end.z, net.minecraft.sounds.SoundEvents.GRASS_STEP,
							net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, 1.35f, false);
					}
					int count = p.kind() == AbilityEffects.BLAST ? 60 : 24;
					for (int i = 0; i < count; i++) {
						double angle = i * 2.399963;
						double radius = p.kind() == AbilityEffects.BLAST ? (i % 8) * 0.18 : (i % 5) * 0.09;
						client.level.addParticle(particle, end.x + Math.cos(angle) * radius,
							end.y + (i % 7) * 0.08, end.z + Math.sin(angle) * radius, 0, 0.02, 0);
					}
				}
			});
		});
	}
}
