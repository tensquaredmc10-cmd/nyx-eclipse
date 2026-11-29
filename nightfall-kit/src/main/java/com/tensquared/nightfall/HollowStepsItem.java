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

/** Hollow Steps (shoes slot): walk up full blocks, +10% speed, +3 safe fall distance, half fall damage. */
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
				new AttributeModifier(id.withSuffix("nightfall_kit/speed"), 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		consumer.accept(Attributes.SAFE_FALL_DISTANCE,
				new AttributeModifier(id.withSuffix("nightfall_kit/safe_fall"), 3.0, AttributeModifier.Operation.ADD_VALUE));
		consumer.accept(Attributes.FALL_DAMAGE_MULTIPLIER,
				new AttributeModifier(id.withSuffix("nightfall_kit/fall_damage"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	}
}
