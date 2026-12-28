package io.github.blaublue1303.airshiptimetable;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config (config/airshiptimetable-common.toml). */
public final class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue NAVIGATOR_INTEGRATION;
    public static final ModConfigSpec.IntValue REFRESH_SECONDS;
    public static final ModConfigSpec.BooleanValue TITLE_AS_DESTINATION;
    public static final ModConfigSpec.IntValue COMMAND_STOPS;
    public static final ModConfigSpec.BooleanValue NAVIGATOR_LEARNED_STAYS;
    public static final ModConfigSpec.BooleanValue NOTIFY_SOUND;
    public static final ModConfigSpec.IntValue NOTIFY_LEAD_SECONDS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("navigator");
        NAVIGATOR_INTEGRATION = builder
                .comment("Add automated airships to the route search of Create Railways Navigator (0.10 or newer).",
                        "Airship stations can then be used as start, destination or transfer point.",
                        "Put an airship station and a train station into the same Navigator station tag to allow transfers between them.")
                .define("enabled", true);
        NAVIGATOR_LEARNED_STAYS = builder
                .comment("Let the route search ride past cargo, redstone and similar stops, using the stay length learned from",
                        "earlier visits. Routes then reach further, but their times after such a stop are only estimates.")
                .define("useLearnedStays", false);
        builder.pop();
        builder.push("timetable");
        REFRESH_SECONDS = builder
                .comment("How often the timetable of all airships is recalculated, in seconds.",
                        "Higher values cost less server time on servers with many airships; boards and commands then update less often.")
                .defineInRange("refreshSeconds", 1, 1, 30);
        builder.pop();
        builder.push("display");
        TITLE_AS_DESTINATION = builder
                .comment("Show the schedule's title in the destination column of the board when it has one.",
                        "When off, the board always shows the station the ship goes to next.")
                .define("scheduleTitleAsDestination", true);
        builder.pop();
        builder.push("command");
        COMMAND_STOPS = builder
                .comment("How many upcoming stops /airships shows per ship.")
                .defineInRange("shownStops", 4, 1, 10);
        builder.pop();
        builder.push("watch");
        NOTIFY_LEAD_SECONDS = builder
                .comment("How many seconds before the arrival /airships watch tells the player about a ship.")
                .defineInRange("leadSeconds", 30, 5, 600);
        NOTIFY_SOUND = builder
                .comment("Play a short chime together with the arrival message.")
                .define("sound", true);
        builder.pop();
        SPEC = builder.build();
    }

    private Config() {
    }

    public static int refreshTicks() {
        try {
            return REFRESH_SECONDS.get() * 20;
        } catch (IllegalStateException notLoaded) {
            return 20;
        }
    }

    public static boolean titleAsDestination() {
        try {
            return TITLE_AS_DESTINATION.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    public static int commandStops() {
        try {
            return COMMAND_STOPS.get();
        } catch (IllegalStateException notLoaded) {
            return 4;
        }
    }

    public static int notifyLeadTicks() {
        try {
            return NOTIFY_LEAD_SECONDS.get() * 20;
        } catch (IllegalStateException notLoaded) {
            return 600;
        }
    }

    public static boolean navigatorLearnedStays() {
        try {
            return NAVIGATOR_LEARNED_STAYS.get();
        } catch (IllegalStateException notLoaded) {
            return false;
        }
    }

    public static boolean notifySound() {
        try {
            return NOTIFY_SOUND.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** Config value, or the default while the config is not loaded yet. */
    public static boolean navigatorIntegration() {
        try {
            return NAVIGATOR_INTEGRATION.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }
}
