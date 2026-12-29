package mc.sayda.creraces.engine.actions;

import com.mojang.datafixers.util.Either;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelData;

import javax.annotation.Nullable;

/** Puts the caster to sleep without a bed. Can set their spawn. */
public class SleepAction implements ActionRegistry.RaceAction {
    public static final Identifier ID = CreRaces.id("sleep");

    /** Makes the sleep mixins skip their checks for a bed. Removed on waking up. */
    private static final String FORCE_SLEEP_TAG = "creraces_force_sleep";

    private final boolean setSpawn;

    public SleepAction(boolean setSpawn) {
        this.setSpawn = setSpawn;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }

        BlockPos pos = player.blockPosition();
        // Before the tag, or the mixins would cancel it
        if (setSpawn && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.setRespawnPosition(new ServerPlayer.RespawnConfig(
                    LevelData.RespawnData.of(player.level().dimension(), pos, player.getYRot(), 0), true), true);
        }

        player.addTag(FORCE_SLEEP_TAG);
        Either<Player.BedSleepingProblem, Unit> result = player.startSleepInBed(pos);
        if (result.left().isPresent()) {
            // Didn't fall asleep, so nothing else removes it
            player.removeTag(FORCE_SLEEP_TAG);
            Component message = result.left().get().message();
            if (message != null) {
                player.sendOverlayMessage(message);
            }
            return false;
        }
        return true;
    }

    public static void register() {
        ActionRegistry.register(ID, json -> new SleepAction(GsonHelper.getAsBoolean(json, "set_spawn", false)));
    }
}
