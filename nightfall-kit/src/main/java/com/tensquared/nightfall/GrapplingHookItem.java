package com.tensquared.nightfall;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Held Grappling Hook: right-click to fire or release. Works from the offhand, so you can hold a mace too. */
public class GrapplingHookItem extends Item {
	public GrapplingHookItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			GrapplingHook.fire(serverPlayer);
		}
		return InteractionResult.SUCCESS;
	}
}
