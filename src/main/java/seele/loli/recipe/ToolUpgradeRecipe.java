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
 * Shaped crafting recipe that upgrades a universal tool of {@code from_tier} to the next tier,
 * keeping the tool's existing configuration and enchantments. The pattern contains exactly one
 * universal tool slot (any tier) plus the tier's materials; matching additionally requires the
 * tool's current tier to equal {@code from_tier}.
 */
public class ToolUpgradeRecipe extends NormalCraftingRecipe {
	// JDT treats the method reference into the legacy generic RecordCodecBuilder factory as unchecked null conversion.
	@SuppressWarnings("null")
	public static final MapCodec<ToolUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Recipe.CommonInfo.MAP_CODEC.forGetter(o -> o.commonInfo),
			CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(o -> o.bookInfo),
			ShapedRecipePattern.MAP_CODEC.forGetter(o -> o.pattern),
			Codec.intRange(0, ToolTier.values().length - 2).fieldOf("from_tier").forGetter(o -> o.fromTier))
			.apply(i, ToolUpgradeRecipe::new));
	// JDT treats the method reference into the legacy generic StreamCodec factory as unchecked null conversion.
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

	// JDT treats Recipe<T>'s type-variable parameter as legacy, so the concrete @NonNull override parameter is flagged.
	@SuppressWarnings("null")
	@Override
	public boolean matches(CraftingInput input, Level level) {
		if (!this.pattern.matches(input)) {
			return false;
		}
		var tool = findTool(input);
		return tool != null && ToolTier.getTier(tool).id() == this.fromTier;
	}

	// JDT treats Recipe<T>'s type-variable parameter as legacy, so the concrete @NonNull override parameter is flagged.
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
	// JDT treats ShapedRecipePattern.ingredients()'s Optional<Ingredient> as legacy generic; every entry is non-null.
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
