package com.tensquared.nyxeclipse;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class NyxEclipseMod implements ModInitializer {
	public static final String MOD_ID = "nyx_eclipse";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final ResourceKey<Item> NYX_ECLIPSE_KEY =
			ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "nyx_eclipse"));

	private static final AttributeModifier GOD_DAMAGE = new AttributeModifier(
			Identifier.fromNamespaceAndPath(MOD_ID, "god_damage"), 2047.0, AttributeModifier.Operation.ADD_VALUE);
	private static final AttributeModifier SHADOW_SPEED = new AttributeModifier(
			Identifier.fromNamespaceAndPath(MOD_ID, "shadow_speed"), 12.0, AttributeModifier.Operation.ADD_VALUE);
	private static final AttributeModifier LONG_REACH = new AttributeModifier(
			Identifier.fromNamespaceAndPath(MOD_ID, "long_reach"), 6.0, AttributeModifier.Operation.ADD_VALUE);

	public static Item NYX_ECLIPSE;

	@Override
	public void onInitialize() {
		NYX_ECLIPSE = Registry.register(BuiltInRegistries.ITEM, NYX_ECLIPSE_KEY, new NyxEclipseItem(
				new Item.Properties()
						.setId(NYX_ECLIPSE_KEY)
						.stacksTo(1)
						.rarity(Rarity.EPIC)
						.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
						.component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
								.add(Attributes.ATTACK_DAMAGE, GOD_DAMAGE, EquipmentSlotGroup.MAINHAND)
								.add(Attributes.ATTACK_SPEED, SHADOW_SPEED, EquipmentSlotGroup.MAINHAND)
								.add(Attributes.ENTITY_INTERACTION_RANGE, LONG_REACH, EquipmentSlotGroup.MAINHAND)
								.build())
						.component(DataComponents.LORE, new ItemLore(List.of(
								Component.literal("The black sun that ends all light.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC),
								Component.literal(""),
								Component.literal("Right-click: ").withStyle(ChatFormatting.GRAY)
										.append(Component.literal("Shadowstep Execution").withStyle(ChatFormatting.LIGHT_PURPLE)),
								Component.literal("  Blink behind your target and erase it.").withStyle(ChatFormatting.DARK_GRAY),
								Component.literal("Sneak + Right-click: ").withStyle(ChatFormatting.GRAY)
										.append(Component.literal("Black Sun").withStyle(ChatFormatting.DARK_RED)),
								Component.literal("  Call down a dying star. Nothing within 80 blocks survives.").withStyle(ChatFormatting.DARK_GRAY),
								Component.literal("Held: ").withStyle(ChatFormatting.GRAY)
										.append(Component.literal("Veil of Night").withStyle(ChatFormatting.DARK_AQUA)),
								Component.literal("  Unseen, unstoppable, unkillable.").withStyle(ChatFormatting.DARK_GRAY)
						)))
		));

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> output.accept(NYX_ECLIPSE));

		ServerTickEvents.END_SERVER_TICK.register(EclipseScheduler::tick);
	}
}
