package sp.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sp.SpCheats;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "getTargetingMargin", at = @At("RETURN"), cancellable = true)
    private void spcheats$hitbox(CallbackInfoReturnable<Float> cir) {
        if (SpCheats.hitbox > 0.0f && (Object) this instanceof LivingEntity) {
            cir.setReturnValue(cir.getReturnValueF() + SpCheats.hitbox);
        }
    }
}
