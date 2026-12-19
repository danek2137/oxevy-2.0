package me.alpha432.oxevy.util.render;

//? if < 26.3 {
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import static net.minecraft.client.renderer.RenderPipelines.DEBUG_FILLED_SNIPPET;
import static net.minecraft.client.renderer.RenderPipelines.LINES_SNIPPET;

class Pipelines {
    static final RenderPipeline GLOBAL_QUADS_PIPELINE = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
            .withLocation("pipeline/global_fill_pipeline")
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withDepthWrite(false)
            .withCull(false)
            .build();

    /** Quads with depth test: hidden behind walls. */
    static final RenderPipeline GLOBAL_QUADS_DEPTH_PIPELINE = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
            .withLocation("pipeline/global_fill_depth_pipeline")
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withDepthWrite(false)
            .withCull(false)
            .build();

    static final RenderPipeline GLOBAL_LINES_PIPELINE = RenderPipeline.builder(LINES_SNIPPET)
            .withLocation("pipeline/global_lines_pipeline")
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_LINE_WIDTH, VertexFormat.Mode.LINES)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withDepthWrite(false)
            .withCull(false)
            .build();

    /** Lines with depth test: hidden behind walls. */
    static final RenderPipeline GLOBAL_LINES_DEPTH_PIPELINE = RenderPipeline.builder(LINES_SNIPPET)
            .withLocation("pipeline/global_lines_depth_pipeline")
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_LINE_WIDTH, VertexFormat.Mode.LINES)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withDepthWrite(false)
            .withCull(false)
            .build();
}
//?} else {
/*
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import java.util.List;
import java.util.Optional;

class Pipelines {
    private static final DepthStencilState NO_DEPTH = new DepthStencilState(CompareOp.ALWAYS_PASS, false);
    private static final DepthStencilState LEQUAL_DEPTH = new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false);

    static final RenderPipeline GLOBAL_QUADS_PIPELINE = pipeline("global_fill_pipeline", false);
    static final RenderPipeline GLOBAL_QUADS_DEPTH_PIPELINE = pipeline("global_fill_depth_pipeline", true);
    static final RenderPipeline GLOBAL_LINES_PIPELINE = linePipeline("global_lines_pipeline", false);
    static final RenderPipeline GLOBAL_LINES_DEPTH_PIPELINE = linePipeline("global_lines_depth_pipeline", true);

    private static RenderPipeline.Snippet snippet(RenderPipeline source) {
        List<ColorTargetState> targets = source.getColorTargetStates();
        return new RenderPipeline.Snippet(
                source.getShaders(),
                Optional.of(source.getShaderDefines()),
                Optional.of(source.getBindGroupLayouts()),
                targets.toArray(new ColorTargetState[0]),
                targets.size(),
                Optional.ofNullable(source.getDepthStencilState()),
                Optional.of(source.getPolygonMode()),
                Optional.of(source.isCull()),
                source.getVertexFormatBindings().toArray(new com.mojang.renderpearl.api.vertex.VertexFormat[0]),
                Optional.of(source.getPrimitiveTopology()),
                source.pushConstantSize());
    }

    private static RenderPipeline pipeline(String name, boolean depth) {
        return RenderPipeline.builder(snippet(RenderPipelines.DEBUG_FILLED_BOX))
                .withLocation("pipeline/" + name)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(depth ? LEQUAL_DEPTH : NO_DEPTH)
                .withCull(false)
                .build();
    }

    private static RenderPipeline linePipeline(String name, boolean depth) {
        return RenderPipeline.builder(snippet(RenderPipelines.LINES))
                .withLocation("pipeline/" + name)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_LINE_WIDTH)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(depth ? LEQUAL_DEPTH : NO_DEPTH)
                .withCull(false)
                .build();
    }
}
*///?}
