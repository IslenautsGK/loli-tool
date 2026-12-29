package seele.loli.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.logic.DropRedirect;
import org.jspecify.annotations.Nullable;

/**
 * While the universal tool is mining, block drops that vanilla spawns at the broken block's
 * position are spawned at the player's feet instead.
 */
@Mixin(Block.class)
public abstract class BlockDropRedirectMixin {
	@SuppressWarnings("unused")
	@Inject(method = "popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V",
			at = @At("HEAD"), cancellable = true)
	private static void loli$dropAtPlayerFeet(Level level, BlockPos pos, ItemStack stack, CallbackInfo ci) {
		@Nullable ServerPlayer target = DropRedirect.get();
		if (target == null || !(level instanceof ServerLevel serverLevel)) {
			return;
		}
		ci.cancel();

		if (stack.isEmpty() || !serverLevel.getGameRules().get(GameRules.BLOCK_DROPS)) {
			return;
		}
		RandomSource random = serverLevel.getRandom();
		double x = target.getX() + (random.nextDouble() - 0.5) * 0.7;
		double y = target.getY() + 0.2;
		double z = target.getZ() + (random.nextDouble() - 0.5) * 0.7;
		ItemEntity itemEntity = new ItemEntity(serverLevel, x, y, z, stack);
		itemEntity.setDefaultPickUpDelay();
		serverLevel.addFreshEntity(itemEntity);
	}
}
