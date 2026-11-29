package com.tensquared.nightfall;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class NightfallKit implements ModInitializer {
	public static final String MOD_ID = "nightfall_kit";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final float BACKSTAB_MULTIPLIER = 3.0F;
	public static final int WARD_COOLDOWN_TICKS = 20 * 90; // 90 s

	public static Item SHADOW_CLOAK;
	public static Item GRAPPLING_HOOK;
	public static Item ASSASSINS_MASK;
	public static Item ECLIPSE_WARD;
	public static Item HOLLOW_STEPS;
	public static Item EYE_OF_NYX;

	private static final List<Item> ALL = new ArrayList<>();

	/** Guards re-entrant damage when the mask re-applies a boosted backstab. */
	private static boolean applyingBackstab = false;

	@Override
	public void onInitialize() {
		SHADOW_CLOAK = register("shadow_cloak", ShadowCloakItem::new, "Back",
				"The closer you are to death, the faster you move", "and the harder you strike.");
		GRAPPLING_HOOK = register("grappling_hook", ArtifactItem::new, "Glove",
				"Press G: hook a block or entity and fly to it.", "Sneak + G on an entity: drag it to you. G again: let go.");
		ASSASSINS_MASK = register("assassins_mask", ArtifactItem::new, "Face",
				"Melee hits from behind deal triple damage.", "");
		ECLIPSE_WARD = register("eclipse_ward", ArtifactItem::new, "Ring",
				"Cheat death: full heal and vanish instead of dying.", "Recharges in 90 seconds.");
		HOLLOW_STEPS = register("hollow_steps", HollowStepsItem::new, "Shoes",
				"Step up full blocks, move 25% faster,", "never take fall damage.");
		EYE_OF_NYX = register("eye_of_nyx", EyeOfNyxItem::new, "Necklace",
				"Everything within 48 blocks glows through walls.", "Tracks the nearest player.");

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			for (Item item : ALL) output.accept(item);
		});

		// Grapple key networking.
		PayloadTypeRegistry.serverboundPlay().register(GrapplePayload.TYPE, GrapplePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(GrapplePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			player.level().getServer().execute(() -> GrapplingHook.fire(player));
		});

		ServerTickEvents.END_SERVER_TICK.register(GrapplingHook::tick);

		ServerLivingEntityEvents.ALLOW_DAMAGE.register(NightfallKit::allowDamage);
		ServerLivingEntityEvents.ALLOW_DEATH.register(NightfallKit::allowDeath);
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, String slot, String line1, String line2) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, name));
		List<Component> lore = new ArrayList<>();
		lore.add(Component.literal("Trinket slot: " + slot).withStyle(ChatFormatting.DARK_GRAY));
		lore.add(Component.literal(line1).withStyle(ChatFormatting.GRAY));
		if (!line2.isEmpty()) lore.add(Component.literal(line2).withStyle(ChatFormatting.GRAY));

		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties()
				.setId(key)
				.stacksTo(1)
				.rarity(Rarity.EPIC)
				.component(DataComponents.LORE, new ItemLore(lore))));
		ALL.add(item);
		return item;
	}

	// ------------------------------------------------------------------
	// Assassin's Mask (backstab) + Hollow Steps (no fall damage)
	// ------------------------------------------------------------------
	private static boolean allowDamage(LivingEntity target, DamageSource source, float amount) {
		// Hollow Steps: no fall damage.
		if (source.is(DamageTypes.FALL) && ArtifactItem.isWearing(target, HOLLOW_STEPS)) {
			return false;
		}

		if (applyingBackstab) return true;

		Entity attacker = source.getEntity();
		if (!(attacker instanceof Player player)) return true;
		if (source.getDirectEntity() != player) return true; // melee only, no arrows
		if (!ArtifactItem.isWearing(player, ASSASSINS_MASK)) return true;
		if (!(target.level() instanceof ServerLevel level)) return true;

		// Is the attacker behind the target? Compare the target's facing with the direction to the attacker.
		Vec3 facing = Vec3.directionFromRotation(0.0F, target.getYRot());
		Vec3 toAttacker = new Vec3(player.getX() - target.getX(), 0, player.getZ() - target.getZ()).normalize();
		if (facing.dot(toAttacker) > -0.35) return true;

		applyingBackstab = true;
		try {
			target.hurtServer(level, source, amount * BACKSTAB_MULTIPLIER);
		} finally {
			applyingBackstab = false;
		}
		level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 20, 0.3, 0.3, 0.3, 0.4);
		level.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 8, 0.2, 0.2, 0.2, 0.05);
		level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.6F);
		player.sendOverlayMessage(Component.literal("✦ Backstab ✦").withStyle(ChatFormatting.DARK_RED));
		return false; // the boosted hit replaced the normal one
	}

	// ------------------------------------------------------------------
	// Eclipse Ward (cheat death)
	// ------------------------------------------------------------------
	private static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
		if (!(entity instanceof ServerPlayer player)) return true;
		if (!ArtifactItem.isWearing(player, ECLIPSE_WARD)) return true;

		ItemStack wardStack = new ItemStack(ECLIPSE_WARD);
		if (player.getCooldowns().isOnCooldown(wardStack)) return true;

		ServerLevel level = (ServerLevel) player.level();
		player.setHealth(player.getMaxHealth());
		player.removeAllEffects();
		player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 4));
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 2));
		player.resetFallDistance();
		player.getCooldowns().addCooldown(wardStack, WARD_COOLDOWN_TICKS);

		level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1, player.getZ(), 80, 0.6, 1.0, 0.6, 0.05);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 120, 0.6, 1.0, 0.6, 0.3);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 0.5F);

		// Blind everyone close by so you can slip away.
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0), e -> e != player)) {
			e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
		}

		player.sendOverlayMessage(Component.literal("☾ The Eclipse Ward breaks your fall into death ☽").withStyle(ChatFormatting.DARK_PURPLE));
		return false;
	}
}
