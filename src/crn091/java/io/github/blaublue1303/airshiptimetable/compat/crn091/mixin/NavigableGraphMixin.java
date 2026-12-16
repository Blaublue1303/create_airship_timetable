package io.github.blaublue1303.airshiptimetable.compat.crn091.mixin;

import java.util.List;
import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import de.mrjulsen.crn.data.StationTag;
import de.mrjulsen.crn.data.navigation.NavigableGraph;
import de.mrjulsen.crn.data.navigation.Route;

import io.github.blaublue1303.airshiptimetable.compat.crn091.LegacyNavigatorAirships;

/** Navigator 0.9.x: after the train routes are found, add routes with automated airships. */
@Mixin(value = NavigableGraph.class, remap = false)
public abstract class NavigableGraphMixin {
    @Inject(method = "searchRoutes", at = @At("RETURN"), cancellable = true)
    private static void airshiptimetable$addAirships(StationTag start, StationTag destination, UUID playerId,
                                                     boolean avoidTransfers, CallbackInfoReturnable<List<Route>> cir) {
        cir.setReturnValue(LegacyNavigatorAirships.extend(cir.getReturnValue(), start, destination, playerId,
                avoidTransfers));
    }
}
