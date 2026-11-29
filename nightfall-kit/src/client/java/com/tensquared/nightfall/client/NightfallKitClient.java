package com.tensquared.nightfall.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.tensquared.nightfall.GrapplePayload;
import com.tensquared.nightfall.NightfallKit;

public class NightfallKitClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(NightfallKit.MOD_ID, "artifacts"));
		KeyMapping grapple = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.nightfall_kit.grapple", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.getConnection() == null) return;
			while (grapple.consumeClick()) {
				ClientPlayNetworking.send(GrapplePayload.INSTANCE);
			}
		});
	}
}
