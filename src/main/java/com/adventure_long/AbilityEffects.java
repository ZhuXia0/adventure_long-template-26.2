package com.adventure_long;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class AbilityEffects {
	private AbilityEffects() { }
	public static final int LASER = 0, BLAST = 1, SNOW = 2, IRON = 3, SPRINT = 4, REWIND = 5, SNAKE_BREAK = 6, LIFT = 7;
	public static final int DRAGON_BREATH = 8;
	public static final int UNCLE_RAY=21;
	public static final int SHADOW_PORTAL=22;
	public static final int WATER_CHARGE=9,WATER_TETHER=10,WATER_SURGE=11,WATER_DASH=12,WATER_CAGE=13;
	public static final int ZHONG_CHARGE=15,ZHONG_PALM=16,ZHONG_ORB=17,ZHONG_RAIL=18,ZHONG_JAVELIN=19,ZHONG_IMPACT=20;
	public static void sendZhongSu(ZhongSuEntity boss,int kind,Vec3 start,Vec3 end,double intensity){
		send((ServerLevel)boss.level(),new Effect(kind,start.x,start.y,start.z,end.x,end.y,end.z,intensity,boss.getId()));
	}

	public record Effect(int kind, double sx, double sy, double sz, double ex, double ey, double ez, double radius, int sourceId)
		implements CustomPacketPayload {
		public static final Type<Effect> TYPE = new Type<>(Adventure_long.id("ability_effect"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Effect> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeByte(p.kind);
				buf.writeDouble(p.sx); buf.writeDouble(p.sy); buf.writeDouble(p.sz);
				buf.writeDouble(p.ex); buf.writeDouble(p.ey); buf.writeDouble(p.ez);
				buf.writeDouble(p.radius);
				buf.writeInt(p.sourceId);
			},
			buf -> new Effect(buf.readUnsignedByte(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
				buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readInt()));
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Effect.TYPE, Effect.CODEC);
	}

	public static void send(ServerLevel level, int kind, Vec3 start, Vec3 end) {
		send(level,kind,start,end,0);
	}

	public static void send(ServerLevel level, int kind, Vec3 start, Vec3 end, double radius) {
		send(level,new Effect(kind,start.x,start.y,start.z,end.x,end.y,end.z,radius,-1));
	}

	public static void sendLaser(net.minecraft.server.level.ServerPlayer player, Vec3 start, Vec3 end) {
		send(player.level(),new Effect(LASER,start.x,start.y,start.z,end.x,end.y,end.z,0,player.getId()));
	}
	public static void sendUncleRay(net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,Vec3 start,Vec3 end){
		send((ServerLevel)player.level(),new Effect(UNCLE_RAY,start.x,start.y,start.z,end.x,end.y,end.z,
			hand==net.minecraft.world.InteractionHand.MAIN_HAND?0:1,player.getId()));
	}
	public static void sendDragon(net.minecraft.world.entity.player.Player player, Vec3 start, Vec3 end,double radius) {
		send((ServerLevel)player.level(),new Effect(DRAGON_BREATH,start.x,start.y,start.z,end.x,end.y,end.z,radius,player.getId()));
	}

	private static void send(ServerLevel level, Effect effect) {
		Vec3 start=new Vec3(effect.sx(),effect.sy(),effect.sz());
		for (var player : PlayerLookup.around(level, start, 80)) ServerPlayNetworking.send(player, effect);
	}
}
