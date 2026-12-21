package com.lapata58120.lunarrewind.keybinds;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class KeyBindings {
    private KeyBindings() {}

    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("lunarrewind", "main"));

    public static KeyBinding TOGGLE_RECORDING;
    public static KeyBinding QUICK_SAVE;
    public static KeyBinding TOGGLE_AUTO_REWIND;

    public static void register() {
        TOGGLE_RECORDING = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lunarrewind.toggle_recording", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F8, CATEGORY));
        QUICK_SAVE = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lunarrewind.quick_save", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F9, CATEGORY));
        TOGGLE_AUTO_REWIND = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lunarrewind.toggle_auto", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F10, CATEGORY));
    }
}
