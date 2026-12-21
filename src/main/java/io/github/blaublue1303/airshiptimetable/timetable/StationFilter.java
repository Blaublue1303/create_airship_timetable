package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.Locale;
import java.util.regex.Pattern;

/** Station name filter like Create's train boards: {@code *} matches anything, case is ignored. */
public final class StationFilter {
    private final Pattern pattern;

    private StationFilter(Pattern pattern) {
        this.pattern = pattern;
    }

    public static StationFilter of(String filter) {
        String text = filter == null ? "" : filter.trim();
        if (text.isEmpty()) {
            return new StationFilter(null);
        }
        StringBuilder regex = new StringBuilder();
        for (String part : text.split("\\*", -1)) {
            if (!regex.isEmpty()) {
                regex.append(".*");
            }
            regex.append(Pattern.quote(part.toLowerCase(Locale.ROOT)));
        }
        return new StationFilter(Pattern.compile(regex.toString()));
    }

    /** An empty filter matches every station. */
    public boolean matches(String stationName) {
        return pattern == null || pattern.matcher(stationName.toLowerCase(Locale.ROOT)).matches();
    }
}
