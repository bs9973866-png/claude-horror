package com.claudehorror.item;

import com.claudehorror.HorrorMod;
import com.claudehorror.director.Director;
import com.claudehorror.entity.DoppelgangerEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The ritual: use it at night to call him, then use it on him to banish him. */
public class SealItem extends Item {
    public SealItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) {
            if (level.isNight()) {
                Director.chase(p);
                p.getCooldowns().addCooldown(this, 200);
            } else {
                p.displayClientMessage(Component.translatable("message.claudehorror.night"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        if (!(target instanceof DoppelgangerEntity doppel)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            Director.data(p).putInt("peace", 3600);
            Director.data(p).putInt("time", 0);
            Director.data(p).putInt("fear", 0);
            Director.data(p).putInt("notes", 0);
            Director.data(p).putBoolean("house", false);
            com.claudehorror.director.Fx.sound(p, HorrorMod.SCREAM.get(), doppel.position(), 2F, 0.5F);
            com.claudehorror.director.Fx.sound(p, SoundEvents.BEACON_ACTIVATE, p.position(), 1F, 1F);
            doppel.vanish();
            p.sendSystemMessage(Component.translatable("message.claudehorror.banished"));
            p.getInventory().clearOrCountMatchingItems(s -> s.is(this), 1, p.inventoryMenu.getCraftSlots());
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
