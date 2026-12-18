package com.vexclient;

import com.vexclient.feature.Features;
import com.vexclient.gui.VexMenuScreen;
import com.vexclient.hud.VexHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public class VexClient implements ClientModInitializer {
    public static final String MOD_ID = "vexclient";

    private boolean shiftWasDown;
    private boolean sprintForced;

    @Override
    public void onInitializeClient() {
        Features.load();
        VexHud.register();
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(MinecraftClient client) {
        if (client.getWindow() == null) {
            return;
        }

        // ---- Right Shift toggles the menu ----
        long handle = client.getWindow().getHandle();
        boolean down = GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (down && !shiftWasDown) {
            if (client.currentScreen instanceof VexMenuScreen menu) {
                menu.close();
            } else if (client.currentScreen == null && client.player != null && client.world != null) {
                client.setScreen(new VexMenuScreen());
            }
        }
        shiftWasDown = down;

        // ---- Auto Sprint (client category) ----
        boolean want = Features.AUTO_SPRINT.enabled
                && client.player != null
                && client.currentScreen == null
                && client.options.forwardKey.isPressed()
                && !client.player.isSneaking();
        if (want) {
            client.options.sprintKey.setPressed(true);
            sprintForced = true;
        } else if (sprintForced) {
            client.options.sprintKey.setPressed(false);
            sprintForced = false;
        }
    }
}
