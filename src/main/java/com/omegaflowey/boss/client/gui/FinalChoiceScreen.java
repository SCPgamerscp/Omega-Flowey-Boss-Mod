package com.omegaflowey.boss.client.gui;

import com.omegaflowey.boss.network.C2SChoiceActionPacket;
import com.omegaflowey.boss.network.ModPackets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class FinalChoiceScreen extends Screen {
    private final int entityId;

    public FinalChoiceScreen(int entityId) {
        super(Component.literal("FIGHT or MERCY"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2 + 28;
        this.addRenderableWidget(Button.builder(Component.literal("§c⚔ FIGHT（トドメを刺す）"), btn -> sendChoice(false))
                .bounds(cx - 165, cy, 150, 28).build());
        this.addRenderableWidget(Button.builder(Component.literal("§e✕ MERCY（見逃す）"), btn -> sendChoice(true))
                .bounds(cx + 15, cy, 150, 28).build());
    }

    private void sendChoice(boolean mercy) {
        ModPackets.CHANNEL.sendToServer(new C2SChoiceActionPacket(entityId, mercy));
        this.onClose();
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        gg.fill(0, 0, this.width, this.height, 0xCC000000);
        int cx = this.width / 2;
        int cy = this.height / 2 - 42;
        gg.drawCenteredString(this.font, "§f* 瀕死のフラウィーが震えている……", cx, cy, 0xFFFFFF);
        gg.drawCenteredString(this.font, "§7「……ぼくをころしても なにもかわらない。 みののがしても……。」", cx, cy + 18, 0xFFCCCCCC);
        gg.drawCenteredString(this.font, "§e※ どちらを選んでも報酬が手に入ります（MERCYで鉢植え確定）", cx, cy + 36, 0xFFFFDD66);
        super.render(gg, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
