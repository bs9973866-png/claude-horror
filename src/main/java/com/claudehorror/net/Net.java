package com.claudehorror.net;

import com.claudehorror.HorrorMod;
import com.claudehorror.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Net {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HorrorMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Fear(int value) {}
    public record Scare(int ticks) {}
    public record Glitch(int type, String text) {}

    public static void register() {
        CHANNEL.registerMessage(0, Fear.class,
                (m, buf) -> buf.writeVarInt(m.value()),
                (FriendlyByteBuf buf) -> new Fear(buf.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientState.setFear(m.value())));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(1, Scare.class,
                (m, buf) -> buf.writeVarInt(m.ticks()),
                (FriendlyByteBuf buf) -> new Scare(buf.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientState.scare(m.ticks())));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(2, Glitch.class,
                (m, buf) -> { buf.writeVarInt(m.type()); buf.writeUtf(m.text()); },
                (FriendlyByteBuf buf) -> new Glitch(buf.readVarInt(), buf.readUtf()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> com.claudehorror.client.Arg.handle(m.type(), m.text())));
                    ctx.get().setPacketHandled(true);
                });
    }

    public static void send(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }
}
