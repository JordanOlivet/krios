package io.lakio.krios.core.koios;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import io.lakio.krios.core.Constants;
import io.lakio.krios.core.config.KriosConfig;
import io.lakio.krios.core.energy.EnergyStats;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.network.NetworkNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Op-level (permission 2) command tree, pure Brigadier/vanilla so it lives in
 * common; each loader only hooks it into its command-registration event.
 *
 * Canonical root is the modid (ADR-016): /krios_core config for the
 * mod-level knobs, /krios_core koios ... for core inspection and
 * progression tooling (closest formed core in range, same lookup machines
 * use). /koios stays as the diegetic alias of the KOIOS subtree only —
 * talking to the AI directly.
 */
public final class KoiosCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(Constants.MOD_ID)
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(configTree())
                .then(koiosTree()));
        dispatcher.register(koiosTree()
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS)));
    }

    /** Server-global difficulty knobs (ADR-015) — no formed core required. */
    private static LiteralArgumentBuilder<CommandSourceStack> configTree() {
        LiteralArgumentBuilder<CommandSourceStack> config = Commands.literal("config")
                .executes(context -> configShow(context.getSource(), null));
        for (KriosConfig.Key key : KriosConfig.Key.values()) {
            config.then(Commands.literal(key.id())
                    .executes(context -> configShow(context.getSource(), key))
                    .then(Commands.argument("value", DoubleArgumentType.doubleArg(
                            KriosConfig.MIN_VALUE, KriosConfig.MAX_VALUE))
                            .executes(context -> configSet(context.getSource(), key,
                                    DoubleArgumentType.getDouble(context, "value")))));
        }
        // The settings the mods declared: a whole number in its range, or a list of names.
        for (KriosConfig.IntSetting setting : KriosConfig.intSettings()) {
            config.then(Commands.literal(setting.id())
                    .executes(context -> settingShow(context.getSource(), setting.id()))
                    .then(Commands.argument("value", IntegerArgumentType.integer(setting.min(), setting.max()))
                            .executes(context -> {
                                KriosConfig.set(context.getSource().getServer(), setting,
                                        IntegerArgumentType.getInteger(context, "value"));
                                return settingSet(context.getSource(), setting.id());
                            })));
        }
        for (KriosConfig.ListSetting setting : KriosConfig.listSettings()) {
            config.then(Commands.literal(setting.id())
                    .executes(context -> settingShow(context.getSource(), setting.id()))
                    .then(Commands.literal("none")
                            .executes(context -> {
                                KriosConfig.set(context.getSource().getServer(), setting, java.util.List.of());
                                return settingSet(context.getSource(), setting.id());
                            }))
                    .then(Commands.argument("names", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                            .executes(context -> {
                                KriosConfig.set(context.getSource().getServer(), setting, KriosConfig.parseList(
                                        com.mojang.brigadier.arguments.StringArgumentType.getString(context, "names")));
                                return settingSet(context.getSource(), setting.id());
                            })));
        }
        return config;
    }

    /** A declared setting's value as text: the number, or the names (or "none"). */
    private static String settingValue(CommandSourceStack source, String id) {
        for (KriosConfig.IntSetting setting : KriosConfig.intSettings()) {
            if (setting.id().equals(id)) {
                return Integer.toString(KriosConfig.get(source.getServer(), setting));
            }
        }
        for (KriosConfig.ListSetting setting : KriosConfig.listSettings()) {
            if (setting.id().equals(id)) {
                java.util.List<String> names = KriosConfig.get(source.getServer(), setting);
                return names.isEmpty() ? "none" : String.join(",", names);
            }
        }
        return "?";
    }

    private static int settingShow(CommandSourceStack source, String id) {
        String value = settingValue(source, id);
        source.sendSuccess(() -> Component.translatable(
                "commands.krios_core.koios.config_setting", id, value), false);
        return 1;
    }

    private static int settingSet(CommandSourceStack source, String id) {
        String value = settingValue(source, id);
        source.sendSuccess(() -> Component.translatable(
                "commands.krios_core.koios.config_setting_set", id, value), true);
        return 1;
    }

    /** Fresh builder per call: registered under the root and as the alias. */
    private static LiteralArgumentBuilder<CommandSourceStack> koiosTree() {
        return Commands.literal("koios")
                .then(Commands.literal("info")
                        .executes(context -> info(context.getSource())))
                .then(Commands.literal("xp")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                .executes(context -> addXp(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "amount")))))
                .then(Commands.literal("level")
                        .then(Commands.argument("level",
                                IntegerArgumentType.integer(1, KoiosBalance.LEVEL_XP.length - 1))
                                .executes(context -> setLevel(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "level")))))
                .then(Commands.literal("tier")
                        .then(Commands.argument("tier",
                                IntegerArgumentType.integer(1, KoiosBalance.MAX_TIER))
                                .executes(context -> setTier(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "tier")))))
                .then(Commands.literal("energy")
                        .executes(context -> energy(context.getSource())));
    }

    /** Lists one difficulty multiplier, or all of them with {@code only} null. */
    private static int configShow(CommandSourceStack source, @Nullable KriosConfig.Key only) {
        for (KriosConfig.Key key : KriosConfig.Key.values()) {
            if (only != null && key != only) {
                continue;
            }
            String value = Double.toString(KriosConfig.value(source.getServer(), key));
            source.sendSuccess(() -> Component.translatable(
                    "commands.krios_core.koios.config_line", key.id(), value), false);
        }
        if (only == null) {
            for (KriosConfig.IntSetting setting : KriosConfig.intSettings()) {
                settingShow(source, setting.id());
            }
            for (KriosConfig.ListSetting setting : KriosConfig.listSettings()) {
                settingShow(source, setting.id());
            }
        }
        return 1;
    }

    private static int configSet(CommandSourceStack source, KriosConfig.Key key, double value) {
        KriosConfig.set(source.getServer(), key, value);
        String applied = Double.toString(KriosConfig.value(source.getServer(), key));
        source.sendSuccess(() -> Component.translatable(
                "commands.krios_core.koios.config_set", key.id(), applied), true);
        return 1;
    }

    /** Per-member energy breakdown of the controller's network (diagnosis). */
    private static int energy(CommandSourceStack source) {
        KoiosCoreBlockEntity core = target(source);
        if (core == null) {
            return noCore(source);
        }
        Network network = NetworkManager.networkOf(core);
        if (network == null) {
            return noCore(source);
        }
        int supply = 0;
        int draw = 0;
        for (NetworkNode member : network.members()) {
            if (member instanceof EnergyStats stats) {
                supply += stats.energySupplyPerTick();
                draw += stats.energyDrawPerTick();
                String line = String.format("%s %s  stored %d/%d  draw %d  used %d  supply %d%s",
                        member.getClass().getSimpleName(),
                        member.networkPos().toShortString(),
                        stats.energyStored(), stats.energyCapacity(),
                        stats.energyDrawPerTick(), stats.energyConsumedPerTick(),
                        stats.energySupplyPerTick(),
                        stats.energyStarved() ? "  STARVED" : "");
                source.sendSuccess(() -> Component.literal(line), false);
            }
        }
        int totalSupply = supply;
        int totalDraw = draw;
        source.sendSuccess(() -> Component.literal(
                String.format("TOTAL supply %d E/t, draw %d E/t, members %d",
                        totalSupply, totalDraw, network.members().size())),
                false);
        source.sendSuccess(() -> Component.literal(
                String.format("POOL stored %d/%d  valid %s  controllers %d  component %d blocks",
                        network.energyStored(), network.energyCapacity(),
                        network.isValid(), network.controllers().size(), network.size())),
                false);
        return 1;
    }

    private static int info(CommandSourceStack source) {
        KoiosCoreBlockEntity core = target(source);
        if (core == null) {
            return noCore(source);
        }
        source.sendSuccess(() -> Component.translatable("commands.krios_core.koios.info",
                core.getBlockPos().toShortString(), core.getKoiosLevel(),
                core.getXp(), KoiosBalance.xpCap(core.getTier()), core.diversityPermille() / 10,
                core.getTier()), false);
        return 1;
    }

    private static int addXp(CommandSourceStack source, int amount) {
        KoiosCoreBlockEntity core = target(source);
        if (core == null) {
            return noCore(source);
        }
        int before = core.getXp();
        core.setXpAdmin(before + amount);
        int gained = core.getXp() - before;
        source.sendSuccess(() -> Component.translatable("commands.krios_core.koios.xp_added",
                gained, core.getBlockPos().toShortString(), core.getKoiosLevel(),
                core.getXp(), KoiosBalance.xpCap(core.getTier())), true);
        return 1;
    }

    private static int setLevel(CommandSourceStack source, int newLevel) {
        KoiosCoreBlockEntity core = target(source);
        if (core == null) {
            return noCore(source);
        }
        // XP is clamped to the core's tier cap: reaching N6+ needs the tier
        // first (/krios_core koios tier 2).
        core.setXpAdmin(KoiosBalance.LEVEL_XP[newLevel]);
        source.sendSuccess(() -> Component.translatable("commands.krios_core.koios.level_set",
                core.getBlockPos().toShortString(), core.getKoiosLevel(), core.getXp()), true);
        return 1;
    }

    /** Admin/testing shortcut around the compute-chip ritual. */
    private static int setTier(CommandSourceStack source, int newTier) {
        KoiosCoreBlockEntity core = target(source);
        if (core == null) {
            return noCore(source);
        }
        core.setTierAdmin(newTier);
        source.sendSuccess(() -> Component.translatable("commands.krios_core.koios.tier_set",
                core.getBlockPos().toShortString(), core.getTier(), core.getKoiosLevel()), true);
        return 1;
    }

    @Nullable
    private static KoiosCoreBlockEntity target(CommandSourceStack source) {
        return NetworkManager.closestActiveController(source.getLevel(),
                BlockPos.containing(source.getPosition()),
                KoiosBalance.CORE_RANGE_SQ) instanceof KoiosCoreBlockEntity core ? core : null;
    }

    private static int noCore(CommandSourceStack source) {
        source.sendFailure(Component.translatable("commands.krios_core.koios.no_core",
                KoiosBalance.CORE_RANGE));
        return 0;
    }

    private KoiosCommand() {
    }
}
