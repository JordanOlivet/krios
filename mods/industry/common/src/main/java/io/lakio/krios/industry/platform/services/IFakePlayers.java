package io.lakio.krios.industry.platform.services;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The machines' stand-in player, through each loader's own fake-player
 * API (NeoForge {@code FakePlayerFactory}, Fabric API {@code FakePlayer}).
 * Attacks made with it count as player kills: XP orbs and player-only
 * loot apply as for a real player (Phase Death Field, ADR-026). The Mining
 * Rig breaks blocks in the name of the player who placed it (ADR-040), so
 * claim mods and spawn protection refuse it as they would that player.
 */
public interface IFakePlayers {

    /** The shared Krios fake player of this level (one per level, cached by the loader). */
    ServerPlayer get(ServerLevel level);

    /** A fake player carrying this profile (a machine's owner), cached by the loader per profile. */
    ServerPlayer get(ServerLevel level, GameProfile profile);

    /**
     * Whether {@code player} may break this block: the world's own rules
     * (spawn protection, the world border), then the loader's break event
     * other mods veto (claims): NeoForge's {@code BlockEvent.BreakEvent},
     * Fabric's {@code PlayerBlockBreakEvents.BEFORE}. Nothing is broken.
     */
    boolean mayBreak(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player);
}
