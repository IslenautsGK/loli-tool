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
 * 万能工具：按自身阶段挖掘目标方块周围的方块，征服阶段起自带时运 X / 抢夺 X，
 * 觉醒阶段起可切换精准采集，且始终只保留阶段赋予的附魔。
 */
public class UniversalToolItem extends Item {
	public static final int FORTUNE_LEVEL = 10;
	public static final int LOOTING_LEVEL = 10;

	public UniversalToolItem(Properties properties) {
		super(properties);
	}

	/** 精准采集直接就是物品堆上的原版附魔，因此战利品表会原生处理它。 */
	public static boolean hasSilkTouch(ItemStack stack) {
		for (var holder : stack.getEnchantments().keySet()) {
			if (holder.is(Enchantments.SILK_TOUCH)) {
				return true;
			}
		}
		return false;
	}

	// JDT 将 DataComponents.ENCHANTMENTS（Minecraft jar 中的 legacy 泛型类型参数）标记为未检查转换。
	/**
	 * 开启或关闭物品堆上的精准采集附魔，保留其他附魔不变。
	 */
	@SuppressWarnings("null")
	public static void setSilkTouch(ItemStack stack, boolean enabled, RegistryAccess registries) {
		var silkTouch = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
		var mutable = new ItemEnchantments.Mutable(stack.getEnchantments());
		mutable.set(silkTouch, enabled ? 1 : 0);
		stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
	}

	/**
	 * 每个 tick 让附魔组件与工具阶段保持同步：征服阶段起为时运 X / 抢夺 X，
	 * 觉醒阶段起开启时为精准采集，除此之外一律不保留，
	 * 从而防止通过铁砧、命令或其他模组添加的附魔留存。
	 */
	// JDT 将 DataComponents.ENCHANTMENTS（Minecraft jar 中的 legacy 泛型类型参数）标记为未检查转换。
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

	// ------------------------------------------------------------------ 工具行为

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
