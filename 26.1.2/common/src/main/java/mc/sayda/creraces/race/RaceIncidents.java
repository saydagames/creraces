package mc.sayda.creraces.race;

import com.google.common.collect.MapMaker;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.BodyManager;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.actions.MorphAction;
import mc.sayda.creraces.faith.Faith;
import mc.sayda.creraces.faith.FaithLedger;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.registry.ModTriggers;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.territory.FactionLeaderManager;
import mc.sayda.creraces.territory.TerritoryManager;
import mc.sayda.creraces.worldgen.FairyRealmTrees;
import mc.sayda.creraces.worldgen.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleType;
import virtuoel.pehkui.api.ScaleTypes;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RaceIncidents {
    /**
     * The scales set by applyScale, for rescaleIfChanged. Weak identity keys, since respawning
     * creates a new player.
     */
    private static final Map<Player, float[]> APPLIED_SCALES = new MapMaker().weakKeys().makeMap();

    private static final float FAIRY_REALM_SCALE_MULTIPLIER = 4.0f;
    /** Starting abilities go here first. */
    private static final List<AbilitySlot> DEFAULT_STARTING_SLOTS = List.of(AbilitySlot.A1, AbilitySlot.A2);

    /** A1, A2, and slots with a bound key (bit per slot). */
    public static List<AbilitySlot> startingSlots(int boundAbilityKeys) {
        List<AbilitySlot> slots = new ArrayList<>(DEFAULT_STARTING_SLOTS);
        for (AbilitySlot slot : AbilitySlot.values()) {
            if (!slots.contains(slot) && (boundAbilityKeys & (1 << slot.ordinal())) != 0) {
                slots.add(slot);
            }
        }
        return slots;
    }

    public static void transformPlayer(ServerPlayer player, Identifier raceId) {
        transformPlayer(player, raceId, DEFAULT_STARTING_SLOTS);
    }

    /** Fills startingSlots with the starting abilities, the rest are only unlocked. */
    public static void transformPlayer(ServerPlayer player, Identifier raceId, List<AbilitySlot> startingSlots) {
        if (raceId.equals(RaceRegistry.NONE)) {
            leaveCurrentRace(player, null);
            resetToNoRace(player);
            RaceRoster.get(player.level().getServer()).record(player.getUUID(), raceId);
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
            RaceRoster.get(player.level().getServer()).record(player.getUUID(), raceId);

            applyScaleWithDimensionOverride(player, race);

            vars.setAp(race.baseAp());
            vars.setAd(race.baseAd());
            vars.setAh(race.baseAh());
            vars.setCr(race.baseCr());

            // Before setting mana and energy, whose maxima depend on it
            AttributeIncidents.eikiJudgment(player);

            vars.setMana((int) player.getAttributeValue(ModAttributes.resolve(ModAttributes.MAX_MANA)));
            vars.setGrit(0);
            vars.setEnergy((int) player.getAttributeValue(ModAttributes.resolve(ModAttributes.MAX_ENERGY)));
            vars.setRage(0);
            player.setHealth(player.getMaxHealth());

            for (RaceCustomization cust : race.customization()) {
                vars.setCustomization(cust.id(), cust.getDefaultValue(raceId));
            }
            CosmeticIncidents.applyGStateCosmetics(player, vars);
            CosmeticIncidents.applyCustomizations(player, vars.getCustomizations(), race);

            int index = 0;
            for (Identifier abilityId : race.startingAbilities()) {
                vars.unlockAbility(abilityId);
                if (index < startingSlots.size()) {
                    vars.equipAbility(startingSlots.get(index), abilityId);
                }
                index++;
            }

            for (Identifier itemId : race.startingItems()) {
                Item item = BuiltInRegistries.ITEM.getValue(itemId);
                if (item != Items.AIR) {
                    player.getInventory().add(new ItemStack(item));
                }
            }

            // Also syncs to everyone tracking them
            vars.sync(player);
            ModTriggers.RACE_CHOSEN.trigger(player, raceId.toString());

            TraitDispatch.runVoid("RaceIncidents.onSelect", player, trait -> trait.onSelect(player));
        });

        teleportToSelectionDimension(player, race);
    }

    /** Cleans up after the old race, for a reset or before the new one. */
    private static void leaveCurrentRace(ServerPlayer player, @Nullable Race newRace) {
        TraitDispatch.runVoid("RaceIncidents.onDeselect", player, trait -> trait.onDeselect(player));
        // Before the purge, so vanilla removes the modifiers of the effects
        player.removeAllEffects();
        AttributeIncidents.purgeRacialAttributes(player);
        // Morphs belong to the old race. The new scale is set later
        MorphAction.unmorph(player);

        // Still with the old race, to pass on leadership in its faction group
        FactionLeaderManager.onRaceChange(player, newRace);
        TerritoryManager.get().unclaimAllForPlayer(player.getUUID());

        RaceTeamManager.leaveTeam(player);
        // Their states only make sense for the old race
        BodyManager.removeBodies(player);
        // Donation boxes stay, for when they get faith again
        FaithLedger.get(player.level().getServer()).leaveRace(player.getUUID());
        // A reset waits for the race they pick next
        if (newRace != null && newRace.faith() == null) {
            Faith.releaseBelievers(player);
        }
        // Might still be waiting for the old race's spot
        FairyRealmTrees.cancelArrival(player);
    }

    private static void resetToNoRace(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            vars.fantasySealReset();
            CosmeticIncidents.clearAllRacialAddons(player);
            // Clearing addons also removed the gState chest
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

    /** Teleports to the race's selection dimension, if there is one. */
    private static void teleportToSelectionDimension(ServerPlayer player, Race race) {
        if (race.selectionDimension() == null || player.level().getServer() == null)
            return;

        ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION, race.selectionDimension());
        ServerLevel targetLevel = player.level().getServer().getLevel(dimKey);
        if (targetLevel == null)
            return;

        double[] pos = race.selectionPos();
        double x = pos != null ? pos[0] : 0.5;
        double y = pos != null ? pos[1] : 65.0;
        double z = pos != null ? pos[2] : 0.5;
        teleportToRaceSpot(player, targetLevel, x, y, z);
        BoundaryHandler.resyncForAllTrackers(player);
        BoundaryHandler.resyncVariables(player, player);
    }

    /**
     * Teleports to a race's spot. Waits for the fairy realm tree there if needed, and moves up if
     * there is no space.
     */
    public static void teleportToRaceSpot(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        Vec3 spot = new Vec3(x, y, z);
        if (FairyRealmTrees.isGrowing(level, spot)) {
            FairyRealmTrees.whenGrown(player, level, spot, () -> teleportToRaceSpot(player, level, x, y, z));
            return;
        }
        // Unloaded chunks look empty
        level.getChunk(BlockPos.containing(spot));
        double arrival = y;
        while (arrival < level.getMaxY() - 1 && !hasRoom(level, x, arrival, z)) {
            arrival = Math.floor(arrival) + 1;
        }
        player.teleportTo(level, x, arrival, z, Set.of(), player.getYRot(), player.getXRot(), true);
    }

    /** Whether a normal player fits. Between blocks they can touch four columns. */
    private static boolean hasRoom(ServerLevel level, double x, double y, double z) {
        return level.noCollision(EntityType.PLAYER.getDimensions().makeBoundingBox(x, y, z));
    }

    /** Applies attributes, scale and cosmetics again without a reset, e.g. on login. */
    public static void refreshPlayer(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            Race race = RaceRegistry.get(vars.getRace());
            if (race == null && !vars.getRace().equals(RaceRegistry.NONE)) {
                // The race doesn't exist anymore, so let them pick a new one
                CreRaces.LOGGER.info("Player {} had race {}, which no longer exists; resetting them to pick again.",
                        player.getName().getString(), vars.getRace());
                transformPlayer(player, RaceRegistry.NONE);
                return;
            }

            // Also without a race, to remove old modifiers
            AttributeIncidents.eikiJudgment(player);

            if (race != null) {
                applyScaleWithDimensionOverride(player, race);
            } else if (!player.isCreative() && !player.isSpectator()
                    && (player.getAbilities().mayfly || player.getAbilities().flying)) {
                // Could still be on from an old race
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
            CosmeticIncidents.refreshCosmetics(player, vars);

            vars.sync(player);
        });
    }

    /**
     * Applies the race's scale for the current dimension, and the fairy realm's if the race has
     * none for it. Use this for every race or dimension change.
     */
    public static void applyScaleWithDimensionOverride(ServerPlayer player, Race race) {
        ResourceKey<Level> dimension = player.level().dimension();
        applyScale(player, race.scaleIn(dimension));
        if (dimension.equals(ModWorldgen.FAIRY_REALM) && !race.hasDimensionScale(dimension)) {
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

    /** In the order of evaluateScale. */
    public static boolean setScales(LivingEntity entity, float[] values) {
        try {
            ScaleType[] types = raceScaleTypes();
            for (int i = 0; i < types.length; i++) {
                setScale(types[i].getScaleData(entity), values[i]);
            }
            return true;
        } catch (Throwable e) {
            // Also catches a LinkageError from other Pehkui versions
            CreRaces.LOGGER.warn("Failed to apply scale for entity {}: {}", entity.getName().getString(),
                    e.getMessage());
            return false;
        }
    }

    /** Updates modifiers and size right away, after changing a state they depend on. */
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

    /** Updates addons, trackers and modifiers that use customizations, like the Kitsune's health with tail_count. */
    public static void applyCustomizationChange(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            Race race = RaceRegistry.get(vars.getRace());
            if (race == null)
                return;
            CosmeticIncidents.applyCustomizations(player, vars.getCustomizations(), race);
            BoundaryHandler.resyncForAllTrackers(player);
            AttributeIncidents.eikiJudgment(player);
        });
    }

    /**
     * Updates scales whose value changed since applyScale, for example ones using a state. Leaves
     * others alone, to keep change_size.
     */
    public static void rescaleIfChanged(ServerPlayer player, Race race) {
        float[] applied = APPLIED_SCALES.get(player);
        if (applied == null) {
            // refreshPlayer will set it
            return;
        }
        ResourceKey<Level> dimension = player.level().dimension();
        float[] values = evaluateScale(race.scaleIn(dimension), player);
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
            if (values[0] != applied[0] && dimension.equals(ModWorldgen.FAIRY_REALM)
                    && !race.hasDimensionScale(dimension)) {
                applyFairyRealmScale(player, race);
            }
        } catch (Throwable e) {
            CreRaces.LOGGER.warn("Failed to update scale for {}: {}", player.getName().getString(), e.getMessage());
        }
    }

    /** One value per scale type. */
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

    /** Not a field, so another Pehkui version can't break loading this class. */
    private static ScaleType[] raceScaleTypes() {
        return new ScaleType[] {ScaleTypes.BASE, ScaleTypes.WIDTH, ScaleTypes.HEIGHT, ScaleTypes.HITBOX_WIDTH,
                ScaleTypes.HITBOX_HEIGHT, ScaleTypes.EYE_HEIGHT, ScaleTypes.REACH, ScaleTypes.MINING_SPEED,
                ScaleTypes.MOTION, ScaleTypes.STEP_HEIGHT, ScaleTypes.JUMP_HEIGHT, ScaleTypes.KNOCKBACK,
                ScaleTypes.FALLING};
    }

    /**
     * Sets Pehkui's BASE to 4x the race's own in the fairy realm, which makes mini races (0.25)
     * normal size. Races with a creraces:dimension_scale for it use that.
     */
    public static void applyFairyRealmScale(ServerPlayer player, Race race) {
        if (race.hasDimensionScale(player.level().dimension())) {
            applyScale(player, race.scaleIn(player.level().dimension()));
            return;
        }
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

    /** Spawns the entities of creraces:spawn_on_death with their NBT. */
    public static void spawnOnDeath(ServerPlayer player, Race race) {
        Race.EntitySpawnData spawn = RacePassives.of(player).spawnOnDeath();
        if (spawn == null) {
            return;
        }
        CompoundTag tag;
        try {
            tag = TagParser.parseCompoundFully(spawn.nbt());
        } catch (CommandSyntaxException e) {
            CreRaces.LOGGER.warn("Race {} has malformed spawn_on_death nbt '{}': {}", race.id(), spawn.nbt(),
                    e.getMessage());
            return;
        }
        tag.putString("id", spawn.entityType());
        ServerLevel level = player.level();
        for (int i = 0; i < spawn.count(); i++) {
            Entity entity = EntityType.loadEntityRecursive(tag, level, EntitySpawnReason.COMMAND, created -> {
                created.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
                return created;
            });
            if (entity == null) {
                CreRaces.LOGGER.warn("Race {} has an unknown spawn_on_death entity '{}'", race.id(),
                        spawn.entityType());
                return;
            }
            level.tryAddFreshEntityWithPassengers(entity);
        }
    }

    /** Copies the model and hitbox size, not other scales like health or reach. */
    public static void copySize(LivingEntity original, LivingEntity copy) {
        try {
            ScaleType[] sizeTypes = {ScaleTypes.BASE, ScaleTypes.WIDTH, ScaleTypes.HEIGHT, ScaleTypes.EYE_HEIGHT,
                    ScaleTypes.HITBOX_WIDTH, ScaleTypes.HITBOX_HEIGHT, ScaleTypes.MODEL_WIDTH, ScaleTypes.MODEL_HEIGHT};
            for (ScaleType type : sizeTypes) {
                ScaleData from = type.getScaleData(original);
                ScaleData to = type.getScaleData(copy);
                // Pehkui syncs every time it's set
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
