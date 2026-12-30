package com.omegaflowey.boss.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Iconic fake Game Over screen: GAME OVER -> "This is all just a bad dream..." -> "HAHAHAHA..." -> retry!
 */
public class FakeGameOverScreen extends Screen {
    private final boolean allowSkip;
    private int ticks = 0;

    public FakeGameOverScreen(boolean allowSkip) {
        super(Component.literal("GAME OVER"));
        this.allowSkip = allowSkip;
    }

    @Override
    protected void init() {
        if (allowSkip) {
            this.addRenderableWidget(Button.builder(Component.literal("即リトライ（スキップ）"), btn -> this.onClose())
                    .bounds(this.width / 2 - 70, this.height - 36, 140, 20).build());
        }
    }

    @Override
    public void tick() {
        super.tick();
        ticks++;
        if (ticks >= 115) {
            this.onClose();
        }
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        gg.fill(0, 0, this.width, this.height, 0xFF000000);
        if (ticks >= 65) {
            String laugh = "HAHAHAHAHAHAHAHAHAHAHAHAHAHAHAHAHAHAHAHA";
            for (int y = 0; y < this.height; y += 12) {
                gg.drawString(this.font, laugh + laugh, 0, y, 0xFFFFFFFF);
            }
        } else {
            int cx = this.width / 2;
            int cy = this.height / 2;
            gg.drawCenteredString(this.font, "§lGAME OVER", cx, cy - 32, 0xFF9E9E9E);
            if (ticks >= 22) {
                gg.drawCenteredString(this.font, "This is all just a bad dream...", cx, cy + 6, 0xFFFFFFFF);
            }
            if (ticks >= 40) {
                gg.drawCenteredString(this.font, "（……ぜんぶ、わるいゆめだったのさ。）", cx, cy + 24, 0xFFFF6666);
            }
        }
        super.render(gg, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
