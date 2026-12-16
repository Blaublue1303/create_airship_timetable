package io.github.blaublue1303.airshiptimetable.compat.crn.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import de.mrjulsen.crn.core.navigator.index.TimetableIndex;

import io.github.blaublue1303.airshiptimetable.compat.crn.NavigatorAirships;

/** After the Navigator has indexed the trains, add the automated airships. */
@Mixin(value = TimetableIndex.class, remap = false)
public abstract class TimetableIndexMixin {
    @Inject(method = "build", at = @At("RETURN"), cancellable = true)
    private static void airshiptimetable$addAirships(long now, CallbackInfoReturnable<TimetableIndex> cir) {
        cir.setReturnValue(NavigatorAirships.extend(cir.getReturnValue(), now));
    }
}
