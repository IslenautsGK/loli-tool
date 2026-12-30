package seele.loli.client;

/** 由携带的万能工具请求的客户端 gamma 亮度覆盖值（0 表示未启用）。 */
public final class NightVision {
	private static volatile float gamma;

	private NightVision() {
	}

	/** 配置的 gamma 亮度值；夜视未启用时为 0。 */
	public static float gamma() {
		return gamma;
	}

	public static void set(float value) {
		gamma = value;
	}
}
