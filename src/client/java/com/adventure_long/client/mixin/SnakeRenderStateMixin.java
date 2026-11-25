
package com.adventure_long.client.mixin;

import com.adventure_long.client.SnakeRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
abstract class SnakeRenderStateMixin implements SnakeRenderState {
	@Unique private boolean adventureLong$hidden;
	@Override public boolean adventureLong$isHidden() { return adventureLong$hidden; }
	@Override public void adventureLong$setHidden(boolean hidden) { adventureLong$hidden = hidden; }
}


