package voidclient;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.*;
import java.util.*;

public class Esp {
    public static boolean players = true, mobs = true, entityTracers = true, blockTracers = false;
    public static int entityRange = 512, blockRange = 128;
    public static final Set<Block> targets = new LinkedHashSet<>();
    public static boolean healthPlayers = true, healthMobs = true;
    public static float healthSize = 1;
    static Module entityModule, blockModule, healthModule;
    private static final Map<Long, List<BlockPos>> found = new HashMap<>();
    private static final ArrayDeque<ChunkPos> queue = new ArrayDeque<>();
    private static Object lastWorld;

    public static boolean shows(Entity e) {
        var me = MinecraftClient.getInstance().player;
        if (entityModule == null || !entityModule.enabled || me == null || e == me
                || !(e instanceof LivingEntity) || e instanceof ArmorStandEntity
                || me.distanceTo(e) > entityRange) return false;
        return e instanceof PlayerEntity ? players : mobs;
    }

    public static boolean hasHealthTag(Entity e) {
        var me = MinecraftClient.getInstance().player;
        if (healthModule == null || !healthModule.enabled || me == null || e == me
                || !(e instanceof LivingEntity l) || !l.isAlive() || e instanceof ArmorStandEntity) return false;
        return e instanceof PlayerEntity ? healthPlayers : healthMobs;
    }

    static void reset() { found.clear(); queue.clear(); }

