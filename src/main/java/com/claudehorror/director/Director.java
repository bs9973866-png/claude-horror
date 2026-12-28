package com.claudehorror.director;

import com.claudehorror.HorrorMod;
import com.claudehorror.client.Arg;
import com.claudehorror.entity.DoppelgangerEntity;
import com.claudehorror.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Builds up tension for every player: quiet at first, then worse and worse. */
public class Director {
    private static final String KEY = "claudehorror";
    /** Seconds of play at which stages 1..4 begin. */
    private static final int[] STAGE_AT = {0, 60, 180, 360, 600};
    private static final String[] WHISPERS = {
            "обернись", "я уже дома", "открой дверь", "это не твоё лицо", "почему ты убегаешь от себя?", "я за тобой"};

    public static CompoundTag data(Player player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        CompoundTag mine = persisted.getCompound(KEY);
        persisted.put(KEY, mine);
        return mine;
    }

    public static int stage(CompoundTag d) {
        int time = d.getInt("time");
        for (int i = STAGE_AT.length - 1; i > 0; i--) {
            if (time >= STAGE_AT[i]) return i;
        }
        return 0;
    }

    public static void setStage(ServerPlayer player, int stage) {
        CompoundTag d = data(player);
        d.putInt("time", STAGE_AT[stage]);
        d.putInt("peace", 0);
        d.putInt("cooldown", 3);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0) return;
        CompoundTag d = data(player);
        if (player.isCreative() || player.isSpectator() || player.level().getDifficulty() == Difficulty.PEACEFUL) {
            Net.send(player, new Net.Fear(0));
            return;
        }
        if (d.getInt("peace") > 0) {
            d.putInt("peace", d.getInt("peace") - 1);
            Net.send(player, new Net.Fear(0));
            return;
        }
        d.putInt("time", d.getInt("time") + 1);
        int stage = stage(d);
        updateFear(player, d, stage);

        if (stage >= 2 && !d.getBoolean("house") && player.level().dimension() == Level.OVERWORLD
                && d.getInt("time") % 15 == 0) {
            House.tryBuild(player).ifPresent(pos -> {
                d.putBoolean("house", true);
                player.sendSystemMessage(Component.translatable("message.claudehorror.house", pos.getX(), pos.getZ())
                        .withStyle(ChatFormatting.DARK_RED));
            });
        }

