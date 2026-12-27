package com.stormlight.mod.item;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.core.Polestone;
import com.stormlight.mod.core.ShardbladeType;
import com.stormlight.mod.data.ShardbladeData;
import com.stormlight.mod.data.StormlightData;
import com.stormlight.mod.magic.StormlightHandler;
import com.stormlight.mod.registry.ModAttachments;
import com.stormlight.mod.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 3D Shardblade, Living Radiant Blade, or Jezrien's Honorblade.
 * Features extended reach, armor-piercing soul-severing strikes, effortless stone cutting,
 * gemstone pommel bonding, 10-heartbeat dead-blade summoning, and Radiant scream lore.
 */
public class ShardbladeItem extends Item {
    private static final ResourceLocation REACH_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(StormlightMod.MODID, "shardblade_reach");

    private final ShardbladeType bladeType;

    public ShardbladeItem(ShardbladeType bladeType, Properties properties) {
        super(properties.stacksTo(1).attributes(createShardbladeAttributes(bladeType)));
        this.bladeType = bladeType;
    }

    public static ItemAttributeModifiers createShardbladeAttributes(ShardbladeType type) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, type.getAttackDamage(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, type.getAttackSpeed(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE,
                        new AttributeModifier(REACH_MODIFIER_ID, type.getBonusReach(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    public ShardbladeType getBladeType() {
        return bladeType;
    }

    public static ShardbladeData getBladeData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SHARDBLADE_DATA.get(), ShardbladeData.UNBONDED);
    }

    public static void setBladeData(ItemStack stack, ShardbladeData data) {
        stack.set(ModDataComponents.SHARDBLADE_DATA.get(), data);
    }

    public static boolean isHoldingJezrienHonorblade(Player player) {
        return isBladeType(player.getMainHandItem(), ShardbladeType.JEZRIEN_HONORBLADE)
                || isBladeType(player.getOffhandItem(), ShardbladeType.JEZRIEN_HONORBLADE);
    }

    public static boolean isHoldingDeadShardblade(Player player) {
        return isDeadBlade(player.getMainHandItem()) || isDeadBlade(player.getOffhandItem());
    }

    public static boolean isDeadBlade(ItemStack stack) {
        return stack.getItem() instanceof ShardbladeItem blade && blade.getBladeType().isDead();
    }

    public static boolean isLivingBlade(ItemStack stack) {
        return stack.getItem() instanceof ShardbladeItem blade && blade.getBladeType().isLiving();
    }

    private static boolean isBladeType(ItemStack stack, ShardbladeType target) {
        return stack.getItem() instanceof ShardbladeItem blade && blade.getBladeType() == target;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide && target.level() instanceof ServerLevel level) {
            // Soul-severing armor-piercing damage (unless blocked by Shardplate!)
            boolean targetHasPlate = target instanceof Player p && ShardplateArmorItem.countPoweredPieces(p) > 0;
            if (!targetHasPlate) {
                float soulDamage = bladeType.isLiving() ? 6.0f : 5.0f;
                target.hurt(level.damageSources().magic(), soulDamage);
            }

            level.sendParticles(ParticleTypes.END_ROD,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                    10, 0.3, 0.4, 0.3, 0.05);

            // Iconic burned-out eyes smoke effect on defeat
            if (!target.isAlive() || target.getHealth() <= 0.0f) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE,
                        target.getX(), target.getEyeY(), target.getZ(),
                        12, 0.2, 0.15, 0.2, 0.03);
                level.sendParticles(ParticleTypes.SOUL,
                        target.getX(), target.getEyeY(), target.getZ(),
                        5, 0.2, 0.2, 0.2, 0.04);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float hardness = state.getDestroySpeed(null, BlockPos.ZERO);
        if (hardness >= 0.0f && hardness < 40.0f) {
            return 22.0f; // Cuts cleanly through stone, wood, and iron like butter
        }
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        float hardness = state.getDestroySpeed(null, BlockPos.ZERO);
        return hardness >= 0.0f && hardness < 40.0f;
    }

    /**
     * Shift + Right-click a block to cleanly slice straight through it with the Shardblade.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player != null && player.isShiftKeyDown()) {
            BlockPos pos = context.getClickedPos();
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness >= 0.0f && hardness < 40.0f) {
                if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
                    level.destroyBlock(pos, true, player);
                    serverLevel.sendParticles(ParticleTypes.END_ROD,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            10, 0.35, 0.35, 0.35, 0.04);
                    serverLevel.playSound(null, pos, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8f, 1.5f);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.useOn(context);
    }

    /**
     * Right-click with a Dead Shardblade while holding a Polestone in offhand (or sneaking) to bond it!
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (bladeType.isDead() && !level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            ShardbladeData bladeData = getBladeData(stack);
            ItemStack offhand = player.getOffhandItem();

            if (!bladeData.isBondedTo(serverPlayer.getStringUUID())) {
                Polestone gem = bladeData.pommelGem();
                boolean consumedGem = false;
                if (offhand.getItem() instanceof PolestoneItem polestoneItem) {
                    gem = polestoneItem.getPolestone();
                    if (!serverPlayer.isCreative()) {
                        offhand.shrink(1);
                    }
                    consumedGem = true;
                }

                if (consumedGem || bladeData.isBonded() || serverPlayer.isCreative()) {
                    ShardbladeData bonded = new ShardbladeData(
                            serverPlayer.getStringUUID(),
                            serverPlayer.getName().getString(),
                            gem,
                            true
                    );
                    setBladeData(stack, bonded);
                    StormlightData stormData = serverPlayer.getData(ModAttachments.STORMLIGHT.get());
                    stormData.bondDeadBlade(bladeType, gem);
                    StormlightHandler.syncToPlayer(serverPlayer);

                    serverPlayer.serverLevel().playSound(null, serverPlayer.blockPosition(),
                            SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.2f);
                    serverPlayer.serverLevel().sendParticles(ParticleTypes.END_ROD,
                            serverPlayer.getX(), serverPlayer.getY() + 1.1, serverPlayer.getZ(),
                            22, 0.4, 0.6, 0.4, 0.05);
                    serverPlayer.sendSystemMessage(Component.literal("You set a " + gem.getDisplayName()
                            + " into the pommel and bonded " + bladeType.getDisplayName()
                            + "! Press [B] anytime to dismiss or summon it in 10 heartbeats.")
                            .withStyle(ChatFormatting.AQUA));
                    return InteractionResultHolder.success(stack);
                } else {
                    serverPlayer.sendSystemMessage(Component.literal("Hold any cut Polestone in your offhand and right-click to set the pommel gem and bond this Shardblade.")
                            .withStyle(ChatFormatting.YELLOW));
                }
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return bladeType.isLiving() || bladeType.isHonorblade();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (bladeType.isLiving()) {
            tooltip.add(Component.literal("Living Radiant Shardblade — Instant Summon").withStyle(ChatFormatting.AQUA));
            if (bladeType == ShardbladeType.SYLBLADE || bladeType == ShardbladeType.SYLSPEAR) {
                tooltip.add(Component.literal("Shift + [B] to morph between Sylblade and Sylspear").withStyle(ChatFormatting.GRAY));
            }
        } else if (bladeType.isHonorblade()) {
            tooltip.add(Component.literal("Honorblade of Jezrien, Herald of Kings").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            tooltip.add(Component.literal("Grants Gravitation & Adhesion while held (uses extra Stormlight)").withStyle(ChatFormatting.AQUA));
        } else {
            ShardbladeData data = getBladeData(stack);
            if (data.isBonded()) {
                tooltip.add(Component.literal("Dead Shardblade — Bonded to " + data.bondedOwnerName()
                        + " (" + data.pommelGem().getDisplayName() + " pommel)").withStyle(ChatFormatting.AQUA));
                tooltip.add(Component.literal("Press [B] to dismiss or summon (10 heartbeats)").withStyle(ChatFormatting.GRAY));
            } else {
                tooltip.add(Component.literal("Unbonded Dead Shardblade").withStyle(ChatFormatting.YELLOW));
                tooltip.add(Component.literal("Hold a Polestone in offhand and right-click to bond").withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(Component.literal("Warning: Screams in the minds of Radiants (Ideal 2+)").withStyle(ChatFormatting.DARK_RED));
        }
        tooltip.add(Component.literal("Shift + Right-click blocks to slice cleanly through stone").withStyle(ChatFormatting.DARK_GRAY));
    }
}
