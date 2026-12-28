package com.claudehorror.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Looks like a lost connection. The button simply returns to the game. */
public class FakeDisconnectScreen extends Screen {
    public FakeDisconnectScreen() {
        super(Component.literal("Соединение потеряно"));
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Вернуться"), b -> onClose())
                .bounds(width / 2 - 100, height / 2 + 40, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderDirtBackground(g);
        g.drawCenteredString(font, title, width / 2, height / 2 - 40, 0xAAAAAA);
        g.drawCenteredString(font, "Игрок с вашим именем уже вошёл в этот мир.", width / 2, height / 2 - 10, 0xFFFFFF);
        g.drawCenteredString(font, "§kxxxxx§r он не хочет выходить §kxxxxx", width / 2, height / 2 + 8, 0xAA0000);
        super.render(g, mouseX, mouseY, partial);
    }
}
