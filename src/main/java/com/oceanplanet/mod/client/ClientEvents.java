package com.oceanplanet.mod.client;

import com.oceanplanet.mod.OceanPlanetMod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OceanPlanetMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    /** Кнопка "Достижения Планеты воды" в главном меню (слева вверху). */
    @SubscribeEvent
    public static void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        if (event.getGui() instanceof MainMenuScreen) {
            ClientData.ensureLoaded();
            event.addWidget(new Button(6, 6, 170, 20,
                    new TranslationTextComponent("gui.oceanplanet.achievements_button"),
                    b -> Minecraft.getInstance().setScreen(new AchievementsScreen(event.getGui()))));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        ClientData.reset();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        // Предыстория при первом входе: ждём, пока закроется экран загрузки мира
        if (ClientData.pendingStory && mc.screen == null) {
            ClientData.pendingStory = false;
            mc.setScreen(new StoryScreen(null));
        }

        while (ClientKeys.STORY.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new StoryScreen(null));
            }
        }
        while (ClientKeys.ACHIEVEMENTS.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new AchievementsScreen(null));
            }
        }
        while (ClientKeys.HUD.consumeClick()) {
            ClientData.hudVisible = !ClientData.hudVisible;
        }
    }
}
