package com.omegaflowey.boss.client.gui;

import com.omegaflowey.boss.network.C2SDialogueCompletePacket;
import com.omegaflowey.boss.network.ModPackets;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class IntroDialogueScreen extends Screen {
    private static final String[] LINES = {
            "ハロー！ ぼくはフラウィー！ おはなのフラウィーだよ！",
            "きみのおかげで、あの6つのソウルのちからを てにいれたんだ！",
            "……あともうひとつ、きみのソウルだけ たりないみたい。",
            "ぼくが このせかいの『かみさま』に なるまえに……",
            "ほんとうの『このせかいの いみ』を おしえてあげる！！",
            "キミは ほんとうに バカだねぇ！！！！"
    };

    private final int entityId;
    private final boolean canSkip;
    private int index = 0;

    public IntroDialogueScreen(int entityId, boolean canSkip) {
        super(Component.literal("Flowey"));
        this.entityId = entityId;
        this.canSkip = canSkip;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int by = this.height / 2 + 56;
        this.addRenderableWidget(Button.builder(Component.literal("つぎへ / 変身"), btn -> advance())
                .bounds(cx - 75, by, 150, 22).build());
        if (canSkip) {
            this.addRenderableWidget(Button.builder(Component.literal("スキップ"), btn -> finish())
                    .bounds(cx + 85, by, 70, 22).build());
        }
    }

    private void advance() {
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.playSound(ModSounds.TEXT_BEEP.get(), 0.9f, index == LINES.length - 1 ? 0.6f : 1.0f);
        }
        index++;
        if (index >= LINES.length) {
            finish();
        }
    }

    private void finish() {
        ModPackets.CHANNEL.sendToServer(new C2SDialogueCompletePacket(entityId));
        this.onClose();
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gg);
        int cx = this.width / 2;
        int cy = this.height / 2;
        gg.fill(cx - 190, cy - 52, cx + 190, cy + 44, 0xEE000000);
        gg.fill(cx - 192, cy - 54, cx + 192, cy - 52, 0xFFFFFFFF);
        gg.fill(cx - 192, cy + 44, cx + 192, cy + 46, 0xFFFFFFFF);
        gg.drawCenteredString(this.font, index >= 4 ? "§c★ フラウィー" : "§e★ フラウィー", cx, cy - 36, 0xFFFFFF);
        String line = LINES[Math.min(index, LINES.length - 1)];
        gg.drawCenteredString(this.font, (index >= 4 ? "§c" : "§f") + "* " + line, cx, cy - 8, 0xFFFFFF);
        super.render(gg, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
