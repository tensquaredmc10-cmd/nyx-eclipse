package com.tensquared.nightfall;

import eu.pb4.trinkets.api.TrinketSlotAccess;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Eye of Nyx (necklace slot): every living thing within 48 blocks glows through walls,
 * and your action bar tracks the nearest other player.
 */
public class EyeOfNyxItem extends ArtifactItem {
	public static final double SIGHT_RANGE = 48.0;

	public EyeOfNyxItem(Properties properties) {
		super(properties);
	}

	@Override
	public void tick(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
		if (!(entity.level() instanceof ServerLevel level)) return;
		if (!(entity instanceof Player wearer)) return;
		if (entity.tickCount % 20 != 0) return;

		wearer.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));

		double r2 = SIGHT_RANGE * SIGHT_RANGE;
		Player nearest = null;
		double nearestDist = Double.MAX_VALUE;

		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, wearer.getBoundingBox().inflate(SIGHT_RANGE),
				e -> e != wearer && e.isAlive() && !e.isSpectator() && e.distanceToSqr(wearer) <= r2)) {
			e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, true, false));
			if (e instanceof Player p) {
				double d = p.distanceToSqr(wearer);
				if (d < nearestDist) {
					nearestDist = d;
					nearest = p;
				}
			}
		}

		if (nearest != null) {
			int dist = (int) Math.sqrt(nearestDist);
			wearer.sendOverlayMessage(Component.literal("👁 " + nearest.getName().getString() + " — " + dist + " blocks " + direction(wearer, nearest))
					.withStyle(ChatFormatting.DARK_PURPLE));
		}
	}

	/** A simple arrow showing where the target is relative to where you're looking. */
	private static String direction(Player from, Player to) {
		double dx = to.getX() - from.getX();
		double dz = to.getZ() - from.getZ();
		double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
		double rel = ((targetYaw - from.getYRot()) % 360 + 540) % 360 - 180; // -180..180
		if (Math.abs(rel) < 22.5) return "↑";
		if (Math.abs(rel) > 157.5) return "↓";
		if (rel > 0) return rel < 67.5 ? "↗" : rel < 112.5 ? "→" : "↘";
		return rel > -67.5 ? "↖" : rel > -112.5 ? "←" : "↙";
	}
}
