package io.lakio.krios.storage.menu;

import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.core.config.KriosConfig;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.logic.TransferBudget;
import io.lakio.krios.storage.piece.TransceiverPiece;
import io.lakio.krios.storage.piece.TransceiverStatus;
import io.lakio.krios.storage.registry.ModMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** The Quantum Transceiver's screen: its mode, ON/OFF, its filter, and what it says. */
public class TransceiverMenu extends PieceMenu {

    public static final int BUTTON_INPUT = 0;
    public static final int BUTTON_OUTPUT = 1;
    public static final int BUTTON_ENABLED = 2;

    private static final int OUTPUT = 0;
    private static final int ENABLED = 1;
    private static final int STATUS = 2;
    private static final int RATE = 3;
    private static final int COST_MILLI = 4;
    private static final int OWN_VALUES = 5;
    /** The rate with no limit, as synced: a short cannot carry the real number. */
    private static final int RATE_NO_LIMIT = -1;

    @Nullable
    private final TransceiverPiece transceiver;

    /** Client constructor. */
    public TransceiverMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, null, null);
    }

    public TransceiverMenu(int containerId, Inventory playerInventory, @Nullable TransceiverPiece transceiver,
            @Nullable PieceContext context) {
        super(ModMenus.QUANTUM_TRANSCEIVER.get(), containerId, playerInventory, transceiver,
                transceiver == null ? null : transceiver.filter(), context, OWN_VALUES);
        this.transceiver = transceiver;
    }

    @Override
    protected int ownValue(int index) {
        return switch (index) {
            case OUTPUT -> transceiver.output() ? 1 : 0;
            case ENABLED -> transceiver.enabled() ? 1 : 0;
            case STATUS -> transceiver.status().ordinal();
            case RATE -> rate();
            case COST_MILLI -> StorageBalance.ENERGY_PER_ITEM
                    * KriosConfig.permille(context.level().getServer(), KriosConfig.Key.ENERGY_COST);
            default -> 0;
        };
    }

    private int rate() {
        Network network = context.network();
        int tier = network != null && network.controller() instanceof KoiosCoreBlockEntity core ? core.getTier() : 1;
        int rate = StorageBalance.itemsPerSecond(tier);
        return rate == TransferBudget.NO_LIMIT ? RATE_NO_LIMIT : rate;
    }

    @Override
    protected void filterChanged() {
        transceiver.filterChanged(context);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (transceiver == null) {
            return false;
        }
        switch (id) {
            case BUTTON_INPUT -> transceiver.setOutput(false, context);
            case BUTTON_OUTPUT -> transceiver.setOutput(true, context);
            case BUTTON_ENABLED -> transceiver.setEnabled(!transceiver.enabled(), context);
            default -> {
                return false;
            }
        }
        return true;
    }

    // --- What the screen reads ---

    public boolean isOutput() {
        return own(OUTPUT) != 0;
    }

    public boolean isEnabled() {
        return own(ENABLED) != 0;
    }

    public TransceiverStatus status() {
        return TransceiverStatus.byIndex(own(STATUS));
    }

    /** Items a second; negative for no limit. */
    public int itemsPerSecond() {
        return own(RATE);
    }

    /** The cost of one item, in thousandths of E. */
    public int costMilli() {
        return own(COST_MILLI);
    }
}
