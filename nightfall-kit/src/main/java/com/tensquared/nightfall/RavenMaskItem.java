package com.tensquared.nightfall;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import eu.pb4.trinkets.api.TrinketSlotAccess;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Raven Mask (face slot): while airborne, tap sneak to dash where you're looking.
 * The dash ADDS to your momentum (great after a grapple) and does not reset fall distance (mace combos).
 * One dash per jump; it recharges when you touch the ground.
 */
public class RavenMaskItem extends ArtifactItem {
	public static final double DASH_POWER = 0.9;
	public static final double MAX_SPEED = 2.4;

	private static final Map<UUID, Boolean> WAS_SNEAKING = new HashMap<>();
	private static final Set<UUID> DASH_USED = new HashSet<>();

	public RavenMaskItem(Properties properties) {
		super(properties);
	}

	@Override
	public void tick(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
		if (!(entity.level() instanceof ServerLevel level)) return;
		if (!(entity instanceof Player player)) return;

		UUID id = player.getUUID();
		boolean sneaking = player.isShiftKeyDown();
		boolean pressedNow = sneaking && !WAS_SNEAKING.getOrDefault(id, false);
		WAS_SNEAKING.put(id, sneaking);

		if (player.onGround() || player.isInWater() || player.getAbilities().flying) {
			DASH_USED.remove(id);
			return;
		}

		if (!pressedNow || DASH_USED.contains(id)) return;
		DASH_USED.add(id);

		Vec3 look = player.getViewVector(1.0F);
		Vec3 velocity = player.getDeltaMovement().add(look.scale(DASH_POWER)).add(0, 0.15, 0);
		if (velocity.length() > MAX_SPEED) velocity = velocity.normalize().scale(MAX_SPEED);
		player.setDeltaMovement(velocity);
		player.hurtMarked = true;

		Vec3 p = player.position();
		level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y + 0.8, p.z, 20, 0.3, 0.4, 0.3, 0.02);
		level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y + 0.8, p.z, 6, 0.2, 0.3, 0.2, 0.02);
		level.playSound(null, p.x, p.y, p.z, SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.0F, 1.3F);
	}

	@Override
	public void onUnequip(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
		WAS_SNEAKING.remove(entity.getUUID());
		DASH_USED.remove(entity.getUUID());
	}
}
