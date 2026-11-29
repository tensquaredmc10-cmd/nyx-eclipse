package com.tensquared.nightfall;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Sent client -> server when the Grapple key is pressed. */
public final class GrapplePayload implements CustomPacketPayload {
	public static final GrapplePayload INSTANCE = new GrapplePayload();
	public static final CustomPacketPayload.Type<GrapplePayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NightfallKit.MOD_ID, "grapple"));
	public static final StreamCodec<RegistryFriendlyByteBuf, GrapplePayload> CODEC = StreamCodec.unit(INSTANCE);

	private GrapplePayload() {}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
