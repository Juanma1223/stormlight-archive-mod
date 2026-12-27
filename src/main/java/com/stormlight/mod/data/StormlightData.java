package com.stormlight.mod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stormlight.mod.core.Polestone;
import com.stormlight.mod.core.RadiantOrder;
import com.stormlight.mod.core.ShardbladeType;
import com.stormlight.mod.core.Surge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * Persistent player attachment storing Stormlight reserve, Radiant Order, Ideal progression,
 * active Surges, bonded dead Shardblade, and 10-heartbeat summoning state.
 */
public class StormlightData {
    public static final float BASE_MAX_STORMLIGHT = 1000.0f;

    private float stormlight;
    private float maxStormlight;
    private RadiantOrder order;
    private int idealLevel; // 0 = unbonded, 1 = 1st Ideal, 2 = 2nd Ideal (Surges), 3 = 3rd Ideal (Living Blade)
    private int activeSurgeIndex;
    private boolean abrasionActive;
    private int reverseLashingTicks;
    private int lashingFlightTicks;

    // Bonded Dead Shardblade (can be summoned in 10 heartbeats even if dismissed)
    private String bondedDeadBladeId; // "" if none, else ShardbladeType.id
    private Polestone bondedBladeGem;
    private int summonTicksRemaining;
    private int summonTotalTicks;
    private boolean livingSpearForm; // Windrunner Sylblade <-> Sylspear toggle

    // Radiant progression counters (for organic Oath readiness)
    private int protectiveDeeds;
    private int truthsDiscovered;
    private int compassionDeeds;

    public StormlightData() {
        this(0.0f, BASE_MAX_STORMLIGHT, RadiantOrder.NONE, 0, 0, false, 0, 0,
                "", Polestone.DIAMOND, 0, 0, false, 0, 0, 0);
    }

    public StormlightData(float stormlight, float maxStormlight, RadiantOrder order, int idealLevel,
                          int activeSurgeIndex, boolean abrasionActive, int reverseLashingTicks, int lashingFlightTicks,
                          String bondedDeadBladeId, Polestone bondedBladeGem, int summonTicksRemaining, int summonTotalTicks,
                          boolean livingSpearForm, int protectiveDeeds, int truthsDiscovered, int compassionDeeds) {
        this.stormlight = Math.max(0.0f, stormlight);
        this.maxStormlight = Math.max(200.0f, maxStormlight);
        this.order = order == null ? RadiantOrder.NONE : order;
        this.idealLevel = Math.max(0, Math.min(3, idealLevel));
        this.activeSurgeIndex = Math.max(0, activeSurgeIndex);
        this.abrasionActive = abrasionActive;
        this.reverseLashingTicks = Math.max(0, reverseLashingTicks);
        this.lashingFlightTicks = Math.max(0, lashingFlightTicks);
        this.bondedDeadBladeId = bondedDeadBladeId == null ? "" : bondedDeadBladeId;
        this.bondedBladeGem = bondedBladeGem == null ? Polestone.DIAMOND : bondedBladeGem;
        this.summonTicksRemaining = Math.max(0, summonTicksRemaining);
        this.summonTotalTicks = Math.max(0, summonTotalTicks);
        this.livingSpearForm = livingSpearForm;
        this.protectiveDeeds = Math.max(0, protectiveDeeds);
        this.truthsDiscovered = Math.max(0, truthsDiscovered);
        this.compassionDeeds = Math.max(0, compassionDeeds);
    }

