package com.twilightbossplus.client.vfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class VfxRenderTypes extends RenderType {
    private static final ShaderStateShard PARTICLE_VFX_SHADER = new ShaderStateShard(GameRenderer::getParticleShader);

    private VfxRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    // 改用粒子着色器（gbuffers_textured_lit），确保所有光影包均正确乘以顶点颜色，不会像 spidereyes 那样丢色变白
    public static RenderType glow(String name, ResourceLocation texture) {
        return create("twilightbossplus_glow_" + name, DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS, 262144, false, true,
                CompositeState.builder()
                        .setShaderState(PARTICLE_VFX_SHADER)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(LIGHTNING_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setWriteMaskState(COLOR_WRITE)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setOutputState(PARTICLES_TARGET)
                        .createCompositeState(false));
    }

    public static RenderType flat(String name, ResourceLocation texture) {
        return create("twilightbossplus_flat_" + name, DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS, 262144, false, true,
                CompositeState.builder()
                        .setShaderState(PARTICLE_VFX_SHADER)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setWriteMaskState(COLOR_WRITE)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setOutputState(PARTICLES_TARGET)
                        .createCompositeState(false));
    }
}
