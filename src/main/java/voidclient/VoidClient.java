package voidclient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.util.Identifier;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public class VoidClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        KeyBinding open = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("Open Void GUI", GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.create(Identifier.of("voidclient", "main"))));
        KeyBinding anchorKey = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("AutoAnchor", GLFW.GLFW_KEY_V, KeyBinding.Category.create(Identifier.of("voidclient", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.wasPressed()) mc.setScreen(new ClickGui());
            while (anchorKey.wasPressed()) AutoAnchor.pressed = true;
            Modules.tick(mc);
        });
        HudElementRegistry.addLast(Identifier.of("voidclient", "active_modules"), (c, counter) -> {
            var tr = net.minecraft.client.MinecraftClient.getInstance().textRenderer;
            int y = 4;
            c.drawText(tr, "VOID", 4, y, 0xFFB794FF, true);
            for (Module m : Modules.ALL)
                if (m.enabled) c.drawText(tr, m.name, 4, y += 11, 0xFFFFFFFF, true);
        });
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.END_MAIN.register(Esp::render);
    }
}
