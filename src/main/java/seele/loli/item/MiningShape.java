package seele.loli.item;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/**
 * 一次挖掘所覆盖区域的形状。立方体与平面以目标方块为锚点，沿背离所点击面的方向向方块内部延伸，
 * 因此绝不会触及目标方块背后的方块；球体以目标方块为中心。
 */
public enum MiningShape {
	/** (2r+1) × (2r+1) × (2r+1) 立方体：沿挖掘方向 0..2r，横向与纵向 ±r。 */
	CUBE,
	/** 半径为 r 的球体，以目标方块为中心（三轴均为 ±r）。 */
	SPHERE,
	/** 目标方块处垂直于所点击面的单层，尺寸为 (2r+1) × (2r+1)。 */
	PLANE;

	public static MiningShape byId(int id) {
		var values = values();
		return values[Math.clamp(id, 0, values.length - 1)];
	}

	public Component displayName() {
		return Component.translatable("shape.loli-tool." + name().toLowerCase(Locale.ROOT));
	}
}
