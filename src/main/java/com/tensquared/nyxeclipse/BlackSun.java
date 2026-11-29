package com.tensquared.nyxeclipse;

import java.util.List;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Black Sun: a collapsing star of shadow.
 *
 * Phase 1 (CHARGE): a black sun descends on the target point and grows. Everything
 *   within KILL_RADIUS is blinded, slowed and dragged toward it.
 * Phase 2 (COLLAPSE): it implodes. Every living thing in KILL_RADIUS is executed and a
 *   spherical crater of CRATER_RADIUS is eaten out of the world, top to bottom.
 */
public final class BlackSun implements EclipseScheduler.Task {
	// ---- Tuning ---------------------------------------------------------
	public static final int CHARGE_TICKS = 60;          // 3 s of the sun growing
	public static final double KILL_RADIUS = 80.0;      // everything in here dies
	public static final double PULL_RADIUS = 48.0;      // things in here get dragged in
	public static final int CRATER_RADIUS = 24;         // blocks of terrain erased
	public static final int LAYERS_PER_TICK = 3;        // crater carving speed (lower = less lag)
	public static final boolean DESTROY_TERRAIN = true;
	// ---------------------------------------------------------------------

	private final ServerLevel level;
	private final UUID owner;
	private final Vec3 center;
	private int age = 0;
	private int carveY;              // current layer being erased (top -> bottom)
	private boolean detonated = false;

	public BlackSun(ServerLevel level, ServerPlayer owner, Vec3 center) {
		this.level = level;
		this.owner = owner.getUUID();
		this.center = center;
		this.carveY = (int) Math.floor(center.y) + CRATER_RADIUS;
	}

	@Override
	public boolean tick(MinecraftServer server) {
		ServerPlayer player = server.getPlayerList().getPlayer(owner);
		age++;

		if (!detonated) {
			charge(player);
			if (age >= CHARGE_TICKS) {
				detonate(player);
				detonated = true;
			}
			return false;
		}

		if (!DESTROY_TERRAIN) return true;
		return carveLayers();
	}

