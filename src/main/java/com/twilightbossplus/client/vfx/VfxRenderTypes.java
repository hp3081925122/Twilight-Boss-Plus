package com.twilightbossplus.client.vfx;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class VfxRenderTypes {
    private VfxRenderTypes() {
    }

    public static void register(net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent event) {
    }

    public static RenderType glow(String name, Identifier texture) {
        return RenderType.create("twilightbossplus_glow_" + name,
                RenderSetup.builder(RenderPipelines.EYES)
                        .withTexture("Sampler0", texture)
                        .useLightmap()
                        .useOverlay()
                        .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                        .sortOnUpload()
                        .bufferSize(262144)
                        .createRenderSetup());
    }

    public static RenderType flat(String name, Identifier texture) {
        return RenderType.create("twilightbossplus_flat_" + name,
                RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_EMISSIVE)
                        .withTexture("Sampler0", texture)
                        .useLightmap()
                        .useOverlay()
                        .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                        .sortOnUpload()
                        .bufferSize(262144)
                        .createRenderSetup());
    }
}
