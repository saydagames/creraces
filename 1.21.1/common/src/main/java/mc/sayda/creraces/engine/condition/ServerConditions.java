package mc.sayda.creraces.engine.condition;

import com.google.gson.JsonObject;
import mc.sayda.creraces.engine.Comparison;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TrustedCommands;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.Scoreboard;

import java.util.Optional;

/**
 * Conditions that only work on the server:
 * <ul>
 * <li>creraces:advancement: the player has the "advancement".</li>
 * <li>creraces:scoreboard: compares the score in "objective".</li>
 * <li>creraces:predicate: a "predicate" from a datapack.</li>
 * <li>creraces:command_result: compares the result of "command", run as the player.
 * "permission_level" only works for commands in TrustedCommands.</li>
 * </ul>
 */
final class ServerConditions {
    private ServerConditions() {
    }

    static void register() {
        ConditionRegistry.register(ConditionRegistry.id("advancement"), json -> {
            ResourceLocation id = id(json, "advancement");
            return (player, target, slot, pos) -> {
                if (!(player instanceof ServerPlayer serverPlayer)) {
                    return false;
                }
                AdvancementHolder advancement = serverPlayer.server.getAdvancements().get(id);
                return advancement != null && serverPlayer.getAdvancements().getOrStartProgress(advancement).isDone();
            };
        });

        EntityConditions.register("scoreboard", EntitySelector.AUTO, json -> {
            String objectiveName = GsonHelper.getAsString(json, "objective");
            Comparison comparison = ConditionRegistry.operator(json);
            ScalingValue value = ScalingValue.fromJson(json, "value", 0.0);
            return (entity, caster, target, slot, pos) -> {
                Scoreboard scoreboard = entity.level().getScoreboard();
                Objective objective = scoreboard.getObjective(objectiveName);
                ReadOnlyScoreInfo score = objective != null ? scoreboard.getPlayerScoreInfo(entity, objective) : null;
                return score != null && comparison.test(score.value(), value.evaluate(caster, target, slot, pos));
            };
        });

        EntityConditions.register("predicate", EntitySelector.AUTO, json -> {
            ResourceKey<LootItemCondition> key = ResourceKey.create(Registries.PREDICATE, id(json, "predicate"));
            return (entity, caster, target, slot, pos) -> {
                if (!(entity.level() instanceof ServerLevel level)) {
                    return false;
                }
                Optional<? extends Holder<LootItemCondition>> predicate =
                        level.getServer().reloadableRegistries().lookup().get(Registries.PREDICATE, key);
                if (predicate.isEmpty()) {
                    return false;
                }
                LootParams params = new LootParams.Builder(level)
                        .withParameter(LootContextParams.THIS_ENTITY, entity)
                        .withParameter(LootContextParams.ORIGIN, entity.position())
                        .create(LootContextParamSets.COMMAND);
                return predicate.get().value().test(new LootContext.Builder(params).create(Optional.empty()));
            };
        });

        ConditionRegistry.register(ConditionRegistry.id("command_result"), json -> {
            String command = GsonHelper.getAsString(json, "command");
            int permissionLevel = GsonHelper.getAsInt(json, "permission_level", -1);
            Position position = json.has("position") ? Position.fromJson(json, "position", null) : null;
            Comparison comparison = ConditionRegistry.operator(json);
            ScalingValue value = ScalingValue.fromJson(json, "value", 0.0);
            return (player, target, slot, pos) -> {
                if (!(player instanceof ServerPlayer serverPlayer)) {
                    return false;
                }
                int[] result = { 0 };
                CommandSourceStack source = serverPlayer.createCommandSourceStack().withSuppressedOutput()
                        .withCallback((success, returned) -> result[0] = returned);
                if (position != null) {
                    Vec3 at = position.resolve(player, target, slot, pos);
                    if (at == null) {
                        return false;
                    }
                    source = source.withPosition(at);
                }
                if (permissionLevel >= 0 && TrustedCommands.allows(command, permissionLevel)) {
                    source = source.withPermission(permissionLevel);
                }
                serverPlayer.server.getCommands().performPrefixedCommand(source, command);
                return comparison.test(result[0], value.evaluate(player, target, slot, pos));
            };
        });
    }

    private static ResourceLocation id(JsonObject json, String key) {
        ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(json, key));
        if (id == null) {
            throw new IllegalArgumentException("\"" + key + "\" must be an id");
        }
        return id;
    }
}
