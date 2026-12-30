package seele.loli.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.logic.DropCollector;

/**
 * 氪金萝莉挖掘期间，拦截原版本应生成 ItemEntity 的方块掉落物并改为收集，
 * 以便 AreaMiner 预先合并后在被挖掘方块处生成合并后的堆叠。
 */
@Mixin(Block.class)
public abstract class BlockDropCollectMixin {
	@Inject(method = "popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V",
			at = @At("HEAD"), cancellable = true)
	private static void loli$collectDrop(Level level, BlockPos pos, ItemStack stack, CallbackInfo ci) {
		if (!(level instanceof ServerLevel serverLevel) || !DropCollector.isActive()) {
			return;
		}
		ci.cancel();
		if (stack.isEmpty() || !serverLevel.getGameRules().get(GameRules.BLOCK_DROPS)) {
			return;
		}
		DropCollector.add(stack);
	}
}
