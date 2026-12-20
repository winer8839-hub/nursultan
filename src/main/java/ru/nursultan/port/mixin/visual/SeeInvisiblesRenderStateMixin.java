package ru.nursultan.port.mixin.visual;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import ru.nursultan.port.visual.SeeInvisiblesStateAccess;

@Mixin(LivingEntityRenderState.class)
public abstract class SeeInvisiblesRenderStateMixin implements SeeInvisiblesStateAccess {
    @Unique
    private boolean nursultan$revealedInvisible;

    @Override
    public boolean nursultan$revealedInvisible() {
        return this.nursultan$revealedInvisible;
    }

    @Override
    public void nursultan$setRevealedInvisible(boolean value) {
        this.nursultan$revealedInvisible = value;
    }
}
