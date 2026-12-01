package io.lakio.krios.industry.client.screen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import io.lakio.krios.core.client.screen.KriosTerminalScreen;
import io.lakio.krios.industry.IndustryBalance;
import io.lakio.krios.industry.machine.rig.MiningZone;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigBlockEntity;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigMenu;
import io.lakio.krios.industry.machine.rig.ZoneEditButtons;
import io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.lwjgl.glfw.GLFW;

/**
 * The Quantum Mining Rig's zone map (ADR-040, mockup 2026-12-01): a
 * screen-centered overlay the size of the Codex above the terminal. A
 * top-down map, north up, shows the terrain ({@link ZoneMapTerrain}), the
 * chunk grid, the Rig, the player, the other zone machines and their zones,
 * and the zone as a rectangle: its side against the machine is fixed, the
 * three others are dragged; the two heights are set by numbers. A side
 * column gives the limit, the volume, the chunks loaded, an estimated
 * duration and the four sides' coordinates. Apply sends the drawing as menu
 * buttons ({@link ZoneEditButtons}); closing without it drops the drawing.
 * The wheel zooms around the cursor, a drag on the map's ground pans it.
 */
final class RigZoneMap {

    static final int W = 320;
    static final int H = 246;
    private static final int HEADER_H = 18;
    private static final int MAP_X = 6;
    private static final int MAP_Y = 24;
    private static final int MAP = 200;
    private static final int COL_X = 214;
    private static final int COL_W = 100;
    private static final int VALUE_X = COL_X + 40;
    private static final int TOP_ROW = 137;
    private static final int BOTTOM_ROW = 150;
    private static final int STEP_W = 10;
    private static final int APPLY_Y = 208;
    private static final int APPLY_H = 14;
    private static final int HINT_Y = 232;
    private static final int HANDLE = 7;
    /** Pixels around a side where a press grabs it. */
    private static final int GRAB = 2;
    /** Map pixels per block, by zoom step. */
    private static final float[] ZOOMS = {0.5F, 1F, 2F, 4F};
    /** Frames an applied drawing is kept while the server's answer comes back. */
    private static final int APPLY_WAIT_FRAMES = 60;

    private enum Grab { NONE, LEFT, RIGHT, DEPTH, PAN }

    private record Neighbor(BlockPos pos, BoundingBox box) {
    }

    private final QuantumMiningRigMenu menu;
    private final IntSupplier blocksPerSecond;
    private final IntConsumer button;

    private boolean open;
    private ZoneMapTerrain terrain;
    private BlockPos machine = BlockPos.ZERO;
    private Direction back = Direction.NORTH;
    /** The drawing; it follows the Rig's zone until the player touches it. */
    private MiningZone.Extents edit;
    private boolean touched;
    private MiningZone.Extents applied;
    private int appliedFrames;
    private double centerX;
    private double centerZ;
    private int zoom = 1;
    private Grab grab = Grab.NONE;
    private final List<Neighbor> neighbors = new ArrayList<>();
    private long neighborsAt;
    // Duration estimate, recomputed when the drawing or the terrain changes.
    private MiningZone.Extents estimateFor;
    private int estimateVersion = -1;
    private long estimateBlocks;

    RigZoneMap(QuantumMiningRigMenu menu, IntSupplier blocksPerSecond, IntConsumer button) {
        this.menu = menu;
        this.blocksPerSecond = blocksPerSecond;
        this.button = button;
    }

    boolean isOpen() {
        return open;
    }

    void open() {
        if (open) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        machine = menu.machinePos();
        back = mc.level != null && mc.level.getBlockEntity(machine) instanceof ZoneMachineBlockEntity zone
                ? zone.zoneDirection() : Direction.NORTH;
        edit = menu.extents();
        touched = false;
        applied = null;
        grab = Grab.NONE;
        terrain = new ZoneMapTerrain(machine);
        neighborsAt = 0;
        estimateFor = null;
        fit();
        open = true;
    }

    void close() {
        open = false;
        grab = Grab.NONE;
        if (terrain != null) {
            terrain.close();
            terrain = null;
        }
    }

