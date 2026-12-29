package seele.loli.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Universal tool: mines every block in an adjustable cube around the targeted block,
 * drops everything at the player's feet, carries Fortune X and a toggleable Silk Touch.
 */
public class UniversalToolItem extends Item {
	public static final int MAX_RADIUS = 8;          // 1x1 .. 17x17
	public static final int DEFAULT_RADIUS = 1;       // 3x3
	public static final int FORTUNE_LEVEL = 10;
	public static final int LOOTING_LEVEL = 10;

	private static final String TAG_RANGE = "loli_tool_range";

	public UniversalToolItem(Properties properties) {
		super(properties);
	}

	// ------------------------------------------------------------------ data helpers

	/** Mining radius stored on the stack (0 = single block, 8 = 17x17x17 cube). */
	public static int getRange(ItemStack stack) {
		@Nullable CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return DEFAULT_RADIUS;
		}
		return Math.clamp(data.copyTag().getIntOr(TAG_RANGE, DEFAULT_RADIUS), 0, MAX_RADIUS);
	}

	public static void setRange(ItemStack stack, int range) {
		int clamped = Math.clamp(range, 0, MAX_RADIUS);
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_RANGE, clamped));
	}

	/** Silk Touch is simply the vanilla enchantment on the stack, so loot tables handle it natively. */
	public static boolean hasSilkTouch(ItemStack stack) {
		for (Holder<Enchantment> holder : stack.getEnchantments().keySet()) {
			if (holder.is(Enchantments.SILK_TOUCH)) {
				return true;
			}
		}
		return false;
	}

	/** Toggles Silk Touch on/off; returns the new state. */
	public static boolean toggleSilkTouch(ItemStack stack, RegistryAccess registries) {
		Holder<Enchantment> silkTouch = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
		boolean enable = !hasSilkTouch(stack);
		EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(silkTouch, enable ? 1 : 0));
		return enable;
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
