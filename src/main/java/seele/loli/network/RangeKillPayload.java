package seele.loli.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import seele.loli.LoliTool;

/** Client -> server: left-clicked air while holding the universal tool; kill every entity in the view cone. */
public record RangeKillPayload() implements CustomPacketPayload {
	public static final RangeKillPayload INSTANCE = new RangeKillPayload();
	public static final Type<RangeKillPayload> TYPE = new Type<>(LoliTool.id("range_kill"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RangeKillPayload> STREAM_CODEC =
			StreamCodec.<RegistryFriendlyByteBuf, RangeKillPayload>unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
