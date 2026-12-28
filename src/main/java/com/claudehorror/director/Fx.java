package com.claudehorror.director;

import com.claudehorror.HorrorMod;
import com.claudehorror.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public class Fx {
    /** Plays a positional sound that only this player hears. */
    public static void sound(ServerPlayer player, SoundEvent sound, Vec3 pos, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                SoundSource.HOSTILE, pos.x, pos.y, pos.z, volume, pitch, player.getRandom().nextLong()));
    }

    public static void jumpscare(ServerPlayer player, int ticks) {
        sound(player, HorrorMod.SCREAM.get(), player.getEyePosition(), 1F, 1F);
        Net.send(player, new Net.Scare(ticks));
    }

    public static boolean isLookingAt(ServerPlayer player, Entity target) {
        Vec3 to = target.getEyePosition().subtract(player.getEyePosition()).normalize();
        return player.getViewVector(1F).dot(to) > 0.9 && player.hasLineOfSight(target);
    }

    /** A free standing spot around the player, on the surface or inside a cave. */
    public static Optional<BlockPos> findSpot(ServerPlayer player, int min, int max, boolean behind) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getViewVector(1F);
        double base = Math.atan2(look.z, look.x) + (behind ? Math.PI : 0);
        for (int attempt = 0; attempt < 40; attempt++) {
            double angle = base + (player.getRandom().nextDouble() - 0.5) * 2.0;
            double d = min + player.getRandom().nextDouble() * (max - min);
            BlockPos start = BlockPos.containing(player.getX() + Math.cos(angle) * d, player.getY(),
                    player.getZ() + Math.sin(angle) * d);
            if (!level.isLoaded(start)) continue;
            for (int dy = 6; dy >= -6; dy--) {
                BlockPos p = start.above(dy);
                if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)
                        && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                        && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                        && level.getFluidState(p).isEmpty()) {
                    return Optional.of(p);
                }
            }
        }
        return Optional.empty();
    }
}
