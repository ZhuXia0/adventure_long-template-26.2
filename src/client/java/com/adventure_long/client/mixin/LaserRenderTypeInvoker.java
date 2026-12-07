package com.adventure_long.client.mixin;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderType.class)
public interface LaserRenderTypeInvoker {
    @Invoker("create")
    static RenderType adventureLong$create(String name,RenderSetup setup) {
        throw new AssertionError("Mixin invoker was not applied");
    }
}
