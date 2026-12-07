package com.twilightbossplus.client.vfx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.twilightbossplus.TwilightBossPlus;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

public final class VfxRenderTypes {
    // 基于原版粒子着色器派生双面不写深度管线，确保所有光影包均正确乘以顶点颜色，避免 spidereyes 通道丢色变白
    private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.TRANSLUCENT_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(TwilightBossPlus.MODID, "pipeline/vfx_particle_glow"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    private static final RenderPipeline FLAT_PIPELINE = RenderPipelines.TRANSLUCENT_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(TwilightBossPlus.MODID, "pipeline/vfx_particle_flat"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    private VfxRenderTypes() {
    }

    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(GLOW_PIPELINE);
        event.registerPipeline(FLAT_PIPELINE);
    }

    public static RenderType glow(String name, Identifier texture) {
        return RenderType.create("twilightbossplus_glow_" + name,
                RenderSetup.builder(GLOW_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .useLightmap()
                        .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                        .sortOnUpload()
                        .bufferSize(262144)
                        .createRenderSetup());
    }

    public static RenderType flat(String name, Identifier texture) {
        return RenderType.create("twilightbossplus_flat_" + name,
                RenderSetup.builder(FLAT_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .useLightmap()
                        .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                        .sortOnUpload()
                        .bufferSize(262144)
                        .createRenderSetup());
    }
}
