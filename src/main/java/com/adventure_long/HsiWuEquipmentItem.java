package com.adventure_long;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public final class HsiWuEquipmentItem extends Item implements GeoItem {
    public static Supplier<Object> rendererProvider = () -> null;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    HsiWuEquipmentItem(Properties properties) { super(properties); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public Object getRenderProvider() { return rendererProvider.get(); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> output, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, output, flag);
        if (stack.is(HsiWuContent.WINGS)) output.accept(Component.translatable("tooltip.adventure_long.hsi_wu_wings"));
    }
}