        int cooldown = d.getInt("cooldown") - 1;
        if (cooldown <= 0) {
            event(player, stage);
            // Events come closer together as the stage grows.
            cooldown = 38 - stage * 6 + player.getRandom().nextInt(18);
        }
        d.putInt("cooldown", cooldown);
    }

    private static void updateFear(ServerPlayer player, CompoundTag d, int stage) {
        int fear = d.getInt("fear");
        boolean dark = player.level().getMaxLocalRawBrightness(player.blockPosition()) < 7;
        boolean near = !doppels(player, 32).isEmpty();
        fear += near ? 7 : dark && stage > 0 ? 1 + stage / 3 : -3;
        fear = Math.max(0, Math.min(100, fear));
        if (fear >= 100 && stage >= 3) {
            chase(player);
            fear = 50;
        }
        d.putInt("fear", fear);
        Net.send(player, new Net.Fear(fear));
    }

    private static List<DoppelgangerEntity> doppels(ServerPlayer player, double range) {
        return player.level().getEntitiesOfClass(DoppelgangerEntity.class, player.getBoundingBox().inflate(range),
                e -> player.getUUID().equals(e.getVictim()));
    }

    private static void event(ServerPlayer player, int stage) {
        if (!doppels(player, 64).isEmpty()) return;
        int roll = player.getRandom().nextInt(100);
        switch (stage) {
            case 0 -> Fx.sound(player, SoundEvents.AMBIENT_CAVE.value(), behind(player, 6), 0.8F, 0.6F);
            case 1 -> {
                if (roll < 30) footsteps(player);
                else if (roll < 50) Haunt.digging(player);
                else if (roll < 70) Fx.sound(player, HorrorMod.WHISPER.get(), behind(player, 3), 0.7F, 1F);
                else if (roll < 85) Haunt.sign(player);
                else Fx.sound(player, SoundEvents.CHEST_OPEN, behind(player, 5), 0.7F, 0.8F);
            }
            case 2 -> {
                if (roll < 20) stalk(player);
                else if (roll < 35) snuffTorch(player);
                else if (roll < 50) Haunt.sign(player);
                else if (roll < 62) Haunt.text(player);
                else if (roll < 74) Haunt.serverLog(player);
                else if (roll < 84) Haunt.files(player);
                else if (roll < 92) Haunt.digging(player);
                else fakeJoin(player);
            }
            case 3 -> {
                if (roll < 15) stalk(player);
                else if (roll < 27) knock(player);
                else if (roll < 37) fakeChat(player);
                else if (roll < 47) Haunt.sign(player);
                else if (roll < 59) lurkBehind(player);
                else if (roll < 69) Haunt.silence(player);
                else if (roll < 79) Haunt.glitch(player, Arg.FLASH, "");
                else if (roll < 86) Haunt.glitch(player, Arg.DISCONNECT, "");
                else if (roll < 93) Haunt.serverLog(player);
                else Haunt.text(player);
            }
            default -> {
                if (roll < 28) chase(player);
                else if (roll < 42) Haunt.silence(player);
                else if (roll < 54) lurkBehind(player);
                else if (roll < 62) knock(player);
                else if (roll < 70) Haunt.glitch(player, Arg.FLASH, "");
                else if (roll < 77) Haunt.text(player);
                else if (roll < 83) Haunt.glitch(player, Arg.DISCONNECT, "");
                else if (roll < 90) Fx.jumpscare(player, 14);
                else stalk(player);
            }
        }
    }

    private static Vec3 behind(ServerPlayer player, double d) {
        Vec3 look = player.getViewVector(1F);
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        return player.position().subtract(flat.scale(d));
    }

    private static void footsteps(ServerPlayer player) {
        for (int i = 0; i < 4; i++) {
            Vec3 pos = behind(player, 6 - i);
            int delay = i * 7;
            Scheduler.later(player.server, delay, () -> Fx.sound(player, SoundEvents.WOOD_STEP, pos, 1F, 0.8F));
        }
    }

    private static DoppelgangerEntity spawn(ServerPlayer player, BlockPos pos, DoppelgangerEntity.Mode mode) {
        ServerLevel level = player.serverLevel();
        DoppelgangerEntity e = HorrorMod.DOPPELGANGER.get().create(level);
        if (e == null) return null;
        float yaw = (float) Math.toDegrees(Math.atan2(player.getZ() - pos.getZ(), player.getX() - pos.getX())) - 90F;
        e.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        e.setup(player.getUUID(), mode);
        level.addFreshEntity(e);
        return e;
    }

    /** Stands far away and stares. */
    public static void stalk(ServerPlayer player) {
        Fx.findSpot(player, 20, 30, false).ifPresent(p -> spawn(player, p, DoppelgangerEntity.Mode.STALK));
    }

    /** Stands right behind the player and waits for them to turn around. */
    public static void lurkBehind(ServerPlayer player) {
        Fx.findSpot(player, 2, 3, true).ifPresent(p -> spawn(player, p, DoppelgangerEntity.Mode.BEHIND));
    }

    public static void chase(ServerPlayer player) {
        doppels(player, 64).forEach(DoppelgangerEntity::discard);
        Fx.findSpot(player, 10, 16, true).ifPresent(p -> {
            DoppelgangerEntity e = spawn(player, p, DoppelgangerEntity.Mode.CHASE);
            if (e != null) e.startChase(player);
        });
    }

    /** After every chase the player finds the next page of the story. */
    public static void chaseEnded(ServerPlayer player) {
        CompoundTag d = data(player);
        d.putInt("fear", 20);
        d.putInt("cooldown", 45);
        if (!player.isAlive()) return;
        // No flat ground for the house: the first note and the flashlight come to the player instead.
        if (!d.getBoolean("house")) {
            d.putBoolean("house", true);
            d.putInt("notes", 1);
            drop(player, new ItemStack(HorrorMod.NOTES.get(0).get()));
            drop(player, new ItemStack(HorrorMod.FLASHLIGHT.get()));
            drop(player, new ItemStack(HorrorMod.BATTERY.get(), 4));
            return;
        }
        int next = Math.max(1, d.getInt("notes"));
        if (next < 5) {
            d.putInt("notes", next + 1);
            drop(player, new ItemStack(HorrorMod.NOTES.get(next).get()));
        }
    }

    private static void drop(ServerPlayer player, ItemStack stack) {
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack);
        item.setUnlimitedLifetime();
        player.level().addFreshEntity(item);
    }

    private static List<BlockPos> nearby(ServerPlayer player, int r, java.util.function.Predicate<BlockState> test) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-r, -3, -r),
                player.blockPosition().offset(r, 3, r))) {
            if (test.test(player.level().getBlockState(p))) found.add(p.immutable());
        }
        return found;
    }

    private static void snuffTorch(ServerPlayer player) {
        List<BlockPos> torches = nearby(player, 8, s -> s.getBlock() instanceof TorchBlock);
        if (torches.isEmpty() || !player.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            footsteps(player);
            return;
        }
        BlockPos p = torches.get(player.getRandom().nextInt(torches.size()));
        player.level().destroyBlock(p, true);
        Fx.sound(player, SoundEvents.FIRE_EXTINGUISH, Vec3.atCenterOf(p), 1F, 0.6F);
    }

    private static Optional<BlockPos> door(ServerPlayer player) {
        return nearby(player, 10, s -> s.getBlock() instanceof DoorBlock
                && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER).stream().findAny();
    }

    private static void knock(ServerPlayer player) {
        Optional<BlockPos> door = door(player);
        if (door.isEmpty()) {
            footsteps(player);
            return;
        }
        BlockPos pos = door.get();
        Fx.sound(player, HorrorMod.KNOCK.get(), Vec3.atCenterOf(pos), 2F, 1F);
        if (player.getRandom().nextBoolean()) {
            Scheduler.later(player.server, 100, () -> {
                BlockState s = player.level().getBlockState(pos);
                if (s.getBlock() instanceof DoorBlock block) {
                    block.setOpen(null, player.level(), s, pos, true);
                    Fx.sound(player, HorrorMod.BREATH.get(), Vec3.atCenterOf(pos), 1.5F, 0.9F);
                }
            });
        }
    }

    private static void fakeChat(ServerPlayer player) {
        String text = WHISPERS[player.getRandom().nextInt(WHISPERS.length)];
        player.sendSystemMessage(Component.literal("<" + player.getGameProfile().getName() + "> " + text));
        Fx.sound(player, HorrorMod.WHISPER.get(), behind(player, 2), 1F, 0.8F);
    }

    private static void fakeJoin(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("multiplayer.player.joined", player.getDisplayName())
                .withStyle(ChatFormatting.YELLOW));
    }
}
