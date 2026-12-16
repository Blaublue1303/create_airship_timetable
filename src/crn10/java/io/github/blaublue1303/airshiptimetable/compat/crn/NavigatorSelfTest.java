package io.github.blaublue1303.airshiptimetable.compat.crn;

import java.util.function.Supplier;

import de.mrjulsen.crn.core.navigator.NavigationQuery;
import de.mrjulsen.crn.core.navigator.NavigationResult;
import de.mrjulsen.crn.core.navigator.Navigator;
import de.mrjulsen.crn.core.navigator.index.TimetableIndex;
import de.mrjulsen.crn.core.navigator.route.RouteJourney;

import io.github.blaublue1303.airshiptimetable.SelfTest;

/** Self test for Navigator 0.10+, see {@link SelfTest}. Returns null if this Navigator version is not installed. */
public final class NavigatorSelfTest implements Supplier<String> {
    @Override
    public String get() {
        TimetableIndex index = TimetableIndex.build(0);
        if (index.resolveNode(SelfTest.FROM) < 0 || index.resolveNode(SelfTest.TO) < 0) {
            return "FAIL 0.10: airship stations missing in the timetable index (" + index.nodeCount() + " nodes, "
                    + index.tripCount() + " trips)";
        }
        TimetableIndex.invalidate();
        NavigationResult result = Navigator.search(NavigationQuery.from(SelfTest.FROM).to(SelfTest.TO));
        if (result.journeys().isEmpty()) {
            return "FAIL 0.10: no route found, status " + result.status();
        }
        RouteJourney journey = result.journeys().get(0);
        String train = journey.legs().get(0).trainName();
        if (!train.contains("Testschiff")) {
            return "FAIL 0.10: first route uses " + train;
        }
        return "PASS 0.10: " + journey;
    }
}
