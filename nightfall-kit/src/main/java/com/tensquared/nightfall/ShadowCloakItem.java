package com.tensquared.nightfall;

import eu.pb4.trinkets.api.TrinketSlotAccess;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/**
 * Shadow Cloak (back slot): the closer you are to death, the faster you move and the harder you hit.
 * At full health it does nothing; at 1 heart you get up to +100% speed and +150% melee damage.
 */
public class ShadowCloakItem extends ArtifactItem {
	public static final double MAX_SPEED_BONUS = 1.0;   // +100% movement speed at near-zero health
	public static final double MAX_DAMAGE_BONUS = 1.5;  // +150% attack damage at near-zero health

	private static final Identifier SPEED_ID = Identifier.fromNamespaceAndPath(NightfallKit.MOD_ID, "shadow_cloak_speed");
	private static final Identifier DAMAGE_ID = Identifier.fromNamespaceAndPath(NightfallKit.MOD_ID, "shadow_cloak_damage");

	public ShadowCloakItem(Properties properties) {
		super(properties);
	}

	@Override
	public void tick(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
		if (!(entity.level() instanceof ServerLevel level)) return;
		if (entity.tickCount % 5 != 0) return;

		// 0 at full health, 1 at zero health.
		float missing = 1.0F - Math.max(0.0F, Math.min(1.0F, entity.getHealth() / entity.getMaxHealth()));

		apply(entity, Attributes.MOVEMENT_SPEED, SPEED_ID, MAX_SPEED_BONUS * missing);
		apply(entity, Attributes.ATTACK_DAMAGE, DAMAGE_ID, MAX_DAMAGE_BONUS * missing);

		// Shadows bleed off you when you're badly hurt.
		if (missing >= 0.5F) {
			int count = (int) (missing * 8);
			level.sendParticles(ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + 1.0, entity.getZ(), count, 0.3, 0.5, 0.3, 0.01);
		}
	}

	@Override
	public void onUnequip(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
		remove(entity, Attributes.MOVEMENT_SPEED, SPEED_ID);
		remove(entity, Attributes.ATTACK_DAMAGE, DAMAGE_ID);
	}

	private static void apply(LivingEntity entity, Holder<Attribute> attribute, Identifier id, double amount) {
		AttributeInstance instance = entity.getAttribute(attribute);
		if (instance == null) return;
		instance.removeModifier(id);
		if (amount > 0.001) {
			instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	private static void remove(LivingEntity entity, Holder<Attribute> attribute, Identifier id) {
		AttributeInstance instance = entity.getAttribute(attribute);
		if (instance != null) instance.removeModifier(id);
	}
}
