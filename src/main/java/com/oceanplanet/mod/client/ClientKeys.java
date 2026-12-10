package com.oceanplanet.mod.client;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.settings.KeyBinding;

public final class ClientKeys {
    private static final String CATEGORY = "key.categories.oceanplanet";

    public static final KeyBinding STORY = new KeyBinding("key.oceanplanet.story", GLFW.GLFW_KEY_J, CATEGORY);
    public static final KeyBinding ACHIEVEMENTS = new KeyBinding("key.oceanplanet.achievements", GLFW.GLFW_KEY_K, CATEGORY);
    public static final KeyBinding HUD = new KeyBinding("key.oceanplanet.hud", GLFW.GLFW_KEY_U, CATEGORY);

    private ClientKeys() {}
}
