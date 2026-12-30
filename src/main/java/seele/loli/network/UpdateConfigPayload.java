package seele.loli.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import seele.loli.LoliTool;
import seele.loli.item.MiningShape;
import seele.loli.item.ToolSettings;

/** Client -> server: replace the whole configuration of the held universal tool. */
public record UpdateConfigPayload(
		int range,
		int shape,
		boolean silkTouch,
		boolean autoSmelt,
		boolean mobAutoSmelt,
		boolean sameBlockOnly,
		boolean rangeKill,
		int killLength,
		int killWidth,
		boolean nightVision,
		float gamma) implements CustomPacketPayload {
	public static final Type<UpdateConfigPayload> TYPE = new Type<>(LoliTool.id("update_config"));

	@SuppressWarnings("null")
	public static final StreamCodec<RegistryFriendlyByteBuf, UpdateConfigPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, UpdateConfigPayload::range,
			ByteBufCodecs.VAR_INT, UpdateConfigPayload::shape,
			ByteBufCodecs.BOOL, UpdateConfigPayload::silkTouch,
			ByteBufCodecs.BOOL, UpdateConfigPayload::autoSmelt,
			ByteBufCodecs.BOOL, UpdateConfigPayload::mobAutoSmelt,
			ByteBufCodecs.BOOL, UpdateConfigPayload::sameBlockOnly,
			ByteBufCodecs.BOOL, UpdateConfigPayload::rangeKill,
			ByteBufCodecs.VAR_INT, UpdateConfigPayload::killLength,
			ByteBufCodecs.VAR_INT, UpdateConfigPayload::killWidth,
			ByteBufCodecs.BOOL, UpdateConfigPayload::nightVision,
			ByteBufCodecs.FLOAT, UpdateConfigPayload::gamma,
			UpdateConfigPayload::new);

	public static UpdateConfigPayload of(ToolSettings settings, boolean silkTouch) {
		return new UpdateConfigPayload(settings.range(), settings.shape().ordinal(), silkTouch, settings.autoSmelt(),
				settings.mobAutoSmelt(), settings.sameBlockOnly(), settings.rangeKill(), settings.killLength(),
				settings.killWidth(), settings.nightVision(), settings.gamma());
	}

	public ToolSettings toSettings() {
		return new ToolSettings(range, MiningShape.byId(shape), autoSmelt, mobAutoSmelt, sameBlockOnly, rangeKill,
				killLength, killWidth, nightVision, gamma).clamped();
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
