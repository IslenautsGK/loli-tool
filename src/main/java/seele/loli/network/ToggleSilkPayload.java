package seele.loli.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import seele.loli.LoliTool;

/** Client -> server: toggle Silk Touch mode of the held universal tool. */
public record ToggleSilkPayload() implements CustomPacketPayload {
	public static final ToggleSilkPayload INSTANCE = new ToggleSilkPayload();
	public static final Type<ToggleSilkPayload> TYPE = new Type<>(LoliTool.id("toggle_silk"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ToggleSilkPayload> STREAM_CODEC =
			StreamCodec.<RegistryFriendlyByteBuf, ToggleSilkPayload>unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
