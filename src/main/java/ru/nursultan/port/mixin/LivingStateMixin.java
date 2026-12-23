package ru.nursultan.port.mixin;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import ru.nursultan.port.extra.EzraState;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingStateMixin implements EzraState {
    @Unique
    private float ezradlc$scale = 1.0f;
    @Unique
    private int ezradlc$mode;

    @Override
    public float ezradlc$scale() {
        return ezradlc$scale;
    }

    @Override
    public void ezradlc$scale(float value) {
        ezradlc$scale = value;
    }

    @Override
    public int ezradlc$mode() {
        return ezradlc$mode;
    }

    @Override
    public void ezradlc$mode(int value) {
        ezradlc$mode = value;
    }
}
