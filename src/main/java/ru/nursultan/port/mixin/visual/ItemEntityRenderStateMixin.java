package ru.nursultan.port.mixin.visual;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import ru.nursultan.port.visual.ItemPhysicsStateAccess;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements ItemPhysicsStateAccess {
    @Unique
    private boolean nursultan$onGround;

    @Override
    public boolean nursultan$onGround() {
        return this.nursultan$onGround;
    }

    @Override
    public void nursultan$setOnGround(boolean value) {
        this.nursultan$onGround = value;
    }
}
