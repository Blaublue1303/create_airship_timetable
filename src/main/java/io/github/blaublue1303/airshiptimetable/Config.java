package io.github.blaublue1303.airshiptimetable;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config (config/airshiptimetable-common.toml). */
public final class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue NAVIGATOR_INTEGRATION;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("navigator");
        NAVIGATOR_INTEGRATION = builder
                .comment("Add automated airships to the route search of Create Railways Navigator (0.9.x or 0.10+).",
                        "Airship stations can then be used as start, destination or transfer point.",
                        "Put an airship station and a train station into the same Navigator station tag to allow transfers between them.")
                .define("enabled", true);
        builder.pop();
        SPEC = builder.build();
    }

    private Config() {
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
