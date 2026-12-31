package seele.loli.client.model;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 注册 3D OBJ 物品模型：在物品模型烘焙前替换 {@code loli-tool:universal_tool} 的模型。 */
public final class ObjModelLoader {
	private static final Logger LOGGER = Objects.requireNonNull(LoggerFactory.getLogger("loli-tool"));
	private static final Identifier ITEM_ID = Identifier.fromNamespaceAndPath("loli-tool", "universal_tool");
	private static final Identifier MODEL_ID = Identifier.fromNamespaceAndPath("loli-tool", "item/universal_tool");
	private static final String OBJ_RESOURCE = "/assets/loli-tool/obj/universal_tool.obj";

	@Nullable
	private static ObjMesh mesh;
	private static boolean loadAttempted;

	private ObjModelLoader() {
	}

	public static void register() {
		ModelLoadingPlugin.register(pluginContext -> {
			ObjMesh loaded = loadMesh();
			if (loaded == null) {
				return;
			}
			pluginContext.modifyItemModelBeforeBake().register((model, context) -> {
				if (ITEM_ID.equals(context.itemId())) {
					return new ObjItemModel.Unbaked(MODEL_ID, loaded);
				}
				return model;
			});
		});
	}

	private static synchronized @Nullable ObjMesh loadMesh() {
		if (!loadAttempted) {
			loadAttempted = true;
			try (InputStream stream = ObjModelLoader.class.getResourceAsStream(OBJ_RESOURCE)) {
				if (stream == null) {
					LOGGER.error("Missing OBJ model resource {}", OBJ_RESOURCE);
				} else {
					try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
						mesh = ObjMesh.parse(reader);
					}
				}
			} catch (IOException | RuntimeException e) {
				LOGGER.error("Failed to load OBJ model {}", OBJ_RESOURCE, e);
			}
		}
		return mesh;
	}
}
