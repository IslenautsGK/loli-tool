package seele.loli.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import seele.loli.LoliTool;

/** Client -> server: change the mining radius of the held universal tool by {@code delta}. */
public record AdjustRangePayload(int delta) implements CustomPacketPayload {
	public static final Type<AdjustRangePayload> TYPE = new Type<>(LoliTool.id("adjust_range"));
	public static final StreamCodec<RegistryFriendlyByteBuf, AdjustRangePayload> STREAM_CODEC =
			StreamCodec.<RegistryFriendlyByteBuf, AdjustRangePayload, Integer>composite(ByteBufCodecs.VAR_INT,
					(AdjustRangePayload payload) -> payload.delta(),
					(Integer delta) -> new AdjustRangePayload(delta));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
