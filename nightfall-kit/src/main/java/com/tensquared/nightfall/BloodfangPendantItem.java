package com.tensquared.nightfall;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Bloodfang Pendant (necklace slot): your melee hits heal you for 10% of the damage dealt. */
public class BloodfangPendantItem extends ArtifactItem {
	public static final float LIFESTEAL = 0.10F;

	public BloodfangPendantItem(Properties properties) {
		super(properties);
	}

	/** Hooked to ServerLivingEntityEvents.AFTER_DAMAGE. */
	public static void afterDamage(LivingEntity victim, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
		if (blocked || damageTaken <= 0) return;
		if (!(source.getEntity() instanceof ServerPlayer player) || player == victim) return;
		if (source.getDirectEntity() != player) return; // melee only
		if (!ArtifactItem.isWearing(player, NightfallKit.BLOODFANG_PENDANT)) return;
		if (!(player.level() instanceof ServerLevel level)) return;

		player.heal(damageTaken * LIFESTEAL);
		level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ(), 4, 0.2, 0.2, 0.2, 0.1);
		level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2.1, player.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
	}
}
