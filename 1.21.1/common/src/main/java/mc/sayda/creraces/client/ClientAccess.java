package mc.sayda.creraces.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilityManager;
import mc.sayda.creraces.ability.HexRecipeManager;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.client.screen.FollowOfferScreen;
import mc.sayda.creraces.client.screen.SpellbookScreen;
import mc.sayda.creraces.power.ItemPowerManager;
import mc.sayda.creraces.quest.QuestManager;
import mc.sayda.creraces.race.RaceManager;
import mc.sayda.creraces.registry.ModTabs;
import mc.sayda.creraces.spellcraft.SpellcraftingManager;
import mc.sayda.creraces.util.IPersistentDataAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ClientAccess {
    public static Player lastSyncedPlayer = null;
    /** Set until the server confirms the picked race, see CreRacesClient.enforceRaceSelection. */
    public static boolean isWaitingForRaceSelection = false;

    public static Level getLevel() {
        return EnvExecutor.getEnvSpecific(() -> () -> Minecraft.getInstance().level, () -> () -> null);
    }

    /** Null outside a world. */
    @Nullable
    public static HitResult aimedAt() {
        return Minecraft.getInstance().hitResult;
    }

    public static void openSpellbook() {
        Minecraft.getInstance().setScreen(new SpellbookScreen());
    }

    /** Asks the player to follow {@code owner}. {@code followingName} is empty if they follow no one. */
    public static void openFollowOffer(UUID owner, String ownerName, String followingName) {
        Minecraft minecraft = Minecraft.getInstance();
        // A newer offer takes the place of one still open instead of stacking on it
        Screen parent = minecraft.screen instanceof FollowOfferScreen open ? open.parent() : minecraft.screen;
        minecraft.setScreen(new FollowOfferScreen(parent, owner, ownerName, followingName));
    }

    /** Removes the guide of a finished ritual. */
    public static void chalkDrawingDone(UUID spell) {
        ChalkGuide.done(spell);
    }

    /** The texts are JSON text components. */
    public static void showToast(String title, String description, ResourceLocation icon, int duration) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            minecraft.getToasts().addToast(new MessageToast(text(minecraft, title), text(minecraft, description),
                    new ItemStack(BuiltInRegistries.ITEM.get(icon)), duration));
        }
    }

    private static Component text(Minecraft minecraft, String json) {
        Component text = Component.Serializer.fromJson(json, minecraft.level.registryAccess());
        return text != null ? text : Component.empty();
    }

    public static void setScreen(Screen screen) {
        EnvExecutor.runInEnv(Env.CLIENT, () -> () -> Minecraft.getInstance().setScreen(screen));
    }

    public static Player getPlayer() {
        return EnvExecutor.getEnvSpecific(() -> () -> Minecraft.getInstance().player, () -> () -> null);
    }

    public static void displayItemActivation(ItemStack stack) {
        EnvExecutor.runInEnv(Env.CLIENT, () -> () -> Minecraft.getInstance().gameRenderer.displayItemActivation(stack));
    }

    public static void handleSyncIncident(UUID playerId, CompoundTag data) {
        Minecraft minecraft = Minecraft.getInstance();
        Player target = null;
        if (minecraft.player != null && minecraft.player.getUUID().equals(playerId)) {
            target = minecraft.player;
        } else if (minecraft.level != null) {
            target = minecraft.level.getPlayerByUUID(playerId);
        }

        if (target == null) {
            CreRaces.LOGGER.warn("ClientAccess: Could not find target player {} for sync", playerId);
            return;
        }

        final Player finalTarget = target;
        DataUtils.getVariables(finalTarget).ifPresent(vars -> {
            boolean oldMiniBuild = vars.isMiniBuild();
            vars.deserialize(data);
            if (vars.isMiniBuild() != oldMiniBuild) {
                CreRaces.LOGGER.info("ClientAccess: miniBuild for {} changed from {} to {}",
                        finalTarget.getName().getString(), oldMiniBuild, vars.isMiniBuild());
            }
            // Addons come separately in SyncAddonsPacket

            // For tag checks on the client
            if (data.contains("creraces:persistent_data")
                    && finalTarget instanceof IPersistentDataAccessor accessor) {
                accessor.creraces$getPersistentData().merge(data.getCompound("creraces:persistent_data"));
            }

            if (finalTarget == minecraft.player) {
                lastSyncedPlayer = finalTarget;
                if (data.getBoolean("hasChosenRace")) {
                    isWaitingForRaceSelection = false;
                }
            }
        });
    }

    /** Parts of definition syncs received so far. */
    private static final Map<String, Map<ResourceLocation, String>> PENDING_DEFINITIONS = new HashMap<>();

    public static void handleRaceSync(Map<ResourceLocation, String> part, boolean first, boolean last) {
        Map<ResourceLocation, String> raceData = collectDefinitions("race", part, first, last);
        if (raceData == null) {
            return;
        }
        RaceManager.syncFromServer(parseSyncedJson(raceData, "race"));
        CreRaces.LOGGER.info("Synced {} races from server.", raceData.size());
    }

    public static void handleItemPowerSync(Map<ResourceLocation, String> part, boolean first, boolean last) {
        Map<ResourceLocation, String> powerData = collectDefinitions("item_power", part, first, last);
        if (powerData == null) {
            return;
        }
        ItemPowerManager.syncFromServer(parseSyncedJson(powerData, "item power"));
        CreRaces.LOGGER.info("Synced {} item powers from server.", powerData.size());
    }

    public static void handleQuestSync(Map<ResourceLocation, String> part, boolean first, boolean last) {
        Map<ResourceLocation, String> questData = collectDefinitions("quest", part, first, last);
        if (questData == null) {
            return;
        }
        QuestManager.syncFromServer(parseSyncedJson(questData, "quest"));
        CreRaces.LOGGER.info("Synced {} quests from server.", questData.size());
    }

    /** Vanilla builds the tabs before the server's abilities and spells arrive, so refill them. */
    private static void refreshCreativeTab(CreativeModeTab tab) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        boolean operatorItems = Minecraft.getInstance().options.operatorItemsTab().get()
                && player.canUseGameMasterBlocks();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(player.connection.enabledFeatures(),
                operatorItems, player.level().registryAccess()));
    }

    public static void handleSpellcraftingSync(Map<ResourceLocation, String> part, boolean first, boolean last) {
        Map<ResourceLocation, String> spellcraftingData = collectDefinitions("spellcrafting", part, first, last);
        if (spellcraftingData == null) {
            return;
        }
        SpellcraftingManager.syncFromServer(spellcraftingData);
        refreshCreativeTab(ModTabs.SPELLCASTING_TAB.get());
        CreRaces.LOGGER.info("Synced {} spellcrafting entries from server.", spellcraftingData.size());
    }

    public static void handleAbilitySync(Map<ResourceLocation, String> part, boolean first, boolean last) {
        Map<ResourceLocation, String> abilityData = collectDefinitions("ability", part, first, last);
        if (abilityData == null) {
            return;
        }
        AbilityManager.syncFromServer(parseSyncedJson(abilityData, "ability"));
        refreshCreativeTab(ModTabs.SCROLLS_TAB.get());
        CreRaces.LOGGER.info("Synced {} abilities from server.", abilityData.size());
    }

    public static void handleResearchRecipeSync(Map<ResourceLocation, String> part, boolean first, boolean last) {
        Map<ResourceLocation, String> recipes = collectDefinitions("research_recipe", part, first, last);
        if (recipes == null) {
            return;
        }
        HexRecipeManager.syncFromServer(recipes);
        CreRaces.LOGGER.info("Synced {} research recipes from server.", recipes.size());
    }

    /**
     * Adds a part of a definition sync and returns everything after the last one, otherwise null.
     * Always null with an integrated server, which has the registries loaded already.
     */
    @Nullable
    private static Map<ResourceLocation, String> collectDefinitions(String kind, Map<ResourceLocation, String> part,
            boolean first, boolean last) {
        if (Minecraft.getInstance().hasSingleplayerServer()) {
            return null;
        }
        if (first) {
            PENDING_DEFINITIONS.remove(kind);
        }
        PENDING_DEFINITIONS.computeIfAbsent(kind, k -> new HashMap<>()).putAll(part);
        return last ? PENDING_DEFINITIONS.remove(kind) : null;
    }

    /** Broken entries are logged and skipped. */
    private static Map<ResourceLocation, JsonElement> parseSyncedJson(Map<ResourceLocation, String> raw, String kind) {
        Map<ResourceLocation, JsonElement> parsed = new HashMap<>();
        raw.forEach((id, json) -> {
            try {
                parsed.put(id, JsonParser.parseString(json));
            } catch (JsonParseException e) {
                CreRaces.LOGGER.error("Failed to parse synced {} {}: {}", kind, id, e.getMessage());
            }
        });
        return parsed;
    }
}
