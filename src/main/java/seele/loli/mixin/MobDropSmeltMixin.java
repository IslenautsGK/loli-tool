package seele.loli.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import seele.loli.logic.MobDropSmelter;

/**
 * 氪金萝莉开启击杀自动熔炼击杀生物期间，在生成掉落物实体之前，
 * 将死亡生物掉落的物品堆替换为其熔炼产物。
 */
@Mixin(Entity.class)
public abstract class MobDropSmeltMixin {
	@ModifyVariable(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;",
			at = @At("HEAD"), argsOnly = true)
	private ItemStack loli$smeltMobDrop(ItemStack stack) {
		return MobDropSmelter.smeltIfActive(stack);
	}
}
