package com.claudehorror.director;

import com.claudehorror.HorrorMod;
import com.claudehorror.client.Arg;
import com.claudehorror.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** The ARG part: the game itself starts to behave wrong. */
public class Haunt {
    private static final String[][] SIGNS = {
            {"", "не", "оборачивайся", ""},
            {"я жил", "в этом доме", "раньше тебя", ""},
            {"это ты", "поставил", "эту табличку", "вспомни"},
            {"ьсинрев", "ьсинрев", "ьсинрев", ""},
            {"01101111", "01101110", "", "он"},
            {"сколько", "тебя", "здесь?", "я насчитал 2"}};
    private static final String[] TEXTS = {"ТЫ НЕ ОДИН", "ЭТО НЕ ТВОИ РУКИ", "КТО ИГРАЕТ?", "НЕ СПИ", "Я ВИЖУ ТЕБЯ"};

    public static void glitch(ServerPlayer player, int type, String text) {
        Net.send(player, new Net.Glitch(type, text));
    }

    public static void text(ServerPlayer player) {
        glitch(player, Arg.TEXT, TEXTS[player.getRandom().nextInt(TEXTS.length)]);
        Fx.sound(player, HorrorMod.WHISPER.get(), player.getEyePosition(), 1F, 0.5F);
    }

    public static void files(ServerPlayer player) {
        BlockPos p = player.blockPosition();
        glitch(player, Arg.FILES, p.getX() + " " + p.getY() + " " + p.getZ());
        player.sendSystemMessage(Component.literal("Создан файл: claudehorror_ARG/ne_otkryvay.txt")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    public static void serverLog(ServerPlayer player) {
        String name = player.getGameProfile().getName();
        String[] lines = {
                "[Server] Сохранение игрока " + name + " (2)...",
                "[Server] Ошибка: найдено два игрока " + name + ". Какой из них лишний?",
                "[Server] " + name + " открыл вашу дверь",
                name + " получил достижение [Теперь это мой дом]"};
        player.sendSystemMessage(Component.literal(lines[player.getRandom().nextInt(lines.length)])
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        glitch(player, Arg.TITLE, "Minecraft 1.20.1 - играет " + name + " (2)");
    }

    /** A sign that was not there a moment ago. It only replaces air. */
    public static void sign(ServerPlayer player) {
        Fx.findSpot(player, 3, 7, true).ifPresent(pos -> {
            var level = player.serverLevel();
            if (!level.isEmptyBlock(pos)) return;
            float yaw = (float) Math.toDegrees(Math.atan2(player.getZ() - pos.getZ(), player.getX() - pos.getX())) - 90F;
            level.setBlock(pos, Blocks.DARK_OAK_SIGN.defaultBlockState()
                    .setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(yaw)), 3);
            if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
                String[] lines = SIGNS[player.getRandom().nextInt(SIGNS.length)];
                sign.updateText(t -> {
                    for (int i = 0; i < 4; i++) t = t.setMessage(i, Component.literal(lines[i]));
                    return t;
                }, true);
            }
            Fx.sound(player, SoundEvents.WOOD_PLACE, Vec3.atCenterOf(pos), 1F, 0.6F);
        });
    }

    public static void digging(ServerPlayer player) {
        Vec3 look = player.getViewVector(1F);
        Vec3 pos = player.position().subtract(new Vec3(look.x, 0, look.z).normalize().scale(4));
        for (int i = 0; i < 8; i++) {
            Scheduler.later(player.server, i * 5, () -> Fx.sound(player, SoundEvents.STONE_HIT, pos, 1F, 0.7F));
        }
        Scheduler.later(player.server, 45, () -> Fx.sound(player, SoundEvents.STONE_BREAK, pos, 1F, 0.7F));
    }

    /** All sound stops, a long pause, and then he is right behind you. */
    public static void silence(ServerPlayer player) {
        for (int i = 0; i < 6; i++) {
            Scheduler.later(player.server, i * 20, () -> glitch(player, Arg.SILENCE, ""));
        }
        Scheduler.later(player.server, 125, () -> {
            Director.lurkBehind(player);
            Fx.sound(player, HorrorMod.KNOCK.get(), player.position(), 1F, 0.5F);
        });
    }

    @SubscribeEvent
    public static void wakeUp(PlayerWakeUpEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer player) || player.isCreative()) return;
        var data = Director.data(player);
        if (data.getInt("peace") > 0 || Director.stage(data) < 2 || player.getRandom().nextBoolean()) return;
        Scheduler.later(player.server, 15, () -> {
            Fx.jumpscare(player, 20);
            sign(player);
        });
    }
}
