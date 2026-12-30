package seele.loli.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 读写生物原版的死亡标记，供秒杀与防秒杀逻辑判断真实死亡状态。 */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
	@Accessor("dead")
	boolean loli$isDead();

	@Accessor("dead")
	void loli$setDead(boolean dead);
}
