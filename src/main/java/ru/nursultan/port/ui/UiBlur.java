package ru.nursultan.port.ui;

import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import ru.nursultan.port.Modules;

/** A quarter-resolution, separable Gaussian, matching the source fU renderer. */
public final class UiBlur {
    private static final Identifier EFFECT=Identifier.fromNamespaceAndPath("nursultan","ui_blur");
    private static final Identifier OUTPUT=Identifier.fromNamespaceAndPath("nursultan","blur");
    private static final Set<Identifier> TARGETS=Set.of(PostChain.MAIN_TARGET_ID,OUTPUT);
    private static final CrossFrameResourcePool POOL=new CrossFrameResourcePool(2);
    private static final Modules.Option ENABLED=Modules.get("Interface").bool("blur","Размытие",true);
    private static RenderTarget output;
    private static boolean available;
    private static long frames;
    public static void init() {}
    public static void prepare() {
        available=false;
        UiShapes.flushReleasedTextures();
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.getOverlay()!=null || !ENABLED.enabled() ||
                !Modules.get("Interface").enabled() && !(mc.screen instanceof NursultanScreen))return;
        var main=mc.getMainRenderTarget();
        int width=Math.max(1,main.width/4),height=Math.max(1,main.height/4);
        if(output==null)output=new TextureTarget("Nursultan UI blur",width,height,false);
        else if(output.width!=width || output.height!=height)output.resize(width,height);
        var chain=mc.getShaderManager().getPostChain(EFFECT,TARGETS);
        if(chain==null)return;
        var graph=new FrameGraphBuilder();
        var targets=new HashMap<Identifier,ResourceHandle<RenderTarget>>();
        targets.put(PostChain.MAIN_TARGET_ID,graph.importExternal("nursultan_ui_source",main));
        targets.put(OUTPUT,graph.importExternal("nursultan_ui_blur",output));
        chain.addToFrame(graph,width,height,new PostChain.TargetBundle() {
            public ResourceHandle<RenderTarget> get(Identifier id) {return targets.get(id);}
            public void replace(Identifier id,ResourceHandle<RenderTarget> target) {targets.put(id,target);}
        });
        graph.execute(POOL);POOL.endFrame();
        available=true;frames++;
    }
    static GpuTextureView view() {return available?output.getColorTextureView():null;}
    public static void close() {
        available=false;POOL.close();
        if(output!=null){output.destroyBuffers();output=null;}
    }
    private UiBlur() {}
}
