package net.anad.indestructible;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Indestructible implements ModInitializer {
	private static final int ABSORPTION_DURATION_TICKS = 20 * 20;

	// เก็บ level ล่าสุดของแต่ละผู้เล่น เพื่อตรวจจับ level up
	private static final Map<UUID, Integer> lastLevelMap = new HashMap<>();
	private static final Identifier HEALTH_BONUS_ID =
			Identifier.fromNamespaceAndPath("indestructible", "health_bonus");

	@Override
	public void onInitialize() {
		IndestructibleConfig.load();
		IndestructibleCommands.register();

		ServerPlayerEvents.JOIN.register(player -> lastLevelMap.put(player.getUUID(), player.experienceLevel));
		ServerPlayerEvents.LEAVE.register(player -> lastLevelMap.remove(player.getUUID()));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> {
			lastLevelMap.put(player.getUUID(), player.experienceLevel);
			if (alive) return;

			AttributeInstance previous = oldPlayer.getAttribute(Attributes.MAX_HEALTH);
			AttributeInstance current = player.getAttribute(Attributes.MAX_HEALTH);
			if (previous == null || current == null) return;
			AttributeModifier earned = previous.getModifier(HEALTH_BONUS_ID);
			if (earned != null) {
				current.addOrReplacePermanentModifier(earned);
				player.setHealth(player.getMaxHealth());
			}
		});

		// ตรวจ level up ทุก tick
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				int currentLevel = player.experienceLevel;
				int lastLevel = lastLevelMap.getOrDefault(player.getUUID(), currentLevel);

				if (currentLevel > lastLevel) {
					int gained = currentLevel - lastLevel;
					addHealthBonus(player, gained * IndestructibleConfig.INSTANCE.heartsPerLevel);
				}
				lastLevelMap.put(player.getUUID(), currentLevel);
			}
		});

		// ฆ่า mob แล้วเติม HP เต็ม
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (entity instanceof Mob && damageSource.getEntity() instanceof ServerPlayer player && player.isAlive()) {
				if (player.getHealth() >= player.getMaxHealth()) {
					player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ABSORPTION_DURATION_TICKS));
				}
				player.setHealth(player.getMaxHealth());
			}
		});
	}

	private static void addHealthBonus(ServerPlayer player, double hearts) {
		AttributeInstance instance = player.getAttribute(Attributes.MAX_HEALTH);
		if (instance == null) return;

		// ดึง modifier เดิม (ถ้ามี) แล้วบวกเพิ่ม
		double currentBonus = 0;
		AttributeModifier existing = instance.getModifier(HEALTH_BONUS_ID);
		if (existing != null) {
			currentBonus = existing.amount();
			instance.removeModifier(HEALTH_BONUS_ID);
		}

		double newBonus = currentBonus + (hearts * 2.0); // 1 heart = 2 HP
		instance.addPermanentModifier(
				new AttributeModifier(HEALTH_BONUS_ID, newBonus, AttributeModifier.Operation.ADD_VALUE)
		);

		// เติม HP ให้เต็ม max ใหม่ด้วย
		player.setHealth(player.getMaxHealth());
	}
}
