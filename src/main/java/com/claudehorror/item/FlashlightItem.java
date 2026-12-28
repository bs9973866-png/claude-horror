package com.claudehorror.item;

import com.claudehorror.HorrorMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FlashlightItem extends Item {
    public FlashlightItem(Properties props) {
        super(props);
    }

    public static boolean isLit(ItemStack s) {
        return s.getItem() instanceof FlashlightItem && s.hasTag() && s.getTag().getBoolean("On")
                && s.getDamageValue() < s.getMaxDamage() - 1;
    }

    public static boolean isHoldingLit(Player p) {
        return isLit(p.getMainHandItem()) || isLit(p.getOffhandItem());
    }

    /** Right click: on/off. Sneak + right click: put in a new battery. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                for (ItemStack other : player.getInventory().items) {
                    if (other.is(HorrorMod.BATTERY.get()) && stack.getDamageValue() > 0) {
                        other.shrink(1);
                        stack.setDamageValue(0);
                        break;
                    }
                }
            } else {
                stack.getOrCreateTag().putBoolean("On", !stack.getOrCreateTag().getBoolean("On"));
            }
            level.playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.5F, 1.4F);
            if (stack.getDamageValue() >= stack.getMaxDamage() - 1) {
                player.displayClientMessage(Component.translatable("message.claudehorror.battery"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }

    /** Moves an invisible light block to where the player points the flashlight. */
    public static class Lights {
        private static final Map<UUID, GlobalPos> PLACED = new HashMap<>();

        @SubscribeEvent
        public static void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer player)) return;
            if (player.tickCount % 3 != 0) return;
            if (!isHoldingLit(player)) {
                clear(player.server, player.getUUID());
                return;
            }
            ItemStack stack = isLit(player.getMainHandItem()) ? player.getMainHandItem() : player.getOffhandItem();
            if (player.tickCount % 21 == 0 && !player.isCreative()) {
                stack.setDamageValue(stack.getDamageValue() + 1);
            }
            ServerLevel level = player.serverLevel();
            HitResult hit = player.pick(14, 1F, false);
            BlockPos pos = hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK
                    ? b.getBlockPos().relative(b.getDirection())
                    : BlockPos.containing(hit.getLocation());
            boolean flicker = stack.getDamageValue() > stack.getMaxDamage() - 40 && player.getRandom().nextInt(4) == 0;
            GlobalPos old = PLACED.get(player.getUUID());
            GlobalPos now = GlobalPos.of(level.dimension(), pos);
            if (flicker || (old != null && !old.equals(now))) clear(player.server, player.getUUID());
            if (!flicker && level.isEmptyBlock(pos) && !level.getBlockState(pos).is(Blocks.LIGHT)) {
                level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 14), 3);
                PLACED.put(player.getUUID(), now);
            }
        }

        private static void clear(MinecraftServer server, UUID id) {
            GlobalPos p = PLACED.remove(id);
            if (p == null) return;
            ServerLevel level = server.getLevel(p.dimension());
            if (level != null && level.getBlockState(p.pos()).is(Blocks.LIGHT)) {
                level.removeBlock(p.pos(), false);
            }
        }

        @SubscribeEvent
        public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
            if (e.getEntity() instanceof ServerPlayer p) clear(p.server, p.getUUID());
        }

        @SubscribeEvent
        public static void stopping(ServerStoppingEvent e) {
            PLACED.keySet().stream().toList().forEach(id -> clear(e.getServer(), id));
        }
    }
}
