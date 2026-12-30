package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/** Converts item stacks into their furnace recipe result when one exists. */
public final class AutoSmelt {
	private static final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> SMELTING =
			RecipeManager.createCheck(RecipeType.SMELTING);

	private AutoSmelt() {
	}

	/**
	 * Returns the smelted result of the stack (input count preserved), or the original stack when it
	 * has no smelting recipe or the recipe produces nothing.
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