    static void scan(MinecraftClient mc) {
        if (lastWorld != mc.world) { reset(); lastWorld = mc.world; }
        if (targets.isEmpty()) return;
        ChunkPos center = mc.player.getChunkPos();
        if (queue.isEmpty()) {
            int r = Math.min((blockRange + 15) / 16, mc.options.getViewDistance().getValue() + 1);
            found.keySet().removeIf(k -> center.getChebyshevDistance(new ChunkPos(k)) > r);
            List<ChunkPos> next = new ArrayList<>();
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++) next.add(new ChunkPos(center.x + x, center.z + z));
            next.sort(Comparator.comparingInt(center::getChebyshevDistance));
            queue.addAll(next);
        }
        for (int n = 0; n < 8 && !queue.isEmpty(); n++) {
            ChunkPos pos = queue.poll();
            WorldChunk chunk = (WorldChunk) mc.world.getChunkManager().getChunk(pos.x, pos.z, ChunkStatus.FULL, false);
            if (chunk == null) { found.remove(pos.toLong()); continue; }
            List<BlockPos> hits = new ArrayList<>();
            ChunkSection[] sections = chunk.getSectionArray();
            for (int i = 0; i < sections.length && hits.size() < 256; i++) {
                ChunkSection s = sections[i];
                if (!s.hasAny(st -> targets.contains(st.getBlock()))) continue;
                for (int j = 0; j < 4096 && hits.size() < 256; j++) {
                    int x = j & 15, z = j >> 4 & 15, y = j >> 8;
                    if (targets.contains(s.getBlockState(x, y, z).getBlock()))
                        hits.add(new BlockPos(pos.getStartX() + x, chunk.getBottomY() + i * 16 + y, pos.getStartZ() + z));
                }
            }
            found.put(pos.toLong(), hits);
        }
    }

    private record Mark(Box box, int color, boolean tracer, boolean fill) {}

    static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        var camera = ctx.worldState().cameraRenderState;
        Vec3d eye = camera.pos;
        float delta = 1.0f;
        List<Mark> marks = new ArrayList<>();
        for (Entity e : mc.world.getEntities()) {
            if (!shows(e)) continue;
            Box b = e.getBoundingBox().offset(e.getLerpedPos(delta).subtract(e.getPos()));
            if (entityTracers) marks.add(new Mark(b, 0x00FF40, true, false));
        }
        if (blockModule.enabled)
            for (List<BlockPos> list : found.values())
                for (BlockPos p : list) {
                    var state = mc.world.getBlockState(p);
                    if (!targets.contains(state.getBlock()) || marks.size() > 4000
                            || !p.isWithinDistance(mc.player.getPos(), blockRange)) continue;
                    marks.add(new Mark(new Box(p), state.getBlock().getDefaultMapColor().color, blockTracers, true));
                }

        MatrixStack m = ctx.matrices();
        m.push();
        m.translate(-eye.x, -eye.y, -eye.z);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        var entry = m.peek();

        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        var quads = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (Mark k : marks) {
            if (!k.fill) continue;
            Box b = k.box;
            double[] x = {b.minX, b.maxX}, y = {b.minY, b.maxY}, z = {b.minZ, b.maxZ};
            // corner bits: 1 = x, 2 = y, 4 = z
            int[] faces = {0,1,3,2, 4,5,7,6, 0,1,5,4, 2,3,7,6, 0,2,6,4, 1,3,7,5};
            for (int c : faces)
                quads.vertex(entry.getPositionMatrix(), (float) x[c & 1], (float) y[c >> 1 & 1], (float) z[c >> 2])
                    .color(0x50000000 | k.color);
        }
        var built = quads.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);

        RenderSystem.setShader(ShaderProgramKeys.RENDERTYPE_LINES);
        RenderSystem.lineWidth(1.5f);
        var lines = Tessellator.getInstance().begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);
        Vec3d start = eye.add(Vec3d.fromPolar(cam.getPitch(), cam.getYaw()));
        for (Mark k : marks) {
            Box b = k.box;
            if (k.tracer) line(lines, entry, start, b.getCenter(), k.color);
            if (!k.fill) continue;
            for (int c = 0; c < 8; c++)
                for (int bit = 1; bit < 8; bit <<= 1)
                    if ((c & bit) == 0) line(lines, entry, corner(b, c), corner(b, c | bit), k.color);
        }
        built = lines.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.lineWidth(1);

        var text = mc.getBufferBuilders().getEntityVertexConsumers();
        for (Entity e : mc.world.getEntities()) {
            boolean health = hasHealthTag(e);
            if (!health && !shows(e)) continue;
            Vec3d p = e.getLerpedPos(delta).add(0, e.getHeight() + 0.5, 0);
            String name = e instanceof PlayerEntity pl ? pl.getGameProfile().getName() : e.getName().getString();
            m.push();
            m.translate(p.x, p.y, p.z);
            m.multiply(camera.orientation);
            float s = 0.025f * (float) Math.max(1, p.distanceTo(eye) / 10) * (health ? healthSize : 1);
            m.scale(s, -s, s);
            // negative y is upward, so the health line sits just above the head
            tag(mc, m, text, net.minecraft.text.Text.literal(name), health ? -10 : 0, shows(e) ? 0xFF00FF40 : 0xFFFFFFFF);
            if (health) {
                LivingEntity l = (LivingEntity) e;
                int hp = MathHelper.ceil(l.getHealth() + l.getAbsorptionAmount());
                tag(mc, m, text, net.minecraft.text.Text.literal(hp + " ")
                    .append(net.minecraft.text.Text.literal("\u2764").withColor(0xFF2222)), 0, 0xFFFFFFFF);
            }
            m.pop();
        }
        text.draw();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        m.pop();
    }

    private static void tag(MinecraftClient mc, MatrixStack m, VertexConsumerProvider out,
            net.minecraft.text.Text label, int y, int color) {
        mc.textRenderer.draw(label, -mc.textRenderer.getWidth(label) / 2f, y, color, false,
            m.peek().getPositionMatrix(), out, TextRenderer.TextLayerType.SEE_THROUGH, 0x60000000, 0xF000F0);
    }

    private static Vec3d corner(Box b, int c) {
        return new Vec3d((c & 1) == 0 ? b.minX : b.maxX, (c & 2) == 0 ? b.minY : b.maxY, (c & 4) == 0 ? b.minZ : b.maxZ);
    }

    private static void line(BufferBuilder buf, MatrixStack.Entry e, Vec3d a, Vec3d b, int color) {
        Vec3d n = b.subtract(a).normalize();
        for (Vec3d v : new Vec3d[]{a, b})
            buf.vertex(e.getPositionMatrix(), (float) v.x, (float) v.y, (float) v.z)
                .color(0xFF000000 | color).normal(e, (float) n.x, (float) n.y, (float) n.z);
    }
}
