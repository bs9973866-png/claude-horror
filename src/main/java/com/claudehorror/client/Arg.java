package com.claudehorror.client;

import com.claudehorror.HorrorMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/** ARG style tricks. Everything stays inside the game window and the game folder. */
public class Arg {
    public static final int FLASH = 0, TEXT = 1, DISCONNECT = 2, SILENCE = 3, TITLE = 4, FILES = 5;

    private static final Random RANDOM = new Random();
    static int flashTicks, textTicks, titleTicks;
    private static String text = "";

    public static void handle(int type, String value) {
        Minecraft mc = Minecraft.getInstance();
        if (type == SILENCE) {
            mc.getSoundManager().stop();
            return;
        }
        if (!HorrorMod.ARG.get()) return;
        switch (type) {
            case FLASH -> { if (HorrorMod.JUMPSCARES.get()) flashTicks = 3; }
            case TEXT -> { text = value; textTicks = 30; }
            case DISCONNECT -> mc.setScreen(new FakeDisconnectScreen());
            case TITLE -> { mc.getWindow().setTitle(value); titleTicks = 600; }
            case FILES -> writeFiles(mc, value);
            default -> { }
        }
    }

    static void tick() {
        if (flashTicks > 0) flashTicks--;
        if (textTicks > 0) textTicks--;
        if (titleTicks > 0 && --titleTicks == 0) Minecraft.getInstance().updateTitle();
    }

    static void reset() {
        flashTicks = 0;
        textTicks = 0;
        if (titleTicks > 0) {
            titleTicks = 0;
            Minecraft.getInstance().updateTitle();
        }
    }

    static void drawText(GuiGraphics g, int w, int h) {
        for (int i = 0; i < 60; i++) {
            int y = RANDOM.nextInt(h);
            g.fill(0, y, w, y + 1 + RANDOM.nextInt(2), RANDOM.nextBoolean() ? 0x50FFFFFF : 0x90000000);
        }
        var font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(w / 2F, h / 2F, 0);
        g.pose().scale(3, 3, 1);
        int x = -font.width(text) / 2 + RANDOM.nextInt(3) - 1;
        g.drawString(font, text, x + 1, -4, 0x00FFFF, false);
        g.drawString(font, text, x, -4 + RANDOM.nextInt(3) - 1, 0xC00000, false);
        g.pose().popPose();
    }

    /** New .txt files appear in <game folder>/claudehorror_ARG. Existing files are never overwritten. */
    private static void writeFiles(Minecraft mc, String position) {
        Path dir = mc.gameDirectory.toPath().resolve("claudehorror_ARG");
        StringBuilder bits = new StringBuilder();
        for (byte b : "он уже внутри".getBytes(StandardCharsets.UTF_8)) {
            bits.append(String.format("%8s", Integer.toBinaryString(b & 255)).replace(' ', '0')).append(' ');
        }
        try {
            Files.createDirectories(dir);
            write(dir.resolve("ne_otkryvay.txt"), "Я же просил не открывать.\nТеперь прочти запись 02.\n");
            write(dir.resolve("zapis_02.txt"), bits + "\n");
            write(dir.resolve("zapis_03.txt"), new StringBuilder("ты читаешь это, а я смотрю на тебя. "
                    + "я был здесь: " + position).reverse() + "\n");
        } catch (IOException ignored) {
            // The scare is optional, the game goes on without the files.
        }
    }

    private static void write(Path file, String content) throws IOException {
        if (!Files.exists(file)) Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
