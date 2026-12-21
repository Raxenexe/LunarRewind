package com.lapata58120.lunarrewind;

import com.lapata58120.lunarrewind.config.RewindConfig;
import com.lapata58120.lunarrewind.keybinds.KeyBindings;
import com.lapata58120.lunarrewind.recording.RecordingManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LunarRewindClient implements ClientModInitializer {
    public static final String MOD_ID = "lunarrewind";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static RecordingManager recorder;
    private static RewindConfig config;

    @Override
    public void onInitializeClient() {
        config = RewindConfig.load();
        recorder = new RecordingManager(config);
        KeyBindings.register();

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> recorder.shutdown());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (KeyBindings.TOGGLE_RECORDING.wasPressed()) {
                if (recorder.isManualRecording()) {
                    recorder.stopManualRecording();
                    notifyPlayer("§cManual recording stopped.");
                } else {
                    recorder.startManualRecording();
                    notifyPlayer("§aManual recording started.");
                }
            }

            while (KeyBindings.QUICK_SAVE.wasPressed()) {
                recorder.saveReplay();
            }

            while (KeyBindings.TOGGLE_AUTO_REWIND.wasPressed()) {
                config.autoRewind = !config.autoRewind;
                if (!config.autoRewind) recorder.clearRewindBuffer();
                config.save();
                notifyPlayer("Automatic rewind " + (config.autoRewind ? "§aenabled" : "§cdisabled"));
            }
        });
    }

    /** Safe to call from any thread. */
    public static void notifyPlayer(String text) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> {
            if (client.player != null) {
                client.player.sendMessage(Text.literal("§8[Lunar Rewind] §f" + text), false);
            }
        });
    }

    public static RecordingManager recorder() { return recorder; }
    public static RewindConfig config() { return config; }
}
