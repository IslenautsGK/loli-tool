package seele.loli.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import seele.loli.LoliTool;

/** 客户端 -> 服务端：手持氪金萝莉左键点击空气，击杀视野锥形范围内的所有实体。 */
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
