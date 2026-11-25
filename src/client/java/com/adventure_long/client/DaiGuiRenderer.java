package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.DaiGuiEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class DaiGuiRenderer extends MobRenderer<DaiGuiEntity, DaiGuiRenderState, DaiGuiModel> {
	private static final Identifier TEXTURE = Adventure_long.id("textures/entity/dai_gui.png");
	public DaiGuiRenderer(EntityRendererProvider.Context context) { super(context, new DaiGuiModel(DaiGuiModel.layer().bakeRoot()), 1.25f); }
	@Override public DaiGuiRenderState createRenderState() { return new DaiGuiRenderState(); }
	@Override public Identifier getTextureLocation(DaiGuiRenderState state) { return TEXTURE; }
	@Override public void extractRenderState(DaiGuiEntity entity, DaiGuiRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.state = entity.state().ordinal();
		state.stateAge = entity.stateAge() + partialTick;
		state.enraged = entity.enraged();
		state.swingVariant = entity.swingVariant();
	}
}
