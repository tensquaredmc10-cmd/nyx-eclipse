package com.tensquared.nightfall;

import java.util.function.BiConsumer;

import eu.pb4.trinkets.api.TrinketSlotAccess;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** Hollow Steps (shoes slot): walk up full blocks, move faster, never take fall damage. */
public class HollowStepsItem extends ArtifactItem {
	public HollowStepsItem(Properties properties) {
		super(properties);
	}

	@Override
	public void forEachTrinketModifier(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity, Identifier id,
			BiConsumer<Holder<Attribute>, AttributeModifier> consumer) {
		consumer.accept(Attributes.STEP_HEIGHT,
				new AttributeModifier(id.withSuffix("nightfall_kit/step_height"), 1.0, AttributeModifier.Operation.ADD_VALUE));
		consumer.accept(Attributes.MOVEMENT_SPEED,
				new AttributeModifier(id.withSuffix("nightfall_kit/speed"), 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	}
	// Fall-damage immunity is handled in NightfallKit (damage event).
}
