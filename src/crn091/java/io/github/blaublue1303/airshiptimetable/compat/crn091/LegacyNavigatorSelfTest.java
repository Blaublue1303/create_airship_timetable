package io.github.blaublue1303.airshiptimetable.compat.crn091;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import de.mrjulsen.crn.data.StationTag;
import de.mrjulsen.crn.data.navigation.NavigableGraph;
import de.mrjulsen.crn.data.navigation.Route;
import de.mrjulsen.crn.data.storage.GlobalSettings;

import io.github.blaublue1303.airshiptimetable.SelfTest;

/** Self test for Navigator 0.9.x, see {@link SelfTest}. */
public final class LegacyNavigatorSelfTest implements Supplier<String> {
    @Override
    public String get() {
        GlobalSettings settings = GlobalSettings.getInstance();
        StationTag from = settings.getOrCreateStationTagFor(SelfTest.FROM);
        StationTag to = settings.getOrCreateStationTagFor(SelfTest.TO);
        List<Route> routes = NavigableGraph.searchRoutes(from, to, UUID.randomUUID(), true);
        if (routes.isEmpty()) {
            return "FAIL 0.9: no route found";
        }
        String train = routes.get(0).getStart().getTrainName();
        if (!train.contains("Testschiff")) {
            return "FAIL 0.9: first route uses " + train;
        }
        return "PASS 0.9: " + routes.size() + " route(s), " + routes.get(0).getStart().getScheduledDepartureTime()
                + " -> " + routes.get(0).getEnd().getScheduledArrivalTime();
    }
}
