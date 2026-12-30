package seele.loli.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.NormalCraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import seele.loli.LoliTool;
import seele.loli.item.ToolTier;
import seele.loli.item.UniversalToolItem;

/**
 * 有序合成配方，将 {@code from_tier} 阶段的万能工具升级到下一阶段，并保留原有配置与附魔。
 * 配方图案中恰好包含一个万能工具槽位（任意阶段）以及该阶段所需材料；
 * 匹配时还要求工具当前阶段等于 {@code from_tier}。
 */
public class ToolUpgradeRecipe extends NormalCraftingRecipe {
	// JDT 将指向 legacy 泛型 RecordCodecBuilder 工厂的方法引用视为未检查的空值转换。
	@SuppressWarnings("null")
	public static final MapCodec<ToolUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Recipe.CommonInfo.MAP_CODEC.forGetter(o -> o.commonInfo),
			CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(o -> o.bookInfo),
			ShapedRecipePattern.MAP_CODEC.forGetter(o -> o.pattern),
			Codec.intRange(0, ToolTier.values().length - 2).fieldOf("from_tier").forGetter(o -> o.fromTier))
			.apply(i, ToolUpgradeRecipe::new));
	// JDT 将指向 legacy 泛型 StreamCodec 工厂的方法引用视为未检查的空值转换。
	@SuppressWarnings("null")
	public static final StreamCodec<RegistryFriendlyByteBuf, ToolUpgradeRecipe> STREAM_CODEC = StreamCodec.composite(
			Recipe.CommonInfo.STREAM_CODEC, o -> o.commonInfo,
			CraftingRecipe.CraftingBookInfo.STREAM_CODEC, o -> o.bookInfo,
			ShapedRecipePattern.STREAM_CODEC, o -> o.pattern,
			ByteBufCodecs.VAR_INT, o -> o.fromTier,
			ToolUpgradeRecipe::new);
	public static final RecipeSerializer<ToolUpgradeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private final ShapedRecipePattern pattern;
	private final int fromTier;

	public ToolUpgradeRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo,
			ShapedRecipePattern pattern, int fromTier) {
		super(commonInfo, bookInfo);
		this.pattern = pattern;
		this.fromTier = fromTier;
	}

	@Override
	public RecipeSerializer<ToolUpgradeRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	protected PlacementInfo createPlacementInfo() {
		return PlacementInfo.createFromOptionals(this.pattern.ingredients());
	}

	// JDT 将 Recipe<T> 的类型变量参数视为 legacy，因此具体的 @NonNull 重写参数会被标记。
	@SuppressWarnings("null")
	@Override
	public boolean matches(CraftingInput input, Level level) {
		if (!this.pattern.matches(input)) {
			return false;
		}
		var tool = findTool(input);
		return tool != null && ToolTier.getTier(tool).id() == this.fromTier;
	}

	// JDT 将 Recipe<T> 的类型变量参数视为 legacy，因此具体的 @NonNull 重写参数会被标记。
	@SuppressWarnings("null")
	@Override
	public ItemStack assemble(CraftingInput input) {
		var tool = findTool(input);
		if (tool == null || ToolTier.getTier(tool).id() != this.fromTier) {
			return ItemStack.EMPTY;
		}
		var result = tool.copyWithCount(1);
		ToolTier.setTier(result, ToolTier.byId(this.fromTier + 1));
		return result;
	}

	private static @Nullable ItemStack findTool(CraftingInput input) {
		for (var slot = 0; slot < input.size(); slot++) {
			var stack = input.getItem(slot);
			if (stack.getItem() instanceof UniversalToolItem) {
				return stack;
			}
		}
		return null;
	}

	@Override
	// JDT 将 ShapedRecipePattern.ingredients() 的 Optional<Ingredient> 视为 legacy 泛型；其中每一项均非空。
	@SuppressWarnings("null")
	public List<RecipeDisplay> display() {
		var preview = new ItemStack(LoliTool.UNIVERSAL_TOOL);
		ToolTier.setTier(preview, ToolTier.byId(this.fromTier + 1));
		return List.of(new ShapedCraftingRecipeDisplay(
				this.pattern.width(),
				this.pattern.height(),
				this.pattern.ingredients().stream().map(e -> e.map(Ingredient::display).orElse(SlotDisplay.Empty.INSTANCE)).toList(),
				new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(preview)),
				new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
	}
}
