package mc.sayda.creraces.engine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.client.render.AnimationHandler;
import mc.sayda.creraces.engine.actions.AOEAction;
import mc.sayda.creraces.engine.actions.ActFromAction;
import mc.sayda.creraces.engine.actions.AnimalActions;
import mc.sayda.creraces.engine.actions.ApplyEffectAction;
import mc.sayda.creraces.engine.actions.ApplyVelocityAction;
import mc.sayda.creraces.engine.actions.AttributeModifierAction;
import mc.sayda.creraces.engine.actions.BeamAction;
import mc.sayda.creraces.engine.actions.BindAbilityAction;
import mc.sayda.creraces.engine.actions.BreakBlocksAction;
import mc.sayda.creraces.engine.actions.CancelAction;
import mc.sayda.creraces.engine.actions.ChangeSizeAction;
import mc.sayda.creraces.engine.actions.ChannelAction;
import mc.sayda.creraces.engine.actions.ClaimTerritoryAction;
import mc.sayda.creraces.engine.actions.ClearCooldownsAction;
import mc.sayda.creraces.engine.actions.CollectItemsAction;
import mc.sayda.creraces.engine.actions.CommandAction;
import mc.sayda.creraces.engine.actions.CommandBodyAction;
import mc.sayda.creraces.engine.actions.ConditionalAction;
import mc.sayda.creraces.engine.actions.ConsumeItemAction;
import mc.sayda.creraces.engine.actions.ConvertBlocksAction;
import mc.sayda.creraces.engine.actions.DamageAction;
import mc.sayda.creraces.engine.actions.DashAction;
import mc.sayda.creraces.engine.actions.DelayAction;
import mc.sayda.creraces.engine.actions.DisableShieldAction;
import mc.sayda.creraces.engine.actions.DropItemAction;
import mc.sayda.creraces.engine.actions.DurabilityAction;
import mc.sayda.creraces.engine.actions.EnchantAction;
import mc.sayda.creraces.engine.actions.EndPossessionAction;
import mc.sayda.creraces.engine.actions.EntitySetActions;
import mc.sayda.creraces.engine.actions.ExpandPocketAction;
import mc.sayda.creraces.engine.actions.ExplodeAction;
import mc.sayda.creraces.engine.actions.ForEachItemAction;
import mc.sayda.creraces.engine.actions.GameEventAction;
import mc.sayda.creraces.engine.actions.GiveItemAction;
import mc.sayda.creraces.engine.actions.HarvestAction;
import mc.sayda.creraces.engine.actions.HealAction;
import mc.sayda.creraces.engine.actions.InteractBlockAction;
import mc.sayda.creraces.engine.actions.InventoryActions;
import mc.sayda.creraces.engine.actions.ItemAnimationAction;
import mc.sayda.creraces.engine.actions.ItemEditActions;
import mc.sayda.creraces.engine.actions.LaunchProjectileAction;
import mc.sayda.creraces.engine.actions.MergeBodiesAction;
import mc.sayda.creraces.engine.actions.MessageAction;
import mc.sayda.creraces.engine.actions.ModifyEntityDataAction;
import mc.sayda.creraces.engine.actions.ModifyValueAction;
import mc.sayda.creraces.engine.actions.MorphAction;
import mc.sayda.creraces.engine.actions.MountActions;
import mc.sayda.creraces.engine.actions.OpenGUIAction;
import mc.sayda.creraces.engine.actions.OpenInventoryAction;
import mc.sayda.creraces.engine.actions.PhaseBlocksAction;
import mc.sayda.creraces.engine.actions.PlaceBlockAction;
import mc.sayda.creraces.engine.actions.PlaySoundAction;
import mc.sayda.creraces.engine.actions.PocketEntryAction;
import mc.sayda.creraces.engine.actions.PossessAction;
import mc.sayda.creraces.engine.actions.RandomTeleportAction;
import mc.sayda.creraces.engine.actions.RaycastAction;
import mc.sayda.creraces.engine.actions.RecallProjectilesAction;
import mc.sayda.creraces.engine.actions.RefreshStatsAction;
import mc.sayda.creraces.engine.actions.RemoveEffectAction;
import mc.sayda.creraces.engine.actions.RemoveEntityAction;
import mc.sayda.creraces.engine.actions.RemoveModifierAction;
import mc.sayda.creraces.engine.actions.RepeatAction;
import mc.sayda.creraces.engine.actions.SetCustomizationAction;
import mc.sayda.creraces.engine.actions.SetFlagAction;
import mc.sayda.creraces.engine.actions.SetOnFireAction;
import mc.sayda.creraces.engine.actions.SleepAction;
import mc.sayda.creraces.engine.actions.SmeltBlocksAction;
import mc.sayda.creraces.engine.actions.SmeltItemAction;
import mc.sayda.creraces.engine.actions.SpawnParticlesAction;
import mc.sayda.creraces.engine.actions.SplitBodyAction;
import mc.sayda.creraces.engine.actions.StealItemAction;
import mc.sayda.creraces.engine.actions.StopSoundAction;
import mc.sayda.creraces.engine.actions.SummonClonesAction;
import mc.sayda.creraces.engine.actions.SummonEntityAction;
import mc.sayda.creraces.engine.actions.SwapBodyAction;
import mc.sayda.creraces.engine.actions.SwapPlacesAction;
import mc.sayda.creraces.engine.actions.TeleportAction;
import mc.sayda.creraces.engine.actions.TemplateAction;
import mc.sayda.creraces.engine.actions.TetherAction;
import mc.sayda.creraces.engine.actions.ToggleStateAction;
import mc.sayda.creraces.engine.actions.TriggerAdvancementAction;
import mc.sayda.creraces.engine.actions.UnbindAbilityAction;
import mc.sayda.creraces.engine.actions.UnclaimTerritoryAction;
import mc.sayda.creraces.engine.actions.UpdateBlockAction;
import mc.sayda.creraces.engine.actions.UseAbilityAction;
import mc.sayda.creraces.engine.actions.WorldActions;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ActionRegistry {

    public interface RaceAction {
        /** Returns false on failure, which stops the chain. */
        boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos);
    }

    public interface ActionFactory {
        RaceAction create(JsonObject data);
    }

    private static final Map<ResourceLocation, ActionFactory> REGISTRY = new HashMap<>();
    private static final ThreadLocal<Integer> RECURSION_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final int MAX_RECURSION_DEPTH = 16;

    /** Actions that need the real player. Clones skip them when they repeat an ability (see CastSource). */
    private static final Set<ResourceLocation> PLAYER_ONLY = Stream.of("bind", "unbind", "change_size",
            "channel", "claim_territory", "clear_cooldowns", "command", "command_body", "consume_item",
            "dash", "drop_item", "durability", "enchant", "enter_pocket", "expand_pocket", "give_item",
            "interact_block", "item_animation", "merge_bodies", "message", "modify_value", "morph",
            "open_gui", "place_block", "recall_projectiles", "refresh_stats", "set_customization", "set_flag",
            "sleep", "smelt_item", "split_body", "steal_item", "stop_sound", "summon_clones", "swap_body",
            "teleport", "tether", "toggle_state", "trigger_advancement", "unclaim_territory", "update_block",
            "use_ability")
            .map(CreRaces::id).collect(Collectors.toSet());

    /** Used for actions that couldn't be parsed. Fails, to stop the chain. */
    private static final RaceAction INVALID_ACTION = (player, target, slot, interactPos) -> false;

    /**
     * Clears a player's beams, tethers, channels and client animations. Runs on death and, on both
     * sides, on logout.
     */
    public static void cleanup(Player player) {
        if (player == null)
            return;

        BeamAction.clearForPlayer(player);
        TetherAction.clearTethersFor(player);
        ChannelingManager.clear(player);

        EnvExecutor.runInEnv(Env.CLIENT, () -> () -> AnimationHandler.clear());
    }

    /** For when the server stops, so nothing carries over to the next world. */
    public static void clearAll() {
        BeamAction.clearAll();
        TetherAction.clearAll();
        ChannelingManager.clearAll();
    }

    public static void register(ResourceLocation id, ActionFactory factory) {
        REGISTRY.put(id, factory);
    }

    public static RaceAction fromJson(JsonObject json) {
        if (!json.has("type")) {
            CreRaces.LOGGER.error("Action missing 'type' field - skipping. JSON: {}", json);
            return INVALID_ACTION;
        }
        String typeStr = json.get("type").getAsString();
        ResourceLocation type = ResourceLocation.tryParse(typeStr);
        if (type == null) {
            CreRaces.LOGGER.error("Malformed action type '{}' - skipping.", typeStr);
            return INVALID_ACTION;
        }
        ActionFactory factory = REGISTRY.get(type);
        if (factory == null) {
            CreRaces.LOGGER.error("Unknown action type '{}' - skipping. Did you forget to register it?", type);
            return INVALID_ACTION;
        }
        try {
            RaceAction action = factory.create(json);
            if (action == null) {
                CreRaces.LOGGER.error("Action factory for '{}' returned null - skipping.", type);
                return INVALID_ACTION;
            }

            ScalingValue chance = json.has("chance") ? ScalingValue.fromJson(json, "chance", 1.0) : null;
            boolean playerOnly = PLAYER_ONLY.contains(type);

            return (player, target, slot, interactPos) -> {
                if (playerOnly && CastSource.isReplay()) {
                    return true;
                }

                int depth = RECURSION_DEPTH.get();
                if (depth >= MAX_RECURSION_DEPTH) {
                    CreRaces.LOGGER.warn("Actions nested {} deep; skipping '{}' to avoid a stack overflow.",
                            MAX_RECURSION_DEPTH, type);
                    return true;
                }

                if (chance != null
                        && player.getRandom().nextDouble() >= chance.evaluate(player, target, slot, interactPos)) {
                    return true;
                }

                RECURSION_DEPTH.set(depth + 1);
                try {
                    return action.execute(player, target, slot, interactPos);
                } finally {
                    RECURSION_DEPTH.set(depth);
                }
            };
        } catch (Exception e) {
            CreRaces.LOGGER.error(
                    "Failed to parse action '{}': {} - action will be skipped at runtime. JSON: {}",
                    type, e.getMessage(), json);
            return INVALID_ACTION;
        }
    }

    /** Reads the action array under {@code key}, empty if there is none. Broken entries are logged and skipped. */
    public static List<RaceAction> listFromJson(JsonObject json, String key) {
        List<RaceAction> actions = new ArrayList<>();
        if (!json.has(key)) {
            return actions;
        }
        if (!json.get(key).isJsonArray()) {
            CreRaces.LOGGER.warn("'{}' should be an array of actions - ignoring it. JSON: {}", key, json);
            return actions;
        }
        for (JsonElement element : json.getAsJsonArray(key)) {
            if (element.isJsonObject()) {
                actions.add(fromJson(element.getAsJsonObject()));
            } else {
                CreRaces.LOGGER.warn("Skipping non-object entry in '{}': {}", key, element);
            }
        }
        return actions;
    }

    /** Runs actions until one fails. Returns false if one did. */
    public static boolean runChain(List<RaceAction> actions, Player player, @Nullable LivingEntity target,
            @Nullable AbilitySlot slot, @Nullable BlockPos interactPos) {
        for (RaceAction action : actions) {
            if (!action.execute(player, target, slot, interactPos)) {
                return false;
            }
        }
        return true;
    }

    /** Runs all actions, even if some fail. */
    public static void runAll(List<RaceAction> actions, Player player, @Nullable LivingEntity target,
            @Nullable AbilitySlot slot, @Nullable BlockPos interactPos) {
        for (RaceAction action : actions) {
            action.execute(player, target, slot, interactPos);
        }
    }

    public static void init() {
        ApplyEffectAction.register();
        DelayAction.register();
        AOEAction.register();
        PlaySoundAction.register();
        DashAction.register();
        DamageAction.register();
        HealAction.register();
        PocketEntryAction.register();
        ExpandPocketAction.register();
        ToggleStateAction.register();
        SpawnParticlesAction.register();
        MorphAction.register();
        ModifyValueAction.register();
        ConditionalAction.register();
        ClearCooldownsAction.register();
        LaunchProjectileAction.register();
        DropItemAction.register();
        RemoveEffectAction.register();
        ModifyEntityDataAction.register();
        CommandAction.register();
        ItemAnimationAction.register();
        ApplyVelocityAction.register();
        PlaceBlockAction.register();
        BreakBlocksAction.register();
        StealItemAction.register();
        ConsumeItemAction.register();
        ChangeSizeAction.register();
        DisableShieldAction.register();
        OpenGUIAction.register();
        OpenInventoryAction.register();
        ExplodeAction.register();
        MountActions.register();
        RandomTeleportAction.register();
        InventoryActions.register();
        ItemEditActions.register();
        EntitySetActions.register();
        ForEachItemAction.register();
        AnimalActions.register();
        WorldActions.register();
        RepeatAction.register();
        ConvertBlocksAction.register();
        HarvestAction.register();
        CollectItemsAction.register();
        SwapPlacesAction.register();
        PossessAction.register();
        EndPossessionAction.register();
        SmeltBlocksAction.register();
        PhaseBlocksAction.register();
        GameEventAction.register();
        SmeltItemAction.register();
        TeleportAction.register();
        SetCustomizationAction.register();
        TriggerAdvancementAction.register();
        SetFlagAction.register();
        BeamAction.register();
        SleepAction.register();
        MessageAction.register();
        SummonEntityAction.register();
        SetOnFireAction.register();
        TetherAction.register();
        StopSoundAction.register();
        CancelAction.register();
        GiveItemAction.register();
        RecallProjectilesAction.register();
        RemoveEntityAction.register();
        BindAbilityAction.register();
        UseAbilityAction.register();
        ActFromAction.register();
        UnbindAbilityAction.register();
        EnchantAction.register();
        UpdateBlockAction.register();
        AttributeModifierAction.register();
        InteractBlockAction.register();
        ClaimTerritoryAction.register();
        UnclaimTerritoryAction.register();
        ChannelAction.register();
        DurabilityAction.register();
        RaycastAction.register();
        RemoveModifierAction.register();
        TemplateAction.register();
        SummonClonesAction.register();
        SplitBodyAction.register();
        MergeBodiesAction.register();
        SwapBodyAction.register();
        CommandBodyAction.register();
        RefreshStatsAction.register();
    }
}
