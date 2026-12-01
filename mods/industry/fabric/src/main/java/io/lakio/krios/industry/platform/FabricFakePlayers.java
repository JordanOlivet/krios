package io.lakio.krios.industry.platform;

import com.mojang.authlib.GameProfile;
import io.lakio.krios.industry.Constants;
import io.lakio.krios.industry.platform.services.IFakePlayers;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

public class FabricFakePlayers implements IFakePlayers {

    @Override
    public ServerPlayer get(ServerLevel level) {
        return FakePlayer.get(level, Constants.FAKE_PLAYER_PROFILE);
    }

    @Override
    public ServerPlayer get(ServerLevel level, GameProfile profile) {
        return FakePlayer.get(level, profile);
    }

    /** The world's rules, then the before-break event claim mods veto. */
    @Override
    public boolean mayBreak(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state,
                level.getBlockEntity(pos));
    }
}
