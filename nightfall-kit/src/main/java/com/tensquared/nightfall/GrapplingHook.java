package com.tensquared.nightfall;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Grappling Hook (held item, HOLD right-click, no cooldown).
 * - Aim at a block or entity: you are reeled toward it. Your current momentum is kept and added to the pull,
 *   and your fall distance is NOT reset, so you can chain it into a mace smash.
 * - Sneak + right-click an entity: you yank the entity to you instead.
 * - Let go of right-click to release (you keep all your speed).
 */
public final class GrapplingHook {
	public static final double RANGE = 32.0;
	public static final int MAX_PULL_TICKS = 200; // safety limit; normally you release by letting go
	public static final double PULL_ACCEL = 0.4;     // speed added toward the anchor each tick
	public static final double MAX_SPEED = 2.4;       // cap so you don't fly into orbit
	public static final double YANK_SPEED = 1.4;

	private record Pull(UUID player, ServerLevel level, @Nullable Entity anchorEntity, Vec3 anchorPoint, boolean yankTarget, int startTick) {}

	private static final List<Pull> ACTIVE = new ArrayList<>();

	private GrapplingHook() {}

	/** Called on the server when the player presses the Grapple key. */
	public static void fire(ServerPlayer player) {
		// A new press always replaces the old hook.
		ACTIVE.removeIf(p -> p.player().equals(player.getUUID()));

		int now = player.level().getServer().getTickCount();

		ServerLevel level = (ServerLevel) player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(RANGE));

		BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 blockEnd = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();

		// Entities in front of the block we hit take priority.
		Entity target = findEntity(level, player, eye, blockEnd);

		if (target != null) {
			boolean yank = player.isShiftKeyDown();
			ACTIVE.add(new Pull(player.getUUID(), level, target, target.position(), yank, now));
		} else if (blockHit.getType() != HitResult.Type.MISS) {
			ACTIVE.add(new Pull(player.getUUID(), level, null, blockHit.getLocation(), false, now));
		} else {
			player.sendOverlayMessage(Component.literal("Nothing to grab").withStyle(ChatFormatting.DARK_GRAY));
			return;
		}

		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1.0F, 0.6F);
	}

	@Nullable
	private static Entity findEntity(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 end) {
		AABB search = new AABB(eye, end).inflate(1.5);
		Entity best = null;
		double bestDist = Double.MAX_VALUE;
		for (Entity e : level.getEntities(player, search, e -> e.isAlive() && !e.isSpectator() && e.isPickable())) {
			var hit = e.getBoundingBox().inflate(0.5).clip(eye, end);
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

	public static void tick(MinecraftServer server) {
		if (ACTIVE.isEmpty()) return;
		int now = server.getTickCount();

		ACTIVE.removeIf(pull -> {
			ServerPlayer player = server.getPlayerList().getPlayer(pull.player());
			if (player == null || !player.isAlive() || player.level() != pull.level()) return true;
			if (now - pull.startTick() > MAX_PULL_TICKS) return true;
			if (!GrapplingHookItem.isHolding(player)) return true; // released the button

			Entity anchorEntity = pull.anchorEntity();
			if (anchorEntity != null && (!anchorEntity.isAlive() || anchorEntity.level() != pull.level())) return true;

			Vec3 anchor = anchorEntity != null
					? anchorEntity.position().add(0, anchorEntity.getBbHeight() * 0.5, 0)
					: pull.anchorPoint();

			ServerLevel level = pull.level();
			Vec3 hand = player.position().add(0, player.getBbHeight() * 0.6, 0);
			drawRope(level, hand, anchor);

			if (pull.yankTarget() && anchorEntity != null) {
				// Drag the target to the player.
				Vec3 toPlayer = hand.subtract(anchor);
				if (toPlayer.length() < 2.0) return true;
				anchorEntity.setDeltaMovement(toPlayer.normalize().scale(YANK_SPEED).add(0, 0.1, 0));
				anchorEntity.hurtMarked = true;
				if (anchorEntity instanceof LivingEntity living) living.resetFallDistance();
				return false;
			}

			// Reel the player toward the anchor, ADDING to the momentum they already have.
			Vec3 toAnchor = anchor.subtract(player.position());
			if (toAnchor.length() < 1.8) {
				return true; // arrive and let go: keep every bit of speed (great for a mace smash)
			}
			Vec3 velocity = player.getDeltaMovement().add(toAnchor.normalize().scale(PULL_ACCEL));
			if (velocity.length() > MAX_SPEED) velocity = velocity.normalize().scale(MAX_SPEED);
			player.setDeltaMovement(velocity);
			player.hurtMarked = true;
			// Fall distance is intentionally left alone so mace damage still builds up.
			return false;
		});
	}

	private static void drawRope(ServerLevel level, Vec3 from, Vec3 to) {
		Vec3 diff = to.subtract(from);
		int steps = Math.min(48, (int) (diff.length() * 1.5));
		for (int i = 0; i <= steps; i++) {
			Vec3 p = from.add(diff.scale((double) i / Math.max(1, steps)));
			level.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
		level.sendParticles(ParticleTypes.SQUID_INK, to.x, to.y, to.z, 2, 0.1, 0.1, 0.1, 0);
	}
}