	// ---------------------------------------------------------------------
	private void charge(ServerPlayer player) {
		double progress = (double) age / CHARGE_TICKS;
		double sunSize = 1.5 + progress * 7.0;

		// The black sun itself: a dense sphere of ink with a violet corona.
		int points = 40 + (int) (progress * 120);
		for (int i = 0; i < points; i++) {
			double u = level.getRandom().nextDouble() * 2 - 1;
			double t = level.getRandom().nextDouble() * Math.PI * 2;
			double s = Math.sqrt(1 - u * u);
			double x = center.x + s * Math.cos(t) * sunSize;
			double y = center.y + u * sunSize;
			double z = center.z + s * Math.sin(t) * sunSize;
			level.sendParticles(ParticleTypes.SQUID_INK, x, y, z, 1, 0, 0, 0, 0);
			if (i % 3 == 0) {
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y, z, 1, 0, 0, 0, 0.05);
			}
		}
		level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z, 20, sunSize * 0.4, sunSize * 0.4, sunSize * 0.4, 0.0);

		// Shadow being sucked in from far away.
		if (age % 2 == 0) {
			for (int i = 0; i < 30; i++) {
				double a = level.getRandom().nextDouble() * Math.PI * 2;
				double r = 20 + level.getRandom().nextDouble() * 30;
				level.sendParticles(ParticleTypes.REVERSE_PORTAL,
						center.x + Math.cos(a) * r, center.y - 2 + level.getRandom().nextDouble() * 8, center.z + Math.sin(a) * r,
						1, 0, 0, 0, 0.0);
			}
		}

		if (age % 20 == 1) {
			level.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 6.0F, 0.4F + (float) progress * 0.3F);
			level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 6.0F, 0.5F);
		}

		// Blind + drag everything in range.
		List<LivingEntity> victims = victims(player, KILL_RADIUS);
		for (LivingEntity v : victims) {
			if (age % 10 == 1) {
				v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
				v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
				v.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 4));
				v.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0));
			}
			double dist = v.position().distanceTo(center);
			if (dist < PULL_RADIUS && dist > 1.0) {
				Vec3 pull = center.subtract(v.position()).normalize().scale(0.25 + 0.6 * progress);
				v.setDeltaMovement(v.getDeltaMovement().scale(0.6).add(pull));
				v.hurtMarked = true;
			}
		}

		if (player != null && age == 1) {
			player.sendOverlayMessage(Component.literal("☀ THE BLACK SUN DESCENDS ☀").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
		}
	}

	// ---------------------------------------------------------------------
	private void detonate(ServerPlayer player) {
		// Owner is protected from the fall into their own crater.
		if (player != null) {
			player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, true, false));
			player.resetFallDistance();
		}

		int killed = 0;
		for (LivingEntity v : victims(player, KILL_RADIUS)) {
			v.invulnerableTime = 0;
			if (player != null) {
				v.hurtServer(level, level.damageSources().indirectMagic(player, player), NyxEclipseItem.EXECUTE_DAMAGE);
			} else {
				v.hurtServer(level, level.damageSources().magic(), NyxEclipseItem.EXECUTE_DAMAGE);
			}
			Vec3 p = v.position();
			level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y + 1, p.z, 25, 0.3, 0.6, 0.3, 0.1);
			if (!v.isAlive()) killed++;

			// Survivors (bosses with huge HP, creative players) are flung away.
			if (v.isAlive()) {
				Vec3 push = v.position().subtract(center).normalize().scale(4.0).add(0, 1.5, 0);
				v.setDeltaMovement(push);
				v.hurtMarked = true;
			}
		}

		// Implosion flash and shockwave rings.
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 12, 6, 6, 6, 0);
		level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y, center.z, 30, 8, 8, 8, 0);
		for (int ring = 1; ring <= 10; ring++) {
			double r = ring * (KILL_RADIUS / 10.0);
			int n = 30 + ring * 15;
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n;
				double x = center.x + Math.cos(a) * r;
				double z = center.z + Math.sin(a) * r;
				level.sendParticles(ParticleTypes.LARGE_SMOKE, x, center.y, z, 1, 0, 0.5, 0, 0.05);
				if (ring % 3 == 0 && i % 4 == 0) {
					level.sendParticles(ParticleTypes.EXPLOSION, x, center.y, z, 1, 0, 0, 0, 0);
				}
			}
		}

		level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 20.0F, 0.5F);
		level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 20.0F, 0.5F);
		level.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 20.0F, 0.6F);

		if (player != null) {
			player.sendOverlayMessage(Component.literal("☾ " + killed + " erased by the Black Sun ☽").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
		}
	}

	/** Erases a few horizontal slices of the crater sphere per tick. Returns true when done. */
	private boolean carveLayers() {
		int cx = (int) Math.floor(center.x);
		int cy = (int) Math.floor(center.y);
		int cz = (int) Math.floor(center.z);
		int r = CRATER_RADIUS;
		int bottom = Math.max(cy - r, level.getMinY());
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockState air = Blocks.AIR.defaultBlockState();

		for (int layer = 0; layer < LAYERS_PER_TICK; layer++) {
			if (carveY < bottom) return true;
			int y = carveY--;
			if (y > level.getMaxY()) continue;

			int dy = y - cy;
			int ringSq = r * r - dy * dy;
			if (ringSq < 0) continue;
			int ring = (int) Math.sqrt(ringSq);

			for (int dx = -ring; dx <= ring; dx++) {
				for (int dz = -ring; dz <= ring; dz++) {
					if (dx * dx + dz * dz > ringSq) continue;
					pos.set(cx + dx, y, cz + dz);
					BlockState state = level.getBlockState(pos);
					if (state.isAir()) continue;
					if (state.getDestroySpeed(level, pos) < 0) continue; // bedrock, barriers, portals
					level.setBlock(pos, air, Block.UPDATE_CLIENTS);
				}
			}

			// Dust kicked up at the crater wall for this layer.
			for (int i = 0; i < 12; i++) {
				double a = level.getRandom().nextDouble() * Math.PI * 2;
				level.sendParticles(ParticleTypes.LARGE_SMOKE, cx + Math.cos(a) * ring, y, cz + Math.sin(a) * ring, 1, 0.2, 0.2, 0.2, 0.02);
			}
		}
		return false;
	}

	private List<LivingEntity> victims(ServerPlayer player, double radius) {
		AABB box = new AABB(center, center).inflate(radius);
		double r2 = radius * radius;
		return level.getEntitiesOfClass(LivingEntity.class, box,
				e -> e != player && e.isAlive() && !e.isSpectator() && e.position().distanceToSqr(center) <= r2);
	}
}
