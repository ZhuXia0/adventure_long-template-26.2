package com.adventure_long;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class HsiWuSummoning extends SavedData {
    static final int COOLDOWN = 6000;
    static final int OPEN_TICKS = 80;

    private record Encounter(Optional<UUID> boss, long readyAt, long openingAt,
                             Optional<UUID> summoner, long closeAt) {
        private static final Codec<Encounter> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.optionalFieldOf("boss").forGetter(Encounter::boss),
                Codec.LONG.fieldOf("ready_at").forGetter(Encounter::readyAt),
                Codec.LONG.optionalFieldOf("opening_at", -1L).forGetter(Encounter::openingAt),
                UUIDUtil.CODEC.optionalFieldOf("summoner").forGetter(Encounter::summoner),
                Codec.LONG.optionalFieldOf("close_at", -1L).forGetter(Encounter::closeAt)
        ).apply(instance, Encounter::new));

        static Encounter cooldown(long readyAt) {
            return new Encounter(Optional.empty(), readyAt, -1, Optional.empty(), -1);
        }
    }

    private record Entry(GlobalPos site, Encounter encounter) {
        private static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlobalPos.CODEC.fieldOf("site").forGetter(Entry::site),
                Encounter.CODEC.fieldOf("encounter").forGetter(Entry::encounter)
        ).apply(instance, Entry::new));
    }

    private static final Codec<HsiWuSummoning> CODEC = Entry.CODEC.listOf().xmap(entries -> {
        var data = new HsiWuSummoning();
        entries.forEach(entry -> data.encounters.put(entry.site(), entry.encounter()));
        return data;
    }, data -> data.encounters.entrySet().stream().map(entry -> new Entry(entry.getKey(), entry.getValue())).toList());
    private static final SavedDataType<HsiWuSummoning> TYPE = new SavedDataType<>(
            Adventure_long.id("hsi_wu_summons"), HsiWuSummoning::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private final Map<GlobalPos, Encounter> encounters = new HashMap<>();

    private HsiWuSummoning() {}

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerLevel level : server.getAllLevels()) tick(level);
        });
    }

    private static HsiWuSummoning get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static boolean activate(ServerLevel level, BlockPos core, Player player) {
        if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(Vec3.atCenterOf(core)) > 64)
            return unavailable(player, "too_far");
        if (level.getDifficulty() == Difficulty.PEACEFUL) return unavailable(player, "peaceful");
        HsiWuSummoning data = get(level);
        var key = GlobalPos.of(level.dimension(), core.immutable());
        Encounter encounter = data.encounters.get(key);
        if (encounter != null) {
            if (encounter.openingAt() >= 0 || encounter.boss().isPresent()) return unavailable(player, "busy");
            if (level.getGameTime() < encounter.readyAt()) return unavailable(player, "cooldown");
        }
        if (!level.getBlockState(core).is(ZhenQianStoneContent.QIAN_STONE)) return false;
        if (!clearSpawn(level, core)) return unavailable(player, "obstructed");
        if (!level.setBlock(core, Blocks.AIR.defaultBlockState(), 3)) return false;
        data.put(key, new Encounter(Optional.empty(), 0, level.getGameTime(), Optional.of(player.getUUID()), -1));
        gateFrame(level, core, .055);
        level.playSound(null, core, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.1f, .7f);
        return true;
    }

    private static boolean clearSpawn(ServerLevel level, BlockPos core) {
        Vec3 spawn = Vec3.atBottomCenterOf(core.above(4));
        var box = HsiWuContent.HSI_WU.getDimensions().makeBoundingBox(spawn.x, spawn.y, spawn.z);
        return box.maxY < level.getMaxY() && level.noCollision(box);
    }

    private void put(GlobalPos site, Encounter encounter) {
        encounters.put(site, encounter);
        setDirty();
    }

    private static void tick(ServerLevel level) {
        HsiWuSummoning data = get(level);
        long now = level.getGameTime();
        for (GlobalPos site : List.copyOf(data.encounters.keySet())) {
            BlockPos core = site.pos();
            if (!site.dimension().equals(level.dimension()) || !level.hasChunkAt(core)) continue;
            Encounter encounter = data.encounters.get(site);
            if (encounter.openingAt() >= 0) {
                long age = now - encounter.openingAt();
                if (age >= OPEN_TICKS) spawn(level, data, site, encounter);
                else if (age % 4 == 0) {
                    double t = Math.clamp((age - 12) / 48.0, 0, 1);
                    gateFrame(level, core, .055 + 3.75 * t * t * (3 - 2 * t));
                    level.sendParticles(ParticleTypes.PORTAL, core.getX() + .5, core.getY() + 3,
                            core.getZ() + .5, 16, .45, 1.2, .25, .08);
                }
            } else if (encounter.boss().isPresent()) {
                if (encounter.closeAt() < 0) continue;
                if (now >= encounter.closeAt()) {
                    removeGate(level, core);
                    data.put(site, new Encounter(encounter.boss(), 0, -1, Optional.empty(), -1));
                } else if (now % 4 == 0) {
                    double scale = Math.clamp((encounter.closeAt() - now) / 16.0, 0, 1);
                    gateFrame(level, core, .055 + 3.75 * scale);
                }
            } else if (now >= encounter.readyAt()) {
                if (level.getBlockState(core).canBeReplaced())
                    level.setBlock(core, ZhenQianStoneContent.QIAN_STONE.defaultBlockState(), 3);
                if (level.getBlockState(core).is(ZhenQianStoneContent.QIAN_STONE)) {
                    data.encounters.remove(site);
                    data.setDirty();
                }
            }
        }
    }

    private static void spawn(ServerLevel level, HsiWuSummoning data, GlobalPos site, Encounter encounter) {
        BlockPos core = site.pos();
        var boss = HsiWuContent.HSI_WU.create(level, EntitySpawnReason.TRIGGERED);
        if (boss == null || level.getDifficulty() == Difficulty.PEACEFUL || !clearSpawn(level, core)) {
            cancelOpening(level, data, site);
            return;
        }
        Vec3 spawn = Vec3.atBottomCenterOf(core.above(4));
        boss.setPos(spawn);
        boss.setHome(core);
        if (!level.addFreshEntity(boss)) {
            cancelOpening(level, data, site);
            return;
        }
        UUID summoner = encounter.summoner().orElse(null);
        var player = summoner == null ? null : level.getServer().getPlayerList().getPlayer(summoner);
        if (player != null && player.level() == level && !player.isCreative() && !player.isSpectator()) boss.setTarget(player);
        data.put(site, new Encounter(Optional.of(boss.getUUID()), 0, -1, Optional.empty(), level.getGameTime() + 32));
        level.sendParticles(ParticleTypes.CLOUD, spawn.x, spawn.y + 1, spawn.z, 80, 2, 1, 2, .04);
        level.playSound(null, core, SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 2, .7f);
        DemonAdvancements.summoned(level, summoner, "hsi_wu");
    }

    private static void cancelOpening(ServerLevel level, HsiWuSummoning data, GlobalPos site) {
        removeGate(level, site.pos());
        data.put(site, Encounter.cooldown(level.getGameTime()));
    }

    private static String gateTag(BlockPos core) {
        return "al_qian_gate_" + Long.toUnsignedString(core.asLong(), 16);
    }

    private static String gateSelector(BlockPos core) {
        return "@e[type=minecraft:block_display,distance=..3,tag=" + gateTag(core) + "]";
    }

    private static void command(ServerLevel level, BlockPos core, String command) {
        level.getServer().getCommands().performPrefixedCommand(
                level.getServer().createCommandSourceStack().withLevel(level)
                        .withPosition(Vec3.atBottomCenterOf(core.above())).withSuppressedOutput(), command);
    }

    private static void gateFrame(ServerLevel level, BlockPos core, double width) {
        String tag = gateTag(core);
        String selector = gateSelector(core);
        String position = String.format(Locale.ROOT, "%.3f %.3f %.3f",
                core.getX() + .5, core.getY() + 1.0, core.getZ() + .5);
        String transform = PoKongSummonGate.transformation(width);
        command(level, core, "execute unless entity " + selector + " run summon minecraft:block_display " + position
                + " {Tags:[\"" + tag + "\"],block_state:{Name:\"adventure_long:gen_door\"},brightness:{block:15,sky:15},"
                + "interpolation_duration:4,transformation:" + transform + "}");
        command(level, core, "execute as " + selector
                + " run data merge entity @s {start_interpolation:0,interpolation_duration:4,transformation:" + transform + "}");
    }

    private static void removeGate(ServerLevel level, BlockPos core) {
        command(level, core, "kill " + gateSelector(core));
    }

    static void finish(ServerLevel level, BlockPos home, UUID boss, int cooldown) {
        HsiWuSummoning data = get(level);
        GlobalPos key = GlobalPos.of(level.dimension(), home);
        Encounter encounter = data.encounters.get(key);
        if (encounter != null && encounter.boss().filter(boss::equals).isPresent()) {
            if (encounter.closeAt() >= 0) removeGate(level, home);
            data.put(key, Encounter.cooldown(level.getGameTime() + cooldown));
        }
    }

    private static boolean unavailable(Player player, String reason) {
        if (player instanceof ServerPlayer server)
            server.sendSystemMessage(Component.translatable("message.adventure_long.hsi_wu_" + reason), true);
        return false;
    }
}
