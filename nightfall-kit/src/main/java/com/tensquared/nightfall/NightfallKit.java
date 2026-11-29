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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class NightfallKit implements ModInitializer {
	public static final String MOD_ID = "nightfall_kit";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);


	public static Item SHADOW_CLOAK;
	public static Item GRAPPLING_HOOK;
	public static Item ASSASSINS_MASK;
	public static Item SHADOWMELD_RING;
	public static Item HOLLOW_STEPS;
	public static Item MIRAGE_PENDANT;

	private static final List<Item> ALL = new ArrayList<>();

	@Override
	public void onInitialize() {
		SHADOW_CLOAK = register("shadow_cloak", ShadowCloakItem::new, "Trinket slot: Back",
				"The closer you are to death, the faster you move", "and the harder you strike.");
		GRAPPLING_HOOK = register("grappling_hook", GrapplingHookItem::new, "Hold in either hand (offhand + mace!)",
				"Right-click: hook a block or entity and fly to it, keeping your momentum.", "Sneak + right-click an entity: drag it to you. Right-click again: let go.");
		ASSASSINS_MASK = register("assassins_mask", ArtifactItem::new, "Trinket slot: Face",
				"Every kill: vanish for 3 seconds,", "gain Speed II and heal 2 hearts.");
		SHADOWMELD_RING = register("shadowmeld_ring", ShadowmeldRingItem::new, "Trinket slot: Ring",
				"Crouch and stay still to melt into the shadows:", "invisible, and nearby mobs lose track of you.");
		HOLLOW_STEPS = register("hollow_steps", HollowStepsItem::new, "Trinket slot: Shoes",
				"Step up full blocks, move 25% faster,", "never take fall damage.");
		MIRAGE_PENDANT = register("mirage_pendant", MiragePendantItem::new, "Trinket slot: Necklace",
				"When hit in melee, blink behind your attacker.", "4 second cooldown.");

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			for (Item item : ALL) output.accept(item);
		});

		ServerTickEvents.END_SERVER_TICK.register(GrapplingHook::tick);

		ServerLivingEntityEvents.ALLOW_DAMAGE.register(NightfallKit::allowDamage);
		ServerLivingEntityEvents.AFTER_DEATH.register(NightfallKit::afterDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(MiragePendantItem::afterDamage);
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, String slotLabel, String line1, String line2) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, name));
		List<Component> lore = new ArrayList<>();
		lore.add(Component.literal(slotLabel).withStyle(ChatFormatting.DARK_GRAY));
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
	// Hollow Steps (no fall damage)
	// ------------------------------------------------------------------
	private static boolean allowDamage(LivingEntity target, DamageSource source, float amount) {
		return !(source.is(DamageTypes.FALL) && ArtifactItem.isWearing(target, HOLLOW_STEPS));
	}

	// ------------------------------------------------------------------
	// Assassin's Mask (vanish on kill)
	// ------------------------------------------------------------------
	private static void afterDeath(LivingEntity victim, DamageSource source) {
		if (!(source.getEntity() instanceof ServerPlayer player) || player == victim) return;
		if (!ArtifactItem.isWearing(player, ASSASSINS_MASK)) return;
		if (!(player.level() instanceof ServerLevel level)) return;

		player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, true, false));
		player.heal(4.0F);

		Vec3 p = player.position();
		level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y + 1.0, p.z, 35, 0.4, 0.7, 0.4, 0.03);
		level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y + 1.0, p.z, 10, 0.3, 0.5, 0.3, 0.05);
		level.playSound(null, p.x, p.y, p.z, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.8F, 1.2F);
		player.sendOverlayMessage(Component.literal("☾ Vanish ☽").withStyle(ChatFormatting.DARK_PURPLE));
	}
}
