package com.oceanplanet.mod.client;

import com.oceanplanet.mod.net.SyncPacket;

import net.minecraft.client.Minecraft;

/** Точки входа для кода, который вызывается из общих классов (пакеты, предметы) только на клиенте. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void sync(SyncPacket msg) {
        ClientData.apply(msg.planet, msg.water, msg.lava, msg.earned);
    }

    /** Пакет с сервера: показать предысторию, как только закроется экран загрузки. */
    public static void showStory() {
        ClientData.pendingStory = true;
    }

    public static void openStory() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new StoryScreen(mc.screen));
    }
}
