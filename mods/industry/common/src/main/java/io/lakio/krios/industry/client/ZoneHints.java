package io.lakio.krios.industry.client;

import io.lakio.krios.core.client.hud.CalibratorHints;
import io.lakio.krios.industry.client.render.ZoneHologramRenderer;
import io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * What the zone machines add to the Calibrator's hint on screen (ADR-043):
 * the size of the zone of the machine aimed at, and, with no block aimed
 * at, how many zones the Calibrator shows as holograms.
 */
public final class ZoneHints implements CalibratorHints.Source {

    private ZoneHints() {
    }

    /** Called by each loader's client init. */
    public static void register() {
        CalibratorHints.register(new ZoneHints());
    }

    /** The footprint first, the height last. */
    @Override
    @Nullable
    public Component aimed(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ZoneMachineBlockEntity machine)) {
            return null;
        }
        BoundingBox zone = machine.zoneBounds();
        return zone == null ? null : Component.translatable("hud.krios_industry.calibrator.zone",
                zone.getXSpan(), zone.getZSpan(), zone.getYSpan());
    }

    @Override
    @Nullable
    public Component idle() {
        int zones = ZoneHologramRenderer.zonesShown();
        return zones == 0 ? null : Component.translatable("hud.krios_industry.calibrator.zones_shown", zones);
    }
}
