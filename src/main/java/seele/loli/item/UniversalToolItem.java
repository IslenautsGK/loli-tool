package seele.loli.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Universal tool: mines every block in the configured area around the targeted block, puts the
 * drops into the player's inventory, carries Fortune X / Looting X and a toggleable Silk Touch.
 */
public class UniversalToolItem extends Item {
	public static final int FORTUNE_LEVEL = 10;
	public static final int LOOTING_LEVEL = 10;

	public UniversalToolItem(Properties properties) {
		super(properties);
	}

	/** Silk Touch is simply the vanilla enchantment on the stack, so loot tables handle it natively. */
	public static boolean hasSilkTouch(ItemStack stack) {
		for (var holder : stack.getEnchantments().keySet()) {
			if (holder.is(Enchantments.SILK_TOUCH)) {
				return true;
			}
		}
		return false;
	}

	/** Enables or disables the Silk Touch enchantment on the stack. */
	public static void setSilkTouch(ItemStack stack, boolean enabled, RegistryAccess registries) {
		var silkTouch = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
		EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(silkTouch, enabled ? 1 : 0));
	}

	// ------------------------------------------------------------------ tool behaviour

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return 1_000_000.0F;
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return true;
	}

	@Override
	public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity entity) {
		return true;
	}
}
