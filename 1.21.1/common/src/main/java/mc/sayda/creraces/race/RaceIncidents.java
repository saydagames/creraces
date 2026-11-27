package mc.sayda.creraces.race;

import com.google.common.collect.MapMaker;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.BodyManager;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.territory.FactionLeaderManager;
import mc.sayda.creraces.territory.TerritoryManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleType;
import virtuoel.pehkui.api.ScaleTypes;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class RaceIncidents {
    /**
     * What applyScale last set on each player, so rescaleIfChanged only touches what moved. Weak
     * identity keys: a respawned player is a new object and gets applyScale again anyway.
     */
    private static final Map<Player, float[]> APPLIED_SCALES = new MapMaker().weakKeys().makeMap();

    private static final ResourceLocation FAIRY_REALM = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "fairy_realm");
    private static final float FAIRY_REALM_SCALE_MULTIPLIER = 4.0f;
    /** Starting abilities always fill these slots first. */
    private static final List<AbilitySlot> DEFAULT_STARTING_SLOTS = List.of(AbilitySlot.A1, AbilitySlot.A2);

    /** A1 and A2, plus each later slot whose ability key the player has bound (a bit per slot ordinal). */
    public static List<AbilitySlot> startingSlots(int boundAbilityKeys) {
        List<AbilitySlot> slots = new ArrayList<>(DEFAULT_STARTING_SLOTS);
        for (AbilitySlot slot : AbilitySlot.values()) {
            if (!slots.contains(slot) && (boundAbilityKeys & (1 << slot.ordinal())) != 0) {
                slots.add(slot);
            }
        }
        return slots;
    }

    public static void transformPlayer(ServerPlayer player, ResourceLocation raceId) {
        transformPlayer(player, raceId, DEFAULT_STARTING_SLOTS);
    }

    /** Starting abilities fill startingSlots in order; any beyond them are only unlocked. */
    public static void transformPlayer(ServerPlayer player, ResourceLocation raceId, List<AbilitySlot> startingSlots) {
        if (raceId.equals(RaceRegistry.NONE)) {
            leaveCurrentRace(player, null);
            resetToNoRace(player);
            RaceRoster.get(player.server).record(player.getUUID(), raceId);
            return;
        }

        Race race = RaceRegistry.get(raceId);
        if (race == null)
            return;

        leaveCurrentRace(player, race);

        DataUtils.getVariables(player).ifPresent(vars -> {
            vars.fantasySealReset();

            vars.setRace(raceId);
            vars.setHasChosenRace(true);
            RaceRoster.get(player.server).record(player.getUUID(), raceId);

            applyScaleWithDimensionOverride(player, race);

            vars.setAp(race.baseAp());
            vars.setAd(race.baseAd());
            vars.setAh(race.baseAh());
            vars.setCr(race.baseCr());

            // Base stats first: max mana/energy below depend on the modifiers this applies.
            AttributeIncidents.eikiJudgment(player);

            vars.setMana((int) player.getAttributeValue(Objects.requireNonNull(ModAttributes.resolve(ModAttributes.MAX_MANA))));
            vars.setGrit(0);
            vars.setEnergy((int) player.getAttributeValue(Objects.requireNonNull(ModAttributes.resolve(ModAttributes.MAX_ENERGY))));
            vars.setRage(0);
            player.setHealth(player.getMaxHealth());

            if (race.customization() != null) {
                for (RaceCustomization cust : race.customization()) {
                    vars.setCustomization(cust.id(), cust.getDefaultValue(raceId));
                }
            }
            // Must run before applyCustomizations so trait-based addons see the gState addons.
            CosmeticIncidents.applyGStateCosmetics(player, race, vars);
            CosmeticIncidents.applyCustomizations(player, vars.getCustomizations(), race);

            if (race.startingAbilities() != null) {
                int index = 0;
                for (ResourceLocation abilityId : race.startingAbilities()) {
                    vars.unlockAbility(abilityId);
                    if (index < startingSlots.size()) {
                        vars.equipAbility(startingSlots.get(index), abilityId);
                    }
                    index++;
                }
            }

            if (race.startingItems() != null) {
                for (ResourceLocation itemId : race.startingItems()) {
                    if (itemId == null)
                        continue;
                    Item item = BuiltInRegistries.ITEM.get(itemId);
                    if (item != null && item != Items.AIR) {
                        player.getInventory().add(new ItemStack(item));
                    }
                }
            }

            // Syncs to the player and everyone tracking them.
            vars.sync(player);

            TraitDispatch.runVoid("RaceIncidents.onSelect", player, trait -> trait.onSelect(player));
        });

        teleportToSelectionDimension(player, race);
    }

    /** Clears what the old race left behind, before either a reset or a new race is applied. */
    private static void leaveCurrentRace(ServerPlayer player, @Nullable Race newRace) {
        // Passives and traits may have left effects behind. Clearing them before the purge lets
        // vanilla remove the attribute modifiers they own.
        player.removeAllEffects();
        AttributeIncidents.purgeRacialAttributes(player);

        // Territory is race-bound. This runs while the old race is still set, so leadership
        // passes within the old faction group.
        FactionLeaderManager.onRaceChange(player, newRace);
        TerritoryManager.get().unclaimAllForPlayer(player.getUUID());

        // A race change is a fresh start, so the player leaves their team too.
        RaceTeamManager.leaveTeam(player);
        // Their bodies carry states only the old race knew what to do with.
        BodyManager.removeBodies(player);
    }

    private static void resetToNoRace(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            vars.fantasySealReset();
            CosmeticIncidents.clearAllRacialAddons(player);
            // Clearing addons also dropped the gState model/chest, so restore those.
            CosmeticIncidents.applyGStateAddons(player);

            AttributeIncidents.eikiJudgment(player);
            player.setHealth(player.getMaxHealth());

            applyScale(player, RaceScale.DEFAULT);

            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }

            BoundaryHandler.resyncVariables(player, player);
        });
    }

    /** Starts the player over in the new race's selection dimension, if it has one. */
    private static void teleportToSelectionDimension(ServerPlayer player, Race race) {
        if (race.selectionDimension() == null || player.getServer() == null)
            return;

        ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION, race.selectionDimension());
        ServerLevel targetLevel = player.getServer().getLevel(dimKey);
        if (targetLevel == null)
            return;

        double[] pos = race.selectionPos();
        double x = pos != null ? pos[0] : 0.5;
        double y = pos != null ? pos[1] : 65.0;
        double z = pos != null ? pos[2] : 0.5;
        player.teleportTo(targetLevel, x, y, z, player.getYRot(), player.getXRot());
        BoundaryHandler.resyncForAllTrackers(player);
        BoundaryHandler.resyncVariables(player, player);
    }

    /**
     * Re-applies attributes, scale and cosmetics for the player's current race without resetting
     * anything, e.g. on login.
     */
    public static void refreshPlayer(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            Race race = RaceRegistry.get(vars.getRace());

            // Runs even without a race: eikiJudgment purges leftover racial modifiers then.
            AttributeIncidents.eikiJudgment(player);

            if (race != null) {
                applyScaleWithDimensionOverride(player, race);
                CosmeticIncidents.applyGStateCosmetics(player, race, vars);
                CosmeticIncidents.applyCustomizations(player, vars.getCustomizations(), race);
            } else {
                // Players without a race still get their gState model/chest.
                CosmeticIncidents.applyGStateAddons(player, true);
                // Clears flight left over from a previous race.
                if (!player.isCreative() && !player.isSpectator()
                        && (player.getAbilities().mayfly || player.getAbilities().flying)) {
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            }

            vars.sync(player);
        });
    }

    /**
     * Applies the race scale, then the fairy realm override if the player is inside it. Use this
     * wherever a race change can happen so the dimension is always respected.
     */
    public static void applyScaleWithDimensionOverride(ServerPlayer player, Race race) {
        applyScale(player, race.scale());
        if (player.level().dimension().location().equals(FAIRY_REALM)) {
            applyFairyRealmScale(player, race);
        }
    }

    public static void applyScale(LivingEntity entity, RaceScale scale) {
        if (!(entity instanceof Player player))
            return;

        float[] values = evaluateScale(scale, player);
        if (setScales(player, values)) {
            APPLIED_SCALES.put(player, values);
        }
    }

    /** Sets every scale type a race scale covers, in the order evaluateScale gives them. */
    public static boolean setScales(LivingEntity entity, float[] values) {
        try {
            ScaleType[] types = raceScaleTypes();
            for (int i = 0; i < types.length; i++) {
                setScale(types[i].getScaleData(entity), values[i]);
            }
            return true;
        } catch (Throwable e) {
            // Throwable so a Pehkui API mismatch (a LinkageError) is logged instead of aborting the race change.
            CreRaces.LOGGER.warn("Failed to apply scale for entity {}: {}", entity.getName().getString(), e.getMessage());
            return false;
        }
    }

    /**
     * Brings the player's race attribute modifiers and size up to date at once, rather than at the
     * next regular check, for right after a state they scale with has changed.
     */
    public static void refreshStats(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            Race race = RaceRegistry.get(vars.getRace());
            if (race != null) {
                rescaleIfChanged(player, race);
            }
            AttributeIncidents.eikiJudgment(player);
            vars.sync(player);
        });
    }

    /**
     * Re-applies the scale types whose race value has moved since applyScale, such as a base that
     * scales with a state. The rest are left alone, so a change_size holds until the race's own
     * value for that type changes.
     */
    public static void rescaleIfChanged(ServerPlayer player, Race race) {
        float[] applied = APPLIED_SCALES.get(player);
        if (applied == null) {
            // Nothing applied to this player yet; refreshPlayer will.
            return;
        }
        float[] values = evaluateScale(race.scale(), player);
        if (Arrays.equals(applied, values)) {
            return;
        }
        try {
            ScaleType[] types = raceScaleTypes();
            for (int i = 0; i < types.length; i++) {
                if (values[i] != applied[i]) {
                    setScale(types[i].getScaleData(player), values[i]);
                }
            }
            APPLIED_SCALES.put(player, values);
            if (values[0] != applied[0] && player.level().dimension().location().equals(FAIRY_REALM)) {
                applyFairyRealmScale(player, race);
            }
        } catch (Throwable e) {
            CreRaces.LOGGER.warn("Failed to update scale for {}: {}", player.getName().getString(), e.getMessage());
        }
    }

    /** The race's scale for the player, one value per scale type it covers. */
    public static float[] evaluateScale(RaceScale scale, Player player) {
        ScalingValue[] values = {scale.base(), scale.width(), scale.height(), scale.hitboxWidth(),
                scale.hitboxHeight(), scale.eyeHeight(), scale.reach(), scale.miningSpeed(), scale.motion(),
                scale.stepHeight(), scale.jumpHeight(), scale.knockback(), scale.fallSpeed()};
        float[] result = new float[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = (float) values[i].evaluate(player);
        }
        return result;
    }

    /** Built on each call rather than held in a field, so a Pehkui mismatch can't break loading this class. */
    private static ScaleType[] raceScaleTypes() {
        return new ScaleType[] {ScaleTypes.BASE, ScaleTypes.WIDTH, ScaleTypes.HEIGHT, ScaleTypes.HITBOX_WIDTH,
                ScaleTypes.HITBOX_HEIGHT, ScaleTypes.EYE_HEIGHT, ScaleTypes.REACH, ScaleTypes.MINING_SPEED,
                ScaleTypes.MOTION, ScaleTypes.STEP_HEIGHT, ScaleTypes.JUMP_HEIGHT, ScaleTypes.KNOCKBACK,
                ScaleTypes.FALLING};
    }

    /**
     * Sets only Pehkui's BASE scale, to 4x the race's configured base, and lets Pehkui derive
     * every other scale type from it.
     */
    public static void applyFairyRealmScale(ServerPlayer player, Race race) {
        float base = (float) race.scale().base().evaluate(player) * FAIRY_REALM_SCALE_MULTIPLIER;
        applyFlatBaseScale(player, base);
    }

    public static void applyFlatBaseScale(LivingEntity entity, float scale) {
        try {
            setScale(ScaleTypes.BASE.getScaleData(entity), scale);
        } catch (Throwable e) {
            CreRaces.LOGGER.warn("Failed to apply flat scale for {}: {}", entity.getName().getString(), e.getMessage());
        }
    }

    /** Spawns the race's creraces:spawn_on_death entities where the player died, with their NBT as /summon would. */
    public static void spawnOnDeath(ServerPlayer player, Race race) {
        Race.EntitySpawnData spawn = RacePassives.of(player).spawnOnDeath();
        if (spawn == null) {
            return;
        }
        CompoundTag tag;
        try {
            tag = TagParser.parseTag(spawn.nbt());
        } catch (CommandSyntaxException e) {
            CreRaces.LOGGER.warn("Race {} has malformed spawn_on_death nbt '{}': {}", race.id(), spawn.nbt(), e.getMessage());
            return;
        }
        tag.putString("id", spawn.entityType());
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < spawn.count(); i++) {
            Entity entity = EntityType.loadEntityRecursive(tag, level, created -> {
                created.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
                return created;
            });
            if (entity == null) {
                CreRaces.LOGGER.warn("Race {} has an unknown spawn_on_death entity '{}'", race.id(), spawn.entityType());
                return;
            }
            level.tryAddFreshEntityWithPassengers(entity);
        }
    }

    /**
     * Gives {@code copy} the same Pehkui size as {@code original}: how big it looks and how big its
     * hitbox is. Other scales (health, motion, reach, ...) are left alone.
     */
    public static void copySize(LivingEntity original, LivingEntity copy) {
        try {
            ScaleType[] sizeTypes = {ScaleTypes.BASE, ScaleTypes.WIDTH, ScaleTypes.HEIGHT, ScaleTypes.EYE_HEIGHT,
                    ScaleTypes.HITBOX_WIDTH, ScaleTypes.HITBOX_HEIGHT, ScaleTypes.MODEL_WIDTH, ScaleTypes.MODEL_HEIGHT};
            for (ScaleType type : sizeTypes) {
                ScaleData from = type.getScaleData(original);
                ScaleData to = type.getScaleData(copy);
                // Only on a change, so Pehkui doesn't resync every tick.
                if (to.getBaseScale() != from.getBaseScale() || to.getTargetScale() != from.getTargetScale()) {
                    to.fromScale(from);
                }
            }
        } catch (Throwable e) {
            CreRaces.LOGGER.warn("Failed to copy scale from {}: {}", original.getName().getString(), e.getMessage());
        }
    }

    private static void setScale(ScaleData data, float scale) {
        data.setScale(scale);
        data.setTargetScale(scale);
    }
}
