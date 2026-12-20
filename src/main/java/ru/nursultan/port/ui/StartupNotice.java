package ru.nursultan.port.ui;

import java.net.URI;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** One notice per client process, after loading has finished. */
public final class StartupNotice extends Screen {
    private static final String CHANNEL="https://t.me/WhitedProducts";
    private static final String[] LINES={"Следующий Celestial 1.21.11 в -",CHANNEL,"Сабнись плз"};
    private static final long DURATION_MS=5000;
    private final Screen next;
    private long shownAt=-1;

    private StartupNotice(Screen next){super(Component.literal("WhitedProducts"));this.next=next;}

    public static void register() {
        if(true)return;
        // Automated fixture launches must not open a user's browser.
        if(!System.getProperty("nursultan.verification.focus","").isEmpty())return;
        ClientTickEvents.END_CLIENT_TICK.register(new java.util.function.Consumer<Minecraft>() {
            private boolean shown;
            public void accept(Minecraft mc) {
                if(shown || mc.getOverlay()!=null)return;
                if(mc.screen instanceof NursultanMainMenuScreen || mc.screen instanceof TitleScreen || mc.player!=null && mc.screen==null) {
                    shown=true;mc.setScreen(new StartupNotice(mc.screen));
                }
            }
        }::accept);
    }

    @Override public void tick() {
        if(shownAt>=0 && Util.getMillis()-shownAt>=DURATION_MS && minecraft.screen==this)minecraft.setScreen(next);
    }
    @Override public boolean shouldCloseOnEsc(){return false;}
    @Override public boolean isPauseScreen(){return false;}
    @Override protected void init(){if(next!=null)next.resize(width,height);}
    @Override public void renderBackground(GuiGraphics g,int mouseX,int mouseY,float delta){}

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta) {
        if(next!=null)next.render(g,-1000,-1000,delta);
        g.fill(0,0,width,height,0xd9000000);
        // Start the five seconds on the first visible frame, not behind Minecraft's loading overlay.
        if(shownAt<0 && Minecraft.getInstance().getOverlay()==null) {
            shownAt=Util.getMillis();
            Util.ioPool().execute(()->{
                try{Util.getPlatform().openUri(URI.create(CHANNEL));}
                catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger("Nursultan").warn("Could not open startup channel",e);}
            });
        }
        int widest=0;for(var line:LINES)widest=Math.max(widest,font.width(line));
        float scale=Math.min(3f,Math.max(.1f,width*.84f/Math.max(1,widest)));
        g.pose().pushMatrix();g.pose().translate(width/2f,height/2f);g.pose().scale(scale,scale);
        for(int i=0;i<LINES.length;i++)g.drawString(font,LINES[i],-font.width(LINES[i])/2,-19+i*14,0xffffffff,true);
        g.pose().popMatrix();
    }
}
