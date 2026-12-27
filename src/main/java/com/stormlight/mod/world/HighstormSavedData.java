package com.stormlight.mod.world;

import com.stormlight.mod.config.StormlightConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-world Highstorm cycle state.
 * Phases: 0 = CALM, 1 = APPROACHING, 2 = ACTIVE, 3 = RECEDING.
 */
public class HighstormSavedData extends SavedData {
    public static final int PHASE_CALM = 0;
    public static final int PHASE_APPROACHING = 1;
    public static final int PHASE_ACTIVE = 2;
    public static final int PHASE_RECEDING = 3;

    private static final String DATA_NAME = "stormlight_highstorm";

    private int phase = PHASE_CALM;
    private int ticksUntilNextTransition = 36000; // First Highstorm after ~1.5 Minecraft days
    private int stormCount = 0;

    public static HighstormSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(HighstormSavedData::new, HighstormSavedData::load),
                DATA_NAME
        );
    }

    public HighstormSavedData() {}

    public static HighstormSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        HighstormSavedData data = new HighstormSavedData();
        data.phase = tag.getInt("Phase");
        data.ticksUntilNextTransition = tag.getInt("TicksRemaining");
        data.stormCount = tag.getInt("StormCount");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Phase", phase);
        tag.putInt("TicksRemaining", ticksUntilNextTransition);
        tag.putInt("StormCount", stormCount);
        return tag;
    }

    public int getPhase() {
        return phase;
    }

    public int getTicksUntilNextTransition() {
        return ticksUntilNextTransition;
    }

    public int getStormCount() {
        return stormCount;
    }

    public boolean isStormActive() {
        return phase == PHASE_ACTIVE;
    }

    public boolean isStormApproaching() {
        return phase == PHASE_APPROACHING;
    }

    public float getIntensity() {
        return switch (phase) {
            case PHASE_APPROACHING -> {
                int warn = Math.max(1, StormlightConfig.HIGHSTORM_WARNING_TICKS.get());
                yield 1.0f - Math.min(1.0f, (float) ticksUntilNextTransition / warn);
            }
            case PHASE_ACTIVE -> 1.0f;
            case PHASE_RECEDING -> Math.min(1.0f, ticksUntilNextTransition / 400.0f);
            default -> 0.0f;
        };
    }

    public void startApproaching() {
        this.phase = PHASE_APPROACHING;
        this.ticksUntilNextTransition = StormlightConfig.HIGHSTORM_WARNING_TICKS.get();
        setDirty();
    }

    public void startActiveStorm() {
        this.phase = PHASE_ACTIVE;
        this.ticksUntilNextTransition = StormlightConfig.HIGHSTORM_DURATION_TICKS.get();
        this.stormCount++;
        setDirty();
    }

    public void startReceding() {
        this.phase = PHASE_RECEDING;
        this.ticksUntilNextTransition = 400;
        setDirty();
    }

    public void stopStorm() {
        this.phase = PHASE_CALM;
        this.ticksUntilNextTransition = StormlightConfig.HIGHSTORM_INTERVAL_TICKS.get();
        setDirty();
    }

    public boolean tickCountdown() {
        if (ticksUntilNextTransition > 0) {
            ticksUntilNextTransition--;
            if (ticksUntilNextTransition % 100 == 0) {
                setDirty();
            }
            return false;
        }
        return true;
    }
}
