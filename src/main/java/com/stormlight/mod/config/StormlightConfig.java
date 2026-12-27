package com.stormlight.mod.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class StormlightConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue HIGHSTORM_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue HIGHSTORM_WARNING_TICKS;
    public static final ModConfigSpec.IntValue HIGHSTORM_DURATION_TICKS;
    public static final ModConfigSpec.DoubleValue HIGHSTORM_DEBRIS_DAMAGE;
    public static final ModConfigSpec.DoubleValue BASE_STORMLIGHT_LEAK_PER_SECOND;
    public static final ModConfigSpec.DoubleValue HONORBLADE_COST_MULTIPLIER;
    public static final ModConfigSpec.IntValue DEAD_BLADE_SUMMON_TICKS;
    public static final ModConfigSpec.BooleanValue ENABLE_HIGHSTORM_DAMAGE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Highstorm Settings").push("highstorm");
        HIGHSTORM_INTERVAL_TICKS = builder
                .comment("Ticks between Highstorms (default: 72000 = 3 Minecraft days)")
                .defineInRange("highstormIntervalTicks", 72000, 2400, 480000);
        HIGHSTORM_WARNING_TICKS = builder
                .comment("Ticks of approaching stormwall warning before the Highstorm hits (default: 1200 = 60s)")
                .defineInRange("highstormWarningTicks", 1200, 100, 12000);
        HIGHSTORM_DURATION_TICKS = builder
                .comment("Ticks that an active Highstorm lasts (default: 3600 = 3 minutes)")
                .defineInRange("highstormDurationTicks", 3600, 200, 24000);
        HIGHSTORM_DEBRIS_DAMAGE = builder
                .comment("Damage dealt periodically to unsheltered entities during a Highstorm")
                .defineInRange("highstormDebrisDamage", 3.0, 0.0, 20.0);
        ENABLE_HIGHSTORM_DAMAGE = builder
                .comment("Whether Highstorms deal wind/debris damage to players without overhead shelter")
                .define("enableHighstormDamage", true);
        builder.pop();

        builder.comment("Stormlight & Surgebinding Settings").push("stormlight");
        BASE_STORMLIGHT_LEAK_PER_SECOND = builder
                .comment("Base Stormlight leaked per second by an unbonded/First Ideal holder")
                .defineInRange("baseStormlightLeakPerSecond", 2.0, 0.1, 25.0);
        HONORBLADE_COST_MULTIPLIER = builder
                .comment("Stormlight consumption multiplier when using Jezrien's Honorblade instead of a spren bond")
                .defineInRange("honorbladeCostMultiplier", 1.6, 1.0, 5.0);
        DEAD_BLADE_SUMMON_TICKS = builder
                .comment("Ticks for the 10-heartbeat summon of a dead Shardblade (default: 150 = 7.5 seconds)")
                .defineInRange("deadBladeSummonTicks", 150, 20, 400);
        builder.pop();

        SPEC = builder.build();
    }

    private StormlightConfig() {}
}