    /** Centers the zone and the machine, at the largest zoom that shows them whole. */
    private void fit() {
        MiningZone zone = zone();
        int minX = Math.min(zone.minX(), machine.getX());
        int maxX = Math.max(zone.maxX(), machine.getX());
        int minZ = Math.min(zone.minZ(), machine.getZ());
        int maxZ = Math.max(zone.maxZ(), machine.getZ());
        centerX = (minX + maxX + 1) / 2.0;
        centerZ = (minZ + maxZ + 1) / 2.0;
        int span = Math.max(maxX - minX + 1, maxZ - minZ + 1);
        zoom = 0;
        for (int i = ZOOMS.length - 1; i >= 0; i--) {
            if (span * ZOOMS[i] <= MAP - 24) {
                zoom = i;
                break;
            }
        }
    }

    private MiningZone zone() {
        return MiningZone.of(machine, back, edit);
    }

    private boolean canApply() {
        return !edit.equals(menu.extents()) && applied == null;
    }

    // --- Geometry ---

    private static int panelX(int screenW) {
        return (screenW - W) / 2;
    }

    private static int panelY(int screenH) {
        return (screenH - H) / 2;
    }

    private float scale() {
        return ZOOMS[zoom];
    }

    private int sx(int screenW, double blockX) {
        return panelX(screenW) + MAP_X + MAP / 2 + (int) Math.floor((blockX - centerX) * scale());
    }

    private int sz(int screenH, double blockZ) {
        return panelY(screenH) + MAP_Y + MAP / 2 + (int) Math.floor((blockZ - centerZ) * scale());
    }

    private double blockX(int screenW, double mouseX) {
        return centerX + (mouseX - panelX(screenW) - MAP_X - MAP / 2.0) / scale();
    }

    private double blockZ(int screenH, double mouseY) {
        return centerZ + (mouseY - panelY(screenH) - MAP_Y - MAP / 2.0) / scale();
    }

    private static boolean in(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private boolean inMap(int screenW, int screenH, double mouseX, double mouseY) {
        return in(mouseX, mouseY, panelX(screenW) + MAP_X, panelY(screenH) + MAP_Y, MAP, MAP);
    }

    /** The extent a side of the box moves, or NONE for the side against the machine. */
    private Grab grabOf(Direction side) {
        if (side == back) {
            return Grab.DEPTH;
        }
        if (side == back.getClockWise()) {
            return Grab.RIGHT;
        }
        if (side == back.getCounterClockWise()) {
            return Grab.LEFT;
        }
        return Grab.NONE;
    }

    private Direction sideOf(Grab grab) {
        return switch (grab) {
            case DEPTH -> back;
            case RIGHT -> back.getClockWise();
            case LEFT -> back.getCounterClockWise();
            default -> back.getOpposite();
        };
    }

    /** The middle of a side of the drawn zone, in screen pixels. */
    private int[] sideMiddle(int screenW, int screenH, Direction side) {
        MiningZone zone = zone();
        int x0 = sx(screenW, zone.minX());
        int x1 = sx(screenW, zone.maxX() + 1);
        int z0 = sz(screenH, zone.minZ());
        int z1 = sz(screenH, zone.maxZ() + 1);
        return switch (side) {
            case NORTH -> new int[] {(x0 + x1) / 2, z0};
            case SOUTH -> new int[] {(x0 + x1) / 2, z1};
            case WEST -> new int[] {x0, (z0 + z1) / 2};
            default -> new int[] {x1, (z0 + z1) / 2};
        };
    }

    /** The side a press at the cursor grabs: on its handle, or along its line. */
    private Grab sideAt(int screenW, int screenH, double mouseX, double mouseY) {
        for (Grab candidate : new Grab[] {Grab.DEPTH, Grab.LEFT, Grab.RIGHT}) {
            int[] at = sideMiddle(screenW, screenH, sideOf(candidate));
            if (Math.abs(mouseX - at[0]) <= HANDLE / 2 + 1 && Math.abs(mouseY - at[1]) <= HANDLE / 2 + 1) {
                return candidate;
            }
        }
        MiningZone zone = zone();
        int x0 = sx(screenW, zone.minX());
        int x1 = sx(screenW, zone.maxX() + 1);
        int z0 = sz(screenH, zone.minZ());
        int z1 = sz(screenH, zone.maxZ() + 1);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Grab candidate = grabOf(side);
            if (candidate == Grab.NONE) {
                continue;
            }
            boolean hit = switch (side) {
                case NORTH -> Math.abs(mouseY - z0) <= GRAB && mouseX >= x0 && mouseX <= x1;
                case SOUTH -> Math.abs(mouseY - z1) <= GRAB && mouseX >= x0 && mouseX <= x1;
                case WEST -> Math.abs(mouseX - x0) <= GRAB && mouseY >= z0 && mouseY <= z1;
                default -> Math.abs(mouseX - x1) <= GRAB && mouseY >= z0 && mouseY <= z1;
            };
            if (hit) {
                return candidate;
            }
        }
        return Grab.NONE;
    }

