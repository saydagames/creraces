package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.BodyManager;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Merges the caster's bodies within "radius" back into them, each adding its "state" and health,
 * as long as the caster's state stays at or under "max". Each of the "tallies", a customization
 * and state pair, is settled between them: the strongest side stays ahead by what it has over the
 * runner-up. Fails if no body could be merged.
 */
public class MergeBodiesAction implements ActionRegistry.RaceAction {
    private final ResourceLocation state;
    private final ScalingValue radius;
    @Nullable
    private final ScalingValue max;
    private final List<BodyManager.Tally> tallies;

    private MergeBodiesAction(ResourceLocation state, ScalingValue radius, @Nullable ScalingValue max,
            List<BodyManager.Tally> tallies) {
        this.state = state;
        this.radius = radius;
        this.max = max;
        this.tallies = tallies;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        double limit = max != null ? max.evaluate(player, target, slot, interactPos) : Double.MAX_VALUE;
        return player instanceof ServerPlayer serverPlayer && BodyManager.merge(serverPlayer, state,
                radius.evaluate(player, target, slot, interactPos), limit, tallies);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("merge_bodies"), json -> new MergeBodiesAction(
                SplitBodyAction.stateId(json),
                ScalingValue.fromJson(json, "radius", 2.0),
                json.has("max") ? ScalingValue.fromJson(json, "max", 0.0) : null,
                tallies(json)));
    }

    private static List<BodyManager.Tally> tallies(JsonObject json) {
        List<BodyManager.Tally> tallies = new ArrayList<>();
        if (json.has("tallies")) {
            for (JsonElement element : json.getAsJsonArray("tallies")) {
                JsonObject tally = element.getAsJsonObject();
                tallies.add(new BodyManager.Tally(GsonHelper.getAsString(tally, "customization"),
                        SplitBodyAction.stateId(tally)));
            }
        }
        return tallies;
    }
}