    public static final Codec<StormlightData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.optionalFieldOf("stormlight", 0.0f).forGetter(StormlightData::getStormlight),
            Codec.FLOAT.optionalFieldOf("max_stormlight", BASE_MAX_STORMLIGHT).forGetter(StormlightData::getMaxStormlight),
            RadiantOrder.CODEC.optionalFieldOf("order", RadiantOrder.NONE).forGetter(StormlightData::getOrder),
            Codec.INT.optionalFieldOf("ideal_level", 0).forGetter(StormlightData::getIdealLevel),
            Codec.INT.optionalFieldOf("active_surge_index", 0).forGetter(StormlightData::getActiveSurgeIndex),
            Codec.BOOL.optionalFieldOf("abrasion_active", false).forGetter(StormlightData::isAbrasionActive),
            Codec.INT.optionalFieldOf("reverse_lashing_ticks", 0).forGetter(StormlightData::getReverseLashingTicks),
            Codec.INT.optionalFieldOf("lashing_flight_ticks", 0).forGetter(StormlightData::getLashingFlightTicks),
            Codec.STRING.optionalFieldOf("bonded_dead_blade", "").forGetter(StormlightData::getBondedDeadBladeId),
            Polestone.CODEC.optionalFieldOf("bonded_blade_gem", Polestone.DIAMOND).forGetter(StormlightData::getBondedBladeGem),
            Codec.INT.optionalFieldOf("summon_ticks_remaining", 0).forGetter(StormlightData::getSummonTicksRemaining),
            Codec.INT.optionalFieldOf("summon_total_ticks", 0).forGetter(StormlightData::getSummonTotalTicks),
            Codec.BOOL.optionalFieldOf("living_spear_form", false).forGetter(StormlightData::isLivingSpearForm),
            Codec.INT.optionalFieldOf("protective_deeds", 0).forGetter(StormlightData::getProtectiveDeeds),
            Codec.INT.optionalFieldOf("truths_discovered", 0).forGetter(StormlightData::getTruthsDiscovered),
            Codec.INT.optionalFieldOf("compassion_deeds", 0).forGetter(StormlightData::getCompassionDeeds)
    ).apply(instance, StormlightData::new));

    public static final StreamCodec<ByteBuf, StormlightData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                buf.writeFloat(data.stormlight);
                buf.writeFloat(data.maxStormlight);
                RadiantOrder.STREAM_CODEC.encode(buf, data.order);
                buf.writeInt(data.idealLevel);
                buf.writeInt(data.activeSurgeIndex);
                buf.writeBoolean(data.abrasionActive);
                buf.writeInt(data.reverseLashingTicks);
                buf.writeInt(data.lashingFlightTicks);
                net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8.encode(buf, data.bondedDeadBladeId);
                Polestone.STREAM_CODEC.encode(buf, data.bondedBladeGem);
                buf.writeInt(data.summonTicksRemaining);
                buf.writeInt(data.summonTotalTicks);
                buf.writeBoolean(data.livingSpearForm);
                buf.writeInt(data.protectiveDeeds);
                buf.writeInt(data.truthsDiscovered);
                buf.writeInt(data.compassionDeeds);
            },
            buf -> new StormlightData(
                    buf.readFloat(),
                    buf.readFloat(),
                    RadiantOrder.STREAM_CODEC.decode(buf),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readBoolean(),
                    buf.readInt(),
                    buf.readInt(),
                    net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8.decode(buf),
                    Polestone.STREAM_CODEC.decode(buf),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readBoolean(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt()
            )
    );

    public void copyFrom(StormlightData other) {
        this.stormlight = other.stormlight;
        this.maxStormlight = other.maxStormlight;
        this.order = other.order;
        this.idealLevel = other.idealLevel;
        this.activeSurgeIndex = other.activeSurgeIndex;
        this.abrasionActive = other.abrasionActive;
        this.reverseLashingTicks = other.reverseLashingTicks;
        this.lashingFlightTicks = other.lashingFlightTicks;
        this.bondedDeadBladeId = other.bondedDeadBladeId;
        this.bondedBladeGem = other.bondedBladeGem;
        this.summonTicksRemaining = other.summonTicksRemaining;
        this.summonTotalTicks = other.summonTotalTicks;
        this.livingSpearForm = other.livingSpearForm;
        this.protectiveDeeds = other.protectiveDeeds;
        this.truthsDiscovered = other.truthsDiscovered;
        this.compassionDeeds = other.compassionDeeds;
    }

    public float getStormlight() { return stormlight; }
    public float getMaxStormlight() { return maxStormlight; }
    public RadiantOrder getOrder() { return order; }
    public int getIdealLevel() { return idealLevel; }
    public int getActiveSurgeIndex() { return activeSurgeIndex; }
    public boolean isAbrasionActive() { return abrasionActive; }
    public int getReverseLashingTicks() { return reverseLashingTicks; }
    public int getLashingFlightTicks() { return lashingFlightTicks; }
    public String getBondedDeadBladeId() { return bondedDeadBladeId; }
    public Polestone getBondedBladeGem() { return bondedBladeGem; }
    public int getSummonTicksRemaining() { return summonTicksRemaining; }
    public int getSummonTotalTicks() { return summonTotalTicks; }
    public boolean isLivingSpearForm() { return livingSpearForm; }
    public int getProtectiveDeeds() { return protectiveDeeds; }
    public int getTruthsDiscovered() { return truthsDiscovered; }
    public int getCompassionDeeds() { return compassionDeeds; }

    public boolean hasStormlight() {
        return stormlight > 0.5f;
    }

    public boolean hasStormlight(float amount) {
        return stormlight >= amount;
    }

    public float addStormlight(float amount) {
        float before = this.stormlight;
        this.stormlight = Math.min(this.maxStormlight, this.stormlight + Math.max(0.0f, amount));
        return this.stormlight - before;
    }

    public boolean consumeStormlight(float amount) {
        if (this.stormlight < amount) return false;
        this.stormlight = Math.max(0.0f, this.stormlight - amount);
        return true;
    }

    public void drainStormlight(float amount) {
        this.stormlight = Math.max(0.0f, this.stormlight - Math.max(0.0f, amount));
    }

    public void setStormlight(float amount) {
        this.stormlight = Math.max(0.0f, Math.min(this.maxStormlight, amount));
    }

    public void refillStormlight() {
        this.stormlight = this.maxStormlight;
    }

    public void setOrder(RadiantOrder order) {
        this.order = order == null ? RadiantOrder.NONE : order;
        if (this.order == RadiantOrder.NONE) {
            this.idealLevel = 0;
            this.abrasionActive = false;
        }
        recalcMaxStormlight();
    }

    public void setIdealLevel(int idealLevel) {
        this.idealLevel = Math.max(0, Math.min(3, idealLevel));
        recalcMaxStormlight();
    }

    public void recalcMaxStormlight() {
        this.maxStormlight = BASE_MAX_STORMLIGHT + (this.idealLevel * 500.0f);
        if (this.stormlight > this.maxStormlight) {
            this.stormlight = this.maxStormlight;
        }
    }

    public float getLeakEfficiencyMultiplier() {
        return switch (idealLevel) {
            case 1 -> 0.80f;
            case 2 -> 0.55f;
            case 3 -> 0.35f;
            default -> 1.0f;
        };
    }

    public void setActiveSurgeIndex(int index) {
        this.activeSurgeIndex = Math.max(0, index);
    }

    public Surge getActiveSurge(boolean holdingJezrienHonorblade) {
        List<Surge> available = getAvailableSurges(holdingJezrienHonorblade);
        if (available.isEmpty()) return null;
        return available.get(Math.floorMod(activeSurgeIndex, available.size()));
    }

    public List<Surge> getAvailableSurges(boolean holdingJezrienHonorblade) {
        if (order != RadiantOrder.NONE && idealLevel >= 2) {
            return order.getSurges();
        }
        if (holdingJezrienHonorblade) {
            return List.of(Surge.GRAVITATION, Surge.ADHESION);
        }
        return List.of();
    }

    public void cycleSurge(boolean holdingJezrienHonorblade) {
        List<Surge> available = getAvailableSurges(holdingJezrienHonorblade);
        if (!available.isEmpty()) {
            this.activeSurgeIndex = (this.activeSurgeIndex + 1) % available.size();
        }
    }

    public void setAbrasionActive(boolean active) {
        this.abrasionActive = active;
    }

    public void setReverseLashingTicks(int ticks) {
        this.reverseLashingTicks = Math.max(0, ticks);
    }

    public void setLashingFlightTicks(int ticks) {
        this.lashingFlightTicks = Math.max(0, ticks);
    }

    public boolean hasBondedDeadBlade() {
        return bondedDeadBladeId != null && !bondedDeadBladeId.isEmpty();
    }

    public ShardbladeType getBondedDeadBladeType() {
        return hasBondedDeadBlade() ? ShardbladeType.byId(bondedDeadBladeId) : null;
    }

    public void bondDeadBlade(ShardbladeType type, Polestone gem) {
        this.bondedDeadBladeId = type == null ? "" : type.getId();
        this.bondedBladeGem = gem == null ? Polestone.DIAMOND : gem;
    }

    public void unbondDeadBlade() {
        this.bondedDeadBladeId = "";
        this.summonTicksRemaining = 0;
        this.summonTotalTicks = 0;
    }

    public boolean isSummoningBlade() {
        return summonTicksRemaining > 0;
    }

    public void startBladeSummon(int totalTicks) {
        this.summonTotalTicks = Math.max(1, totalTicks);
        this.summonTicksRemaining = this.summonTotalTicks;
    }

    public void cancelBladeSummon() {
        this.summonTicksRemaining = 0;
        this.summonTotalTicks = 0;
    }

    public void tickBladeSummon() {
        if (this.summonTicksRemaining > 0) {
            this.summonTicksRemaining--;
        }
    }

    public boolean canSummonLivingBlade() {
        return order != RadiantOrder.NONE && idealLevel >= 3;
    }

    public ShardbladeType getLivingBladeType() {
        if (!canSummonLivingBlade()) return null;
        if (order == RadiantOrder.WINDRUNNER && livingSpearForm) {
            return ShardbladeType.SYLSPEAR;
        }
        return order.getLivingBlade();
    }

    public void toggleLivingSpearForm() {
        this.livingSpearForm = !this.livingSpearForm;
    }

    public void incrementProtectiveDeeds() { this.protectiveDeeds++; }
    public void incrementTruthsDiscovered() { this.truthsDiscovered++; }
    public void incrementCompassionDeeds() { this.compassionDeeds++; }
}
