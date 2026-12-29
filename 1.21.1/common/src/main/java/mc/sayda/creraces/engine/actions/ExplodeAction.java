package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ExplosionSafety;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.traits.BlockDefinitionMatcher;
import mc.sayda.creraces.registry.ModGameRules;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * An explosion of "power" (TNT is 4) at "position". "destruction" is "none", "break" to drop all
 * blocks like TNT, or "destroy" to lose some like a creeper. "fire" starts fires, and
 * "damage_self": false spares the caster. "destructible" and "indestructible" list which blocks can
 * break. Doesn't affect blocks without the raceGriefing game rule.
 */
public class ExplodeAction implements ActionRegistry.RaceAction {
    private final ScalingValue power;
    private final Position position;
    private final Level.ExplosionInteraction destruction;
    private final boolean fire;
    private final boolean damageSelf;
    private final List<String> indestructible;
    private final List<String> destructible;

    private ExplodeAction(JsonObject json) {
        this.power = ScalingValue.fromJson(json, "power", 3.0);
        this.position = Position.fromJson(json, "position", Position.of(Position.Source.SELF));
        this.destruction = switch (GsonHelper.getAsString(json, "destruction", "break")) {
            case "none" -> Level.ExplosionInteraction.NONE;
            case "destroy" -> Level.ExplosionInteraction.BLOCK;
            default -> Level.ExplosionInteraction.TNT;
        };
        this.fire = GsonHelper.getAsBoolean(json, "fire", false);
        this.damageSelf = GsonHelper.getAsBoolean(json, "damage_self", true);
        this.indestructible = GsonHelper.getStringList(json, "indestructible");
        this.destructible = GsonHelper.getStringList(json, "destructible");
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return false;
        }
        Vec3 at = position.resolve(player, target, slot, interactPos);
        if (at == null) {
            return false;
        }
        ExplosionDamageCalculator blocks = new ExplosionDamageCalculator() {
            @Override
            public boolean shouldBlockExplode(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state,
                    float power) {
                return super.shouldBlockExplode(explosion, level, pos, state, power)
                        && indestructible.stream().noneMatch(block -> BlockDefinitionMatcher.matches(state, block))
                        && (destructible.isEmpty()
                                || destructible.stream()
                                        .anyMatch(block -> BlockDefinitionMatcher.matches(state, block)));
            }
        };
        float strength = (float) power.evaluate(player, target, slot, interactPos);
        boolean griefing = player.level().getGameRules().getBoolean(ModGameRules.RULE_RACEGRIEFING);
        ExplosionSafety.spare(damageSelf ? null : player, () -> player.level().explode(player, null, blocks,
                at.x, at.y, at.z, strength, fire && griefing,
                griefing ? destruction : Level.ExplosionInteraction.NONE));
        return true;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("explode"), ExplodeAction::new);
    }
}
