package com.tensquared.nyxeclipse;

import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Nyx's Eclipse — a black-sun relic of the shadow assassins.
 */
public class NyxEclipseItem extends Item {
	public static final float EXECUTE_DAMAGE = 5000.0F;
	private static final double SHADOWSTEP_RANGE = 128.0;
	private static final double BLINK_DISTANCE = 32.0;
	private static final double BLACK_SUN_RANGE = 256.0;
	private static final int SHADOWSTEP_COOLDOWN = 10;   // 0.5 s
	private static final int BLACK_SUN_COOLDOWN = 200;   // 10 s

	public NyxEclipseItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);

		if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}

		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.FAIL;
		}

		if (player.isShiftKeyDown()) {
			blackSun(serverLevel, serverPlayer);
			player.getCooldowns().addCooldown(stack, BLACK_SUN_COOLDOWN);
		} else {
			shadowstep(serverLevel, serverPlayer);
			player.getCooldowns().addCooldown(stack, SHADOWSTEP_COOLDOWN);
		}

		return InteractionResult.SUCCESS;
	}

	// ------------------------------------------------------------------
	// Right-click: Shadowstep Execution
	// ------------------------------------------------------------------
	private static void shadowstep(ServerLevel level, ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0F);
		Vec3 end = eye.add(look.scale(SHADOWSTEP_RANGE));

		LivingEntity target = findTarget(level, player, eye, end);
		Vec3 origin = player.position();

		if (target == null) {
			// No target: Void Blink straight ahead (passes through walls, like a shadow).
			Vec3 dest = origin.add(look.x * BLINK_DISTANCE, Math.max(look.y * BLINK_DISTANCE, 0.0), look.z * BLINK_DISTANCE);
			shadowBurst(level, origin);
			player.teleportTo(level, dest.x, dest.y, dest.z, Set.of(), player.getYRot(), player.getXRot(), false);
			player.resetFallDistance();
			shadowBurst(level, dest);
			level.playSound(null, dest.x, dest.y, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.5F);
			return;
		}

		// Appear directly behind the target, facing its back.
		Vec3 targetPos = target.position();
		float targetYaw = target.getYRot();
		double rad = Math.toRadians(targetYaw);
		Vec3 behind = new Vec3(targetPos.x + Math.sin(rad) * 1.5, targetPos.y, targetPos.z - Math.cos(rad) * 1.5);

		shadowBurst(level, origin);
		player.teleportTo(level, behind.x, behind.y, behind.z, Set.of(), targetYaw, 10.0F, false);
		player.resetFallDistance();

		execute(level, player, target);

		level.playSound(null, behind.x, behind.y, behind.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.4F);
		level.playSound(null, behind.x, behind.y, behind.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.6F, 1.8F);
		player.sendOverlayMessage(Component.literal("✦ Shadowstep ✦").withStyle(ChatFormatting.DARK_PURPLE));
	}

	@Nullable
	private static LivingEntity findTarget(ServerLevel level, Player player, Vec3 eye, Vec3 end) {
		AABB search = new AABB(eye, end).inflate(2.0);
		List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, search,
				e -> e != player && e.isAlive() && !e.isSpectator());

		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (LivingEntity e : candidates) {
			// Slightly fattened hitboxes so long-range aiming is forgiving.
			var hit = e.getBoundingBox().inflate(0.6).clip(eye, end);
			if (hit.isPresent()) {
				double d = eye.distanceToSqr(hit.get());
				if (d < bestDist) {
					bestDist = d;
					best = e;
				}
			}
		}
		return best;
	}

	/** Deletes a single target and feeds its life to the wielder. */
	public static void execute(ServerLevel level, ServerPlayer player, LivingEntity target) {
		Vec3 p = target.position();
		target.invulnerableTime = 0;
		target.hurtServer(level, level.damageSources().playerAttack(player), EXECUTE_DAMAGE);

		level.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y + target.getBbHeight() * 0.5, p.z, 1, 0, 0, 0, 0);
		level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y + target.getBbHeight() * 0.5, p.z, 40, 0.4, 0.6, 0.4, 0.15);
		level.sendParticles(ParticleTypes.SCULK_SOUL, p.x, p.y + 0.5, p.z, 10, 0.3, 0.5, 0.3, 0.05);

		player.heal(10.0F);
	}

	// ------------------------------------------------------------------
	// Sneak + right-click: Black Sun (mass destruction)
	// ------------------------------------------------------------------
	private static void blackSun(ServerLevel level, ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(BLACK_SUN_RANGE));
		BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		Vec3 impact = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();

		// The owner is always spared by their own Black Sun.
		EclipseScheduler.add(new BlackSun(level, player, impact));

		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1.0F, 0.5F);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 150, 0.6, 1.2, 0.6, 0.3);
	}

	// ------------------------------------------------------------------
	// Held passive: Veil of Night
	// ------------------------------------------------------------------
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (!(entity instanceof Player player)) return;
		if (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND) return;
		if (player.tickCount % 20 != 0) return;

		int dur = 60; // refreshed every second while held; fades 3 s after you put it away
		player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, dur, 0, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, dur, 2, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, dur, 3, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur, 2, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, dur, 0, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, dur, 1, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.SATURATION, dur, 0, true, false));

		Vec3 p = player.position();
		level.sendParticles(ParticleTypes.SMOKE, p.x, p.y + 0.2, p.z, 3, 0.25, 0.1, 0.25, 0.0);
	}

	private static void shadowBurst(ServerLevel level, Vec3 at) {
		level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1.0, at.z, 40, 0.4, 0.8, 0.4, 0.03);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.0, at.z, 60, 0.4, 0.8, 0.4, 0.2);
	}
}
