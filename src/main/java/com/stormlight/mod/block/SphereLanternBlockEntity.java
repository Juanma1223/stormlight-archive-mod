package com.stormlight.mod.block;

import com.stormlight.mod.data.SphereData;
import com.stormlight.mod.item.SphereItem;
import com.stormlight.mod.registry.ModBlockEntities;
import com.stormlight.mod.world.HighstormSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SphereLanternBlockEntity extends BlockEntity {
    private ItemStack storedSpheres = ItemStack.EMPTY;

    public SphereLanternBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPHERE_LANTERN.get(), pos, state);
    }

    public ItemStack getStoredSpheres() {
        return storedSpheres;
    }

    public boolean insertSpheres(ItemStack input) {
        if (!(input.getItem() instanceof SphereItem)) return false;
        if (storedSpheres.isEmpty()) {
            int move = Math.min(input.getCount(), 16);
            storedSpheres = input.split(move);
            syncLightState();
            setChanged();
            return true;
        }
        if (ItemStack.isSameItemSameComponents(storedSpheres, input) && storedSpheres.getCount() < 16) {
            int space = 16 - storedSpheres.getCount();
            int move = Math.min(space, input.getCount());
            storedSpheres.grow(move);
            input.shrink(move);
            syncLightState();
            setChanged();
            return true;
        }
        return false;
    }

    public ItemStack extractSpheres() {
        if (storedSpheres.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = storedSpheres.copy();
        storedSpheres = ItemStack.EMPTY;
        syncLightState();
        setChanged();
        return out;
    }

    private void syncLightState() {
        if (level == null) return;
        boolean infused = !storedSpheres.isEmpty() && SphereItem.isInfused(storedSpheres);
        BlockState state = getBlockState();
        if (state.getValue(SphereLanternBlock.INFUSED) != infused) {
            level.setBlock(worldPosition, state.setValue(SphereLanternBlock.INFUSED, infused), 3);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SphereLanternBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (be.storedSpheres.isEmpty() || !(be.storedSpheres.getItem() instanceof SphereItem sphereItem)) {
            if (state.getValue(SphereLanternBlock.INFUSED)) {
                level.setBlock(pos, state.setValue(SphereLanternBlock.INFUSED, false), 3);
            }
            return;
        }

        // Tick once every 20 ticks (1 second)
        if (serverLevel.getGameTime() % 20L != 0L) return;

        HighstormSavedData storm = HighstormSavedData.get(serverLevel);
        boolean exposedToHighstorm = storm.isStormActive() && serverLevel.canSeeSky(pos.above());
        SphereData data = SphereItem.getSphereData(be.storedSpheres);

        if (exposedToHighstorm) {
            float max = sphereItem.getDenomination().getMaxStormlight();
            if (data.stormlight() < max) {
                float recharge = max * 0.25f;
                SphereItem.setSphereData(be.storedSpheres, data.withStormlight(data.stormlight() + recharge, sphereItem.getDenomination()));
                be.setChanged();
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5,
                        6, 0.2, 0.25, 0.2, 0.02);
            }
        } else if (data.isInfused()) {
            // Very slow ambient leak inside a sealed lantern (lasts many Minecraft days)
            float leak = 0.08f * data.polestone().getLeakRateMultiplier();
            SphereItem.setSphereData(be.storedSpheres, data.withStormlight(data.stormlight() - leak, sphereItem.getDenomination()));
            be.setChanged();
            if (serverLevel.random.nextFloat() < 0.35f) {
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        pos.getX() + 0.5, pos.getY() + 0.55, pos.getZ() + 0.5,
                        1, 0.15, 0.15, 0.15, 0.005);
            }
        }

        be.syncLightState();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!storedSpheres.isEmpty()) {
            tag.put("StoredSpheres", storedSpheres.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("StoredSpheres")) {
            storedSpheres = ItemStack.parseOptional(registries, tag.getCompound("StoredSpheres"));
        } else {
            storedSpheres = ItemStack.EMPTY;
        }
    }
}
