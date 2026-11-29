package com.tensquared.nightfall;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import eu.pb4.trinkets.api.TrinketSlotAccess;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Shadowmeld Ring (ring slot): crouch and stay still for 1.5 s to melt into the shadows.
 * While melded you are invisible and nearby mobs lose track of you. Moving or standing up breaks it.
 */
public class ShadowmeldRingItem extends ArtifactItem {
	public static final int MELD_DELAY_TICKS = 30;   // 1.5 s of crouching still
	public static final double FORGET_RANGE = 24.0;   // mobs this close stop hunting you

	private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
	private static final Map<UUID, Integer> STILL_TICKS = new HashMap<>();

	public ShadowmeldRingItem(Properties properties) {
		super(properties);
	}

	@Override
	public void tick(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
		if (!(entity.level() instanceof ServerLevel level)) return;
		if (!(entity instanceof Player player)) return;

		UUID id = player.getUUID();
		Vec3 pos = player.position();
		Vec3 last = LAST_POS.put(id, pos);
		boolean still = last != null && last.distanceToSqr(pos) < 0.0004;

		int ticks = (player.isShiftKeyDown() && still) ? STILL_TICKS.getOrDefault(id, 0) + 1 : 0;
		STILL_TICKS.put(id, ticks);

		if (ticks < MELD_DELAY_TICKS) return;

		if (ticks == MELD_DELAY_TICKS) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 0.8, pos.z, 25, 0.35, 0.5, 0.35, 0.02);
			player.sendOverlayMessage(Component.literal("☾ Shadowmelded ☽").withStyle(ChatFormatting.DARK_PURPLE));
		}

		// Short effect that keeps being refreshed, so it ends almost as soon as you move.
		if (ticks % 5 == 0) {
			player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 8, 0, true, false));
			for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FORGET_RANGE),
					m -> m.getTarget() == player)) {
				mob.setTarget(null);
			}
		}

		if (ticks % 10 == 0) {
			level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y + 0.1, pos.z, 2, 0.25, 0.05, 0.25, 0.0);
		}
	}

	@Override
	public void onUnequip(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
		STILL_TICKS.remove(entity.getUUID());
		LAST_POS.remove(entity.getUUID());
	}
}
