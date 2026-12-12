package io.lakio.krios.core.cable;

import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.cable.piece.ConduitPieces;
import io.lakio.krios.core.cable.piece.MountedPieces;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.core.cable.piece.PieceType;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.network.NetworkNode;
import io.lakio.krios.core.registry.ModBlockEntities;
import io.lakio.krios.core.tick.DeviceHandle;
import io.lakio.krios.core.tick.TickManager;
import io.lakio.krios.core.tick.TickingDevice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The pieces of a mounted conduit (ADR-055) and its seat in the network:
 * it joins the graph as a node, so a mod finds the pieces of a network
 * among its members. Each occupied face has a {@link Seat}, which is the
 * piece's {@link PieceContext} and, for a piece that ticks, its device on
 * the scheduler (ADR-027).
 */
public class MountedConduitBlockEntity extends BlockEntity implements NetworkNode {

    private static final Logger LOG = LoggerFactory.getLogger("krios-pieces");
    private static final String PIECES = "pieces";
    private static final Direction[] DIRECTIONS = Direction.values();

    private final MountedPieces pieces = new MountedPieces();
    private final Seat[] seats = new Seat[DIRECTIONS.length];

    public MountedConduitBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MOUNTED_CONDUIT.get(), pos, state);
        for (Direction face : DIRECTIONS) {
            seats[face.get3DDataValue()] = new Seat(face);
        }
    }

    // --- Pieces ---

    /** A face holds a piece, of a known kind or not. */
    public boolean occupied(Direction face) {
        return pieces.occupied(face);
    }

    public boolean isEmpty() {
        return pieces.isEmpty();
    }

    /** The piece on that face, or null when the face is free or its piece is inert. */
    @Nullable
    public ConduitPiece piece(Direction face) {
        return pieces.piece(face);
    }

    @Nullable
    public PieceType type(Direction face) {
        return pieces.type(face);
    }

    public PieceContext context(Direction face) {
        return seats[face.get3DDataValue()];
    }

    /** Sets a piece as new on a free face; the block state is the caller's. */
    void mount(Direction face, PieceType type) {
        pieces.set(face, type, type.create());
        refreshDevices();
        changed();
        piecesChanged();
    }

    /** Takes the piece of a known kind off that face; returns its kind, or null when there was none. */
    @Nullable
    PieceType takeOff(Direction face) {
        PieceType type = pieces.type(face);
        if (type == null) {
            return null;
        }
        pieces.clear(face);
        refreshDevices();
        changed();
        piecesChanged();
        return type;
    }

    /**
     * A network is a snapshot, and a mod keeps what it derives from one (the
     * storages of a network) as long as the snapshot lives: a piece set or
     * taken off renews it, as a controller that forms does.
     */
    private void piecesChanged() {
        if (level != null && !level.isClientSide) {
            NetworkManager.nodeChanged(this);
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // --- Saved data and the client's copy ---

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(PIECES, pieces.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pieces.load(tag.getCompound(PIECES), registries, ConduitPieces::byId);
        refreshDevices();
    }

    /** The renderer and the Calibrator's hint read the pieces on the client. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- Network node and devices ---

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (!level.isClientSide) {
            NetworkManager.addNode(this);
            refreshDevices();
            for (Direction face : DIRECTIONS) {
                CompoundTag inert = pieces.inert(face);
                if (inert != null) {
                    LOG.warn("No loaded mod declares the piece type '{}' on face {} of the conduit at {}: it stays inert",
                            inert.getString("type"), face.getName(), worldPosition);
                }
            }
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            NetworkManager.removeNode(this);
        }
        for (Seat seat : seats) {
            seat.release();
        }
    }

    @Override
    public boolean isMachine() {
        return false;
    }

    @Override
    public BlockPos networkPos() {
        return worldPosition;
    }

    @Override
    public Level networkLevel() {
        return level;
    }

    /** A seat holds a device while its piece ticks, server side, and the block entity is in its level. */
    private void refreshDevices() {
        if (!(level instanceof ServerLevel server) || isRemoved()) {
            return;
        }
        for (Direction face : DIRECTIONS) {
            ConduitPiece piece = pieces.piece(face);
            Seat seat = seats[face.get3DDataValue()];
            if (piece != null && piece.ticks()) {
                seat.hold(server);
            } else {
                seat.release();
            }
        }
    }

    /** One face's piece: its context and its device. */
    private final class Seat implements PieceContext, TickingDevice {

        private final Direction face;
        @Nullable
        private DeviceHandle handle;

        Seat(Direction face) {
            this.face = face;
        }

        void hold(ServerLevel server) {
            if (handle == null) {
                handle = TickManager.of(server).register(this);
            }
        }

        void release() {
            if (handle != null) {
                handle.remove();
                handle = null;
            }
        }

        @Override
        public Level level() {
            return level;
        }

        @Override
        public BlockPos pos() {
            return worldPosition;
        }

        @Override
        public Direction face() {
            return face;
        }

        @Nullable
        @Override
        public Network network() {
            return NetworkManager.networkOf(MountedConduitBlockEntity.this);
        }

        @Override
        public int drawEnergy(int amount) {
            Network network = network();
            return network == null ? 0 : network.requestEnergy(amount, MountedConduitBlockEntity.this);
        }

        @Override
        public void changed() {
            MountedConduitBlockEntity.this.changed();
        }

        @Override
        public void alert() {
            if (handle != null) {
                handle.alert();
            }
        }

        @Override
        public void deviceTick(ServerLevel server, long gameTime) {
            ConduitPiece piece = pieces.piece(face);
            if (piece == null) {
                handle.sleep();
                return;
            }
            piece.tick(this, handle);
        }

        @Override
        public BlockPos devicePos() {
            return worldPosition;
        }
    }
}
