package io.lakio.krios.core.client.hud;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

import com.mojang.blaze3d.platform.InputConstants;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.cable.PieceMounting;
import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.client.ClientPrefs;
import io.lakio.krios.core.client.screen.KriosTerminalScreen;
import io.lakio.krios.core.tool.CalibratorItem;
import io.lakio.krios.core.tool.CalibratorTarget;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The Calibrator's hint on screen (ADR-040, ADR-043): while the tool is
 * in the main hand, a small frame lists what its clicks do with what is
 * aimed at. Core
 * names the Calibrator's own actions from {@link CalibratorTarget}, the
 * same reading the item acts on; the other mods add their lines through
 * {@link CalibratorHints}. Each loader draws it as a layer of the HUD and
 * ticks {@link #clientTick()}.
 *
 * <p>The player owns its place: a key, unbound until they bind it, opens
 * {@link CalibratorHintScreen}, where the frame is dragged and may be
 * hidden.
 */
public final class CalibratorHint {

    /** No default key: a pack's keys are crowded, and the player binds it only to move the frame. */
    public static final KeyMapping LAYOUT_KEY = new KeyMapping("key.krios_core.calibrator_hint",
            InputConstants.UNKNOWN.getValue(), "key.categories.krios");

    /** The mockup's frame, which a long line or a fifth one may outgrow. */
    private static final int MIN_WIDTH_PX = 190;
    private static final int MIN_HEIGHT_PX = 50;
    private static final int PADDING_PX = 4;
    private static final int LINE_PX = 11;
    private static final int COLOR_DETAIL = 0xA9AFBD;
    private static final int BACKGROUND = 0xE010141B;

    /** What the frame says: the target (null when no block is aimed at), its name, the lines under the title. */
    public record Content(@Nullable CalibratorTarget target, @Nullable Component subject, List<Component> lines) {
    }

    /**
     * Core's own action lines. The frame is never narrower than the longest:
     * it keeps one width as the aim sweeps from a machine to the sky, and the
     * placement screen shows the player that width.
     */
    private static final List<Component> OWN_LINES = List.of(diagnostic(), blueprint(), screenSide(),
            idleDiagnostic(), idleBlueprint(), pieceMode(), pieceTakeOff());

    /** The content is rebuilt when the client tick or the block aimed at changes, not every frame. */
    private static Content cached;
    private static long cachedTick = -1;
    private static BlockPos cachedPos;
    /** Client ticks seen. Not the level's game time, which stands still under /tick freeze. */
    private static long clientTicks;

    private CalibratorHint() {
    }

    /** The HUD layer. */
    public static void render(GuiGraphics gui) {
        Minecraft minecraft = Minecraft.getInstance();
        if (visible(minecraft)) {
            draw(gui, minecraft.font, content(minecraft), ClientPrefs.calibratorHintPlacement());
        }
    }

    /** Opens the placement screen when its key is pressed in the world. */
    public static void clientTick() {
        clientTicks++;
        Minecraft minecraft = Minecraft.getInstance();
        while (LAYOUT_KEY.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null) {
                minecraft.setScreen(new CalibratorHintScreen());
            }
        }
    }

    /**
     * Hidden with the HUD (F1), under any screen, and under F3, whose text
     * fills the default corner. The main hand only: a click with the
     * Calibrator in the off hand goes to the main hand first (a machine
     * opens its terminal), so the lines would not hold.
     */
    private static boolean visible(Minecraft minecraft) {
        return minecraft.player != null && minecraft.level != null
                && minecraft.screen == null
                && !minecraft.options.hideGui
                && !minecraft.getDebugOverlay().showDebugScreen()
                && ClientPrefs.calibratorHintShown()
                && minecraft.player.getMainHandItem().getItem() instanceof CalibratorItem;
    }

    static void draw(GuiGraphics gui, Font font, Content content, HudPlacement placement) {
        int width = width(font, content);
        int height = height(content);
        int x = placement.left(gui.guiWidth(), width);
        int y = placement.top(gui.guiHeight(), height);
        // A Krios block aimed at lights the frame up.
        boolean krios = content.target() != null && content.target() != CalibratorTarget.PLAIN_BLOCK;
        gui.fill(x + 1, y + 1, x + width - 1, y + height - 1, BACKGROUND);
        gui.renderOutline(x, y, width, height, 0xFF000000
                | (krios ? KriosTerminalScreen.COLOR_ACCENT : KriosTerminalScreen.COLOR_ACCENT_DIM));
        int textY = y + PADDING_PX;
        gui.drawString(font, title(content), x + PADDING_PX, textY, 0xFFFFFFFF, false);
        for (Component line : content.lines()) {
            textY += LINE_PX;
            gui.drawString(font, line, x + PADDING_PX, textY, 0xFFFFFFFF, false);
        }
    }

    static int width(Font font, Content content) {
        int widest = font.width(title(content));
        for (Component line : content.lines()) {
            widest = Math.max(widest, font.width(line));
        }
        for (Component line : OWN_LINES) {
            widest = Math.max(widest, font.width(line));
        }
        return Math.max(MIN_WIDTH_PX, widest + 2 * PADDING_PX);
    }

    static int height(Content content) {
        return Math.max(MIN_HEIGHT_PX, PADDING_PX + LINE_PX * (1 + content.lines().size()) + 2);
    }

    private static Component title(Content content) {
        MutableComponent title = Component.translatable("hud.krios_core.calibrator.title")
                .withColor(KriosTerminalScreen.COLOR_ACCENT);
        if (content.subject() == null) {
            return title;
        }
        return title.append(Component.translatable("hud.krios_core.calibrator.subject", content.subject())
                .withColor(KriosTerminalScreen.COLOR_ENERGY));
    }

    static Content content(Minecraft minecraft) {
        Level level = minecraft.level;
        BlockHitResult hit = minecraft.hitResult instanceof BlockHitResult blockHit
                && blockHit.getType() == HitResult.Type.BLOCK ? blockHit : null;
        BlockPos pos = hit == null ? null : hit.getBlockPos();
        if (cached == null || clientTicks != cachedTick || !Objects.equals(pos, cachedPos)) {
            cached = build(level, hit);
            cachedTick = clientTicks;
            cachedPos = pos;
        }
        return cached;
    }

    /** What the placement screen shows in the frame: a machine aimed at, the common case. */
    static Content sample() {
        return new Content(CalibratorTarget.NETWORK_BLOCK,
                Component.translatable("block.krios_core.neural_conduit"),
                List.of(diagnostic(), blueprint()));
    }

    private static Content build(Level level, @Nullable BlockHitResult hit) {
        List<Component> lines = new ArrayList<>();
        if (hit == null) {
            for (CalibratorHints.Source source : CalibratorHints.sources()) {
                addDetail(lines, source.idle());
            }
            lines.add(idleDiagnostic());
            lines.add(idleBlueprint());
            return new Content(null, null, lines);
        }
        BlockPos pos = hit.getBlockPos();
        CalibratorTarget target = CalibratorTarget.of(level, pos, hit.getLocation(), hit.getDirection());
        return switch (target) {
            case KOIOS_CORE -> {
                lines.add(diagnostic());
                lines.add(screenSide());
                yield new Content(target, Component.translatable("block.krios_core.koios_core"), lines);
            }
            case CONDUIT_PIECE -> pieceContent(level, hit);
            case NETWORK_BLOCK -> {
                for (CalibratorHints.Source source : CalibratorHints.sources()) {
                    addDetail(lines, source.aimed(level, pos));
                }
                lines.add(diagnostic());
                lines.add(blueprint());
                yield new Content(target, level.getBlockState(pos).getBlock().getName(), lines);
            }
            case PLAIN_BLOCK -> {
                lines.add(blueprint());
                yield new Content(target, null, lines);
            }
        };
    }

    /** A piece on a conduit (ADR-055): its own mode if it has one, else the diagnostic, and taking it off. */
    private static Content pieceContent(Level level, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Direction face = PieceMounting.pieceFace(level, pos, hit.getLocation(), hit.getDirection());
        MountedConduitBlockEntity conduit = (MountedConduitBlockEntity) level.getBlockEntity(pos);
        ConduitPiece piece = conduit.piece(face);
        List<Component> lines = new ArrayList<>();
        addDetail(lines, piece.statusLine());
        lines.add(piece.switchesMode() ? pieceMode() : diagnostic());
        lines.add(pieceTakeOff());
        return new Content(CalibratorTarget.CONDUIT_PIECE,
                new ItemStack(conduit.type(face).item().get()).getHoverName(), lines);
    }

    private static void addDetail(List<Component> lines, @Nullable Component detail) {
        if (detail != null) {
            lines.add(detail.copy().withColor(COLOR_DETAIL));
        }
    }

    private static Component diagnostic() {
        return action("hud.krios_core.calibrator.diagnostic", key("key.use"));
    }

    private static Component pieceMode() {
        return action("hud.krios_core.calibrator.piece_mode", key("key.use"));
    }

    private static Component pieceTakeOff() {
        return action("hud.krios_core.calibrator.piece_take_off", key("key.sneak"), key("key.use"));
    }

    private static Component blueprint() {
        return action("hud.krios_core.calibrator.blueprint", key("key.sneak"), key("key.use"));
    }

    private static Component screenSide() {
        return action("hud.krios_core.calibrator.screen_side", key("key.sneak"), key("key.use"));
    }

    private static Component idleDiagnostic() {
        return action("hud.krios_core.calibrator.idle_diagnostic", key("key.use"));
    }

    private static Component idleBlueprint() {
        return action("hud.krios_core.calibrator.idle_blueprint", key("key.sneak"), key("key.use"));
    }

    /** An action line: its keys in the text colour, what they do in the detail colour. */
    private static Component action(String langKey, Object... keys) {
        return Component.translatable(langKey, keys).withColor(COLOR_DETAIL);
    }

    /** The key as the player bound it, so the hint stays true after a rebind. */
    private static Component key(String mapping) {
        return Component.keybind(mapping).withColor(KriosTerminalScreen.COLOR_TEXT);
    }

    /**
     * What the hint shows, as data, for a client test (ADR-033): a
     * screenshot does not say which target the frame read. JDK types only.
     */
    public static Map<String, Object> readout() {
        Minecraft minecraft = Minecraft.getInstance();
        Map<String, Object> out = new LinkedHashMap<>();
        boolean inWorld = minecraft.player != null && minecraft.level != null;
        out.put("shown", inWorld && visible(minecraft));
        out.put("enabled", ClientPrefs.calibratorHintShown());
        if (!inWorld) {
            return out;
        }
        Content content = content(minecraft);
        out.put("target", content.target() == null ? "none" : content.target().name().toLowerCase(Locale.ROOT));
        out.put("subject", content.subject() == null ? "" : content.subject().getString());
        // One value a scenario compares whole: the lines in order.
        StringJoiner lines = new StringJoiner(" / ");
        for (Component line : content.lines()) {
            lines.add(line.getString());
        }
        out.put("lines", lines.toString());
        HudPlacement placement = ClientPrefs.calibratorHintPlacement();
        int width = width(minecraft.font, content);
        int height = height(content);
        out.put("left", placement.left(minecraft.getWindow().getGuiScaledWidth(), width));
        out.put("top", placement.top(minecraft.getWindow().getGuiScaledHeight(), height));
        out.put("width", width);
        out.put("height", height);
        return out;
    }
}
