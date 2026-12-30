package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/** 当物品堆存在熔炉配方时，将其转换为对应的熔炼产物。 */
public final class AutoSmelt {
	private static final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> SMELTING =
			RecipeManager.createCheck(RecipeType.SMELTING);

	private AutoSmelt() {
	}

	/**
	 * 返回物品堆的熔炼产物（保留输入数量）；若无熔炼配方或配方产物为空，则返回原物品堆。
	 */
	public static ItemStack smelt(ServerLevel level, ItemStack stack) {
		if (stack.isEmpty()) {
			return stack;
		}
		var input = new SingleRecipeInput(stack);
		var recipe = SMELTING.getRecipeFor(input, level);
		if (recipe.isEmpty()) {
			return stack;
		}
		var result = recipe.get().value().assemble(input);
		if (result.isEmpty()) {
			return stack;
		}
		return result.copyWithCount(result.getCount() * stack.getCount());
	}
}