    /** Moves the grabbed side to the block border nearest the cursor. */
    private void dragSide(int screenW, int screenH, double mouseX, double mouseY) {
        Direction side = sideOf(grab);
        int border = side.getAxis() == Direction.Axis.X
                ? (int) Math.round(blockX(screenW, mouseX)) : (int) Math.round(blockZ(screenH, mouseY));
        // The side's last block row: the border itself going west or north, the row before it going east or south.
        int row = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? border - 1 : border;
        int step = side.getStepX() + side.getStepZ();
        int machineCoord = side.getAxis() == Direction.Axis.X ? machine.getX() : machine.getZ();
        int reach = (row - machineCoord) * step;
        int max = IndustryBalance.RIG_MAX_SIDE;
        MiningZone.Extents e = edit;
        MiningZone.Extents next = switch (grab) {
            case DEPTH -> new MiningZone.Extents(e.left(), e.right(), Mth.clamp(reach, 1, max), e.bottom(), e.top());
            case LEFT -> new MiningZone.Extents(Mth.clamp(reach, 0, max - 1 - e.right()), e.right(), e.depth(),
                    e.bottom(), e.top());
            case RIGHT -> new MiningZone.Extents(e.left(), Mth.clamp(reach, 0, max - 1 - e.left()), e.depth(),
                    e.bottom(), e.top());
            default -> e;
        };
        if (!next.equals(edit)) {
            edit = next;
            touched = true;
        }
    }

    private void nudgeHeight(boolean topRow, int delta) {
        ClientLevel level = Minecraft.getInstance().level;
        int minY = level != null ? level.getMinBuildHeight() : -64;
        int maxY = level != null ? level.getMaxBuildHeight() - 1 : 319;
        MiningZone.Extents e = edit;
        edit = topRow
                ? new MiningZone.Extents(e.left(), e.right(), e.depth(), e.bottom(),
                        Mth.clamp(e.top() + delta, e.bottom(), maxY))
                : new MiningZone.Extents(e.left(), e.right(), e.depth(),
                        Mth.clamp(e.bottom() + delta, minY, e.top()), e.top());
        touched = true;
    }

    private void apply() {
        int[] fields = ZoneEditButtons.fields(edit);
        for (int field = 0; field < fields.length; field++) {
            button.accept(ZoneEditButtons.encode(field, fields[field]));
        }
        button.accept(QuantumMiningRigBlockEntity.BUTTON_ZONE_APPLY);
        applied = edit;
        appliedFrames = 0;
    }

    // --- Render ---

