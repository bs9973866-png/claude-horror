package com.claudehorror.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class NoteItem extends Item {
    private final int number;

    public NoteItem(int number, Properties props) {
        super(props);
        this.number = number;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            player.sendSystemMessage(Component.translatable("note.claudehorror." + number)
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
