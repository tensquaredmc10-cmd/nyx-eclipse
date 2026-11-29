package com.tensquared.nightfall;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class NightfallKit implements ModInitializer {
	public static final String MOD_ID = "nightfall_kit";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);


	public static Item SHADOW_CLOAK;
	public static Item GRAPPLING_HOOK;
	public static Item RAVEN_MASK;
	public static Item SHADOWMELD_RING;
	public static Item HOLLOW_STEPS;
	public static Item BLOODFANG_PENDANT;

	private static final List<Item> ALL = new ArrayList<>();

	@Override
	public void onInitialize() {
		SHADOW_CLOAK = register("shadow_cloak", ShadowCloakItem::new, "Trinket slot: Back",
				"Below full health you move a little faster", "and hit a little harder (up to +30% / +40%).");
		GRAPPLING_HOOK = register("grappling_hook", GrapplingHookItem::new, "Hold in either hand (offhand + mace!)",
				"Right-click: hook a block or entity and fly to it, keeping your momentum.", "Sneak + right-click an entity: drag it to you. Right-click again: let go.");
		RAVEN_MASK = register("raven_mask", RavenMaskItem::new, "Trinket slot: Face",
				"In the air, tap sneak to dash where you look.", "Keeps your momentum. Recharges when you land.");
		SHADOWMELD_RING = register("shadowmeld_ring", ShadowmeldRingItem::new, "Trinket slot: Ring",
				"Crouch and stay still to melt into the shadows:", "invisible, and nearby mobs lose track of you.");
		HOLLOW_STEPS = register("hollow_steps", HollowStepsItem::new, "Trinket slot: Shoes",
				"Step up full blocks, move 10% faster,", "take half fall damage.");
		BLOODFANG_PENDANT = register("bloodfang_pendant", BloodfangPendantItem::new, "Trinket slot: Necklace",
				"Your melee hits heal you for 10%", "of the damage they deal.");

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			for (Item item : ALL) output.accept(item);
		});

		ServerTickEvents.END_SERVER_TICK.register(GrapplingHook::tick);

		ServerLivingEntityEvents.AFTER_DAMAGE.register(BloodfangPendantItem::afterDamage);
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
}
