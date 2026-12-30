package com.omegaflowey.boss.client.gui;

import net.minecraft.client.Minecraft;

public class ClientGuiOpener {
    public static void openIntroDialogue(int entityId, boolean canSkip) {
        Minecraft.getInstance().setScreen(new IntroDialogueScreen(entityId, canSkip));
    }

    public static void openFakeGameOver(boolean allowSkip) {
        Minecraft.getInstance().setScreen(new FakeGameOverScreen(allowSkip));
    }

    public static void openFinalChoice(int entityId) {
        Minecraft.getInstance().setScreen(new FinalChoiceScreen(entityId));
    }
}
