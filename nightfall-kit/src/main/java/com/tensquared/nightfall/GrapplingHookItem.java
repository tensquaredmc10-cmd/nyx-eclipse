package com.tensquared.nightfall;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Held Grappling Hook: HOLD right-click to stay hooked, release to let go (you keep your momentum).
 * Works from the offhand: hold to fly, release, then swing your mace.
 */
public class GrapplingHookItem extends Item {
	public GrapplingHookItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		player.startUsingItem(hand);
		if (player instanceof ServerPlayer serverPlayer) {
			GrapplingHook.fire(serverPlayer);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 72000; // effectively "as long as you hold the button"
	}

	/** True while the player is still holding right-click with a grappling hook. */
	public static boolean isHolding(Player player) {
		return player.isUsingItem() && player.getUseItem().getItem() instanceof GrapplingHookItem;
	}
}
