package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.HsiWuContent;
import com.adventure_long.HsiWuEquipmentItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import java.util.List;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

final class HsiWuEquipmentRenderer extends GeoArmorRenderer<HsiWuEquipmentItem, HumanoidRenderState> {
    private final boolean wings;

    private HsiWuEquipmentRenderer(boolean wings) {
        super(new GeoModel<>() {
            @Override public Identifier getModelResource(GeoRenderState state) {
                return Adventure_long.id(wings ? "armor/hsi_wu_wings" : "armor/hsi_wu_tail");
            }

            @Override public Identifier getTextureResource(GeoRenderState state) {
                return Adventure_long.id("textures/entity/hsi_wu.png");
            }

            @Override public Identifier getAnimationResource(HsiWuEquipmentItem item) { return null; }
        });
        this.wings = wings;
    }

    @Override public List<ArmorSegment> getSegmentsForSlot(HumanoidRenderState state, EquipmentSlot slot) {
        // Both pieces follow the torso, so walking does not swing the tail with either leg.
        return List.of(ArmorSegment.CHEST);
    }

    @Override public String getBoneNameForSegment(HumanoidRenderState state, ArmorSegment segment) {
        return "armorBody";
    }

    @Override public void adjustModelBonesForRender(RenderPassInfo<HumanoidRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        var state = pass.renderState();
        if (wings) {
            float fold = state.isFallFlying ? 0 : .72f;
            float flap = (float) Math.sin(state.ageInTicks * .47) * (state.isFallFlying ? .15f : .035f);
            snapshots.ifPresent("left_wing_root", bone -> bone.setRotY(fold + flap));
            snapshots.ifPresent("right_wing_root", bone -> bone.setRotY(-fold - flap));
        } else {
            float sway = (float) Math.sin(state.ageInTicks * .18) * .09f;
            snapshots.ifPresent("tail", bone -> bone.setRotY(sway));
        }
    }

    static void register() {
        var provider = new GeoRenderProvider() {
            private HsiWuEquipmentRenderer tail;
            private HsiWuEquipmentRenderer wings;

            @Override public GeoArmorRenderer<?, ?> getGeoArmorRenderer(ItemStack stack, EquipmentSlot slot) {
                if (slot == EquipmentSlot.LEGS && stack.is(HsiWuContent.SEVERED_TAIL)) {
                    if (tail == null) tail = new HsiWuEquipmentRenderer(false);
                    return tail;
                }
                if (slot == EquipmentSlot.CHEST && stack.is(HsiWuContent.WINGS)) {
                    if (wings == null) wings = new HsiWuEquipmentRenderer(true);
                    return wings;
                }
                return null;
            }
        };
        HsiWuEquipmentItem.rendererProvider = () -> provider;
    }
}
