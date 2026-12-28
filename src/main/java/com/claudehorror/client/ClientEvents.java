package com.claudehorror.client;

import com.claudehorror.HorrorMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

public class ClientEvents {
    private static final Random RANDOM = new Random();

    @Mod.EventBusSubscriber(modid = HorrorMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBus {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(HorrorMod.DOPPELGANGER.get(), DoppelgangerRenderer::new);
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("horror", (gui, g, partial, w, h) -> {
                if (ClientState.scareTicks > 0) drawScare(g, w, h);
                else drawFear(g, w, h);
                if (Arg.flashTicks > 0) drawScare(g, w, h);
                if (Arg.textTicks > 0) Arg.drawText(g, w, h);
            });
        }
    }

    @Mod.EventBusSubscriber(modid = HorrorMod.ID, value = Dist.CLIENT)
    public static class ForgeBus {
        private static int beat;

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                ClientState.fear = 0;
                ClientState.scareTicks = 0;
                Arg.reset();
                return;
            }
            if (mc.isPaused()) return;
            Arg.tick();
            if (ClientState.scareTicks > 0) ClientState.scareTicks--;
            if (ClientState.fear > 35 && --beat <= 0) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(HorrorMod.HEARTBEAT.get(), 1F,
                        ClientState.fear / 100F));
                beat = 34 - ClientState.fear / 5;
            }
        }

        @SubscribeEvent
        public static void shake(ViewportEvent.ComputeCameraAngles e) {
            float power = ClientState.scareTicks > 0 ? 3F : ClientState.fear > 80 ? 0.25F : 0F;
            if (power == 0F) return;
            e.setYaw(e.getYaw() + (RANDOM.nextFloat() - 0.5F) * power);
            e.setPitch(e.getPitch() + (RANDOM.nextFloat() - 0.5F) * power);
        }

        @SubscribeEvent
        public static void fog(ViewportEvent.RenderFog e) {
            if (ClientState.fear <= 40) return;
            float far = Math.max(14F, e.getFarPlaneDistance() * (1F - (ClientState.fear - 40) / 65F));
            if (far < e.getFarPlaneDistance()) {
                e.setNearPlaneDistance(2F);
                e.setFarPlaneDistance(far);
                e.setCanceled(true);
            }
        }
    }

    private static void drawFear(GuiGraphics g, int w, int h) {
        if (ClientState.fear < 20) return;
        int alpha = Math.min(230, (ClientState.fear - 20) * 3);
        int dark = alpha << 24;
        g.fillGradient(0, 0, w, h / 3, dark, 0);
        g.fillGradient(0, h - h / 3, w, h, 0, dark);
    }

    /** Your own face, but wrong, right in front of your eyes. */
    private static void drawScare(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ResourceLocation skin = mc.player.getSkinTextureLocation();
        g.fill(0, 0, w, h, 0xFF000000);
        // p = size of one skin pixel on screen; the face lunges closer every tick.
        int p = Math.max(4, h / 9) + Math.max(0, 40 - ClientState.scareTicks) / 5;
        int x = w / 2 - p * 4 + RANDOM.nextInt(p) - p / 2;
        int y = h / 2 - p * 4 + RANDOM.nextInt(p) - p / 2;
        g.blit(skin, x, y, p * 8, p * 8, 8F, 8F, 8, 8, 64, 64);
        for (int eye : new int[]{1, 5}) {
            g.fill(x + eye * p, y + 3 * p, x + (eye + 2) * p, y + 5 * p, 0xFF000000);
            int cx = x + eye * p + p;
            int cy = y + 4 * p;
            g.fill(cx - p / 6, cy - p / 6, cx + p / 6 + 1, cy + p / 6 + 1, 0xFFFFFFFF);
        }
        int bottom = y + 9 * p;
        g.fill(x + 2 * p, y + 6 * p - p / 2, x + 6 * p, bottom, 0xFF0A0000);
        for (int tx = x + 2 * p; tx + p / 3 < x + 6 * p; tx += p / 2 + 1) {
            g.fill(tx, y + 6 * p - p / 2, tx + p / 3, y + 6 * p, 0xFFD8D0B8);
            g.fill(tx, bottom - p / 2, tx + p / 3, bottom, 0xFFD8D0B8);
        }
        g.fill(0, 0, w, h, 0x30800000);
    }
}
