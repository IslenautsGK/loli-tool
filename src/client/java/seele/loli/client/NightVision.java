package seele.loli.client;

/** Client-side gamma override requested by a carried universal tool (0 = disabled). */
public final class NightVision {
	private static volatile float gamma;

	private NightVision() {
	}

	/** Configured gamma value, or 0 when night vision is not active. */
	public static float gamma() {
		return gamma;
	}

	public static void set(float value) {
		gamma = value;
	}
}
