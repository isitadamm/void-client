package voidclient;
import net.minecraft.client.MinecraftClient;
import java.util.function.Consumer;

public class Module {
    public final String name, category, info;
    public boolean enabled;
    final Consumer<MinecraftClient> tick;
    Runnable onDisable = () -> {};
    Module(String category, String name, String info, Consumer<MinecraftClient> tick) {
        this.category = category; this.name = name; this.info = info; this.tick = tick;
    }
    void toggle() { enabled = !enabled; if (!enabled) onDisable.run(); }
}
