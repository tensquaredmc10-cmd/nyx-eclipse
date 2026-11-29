package com.tensquared.nightfall;

import eu.pb4.trinkets.api.TrinketsApi;
import eu.pb4.trinkets.api.callback.TrinketCallback;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/** Base class for every Nightfall artifact. Being a TrinketCallback makes Trinkets call tick/equip hooks. */
public class ArtifactItem extends Item implements TrinketCallback {
	public ArtifactItem(Properties properties) {
		super(properties);
	}

	/** True if the entity has this artifact in one of its trinket slots. */
	public static boolean isWearing(LivingEntity entity, Item item) {
		try {
			return TrinketsApi.getAttachment(entity).isEquipped(item);
		} catch (RuntimeException e) {
			return false;
		}
	}
}
