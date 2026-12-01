package io.lakio.krios.industry.platform;

import com.mojang.authlib.GameProfile;
import io.lakio.krios.industry.Constants;
import io.lakio.krios.industry.platform.services.IFakePlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;

public class NeoForgeFakePlayers implements IFakePlayers {

    @Override
    public ServerPlayer get(ServerLevel level) {
        return FakePlayerFactory.get(level, Constants.FAKE_PLAYER_PROFILE);
    }

    @Override
    public ServerPlayer get(ServerLevel level, GameProfile profile) {
        return FakePlayerFactory.get(level, profile);
    }

    /** The world's rules, then the break event claim mods cancel. */
    @Override
    public boolean mayBreak(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        return !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled();
    }
}