    void render(GuiGraphics gui, Font font, int screenW, int screenH, int feedStatus, int mouseX, int mouseY) {
        if (!open) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        followServer();
        if (mc.level != null) {
            terrain.update(mc.level);
            refreshNeighbors(mc.level);
        }
        int x = panelX(screenW);
        int y = panelY(screenH);
        gui.pose().pushPose();
        // Above the slots' count text (100 for the slot, 200 for its decorations: z 300), drawn last.
        gui.pose().translate(0, 0, 400);

        gui.fill(0, 0, screenW, screenH, 0xB0000000);
        gui.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFF0A6E87);
        gui.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF0C0E13);
        gui.fill(x, y, x + W, y + H, 0xFF10141B);
        gui.fill(x, y, x + W, y + HEADER_H, 0xFF1B202A);
        gui.fill(x, y + HEADER_H, x + W, y + HEADER_H + 1, 0xFF0A6E87);
        gui.drawString(font, Component.translatable("gui.krios_industry.zone_map.title"), x + 8, y + 5,
                0xFF31D8FF, false);
        boolean closeHover = in(mouseX, mouseY, x + W - 16, y + 3, 12, 12);
        gui.fill(x + W - 16, y + 3, x + W - 4, y + 15, closeHover ? 0xFF6B2F2F : 0xFF262B35);
        gui.drawCenteredString(font, "X", x + W - 10, y + 5, 0xFFE8EAF0);
        KriosTerminalScreen.drawFeedBox(gui, x + W - 34, y + 3, feedStatus, mouseX, mouseY);

        renderMap(gui, font, screenW, screenH, mc);
        Component tooltip = renderColumn(gui, font, screenW, screenH, mouseX, mouseY, mc);

        // Bottom line: the coordinates under the cursor, else the gestures; the scale on the right.
        Component hint = inMap(screenW, screenH, mouseX, mouseY)
                ? Component.translatable("gui.krios_industry.zone_map.cursor",
                        (int) Math.floor(blockX(screenW, mouseX)), (int) Math.floor(blockZ(screenH, mouseY)))
                : Component.translatable("gui.krios_industry.zone_map.hint");
        gui.drawString(font, hint, x + MAP_X, y + HINT_Y, 0xFFA9AFBD, false);
        Component scaleText = scale() < 1 ? Component.translatable("gui.krios_industry.zone_map.scale_half")
                : Component.translatable("gui.krios_industry.zone_map.scale", (int) scale());
        gui.drawString(font, scaleText, x + COL_X + COL_W - font.width(scaleText), y + HINT_Y, 0xFFA9AFBD, false);

        if (tooltip == null && inMap(screenW, screenH, mouseX, mouseY) && grab == Grab.NONE) {
            Grab hover = sideAt(screenW, screenH, mouseX, mouseY);
            if (hover != Grab.NONE) {
                tooltip = Component.translatable("gui.krios_industry.zone_map.drag_side",
                        Component.translatable("gui.krios_industry.zone_map." + sideOf(hover).getName()));
            }
        }
        if (tooltip != null) {
            gui.renderTooltip(font, tooltip, mouseX, mouseY);
        }
        gui.pose().popPose();
    }

    /** Keeps the drawing on the Rig's zone until it is touched, and after an Apply once the server agrees. */
    private void followServer() {
        MiningZone.Extents server = menu.extents();
        if (applied != null) {
            if (server.equals(applied) || ++appliedFrames > APPLY_WAIT_FRAMES) {
                applied = null;
                touched = false;
                edit = server;
            }
            return;
        }
        if (!touched && grab == Grab.NONE) {
            edit = server;
        }
    }

    private void renderMap(GuiGraphics gui, Font font, int screenW, int screenH, Minecraft mc) {
        int mx = panelX(screenW) + MAP_X;
        int my = panelY(screenH) + MAP_Y;
        gui.fill(mx - 1, my - 1, mx + MAP + 1, my + MAP + 1, 0xFF0C0E13);
        gui.fill(mx, my, mx + MAP, my + MAP, 0xFF0C0E13);
        gui.enableScissor(mx, my, mx + MAP, my + MAP);
        float p = scale();
        int size = Math.round(ZoneMapTerrain.SIZE * p);
        gui.blit(terrain.texture(), sx(screenW, terrain.originX()), sz(screenH, terrain.originZ()), size, size,
                0, 0, ZoneMapTerrain.SIZE, ZoneMapTerrain.SIZE, ZoneMapTerrain.SIZE, ZoneMapTerrain.SIZE);

        // The chunk grid.
        int firstX = (int) Math.floor(blockX(screenW, mx)) >> 4;
        int lastX = (int) Math.floor(blockX(screenW, mx + MAP)) >> 4;
        for (int cx = firstX; cx <= lastX + 1; cx++) {
            int lx = sx(screenW, cx << 4);
            gui.fill(lx, my, lx + 1, my + MAP, 0x2831D8FF);
        }
        int firstZ = (int) Math.floor(blockZ(screenH, my)) >> 4;
        int lastZ = (int) Math.floor(blockZ(screenH, my + MAP)) >> 4;
        for (int cz = firstZ; cz <= lastZ + 1; cz++) {
            int lz = sz(screenH, cz << 4);
            gui.fill(mx, lz, mx + MAP, lz + 1, 0x2831D8FF);
        }

        // The other zone machines and their zones.
        for (Neighbor neighbor : neighbors) {
            outline(gui, sx(screenW, neighbor.box().minX()), sz(screenH, neighbor.box().minZ()),
                    sx(screenW, neighbor.box().maxX() + 1), sz(screenH, neighbor.box().maxZ() + 1), 0x90FFB03A);
            marker(gui, sx(screenW, neighbor.pos().getX() + 0.5), sz(screenH, neighbor.pos().getZ() + 0.5), 3,
                    0xFF7A4F12, 0xFFB08848);
        }

        // The Rig's zone as it stands, while the drawing differs from it.
        MiningZone current = MiningZone.of(machine, back, menu.extents());
        MiningZone zone = zone();
        if (!current.equals(zone)) {
            outline(gui, sx(screenW, current.minX()), sz(screenH, current.minZ()),
                    sx(screenW, current.maxX() + 1), sz(screenH, current.maxZ() + 1), 0xFF0A6E87);
        }

        // The drawn zone: the fixed side amber, a handle on each dragged side.
        int x0 = sx(screenW, zone.minX());
        int x1 = sx(screenW, zone.maxX() + 1);
        int z0 = sz(screenH, zone.minZ());
        int z1 = sz(screenH, zone.maxZ() + 1);
        gui.fill(x0, z0, x1, z1, 0x2931D8FF);
        outline(gui, x0, z0, x1, z1, 0xFF31D8FF);
        switch (back.getOpposite()) {
            case NORTH -> gui.fill(x0, z0, x1, z0 + 1, 0xFFFFB03A);
            case SOUTH -> gui.fill(x0, z1 - 1, x1, z1, 0xFFFFB03A);
            case WEST -> gui.fill(x0, z0, x0 + 1, z1, 0xFFFFB03A);
            default -> gui.fill(x1 - 1, z0, x1, z1, 0xFFFFB03A);
        }
        for (Grab handle : new Grab[] {Grab.LEFT, Grab.RIGHT, Grab.DEPTH}) {
            int[] at = sideMiddle(screenW, screenH, sideOf(handle));
            int h = HANDLE / 2;
            gui.fill(at[0] - h, at[1] - h, at[0] + h + 1, at[1] + h + 1, 0xFF10141B);
            gui.fill(at[0] - h + 1, at[1] - h + 1, at[0] + h, at[1] + h, grab == handle ? 0xFFFFFFFF : 0xFF9FF0FF);
        }
        // The two sizes, each outside a side away from the machine (its marker stays clear), at
        // the side's start rather than its middle, where the handles are.
        Direction fixed = back.getOpposite();
        String across = Integer.toString(zone.sizeX());
        String down = Integer.toString(zone.sizeZ());
        int acrossY = fixed == Direction.NORTH ? Math.min(my + MAP - 9, z1 + 2) : Math.max(my + 1, z0 - 10);
        int downX = fixed == Direction.WEST ? Math.min(mx + MAP - font.width(down) - 1, x1 + 3)
                : Math.max(mx + 1, x0 - font.width(down) - 3);
        gui.drawString(font, across, Math.max(mx + 1, x0 + 1), acrossY, 0xFF9FF0FF, false);
        gui.drawString(font, down, downX, Math.max(my + 1, z0 + 2), 0xFF9FF0FF, false);

        // The Rig, and the player turned the way they look.
        marker(gui, sx(screenW, machine.getX() + 0.5), sz(screenH, machine.getZ() + 0.5), 5, 0xFF7A4F12, 0xFFFFB03A);
        if (mc.player != null) {
            int px = sx(screenW, mc.player.getX());
            int pz = sz(screenH, mc.player.getZ());
            float yaw = mc.player.getYRot() * Mth.DEG_TO_RAD;
            double dx = -Mth.sin(yaw);
            double dz = Mth.cos(yaw);
            gui.fill(px - 1, pz - 1, px + 2, pz + 2, 0xFFE8EAF0);
            for (int i = 2; i <= 5; i++) {
                int ax = px + (int) Math.round(dx * i);
                int az = pz + (int) Math.round(dz * i);
                gui.fill(ax, az, ax + 1, az + 1, 0xFFE8EAF0);
            }
        }
        // North.
        gui.drawString(font, "N", mx + 3, my + 3, 0xFFA9AFBD, false);
        gui.fill(mx + 5, my + 13, mx + 6, my + 19, 0xFFA9AFBD);
        gui.disableScissor();
    }

    private static void outline(GuiGraphics gui, int x0, int z0, int x1, int z1, int color) {
        gui.fill(x0, z0, x1, z0 + 1, color);
        gui.fill(x0, z1 - 1, x1, z1, color);
        gui.fill(x0, z0, x0 + 1, z1, color);
        gui.fill(x1 - 1, z0, x1, z1, color);
    }

    private static void marker(GuiGraphics gui, int x, int z, int size, int body, int border) {
        int h = size / 2;
        gui.fill(x - h, z - h, x - h + size, z - h + size, border);
        if (size > 2) {
            gui.fill(x - h + 1, z - h + 1, x - h + size - 1, z - h + size - 1, body);
        }
    }

    /** The side column; returns the tooltip of what the cursor is on, if any. */
    private Component renderColumn(GuiGraphics gui, Font font, int screenW, int screenH, int mouseX, int mouseY,
            Minecraft mc) {
        int x = panelX(screenW) + COL_X;
        int y = panelY(screenH);
        int dim = 0xFFA9AFBD;
        int text = 0xFFE8EAF0;
        int amber = 0xFFFFB03A;
        MiningZone zone = zone();
        gui.drawString(font, Component.translatable("gui.krios_industry.zone_map.max_side", IndustryBalance.RIG_MAX_SIDE),
                x, y + 26, dim, false);
        gui.drawString(font, Component.translatable("gui.krios_industry.zone_map.size", zone.sizeX(), zone.sizeZ(),
                zone.layers()), x, y + 37, text, false);
        gui.drawString(font, Component.translatable("gui.krios_industry.zone_map.blocks", grouped(zone.volume())),
                x, y + 48, dim, false);
        int[] chunks = chunksLoaded(mc.level, zone);
        gui.drawString(font, Component.translatable("gui.krios_industry.zone_map.chunks", chunks[0], chunks[1]),
                x, y + 59, dim, false);
        gui.drawString(font, Component.translatable("gui.krios_industry.zone_map.duration", duration(zone)),
                x, y + 70, dim, false);
        gui.fill(x, y + 82, x + COL_W, y + 83, 0xFF262B35);

        Direction fixed = back.getOpposite();
        int row = 87;
        for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            gui.drawString(font, Component.translatable("gui.krios_industry.zone_map." + side.getName()), x, y + row,
                    dim, false);
            int coord = switch (side) {
                case NORTH -> zone.minZ();
                case SOUTH -> zone.maxZ();
                case WEST -> zone.minX();
                default -> zone.maxX();
            };
            String value = (side.getAxis() == Direction.Axis.Z ? "z " : "x ") + coord;
            gui.drawString(font, value, x + 40, y + row, side == fixed ? amber : text, false);
            row += 11;
        }
        gui.fill(x, y + 132, x + COL_W, y + 133, 0xFF262B35);

        Component tooltip = null;
        tooltip = heightRow(gui, font, x, y + TOP_ROW, "top", edit.top(), mouseX, mouseY, tooltip);
        tooltip = heightRow(gui, font, x, y + BOTTOM_ROW, "bottom", edit.bottom(), mouseX, mouseY, tooltip);

        boolean enabled = canApply();
        boolean hover = enabled && in(mouseX, mouseY, x, y + APPLY_Y, COL_W, APPLY_H);
        gui.fill(x, y + APPLY_Y, x + COL_W, y + APPLY_Y + APPLY_H, enabled ? 0xFF0A6E87 : 0xFF262B35);
        gui.fill(x + 1, y + APPLY_Y + 1, x + COL_W - 1, y + APPLY_Y + APPLY_H - 1,
                hover ? 0xFF1B3A44 : 0xFF262B35);
        gui.drawCenteredString(font, Component.translatable("gui.krios_industry.zone_map.apply"), x + COL_W / 2,
                y + APPLY_Y + 3, enabled ? 0xFF31D8FF : 0xFF5A6170);
        if (in(mouseX, mouseY, x, y + APPLY_Y, COL_W, APPLY_H)) {
            tooltip = Component.translatable("gui.krios_industry.zone_map.apply_hint");
        }
        return tooltip;
    }

    private Component heightRow(GuiGraphics gui, Font font, int x, int y, String key, int value, int mouseX,
            int mouseY, Component tooltip) {
        gui.drawString(font, Component.translatable("gui.krios_industry.zone_map." + key), x, y + 1, 0xFFA9AFBD, false);
        stepButton(gui, font, x + 40, y, "-", in(mouseX, mouseY, x + 40, y, STEP_W, STEP_W));
        String shown = Integer.toString(value);
        gui.drawString(font, shown, x + 70 - font.width(shown) / 2, y + 1, 0xFFE8EAF0, false);
        stepButton(gui, font, x + COL_W - STEP_W, y, "+", in(mouseX, mouseY, x + COL_W - STEP_W, y, STEP_W, STEP_W));
        if (in(mouseX, mouseY, x + 40, y, STEP_W, STEP_W) || in(mouseX, mouseY, x + COL_W - STEP_W, y, STEP_W, STEP_W)) {
            return Component.translatable("gui.krios_industry.zone_map.height_step");
        }
        return tooltip;
    }

    private static void stepButton(GuiGraphics gui, Font font, int x, int y, String glyph, boolean hover) {
        gui.fill(x, y, x + STEP_W, y + STEP_W, 0xFF0C0E13);
        gui.fill(x + 1, y + 1, x + STEP_W - 1, y + STEP_W - 1, hover ? 0xFF34404F : 0xFF262B35);
        gui.drawCenteredString(font, glyph, x + STEP_W / 2, y + 1, 0xFFE8EAF0);
    }

    /** Chunks of the zone the client holds, and all of them. */
    private static int[] chunksLoaded(ClientLevel level, MiningZone zone) {
        int loaded = 0;
        int total = 0;
        for (int cz = zone.minZ() >> 4; cz <= zone.maxZ() >> 4; cz++) {
            for (int cx = zone.minX() >> 4; cx <= zone.maxX() >> 4; cx++) {
                total++;
                if (level != null && level.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk) {
                    loaded++;
                }
            }
        }
        return new int[] {loaded, total};
    }

    /**
     * The estimated time: the blocks under the surface in the zone (a column
     * not seen yet counts whole), at the Rig's pace. Air costs no time, so
     * the sky above the surface is free; caves count as rock.
     */
    private Component duration(MiningZone zone) {
        int version = terrain.version() / (ZoneMapTerrain.CHUNKS * ZoneMapTerrain.CHUNKS);
        if (!edit.equals(estimateFor) || version != estimateVersion) {
            estimateFor = edit;
            estimateVersion = version;
            long blocks = 0;
            for (int z = zone.minZ(); z <= zone.maxZ(); z++) {
                for (int x = zone.minX(); x <= zone.maxX(); x++) {
                    short h = terrain.height(x, z);
                    int top = h == ZoneMapTerrain.UNKNOWN ? zone.maxY() : Math.min(zone.maxY(), h);
                    blocks += Math.max(0, top - zone.minY() + 1);
                }
            }
            estimateBlocks = blocks;
        }
        int pace = blocksPerSecond.getAsInt();
        if (pace <= 0) {
            return Component.literal("—");
        }
        long seconds = estimateBlocks / pace;
        if (seconds < 60) {
            return Component.translatable("gui.krios_industry.zone_map.under_minute");
        }
        long minutes = seconds / 60;
        if (minutes < 60) {
            return Component.translatable("gui.krios_industry.zone_map.minutes", minutes);
        }
        return Component.translatable("gui.krios_industry.zone_map.hours", minutes / 60,
                String.format(Locale.ROOT, "%02d", minutes % 60));
    }

    private static String grouped(long value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
    }

    /** The other zone machines in the map's area, refreshed once a second. */
    private void refreshNeighbors(ClientLevel level) {
        long now = Util.getMillis();
        if (now - neighborsAt < 1000) {
            return;
        }
        neighborsAt = now;
        neighbors.clear();
        int firstX = terrain.originX() >> 4;
        int firstZ = terrain.originZ() >> 4;
        for (int cz = firstZ; cz < firstZ + ZoneMapTerrain.CHUNKS; cz++) {
            for (int cx = firstX; cx < firstX + ZoneMapTerrain.CHUNKS; cx++) {
                if (!(level.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof ZoneMachineBlockEntity other && !other.getBlockPos().equals(machine)) {
                        BoundingBox box = other.zoneBounds();
                        if (box != null) {
                            neighbors.add(new Neighbor(other.getBlockPos(), box));
                        }
                    }
                }
            }
        }
    }

    // --- Input ---

    /** True when the overlay took the click: once open, it takes every one. */
    boolean click(int screenW, int screenH, double mouseX, double mouseY, int mouseButton) {
        if (!open) {
            return false;
        }
        int x = panelX(screenW);
        int y = panelY(screenH);
        if (mouseButton != 0) {
            return true;
        }
        if (in(mouseX, mouseY, x + W - 16, y + 3, 12, 12)) {
            close();
            return true;
        }
        int step = Screen.hasShiftDown() ? 8 : 1;
        int cx = x + COL_X;
        if (in(mouseX, mouseY, cx + 40, y + TOP_ROW, STEP_W, STEP_W)) {
            nudgeHeight(true, -step);
        } else if (in(mouseX, mouseY, cx + COL_W - STEP_W, y + TOP_ROW, STEP_W, STEP_W)) {
            nudgeHeight(true, step);
        } else if (in(mouseX, mouseY, cx + 40, y + BOTTOM_ROW, STEP_W, STEP_W)) {
            nudgeHeight(false, -step);
        } else if (in(mouseX, mouseY, cx + COL_W - STEP_W, y + BOTTOM_ROW, STEP_W, STEP_W)) {
            nudgeHeight(false, step);
        } else if (in(mouseX, mouseY, cx, y + APPLY_Y, COL_W, APPLY_H)) {
            if (canApply()) {
                apply();
            }
        } else if (inMap(screenW, screenH, mouseX, mouseY)) {
            grab = sideAt(screenW, screenH, mouseX, mouseY);
            if (grab == Grab.NONE) {
                grab = Grab.PAN;
            }
        }
        return true;
    }

    boolean drag(int screenW, int screenH, double mouseX, double mouseY, double dragX, double dragY) {
        if (!open) {
            return false;
        }
        if (grab == Grab.PAN) {
            centerX -= dragX / scale();
            centerZ -= dragY / scale();
        } else if (grab != Grab.NONE) {
            dragSide(screenW, screenH, mouseX, mouseY);
        }
        return true;
    }

    boolean release() {
        if (!open) {
            return false;
        }
        grab = Grab.NONE;
        return true;
    }

    /** The wheel over the map zooms around the cursor; the overlay takes every turn. */
    boolean scroll(int screenW, int screenH, double mouseX, double mouseY, double delta) {
        if (!open) {
            return false;
        }
        if (inMap(screenW, screenH, mouseX, mouseY) && delta != 0) {
            double bx = blockX(screenW, mouseX);
            double bz = blockZ(screenH, mouseY);
            zoom = Mth.clamp(zoom + (delta > 0 ? 1 : -1), 0, ZOOMS.length - 1);
            centerX = bx - (mouseX - panelX(screenW) - MAP_X - MAP / 2.0) / scale();
            centerZ = bz - (mouseY - panelY(screenH) - MAP_Y - MAP / 2.0) / scale();
        }
        return true;
    }

    /** Escape closes the overlay, not the terminal; it takes every other key. */
    boolean key(int keyCode) {
        if (!open) {
            return false;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
        }
        return true;
    }

    // --- Controls and readout (ADR-033) ---

    List<KriosTerminalScreen.Control> controls(int screenW, int screenH) {
        List<KriosTerminalScreen.Control> list = new ArrayList<>();
        if (!open) {
            return list;
        }
        int x = panelX(screenW);
        int y = panelY(screenH);
        int cx = x + COL_X;
        list.add(new KriosTerminalScreen.Control("zonemap.close", x + W - 10, y + 9, null));
        list.add(new KriosTerminalScreen.Control("zonemap.top.down", cx + 40 + STEP_W / 2, y + TOP_ROW + STEP_W / 2, null));
        list.add(new KriosTerminalScreen.Control("zonemap.top.up", cx + COL_W - STEP_W / 2, y + TOP_ROW + STEP_W / 2,
                null));
        list.add(new KriosTerminalScreen.Control("zonemap.bottom.down", cx + 40 + STEP_W / 2,
                y + BOTTOM_ROW + STEP_W / 2, null));
        list.add(new KriosTerminalScreen.Control("zonemap.bottom.up", cx + COL_W - STEP_W / 2,
                y + BOTTOM_ROW + STEP_W / 2, null));
        list.add(new KriosTerminalScreen.Control("zonemap.apply", cx + COL_W / 2, y + APPLY_Y + APPLY_H / 2, null));
        for (Grab handle : new Grab[] {Grab.LEFT, Grab.RIGHT, Grab.DEPTH}) {
            int[] at = sideMiddle(screenW, screenH, sideOf(handle));
            if (inMap(screenW, screenH, at[0], at[1])) {
                list.add(new KriosTerminalScreen.Control("zonemap.side." + handle.name().toLowerCase(Locale.ROOT),
                        at[0], at[1], null));
            }
        }
        list.add(new KriosTerminalScreen.Control("zonemap.map", x + MAP_X + MAP / 2, y + MAP_Y + MAP / 2, null));
        return list;
    }

    Map<String, Object> readout() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("open", open);
        if (!open) {
            return out;
        }
        MiningZone zone = zone();
        out.put("zone", zone.sizeX() + "x" + zone.sizeZ() + " y" + zone.minY() + ".." + zone.maxY());
        out.put("left", edit.left());
        out.put("right", edit.right());
        out.put("depth", edit.depth());
        out.put("canApply", canApply());
        out.put("pixelsPerBlock", scale());
        out.put("chunksLoaded", chunksLoaded(Minecraft.getInstance().level, zone)[0]);
        out.put("estimatedBlocks", estimateBlocks);
        return out;
    }
}
