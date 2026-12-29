package mc.sayda.creraces.engine;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.engine.traits.AddonTrait;
import mc.sayda.creraces.engine.traits.AmbientParticlesTrait;
import mc.sayda.creraces.engine.traits.AquaticMovementTrait;
import mc.sayda.creraces.engine.traits.AttributeModifierTrait;
import mc.sayda.creraces.engine.traits.BlockInteractionTrait;
import mc.sayda.creraces.engine.traits.BlockPlaceTrait;
import mc.sayda.creraces.engine.traits.BlockRenderTrait;
import mc.sayda.creraces.engine.traits.CraftingTrait;
import mc.sayda.creraces.engine.traits.DamageMultiplierTrait;
import mc.sayda.creraces.engine.traits.EffectModifierTrait;
import mc.sayda.creraces.engine.traits.EnchantmentBonusTrait;
import mc.sayda.creraces.engine.traits.EntityInteractionTrait;
import mc.sayda.creraces.engine.traits.EntitySetTrait;
import mc.sayda.creraces.engine.traits.FlightTrait;
import mc.sayda.creraces.engine.traits.FoodMultiplierTrait;
import mc.sayda.creraces.engine.traits.GlowingEntitiesTrait;
import mc.sayda.creraces.engine.traits.GrindstoneTrait;
import mc.sayda.creraces.engine.traits.HideEntitiesTrait;
import mc.sayda.creraces.engine.traits.InventoryTrait;
import mc.sayda.creraces.engine.traits.ItemInteractionTrait;
import mc.sayda.creraces.engine.traits.ItemOnItemTrait;
import mc.sayda.creraces.engine.traits.ItemTooltipTrait;
import mc.sayda.creraces.engine.traits.KeepEffectTrait;
import mc.sayda.creraces.engine.traits.LootTableTrait;
import mc.sayda.creraces.engine.traits.MiningTrait;
import mc.sayda.creraces.engine.traits.OnAbilityUseTrait;
import mc.sayda.creraces.engine.traits.OnBlockBreakTrait;
import mc.sayda.creraces.engine.traits.OnDeathTrait;
import mc.sayda.creraces.engine.traits.OnDeselectTrait;
import mc.sayda.creraces.engine.traits.OnGameEventTrait;
import mc.sayda.creraces.engine.traits.OnHitTrait;
import mc.sayda.creraces.engine.traits.OnHurtTrait;
import mc.sayda.creraces.engine.traits.OnInteractedWithTrait;
import mc.sayda.creraces.engine.traits.OnItemPickupTrait;
import mc.sayda.creraces.engine.traits.OnItemUseTrait;
import mc.sayda.creraces.engine.traits.OnKeyTrait;
import mc.sayda.creraces.engine.traits.OnKillTrait;
import mc.sayda.creraces.engine.traits.OnLandTrait;
import mc.sayda.creraces.engine.traits.OnNewDayTrait;
import mc.sayda.creraces.engine.traits.OnPowerChangeTrait;
import mc.sayda.creraces.engine.traits.OnRespawnTrait;
import mc.sayda.creraces.engine.traits.OnSelectTrait;
import mc.sayda.creraces.engine.traits.OnTickTrait;
import mc.sayda.creraces.engine.traits.OnWakeUpTrait;
import mc.sayda.creraces.engine.traits.PassThroughEntitiesTrait;
import mc.sayda.creraces.engine.traits.PassivesTrait;
import mc.sayda.creraces.engine.traits.PreventDeathTrait;
import mc.sayda.creraces.engine.traits.RecipeTrait;
import mc.sayda.creraces.engine.traits.ScreenOverlayTrait;
import mc.sayda.creraces.engine.traits.ShaderTrait;
import mc.sayda.creraces.engine.traits.SlipperinessTrait;
import mc.sayda.creraces.engine.traits.TintTrait;
import mc.sayda.creraces.engine.traits.UnselectableEntitiesTrait;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class TraitRegistry {

    /** A trait overrides the events it needs. */
    public interface RaceTrait {
        default void setTraitId(String id) {
        }

        default String getTraitId() {
            return "";
        }

        default void tick(Player player) {
        }

        default void onKill(Player player, LivingEntity target) {
        }

        default void onHit(Player player, LivingEntity target, DamageSource source, float amount) {
        }

        default boolean onInteraction(Player player, ItemStack stack) {
            return false;
        }

        default void onAbilityUse(Player player, Ability ability) {
        }

        default void onHurt(Player player, DamageSource source, float amount) {
        }

        default float modifyDamageTaken(Player player, DamageSource source, float amount) {
            return amount;
        }

        /** Called before {@code target} takes the damage. */
        default float modifyDamageDealt(Player player, LivingEntity target, DamageSource source, float amount) {
            return amount;
        }

        default void onDeath(Player player, DamageSource source) {
        }

        default void onRespawn(Player player) {
        }

        default void onSelect(Player player) {
        }

        /** {@code thrower} is who dropped the item, if known. */
        default void onItemPickup(Player player, ItemStack stack, @Nullable LivingEntity thrower) {
        }

        /** Return true to leave the item on the ground. */
        default boolean cancelsPickup(Player player, ItemStack stack, @Nullable LivingEntity thrower) {
            return false;
        }

        /** {@code bed} is null if they didn't sleep in one. */
        default void onWakeUp(Player player, @Nullable BlockPos bed) {
        }

        /** At sunrise, for players online. */
        default void onNewDay(Player player) {
        }

        /** {@code used} is the item before it was used. */
        default void onItemUse(Player player, ItemStack used) {
        }

        /** The block at {@code pos} still exists. */
        default void onBlockBreak(Player player, BlockPos pos, ItemStack tool) {
        }

        /** Return true to save the player. */
        default boolean preventsDeath(Player player, DamageSource source, float damage) {
            return false;
        }

        /** The player still has this race. */
        default void onDeselect(Player player) {
        }

        /** An item started giving this power. */
        default void onPowerGained(Player player, ResourceLocation power) {
        }

        /** No item gives this power any more. */
        default void onPowerLost(Player player, ResourceLocation power) {
        }

        /** Another player clicked this one. Return true to cancel it. */
        default boolean onInteractedWith(Player player, Player user, ItemStack held) {
            return false;
        }

        /** Can change effects before they are added. */
        default MobEffectInstance modifyEffect(Player player, MobEffectInstance effect) {
            return effect;
        }

        default boolean onBlockInteraction(Player player, BlockPos pos, BlockState state) {
            return false;
        }

        default boolean onEntityInteraction(Player player, LivingEntity target) {
            return false;
        }

        default boolean onBlockPlace(Player player, BlockPos pos, BlockState state) {
            return false;
        }

        /** Return true to stop the block from being placed. Runs on both sides. */
        default boolean refusesBlockPlace(Player player, BlockPos pos, BlockState state) {
            return false;
        }
    }

    public interface TraitFactory {
        RaceTrait create(JsonObject data);
    }

    private static final Map<ResourceLocation, TraitFactory> REGISTRY = new HashMap<>();

    /** Used for invalid traits. */
    private static final RaceTrait NO_OP_TRAIT = new RaceTrait() {
    };

    public static void register(ResourceLocation id, TraitFactory factory) {
        REGISTRY.put(id, factory);
    }

    /** {@code defaultId} is used without an "id", and is the trait's place in the file (e.g. "passive/2"). */
    public static RaceTrait fromJson(JsonObject json, String defaultId) {
        if (!json.has("type")) {
            return NO_OP_TRAIT;
        }
        String typeStr = json.get("type").getAsString();
        ResourceLocation type = ResourceLocation.tryParse(typeStr);
        if (type == null) {
            CreRaces.LOGGER.error("Skipping trait with malformed type '{}'", typeStr);
            return NO_OP_TRAIT;
        }
        TraitFactory factory = REGISTRY.get(type);
        if (factory == null) {
            CreRaces.LOGGER.error("Unknown trait type: {}", type);
            return NO_OP_TRAIT;
        }

        JsonObject withId = json;
        if (!json.has("id")) {
            withId = json.deepCopy();
            withId.addProperty("id", defaultId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "/"));
        }
        try {
            RaceTrait trait = factory.create(withId);
            if (trait == null) {
                CreRaces.LOGGER.error("Skipping trait: the factory for {} returned null", type);
                return NO_OP_TRAIT;
            }
            trait.setTraitId(withId.get("id").getAsString());
            return trait;
        } catch (Exception e) {
            // Only skip this trait, not the whole race
            CreRaces.LOGGER.error("Skipping trait '{}' that failed to parse: {}. JSON: {}", type, e.getMessage(), json);
            return NO_OP_TRAIT;
        }
    }

    public static void init() {
        AddonTrait.register();
        TintTrait.register();
        FlightTrait.register();
        DamageMultiplierTrait.register();
        PassivesTrait.register();
        BlockInteractionTrait.register();
        EntityInteractionTrait.register();
        BlockPlaceTrait.register();
        AquaticMovementTrait.register();
        OnTickTrait.register();
        OnKillTrait.register();
        OnHitTrait.register();
        OnHurtTrait.register();
        ItemInteractionTrait.register();
        OnLandTrait.register();
        OnRespawnTrait.register();
        OnSelectTrait.register();
        OnDeathTrait.register();
        OnItemPickupTrait.register();
        FoodMultiplierTrait.register();
        OnAbilityUseTrait.register();
        AttributeModifierTrait.register();
        KeepEffectTrait.register();
        AmbientParticlesTrait.register();
        InventoryTrait.register();
        OnKeyTrait.register();
        OnWakeUpTrait.register();
        OnNewDayTrait.register();
        OnItemUseTrait.register();
        OnBlockBreakTrait.register();
        PreventDeathTrait.register();
        MiningTrait.register();
        HideEntitiesTrait.register();
        EntitySetTrait.register();
        UnselectableEntitiesTrait.register();
        GlowingEntitiesTrait.register();
        ScreenOverlayTrait.register();
        EffectModifierTrait.register();
        OnDeselectTrait.register();
        OnInteractedWithTrait.register();
        OnGameEventTrait.register();
        SlipperinessTrait.register();
        PassThroughEntitiesTrait.register();
        ItemTooltipTrait.register();
        ShaderTrait.register();
        BlockRenderTrait.register();
        RecipeTrait.register();
        CraftingTrait.register();
        LootTableTrait.register();
        ItemOnItemTrait.register();
        GrindstoneTrait.register();
        EnchantmentBonusTrait.register();
        OnPowerChangeTrait.register();
    }
}
