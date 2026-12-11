package com.adventure_long;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public final class TalismanConfig {
	private TalismanConfig() { }
	private static final String DEFAULT = """
		{
		  "pvpEnabled": false,
		  "griefing": false,
		  "maxRange": 32,
		  "talismanItemImmune": true,
		  "huntResetEnabled": true,
		  "huntClues": true,
		  "huntNodes": {"rat": true, "ox": true, "tiger": true, "rabbit": true, "dragon": true, "snake": true,
		    "horse": true, "goat": true, "monkey": true, "rooster": true, "dog": true, "pig": true},
		  "pig": {"enabled": true, "range": 32, "damage": 6.0,
		    "ignite": true, "breakBlocks": false, "armorPierce": false, "breakWhitelist": []},
		  "dragon": {"enabled": true, "cooldownTicks": 60, "range": 24, "radius": 3.0,
		    "breakBlocks": false, "fire": true, "enragedMultiplier": 1.5,
		    "enrageHpThreshold": 0.5, "enrageHostileCount": 3},
		  "ox": {"enabled": true, "attackDamage": 10.0, "knockbackResistance": 0.8, "attackSpeed": 0.3,
		    "breakSpeedMultiplier": 12.0, "liftCooldown": 40, "liftRange": 4},
		  "rabbit": {"enabled": true, "speedMultiplier": 2.5, "sprintMultiplier": 4.0, "sprintTicks": 60,
		    "sprintCooldown": 80, "maxSpeedClamp": 1.0, "rewindSeconds": 8, "sampleEveryTicks": 5, "rewindCooldown": 200},
		  "snake": {"enabled": true, "breakOnWater": true, "breakOnRain": true, "breakOnSplashPotion": true,
		    "breakOnDamage": true, "breakTicks": 60, "hideEquipment": true},
		  "rooster": {"enabled": true, "allowFlying": true, "targetGravityTicks": 120, "targetLiftVelocity": 0.6,
		    "targetRange": 16, "affectSelf": false, "affectPlayers": false, "clearFallDamageOnLose": true},
		  "rat": {"enabled": true, "cooldownTicks": 60,
		    "dropOnRemove": false,
		    "mapping": {"minecraft:snow_block": "minecraft:snow_golem",
		                "minecraft:iron_block": "minecraft:iron_golem"}}
		}
		""";
	public static boolean pvpEnabled;
	public static boolean griefing;
	public static int maxRange;
	public static boolean talismanItemImmune = true;
	public static boolean huntResetEnabled = true;
	public static boolean huntClues = true;
	public static Set<String> disabledHuntNodes = Set.of();
	public static Pig pig;
	public static Dragon dragon;
	public static Rat rat;
	public static Ox ox;
	public static Rabbit rabbit;
	public static Snake snake;
	public static Rooster rooster;

	public record Ox(boolean enabled, double attackDamage, double knockbackResistance, double attackSpeed,
		double breakSpeedMultiplier, int liftCooldown, double liftRange) { }
	public record Rabbit(boolean enabled, double speedMultiplier, double sprintMultiplier, int sprintTicks,
		int sprintCooldown, double maxSpeedClamp, int rewindSeconds, int sampleEveryTicks, int rewindCooldown) { }
	public record Snake(boolean enabled, boolean breakOnWater, boolean breakOnRain, boolean breakOnSplashPotion,
		boolean breakOnDamage, int breakTicks, boolean hideEquipment) { }
	public record Rooster(boolean enabled, boolean allowFlying, int targetGravityTicks, double targetLiftVelocity,
		double targetRange, boolean affectSelf, boolean affectPlayers, boolean clearFallDamageOnLose) { }

	public record Pig(boolean enabled, double range, float damage,
		boolean ignite, boolean breakBlocks, boolean armorPierce, Set<String> breakWhitelist) { }
	public record Dragon(boolean enabled, int cooldownTicks, double range, float radius,
		boolean breakBlocks, boolean fire, double enragedMultiplier, double enrageHpThreshold, int enrageHostileCount) { }
	public record Rat(boolean enabled, int cooldownTicks,
		boolean dropOnRemove, String snowEntity, String ironEntity) { }

	public static void load() {
		JsonObject root;
		try {
			Path file = FabricLoader.getInstance().getConfigDir().resolve("adventure_long-abilities.json");
			if (Files.notExists(file)) {
				Files.createDirectories(file.getParent());
				Files.writeString(file, DEFAULT, StandardCharsets.UTF_8);
			}
			root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception exception) {
			Adventure_long.LOGGER.error("Could not load talisman config; using defaults", exception);
			root = JsonParser.parseString(DEFAULT).getAsJsonObject();
		}
		pvpEnabled = bool(root, "pvpEnabled", false);
		griefing = bool(root, "griefing", false);
		maxRange = clamp(integer(root, "maxRange", 32), 1, 64);
		talismanItemImmune = bool(root, "talismanItemImmune", true);
		huntResetEnabled = bool(root, "huntResetEnabled", true);
		huntClues = bool(root, "huntClues", true);
		var nodes = section(root, "huntNodes");
		var disabled = new HashSet<String>();
		for (var node : TalismanHunt.Node.values()) if (!bool(nodes, node.id(), true)) disabled.add(node.id());
		disabledHuntNodes = Set.copyOf(disabled);
		loadHandAbilities(root);
		JsonObject p = section(root, "pig");
		Set<String> whitelist = new HashSet<>();
		if (p.has("breakWhitelist") && p.get("breakWhitelist").isJsonArray())
			p.getAsJsonArray("breakWhitelist").forEach(v -> whitelist.add(v.getAsString()));
		pig = new Pig(bool(p, "enabled", true),
			clamp(number(p, "range", 32), 1, maxRange), (float) clamp(number(p, "damage", 6), 0, 100),
			bool(p, "ignite", true), bool(p, "breakBlocks", false), bool(p, "armorPierce", false), Set.copyOf(whitelist));
		JsonObject d = section(root, "dragon");
		dragon = new Dragon(bool(d, "enabled", true), clamp(integer(d, "cooldownTicks", 60), 0, 1200),
			clamp(number(d, "range", 24), 1, maxRange), (float) clamp(number(d, "radius", 3), 0.5, 8),
			bool(d, "breakBlocks", false), bool(d, "fire", true),
			clamp(number(d, "enragedMultiplier", 1.5), 1, 2), clamp(number(d, "enrageHpThreshold", 0.5), 0, 1),
			clamp(integer(d, "enrageHostileCount", 3), 1, 20));
		JsonObject r = section(root, "rat");
		JsonObject mapping = section(r, "mapping");
		rat = new Rat(bool(r, "enabled", true), clamp(integer(r, "cooldownTicks", 60), 0, 1200),
			false,
			string(mapping, "minecraft:snow_block", "minecraft:snow_golem"),
			string(mapping, "minecraft:iron_block", "minecraft:iron_golem"));
	}
	private static void loadHandAbilities(JsonObject root) {
		var o = section(root, "ox");
		// Existing config files contain the old defaults even when the player has never edited them.
		double oxDamage = bounded(o, "attackDamage", 10, 0, 30);
		ox = new Ox(bool(o, "enabled", true), oxDamage == 6 ? 10 : oxDamage,
			bounded(o, "knockbackResistance", 0.8, 0, 1), bounded(o, "attackSpeed", 0.3, 0, 4),
			bounded(o, "breakSpeedMultiplier", 12, 1, 32),
			ticks(o, "liftCooldown", 40), bounded(o, "liftRange", 4, 1, maxRange));
		var r = section(root, "rabbit");
		rabbit = new Rabbit(bool(r, "enabled", true), bounded(r, "speedMultiplier", 2.5, 1, 8),
			bounded(r, "sprintMultiplier", 4, 1, 8), ticks(r, "sprintTicks", 60),
			ticks(r, "sprintCooldown", 80), bounded(r, "maxSpeedClamp", 1, 0.1, 1),
			clamp(integer(r, "rewindSeconds", 8), 1, 30), clamp(integer(r, "sampleEveryTicks", 5), 1, 20),
			ticks(r, "rewindCooldown", 200));
		var s = section(root, "snake");
		snake = new Snake(bool(s, "enabled", true), bool(s, "breakOnWater", true), bool(s, "breakOnRain", true),
			bool(s, "breakOnSplashPotion", true), bool(s, "breakOnDamage", true), ticks(s, "breakTicks", 60),
			bool(s, "hideEquipment", true));
		var c = section(root, "rooster");
		int floatTicks = ticks(c, "targetGravityTicks", 120);
		rooster = new Rooster(bool(c, "enabled", true), bool(c, "allowFlying", true), floatTicks == 60 ? 120 : floatTicks,
			bounded(c, "targetLiftVelocity", 0.6, 0.05, 0.8), bounded(c, "targetRange", 16, 1, maxRange),
			bool(c, "affectSelf", false), bool(c, "affectPlayers", false), bool(c, "clearFallDamageOnLose", true));
	}

	private static int ticks(JsonObject o, String k, int d) { return clamp(integer(o, k, d), 1, 1200); }
	private static double bounded(JsonObject o, String k, double d, double min, double max) {
		double value = number(o, k, d);
		return Double.isFinite(value) ? clamp(value, min, max) : d;
	}

	private static JsonObject section(JsonObject root, String key) {
		return root.has(key) && root.get(key).isJsonObject() ? root.getAsJsonObject(key) : new JsonObject();
	}
	private static boolean bool(JsonObject o, String k, boolean d) { try { return o.has(k) ? o.get(k).getAsBoolean() : d; } catch (Exception e) { return d; } }
	private static int integer(JsonObject o, String k, int d) { try { return o.has(k) ? o.get(k).getAsInt() : d; } catch (Exception e) { return d; } }
	private static double number(JsonObject o, String k, double d) { try { return o.has(k) ? o.get(k).getAsDouble() : d; } catch (Exception e) { return d; } }
	private static String string(JsonObject o, String k, String d) { try { return o.has(k) ? o.get(k).getAsString() : d; } catch (Exception e) { return d; } }
	private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
	private static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
}
