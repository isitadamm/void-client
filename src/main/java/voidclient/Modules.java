package voidclient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.MathHelper;
import java.util.*;

public class Modules {
    public static final List<Module> ALL = new ArrayList<>();
    private static int ticks;
    private static final Set<UUID> online = new HashSet<>();
    private static final Set<String> friends = new HashSet<>();
    private static boolean initializedPlayerList;
    public static Module friendProtection;

    private static Module add(String c, String n, String i, java.util.function.Consumer<MinecraftClient> t) {
        Module m = new Module(c, n, i, t); ALL.add(m); return m;
    }

    static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        ticks++;
        updatePlayerPresence(mc);
        for (Module m : ALL) if (m.enabled) m.tick.accept(mc);
    }

    private static void updatePlayerPresence(MinecraftClient mc) {
        Set<UUID> now = new HashSet<>();
        for (PlayerEntity p : mc.world.getPlayers()) if (p != mc.player) now.add(p.getUuid());
        if (initializedPlayerList) for (PlayerEntity p : mc.world.getPlayers()) {
            if (p != mc.player && !online.contains(p.getUuid()) && isEnabled("IntruderAlert"))
                mc.player.sendMessage(Text.literal("[Void] Player joined: " + p.getName().getString()
                    + " at " + p.getBlockPos().toShortString()), false);
        }
        online.clear(); online.addAll(now); initializedPlayerList = true;
    }

    public static boolean isProtectedFriend(Entity entity) {
        return friendProtection != null && friendProtection.enabled && entity instanceof PlayerEntity p
            && friends.contains(p.getUuid().toString());
    }

    public static boolean toggleFriend(PlayerEntity player) {
        String id = player.getUuid().toString();
        if (!friends.remove(id)) { friends.add(id); return true; }
        return false;
    }

    public static boolean isFriend(PlayerEntity player) { return friends.contains(player.getUuid().toString()); }

    private static boolean isEnabled(String name) {
        return ALL.stream().anyMatch(m -> m.name.equals(name) && m.enabled);
    }

    private static void attack(MinecraftClient mc, Entity e) {
        if (isProtectedFriend(e)) return;
        mc.interactionManager.attackEntity(mc.player, e);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private static boolean inventoryFree(MinecraftClient mc) {
        return mc.player.currentScreenHandler == mc.player.playerScreenHandler;
    }

    // changes the player on the built-in server, so it does nothing in multiplayer
    private static void invincible(MinecraftClient mc, boolean on) {
        var server = mc.getServer();
        if (!mc.isInSingleplayer() || server == null || mc.player == null) return;
        UUID id = mc.player.getUuid();
        server.execute(() -> {
            var p = server.getPlayerManager().getPlayer(id);
            if (p == null) return;
            boolean value = on || !p.interactionManager.getGameMode().isSurvivalLike();
            if (p.getAbilities().invulnerable == value) return;
            p.getAbilities().invulnerable = value;
            p.sendAbilitiesUpdate();
        });
    }

    public static boolean noKnockback() {
        return ALL.stream().anyMatch(m -> m.enabled && m.name.equals("Velocity"));
    }

    static {
        add("Combat", "Triggerbot", "Hits what you aim at when cooldown is full", mc -> {
            if (mc.currentScreen == null && mc.crosshairTarget instanceof EntityHitResult h
                    && h.getEntity().isAlive() && mc.player.getAttackCooldownProgress(0.5f) >= 1) attack(mc, h.getEntity());
        });
        add("Combat", "AutoClicker", "Hold attack on an entity: about 10 CPS", mc -> {
            if (mc.currentScreen == null && mc.options.attackKey.isPressed() && ticks % 2 == 0
                    && mc.crosshairTarget instanceof EntityHitResult h) attack(mc, h.getEntity());
        });
        add("Combat", "AimAssist", "Eases your aim toward nearby players", mc -> {
            if (mc.currentScreen != null) return;
            PlayerEntity target = mc.world.getPlayers().stream()
                .filter(p -> p != mc.player && !isProtectedFriend(p) && p.isAlive() && mc.player.distanceTo(p) < 4.5 && mc.player.canSee(p))
                .min(Comparator.comparingDouble(p -> mc.player.distanceTo(p))).orElse(null);
            if (target == null) return;
            var d = target.getEyePos().subtract(mc.player.getEyePos());
            float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90;
            float diff = MathHelper.wrapDegrees(yaw - mc.player.getYaw());
            if (Math.abs(diff) < 60) mc.player.setYaw(mc.player.getYaw() + diff * 0.2f);
        });

        add("Combat", "CrystalAura", "Auto place and break crystals", CrystalAura::tick);

        Module anchor = add("Combat", "AutoAnchor", "Press V to use anchors", AutoAnchor::tick);
        anchor.onDisable = AutoAnchor::reset;

        Module sprint = add("Movement", "Sprint", "Always sprint", mc -> mc.options.sprintKey.setPressed(true));
        sprint.onDisable = () -> MinecraftClient.getInstance().options.sprintKey.setPressed(false);

        Module bright = add("Render", "Fullbright", "Client-side night vision", mc ->
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false)));
        bright.onDisable = () -> {
            var p = MinecraftClient.getInstance().player;
            if (p != null) p.removeStatusEffect(StatusEffects.NIGHT_VISION);
        };

        Esp.entityModule = add("Render", "EntityESP", "Outlines for players and mobs", mc -> {});
        Esp.blockModule = add("Render", "BlockESP", "Highlight selected block types", Esp::scan);
        Esp.blockModule.onDisable = Esp::reset;

        Esp.healthModule = add("Render", "HealthTags", "Show player health in the HUD", mc -> {});
        add("Render", "PlayerCoords", "Show nearby players and coordinates", mc -> {});

        friendProtection = add("Protection", "FriendProtection", "Block attacks on selected players", mc -> {});

        Module fly = add("Fly", "Fly", "Jump up, sneak down. Right-click: speed", Fly::tick);
        fly.onDisable = () -> {
            var p = MinecraftClient.getInstance().player;
            if (p != null) p.setVelocity(0, 0, 0);
        };
        add("Fly", "BoatFly", "Jump up, L-Alt down. Right-click: speed", Fly::boat);

        Module inv = add("Player", "Invincible", "Singleplayer only: take no damage", mc -> invincible(mc, true));
        inv.onDisable = () -> invincible(MinecraftClient.getInstance(), false);

        add("Player", "Velocity", "Take no knockback", mc -> {});

        add("Player", "AutoTotem", "Keeps a totem in your offhand", mc -> {
            if (!inventoryFree(mc) || mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
            for (int i = 0; i < 36; i++) {
                if (!mc.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId,
                    i < 9 ? 36 + i : i, 40, SlotActionType.SWAP, mc.player);
                return;
            }
        });
        add("Player", "AutoTool", "Picks the fastest hotbar tool", mc -> {
            if (!mc.options.attackKey.isPressed() || !(mc.crosshairTarget instanceof BlockHitResult h)
                    || h.getType() != HitResult.Type.BLOCK) return;
            var state = mc.world.getBlockState(h.getBlockPos());
            var inventory = mc.player.getInventory();
            int best = inventory.getSelectedSlot();
            for (int i = 0; i < 9; i++)
                if (inventory.getStack(i).getMiningSpeedMultiplier(state) > inventory.getStack(best).getMiningSpeedMultiplier(state)) best = i;
            inventory.setSelectedSlot(best);
        });
        add("Player", "ChestSteal", "Empties an open chest", mc -> {
            if (ticks % 2 != 0 || !(mc.player.currentScreenHandler instanceof GenericContainerScreenHandler h)) return;
            for (int i = 0; i < h.getRows() * 9; i++) {
                if (!h.getSlot(i).hasStack()) continue;
                mc.interactionManager.clickSlot(h.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
                return;
            }
        });

        add("Base Guard", "IntruderAlert", "Chat alert when a player joins", mc -> {});

        add("Base Guard", "AutoLog", "Disconnects at 3 hearts or less", mc -> {
            if (mc.player.getHealth() > 6 || mc.getNetworkHandler() == null) return;
            ALL.stream().filter(m -> m.name.equals("AutoLog")).forEach(Module::toggle);
            mc.getNetworkHandler().getConnection().disconnect(Text.literal("Void AutoLog: low health"));
        });

        add("Base Guard", "Panic", "Turns every module off", mc ->
            ALL.stream().filter(m -> m.enabled).forEach(Module::toggle));
    }
}

