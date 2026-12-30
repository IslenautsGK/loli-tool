package seele.loli.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Universal tool: mines blocks around the targeted block according to its tier, carries Fortune X /
 * Looting X from the conqueror tier, a toggleable Silk Touch from the awakened tier and only ever
 * keeps the enchantments granted by its tier.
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

	// JDT flags DataComponents.ENCHANTMENTS (legacy generic type argument in the Minecraft jar) as unchecked conversion.
	/**
	 * Enables or disables the Silk Touch enchantment on the stack, keeping its other enchantments.
	 */
	@SuppressWarnings("null")
	public static void setSilkTouch(ItemStack stack, boolean enabled, RegistryAccess registries) {
		var silkTouch = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
		var mutable = new ItemEnchantments.Mutable(stack.getEnchantments());
		mutable.set(silkTouch, enabled ? 1 : 0);
		stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
	}

	/**
	 * Keeps the enchantment component in sync with the tool's tier every tick: Fortune X / Looting X
	 * from the conqueror tier, Silk Touch when enabled from the awakened tier, and nothing else, so
	 * enchantments added through anvils, commands or other mods never stick.
	 */
	// JDT flags DataComponents.ENCHANTMENTS (legacy generic type argument in the Minecraft jar) as unchecked conversion.
	@SuppressWarnings("null")
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		var tier = ToolTier.getTier(stack);
		var lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		var mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		if (tier.hasCombatAbilities()) {
			mutable.set(lookup.getOrThrow(Enchantments.FORTUNE), FORTUNE_LEVEL);
			mutable.set(lookup.getOrThrow(Enchantments.LOOTING), LOOTING_LEVEL);
		}
		if (tier.canConfigureMining() && hasSilkTouch(stack)) {
			mutable.set(lookup.getOrThrow(Enchantments.SILK_TOUCH), 1);
		}
		var wanted = mutable.toImmutable();
		if (!stack.getEnchantments().equals(wanted)) {
			stack.set(DataComponents.ENCHANTMENTS, wanted);
		}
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
