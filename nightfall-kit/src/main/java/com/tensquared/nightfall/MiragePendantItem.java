package com.tensquared.nightfall;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Mirage Pendant (necklace slot): when something hits you in melee, you leave a shadow behind
 * and blink directly behind your attacker, facing its back. 4 second cooldown.
 */
public class MiragePendantItem extends ArtifactItem {
	public static final int COOLDOWN_TICKS = 80;

	private static final Map<UUID, Integer> NEXT_USE = new HashMap<>();

	public MiragePendantItem(Properties properties) {
		super(properties);
	}

	/** Hooked to ServerLivingEntityEvents.AFTER_DAMAGE. */
	public static void afterDamage(LivingEntity victim, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
		if (!(victim instanceof ServerPlayer player) || !player.isAlive()) return;
		Entity attacker = source.getEntity();
		if (attacker == null || attacker == player || source.getDirectEntity() != attacker) return; // melee only
		if (!ArtifactItem.isWearing(player, NightfallKit.MIRAGE_PENDANT)) return;
		if (!(player.level() instanceof ServerLevel level) || attacker.level() != level) return;
		if (player.distanceToSqr(attacker) > 8 * 8) return;

		int now = level.getServer().getTickCount();
		if (now < NEXT_USE.getOrDefault(player.getUUID(), 0)) return;
		NEXT_USE.put(player.getUUID(), now + COOLDOWN_TICKS);

		Vec3 from = player.position();
		float yaw = attacker.getYRot();
		double rad = Math.toRadians(yaw);
		Vec3 behind = new Vec3(attacker.getX() + Math.sin(rad) * 1.6, attacker.getY(), attacker.getZ() - Math.cos(rad) * 1.6);

		level.sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y + 1.0, from.z, 30, 0.3, 0.6, 0.3, 0.02);
		player.teleportTo(level, behind.x, behind.y, behind.z, Set.of(), yaw, 15.0F, false);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, behind.x, behind.y + 1.0, behind.z, 40, 0.3, 0.6, 0.3, 0.2);
		level.playSound(null, behind.x, behind.y, behind.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.4F);
		player.sendOverlayMessage(Component.literal("☾ Mirage ☽").withStyle(ChatFormatting.DARK_PURPLE));
	}
}
