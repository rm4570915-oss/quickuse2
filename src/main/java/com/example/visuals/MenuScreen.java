package com.example.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    public MenuScreen() {
        super(Text.literal("Visuals"));
    }

    @Override
    protected void init() {
        int top = height / 2 - 90;
        Config.Feature[] features = Config.Feature.values();
        for (int i = 0; i < features.length; i++) {
            Config.Feature feature = features[i];
            int x = width / 2 + (i % 2 == 0 ? -182 : 2);
            addDrawableChild(ButtonWidget.builder(
                    Text.literal((Config.on(feature) ? "§a● " : "§7○ ") + "§r" + feature.title),
                    button -> {
                        Config.toggle(feature);
                        clearAndInit();
                    }).dimensions(x, top + (i / 2) * 24, 180, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет: " + Config.COLORS[Config.colorIndex()]),
                button -> {
                    Config.nextColor();
                    clearAndInit();
                }).dimensions(width / 2 - 90, top + (features.length + 1) / 2 * 24 + 8, 180, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 108,
                0xFF000000 | Config.rgb(0));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
