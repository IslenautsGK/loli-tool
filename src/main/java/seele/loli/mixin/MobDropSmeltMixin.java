package seele.loli.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import seele.loli.logic.MobDropSmelter;

/**
 * While the universal tool is killing an entity with mob auto smelt enabled, item stacks dropped by
 * the dying entity are replaced by their smelted result before the item entity is spawned.
 */
@Mixin(Entity.class)
public abstract class MobDropSmeltMixin {
	@ModifyVariable(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;",
			at = @At("HEAD"), argsOnly = true)
	private ItemStack loli$smeltMobDrop(ItemStack stack) {
		return MobDropSmelter.smeltIfActive(stack);
	}
}
