package seele.loli.client.model;

import java.util.List;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * 将 {@link ObjMesh} 烘焙结果作为普通物品模型提交。
 * 与 {@link CuboidItemModelWrapper} 行为一致：支持附魔光效、物品展示变换、粒子贴图与 GUI 3D 光照。
 */
public final class ObjItemModel implements ItemModel {
	private final ItemQuads itemQuads;
	private final Supplier<Vector3fc[]> extents;
	private final ModelRenderProperties properties;
	private final Matrix4fc transformation;
	private final boolean animated;

	private ObjItemModel(
			ItemQuads itemQuads,
			Supplier<Vector3fc[]> extents,
			ModelRenderProperties properties,
			Matrix4fc transformation,
			boolean animated) {
		this.itemQuads = itemQuads;
		this.extents = extents;
		this.properties = properties;
		this.transformation = transformation;
		this.animated = animated;
	}

	@Override
	public void update(
			ItemStackRenderState output,
			ItemStack item,
			ItemModelResolver resolver,
			ItemDisplayContext displayContext,
			@Nullable ClientLevel level,
			@Nullable ItemOwner owner,
			int seed) {
		output.appendModelIdentityElement(this);
		ItemStackRenderState.LayerRenderState layer = output.newLayer();
		if (item.hasFoil()) {
			layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
			output.setAnimated();
			output.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
		}

		layer.setExtents(this.extents);
		layer.setLocalTransform(this.transformation);
		this.properties.applyToLayer(layer, displayContext);
		layer.setQuads(this.itemQuads);
		if (this.animated) {
			output.setAnimated();
		}
	}

	/** 在模型烘焙前替换指定物品的未烘焙模型。 */
	public record Unbaked(Identifier modelId, ObjMesh mesh) implements ItemModel.Unbaked {
		@Override
		public void resolveDependencies(ResolvableModel.Resolver resolver) {
			resolver.markDependency(this.modelId);
		}

		@Override
		// JDT 将 Minecraft legacy 泛型参数 List<BakedQuad> 视为未知空值性；此处四边形均非空。
		@SuppressWarnings("null")
		public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
			ModelBaker baker = context.blockModelBaker();
			ResolvedModel resolvedModel = baker.getModel(this.modelId);
			TextureSlots textureSlots = resolvedModel.getTopTextureSlots();
			Material material = textureSlots.getMaterial("layer0");
			if (material == null) {
				material = new Material(Identifier.fromNamespaceAndPath("loli-tool", "item/universal_tool_3d"));
			}

			Material.Baked bakedMaterial = baker.materials().get(material, resolvedModel);
			List<@NonNull BakedQuad> quads = this.mesh.bake(bakedMaterial, baker.interner());
			ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, resolvedModel, textureSlots);
			ItemQuads itemQuads = ItemQuads.split(quads);
			Supplier<Vector3fc[]> extents = Suppliers.memoize(() -> CuboidItemModelWrapper.computeExtents(quads));
			boolean animated = quads.stream()
					.anyMatch(quad -> (quad.materialInfo().flags() & BakedQuad.FLAG_ANIMATED) != 0);
			return new ObjItemModel(itemQuads, extents, properties, transformation, animated);
		}

		@Override
		public MapCodec<? extends ItemModel.Unbaked> type() {
			return MapCodec.unit(this);
		}
	}
}
