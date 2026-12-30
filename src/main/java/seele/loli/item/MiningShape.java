package seele.loli.item;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/**
 * Shape of the area mined by one dig. Every shape is anchored at the targeted block and extends
 * into the block, away from the hit face, so nothing behind the target is ever touched.
 */
public enum MiningShape {
	/** (2r+1) x (2r+1) x (2r+1) cube: 0..2r along the hit direction, +/-r sideways and vertically. */
	CUBE,
	/** Sphere of radius r centred r blocks inside the hit face (inscribed in the cube). */
	SPHERE,
	/** Single (2r+1) x (2r+1) layer at the targeted block, perpendicular to the hit face. */
	PLANE;

	private static final MiningShape[] VALUES = values();

	public static MiningShape byId(int id) {
		return VALUES[Math.clamp(id, 0, VALUES.length - 1)];
	}

	public Component displayName() {
		return Component.translatable("shape.loli-tool." + name().toLowerCase(Locale.ROOT));
	}
}
