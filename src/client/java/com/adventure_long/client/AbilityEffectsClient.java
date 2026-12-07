package com.adventure_long.client;

import com.adventure_long.AbilityEffects;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

public final class AbilityEffectsClient {
	private AbilityEffectsClient() { }
	public static void register() {
		PigLaserRenderer.register();
		UncleRayRenderer.register();
		ShadowPortalEffects.register();
		ZhongSuLightningEffects.register();
		DragonFlameRenderer.register();
		ClientPlayNetworking.registerGlobalReceiver(AbilityEffects.Effect.TYPE, (p, context) -> {
			var client = context.client();
			client.execute(() -> {
				if (client.level == null) return;
				Vec3 start = new Vec3(p.sx(), p.sy(), p.sz());
				Vec3 end = new Vec3(p.ex(), p.ey(), p.ez());
				if(p.kind()==AbilityEffects.SHADOW_PORTAL){ShadowPortalEffects.receive(client.level,start);
				} else if(p.kind()==AbilityEffects.UNCLE_RAY){UncleRayRenderer.receive(client.level,p.sourceId(),(int)p.radius(),start,end);
				} else if (p.kind()>=AbilityEffects.ZHONG_CHARGE && p.kind()<=AbilityEffects.ZHONG_IMPACT) {
					ZhongSuLightningEffects.receive(client.level,p);
				} else if (p.kind() >= AbilityEffects.WATER_CHARGE && p.kind() <= AbilityEffects.WATER_CAGE) {
					BaiTzaWaterEffects.receive(client.level,p.kind(),start,end);
				} else if (p.kind() == AbilityEffects.DRAGON_BREATH) {
					DragonFlameRenderer.receive(client.level,p.sourceId(),start,end,p.radius());
				} else if (p.kind() == AbilityEffects.LASER) {
					PigLaserRenderer.receive(client.level,p.sourceId(),start,end);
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
