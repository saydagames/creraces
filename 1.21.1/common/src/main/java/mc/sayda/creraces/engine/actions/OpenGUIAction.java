package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.MirrorAccess;
import mc.sayda.creraces.shop.Shop;
import mc.sayda.creraces.shop.ShopManager;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.world.inventory.ShopMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CartographyTableBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Opens a screen for the caster. "crafting_table" and "ender_chest" work anywhere. Containers need
 * the interacted block, or one within "radius" if there was none. The mod's own screens open on the
 * client. "shop" is the id of a data shop.
 */
@SuppressWarnings("null")
public class OpenGUIAction implements ActionRegistry.RaceAction {
    public static final ResourceLocation ID = CreRaces.id("open_gui");
    private static final List<String> GUIS = List.of("crafting_table", "ender_chest", "chest", "barrel", "furnace",
            "smoker", "blast_furnace", "loom", "cartography", "grindstone", "stonecutter", "anvil", "race_selection",
            "skill_wheel", "team_menu", "mirror", "debug", "shop");

    private final String guiId;
    private final ScalingValue radius;
    @Nullable
    private final ResourceLocation shopId;

    public OpenGUIAction(String guiId, ScalingValue radius, @Nullable ResourceLocation shopId) {
        this.guiId = guiId;
        this.radius = radius;
        this.shopId = shopId;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }

        return switch (guiId) {
            case "crafting_table" -> openCraftingGrid(serverPlayer);
            case "ender_chest" -> openEnderChest(serverPlayer);
            case "chest", "barrel", "furnace", "smoker", "blast_furnace", "loom", "cartography",
                    "grindstone", "stonecutter", "anvil" -> openNearestContainer(serverPlayer, interactPos, slot);
            case "race_selection" -> {
                BoundaryHandler.sendOpenSelection(serverPlayer);
                yield true;
            }
            case "skill_wheel" -> {
                BoundaryHandler.sendOpenSkillWheel(serverPlayer);
                yield true;
            }
            case "team_menu" -> {
                BoundaryHandler.sendOpenTeamGUI(serverPlayer);
                yield true;
            }
            case "mirror" -> {
                MirrorAccess.open(serverPlayer, true);
                yield true;
            }
            case "debug" -> {
                BoundaryHandler.sendOpenDebug(serverPlayer);
                yield true;
            }
            case "shop" -> openShop(serverPlayer, interactPos);
            // Already checked on load
            default -> false;
        };
    }

    /** Shops load after this, so the id can't be checked earlier. */
    private boolean openShop(ServerPlayer player, @Nullable BlockPos interactPos) {
        Shop shop = ShopManager.get(shopId);
        if (shop == null) {
            CreRaces.LOGGER.warn("[OpenGUIAction] No shop '{}' is loaded.", shopId);
            return false;
        }
        ShopMenu.open(player, shop, interactPos);
        return true;
    }

    private static boolean openEnderChest(ServerPlayer player) {
        PlayerEnderChestContainer enderChest = player.getEnderChestInventory();
        player.openMenu(new SimpleMenuProvider((syncId, inventory, p) -> ChestMenu.threeRows(syncId, inventory,
                enderChest), Component.translatable("container.enderchest")));
        return true;
    }

    /** Works without a crafting table. */
    private static boolean openCraftingGrid(ServerPlayer player) {
        // Without a level the menu makes nothing, and keeps its items when closed
        ContainerLevelAccess here = ContainerLevelAccess.create(player.level(), player.blockPosition());
        player.openMenu(new SimpleMenuProvider((syncId, inventory, p) -> new CraftingMenu(syncId, inventory, here) {
            @Override
            public boolean stillValid(Player user) {
                return true;
            }
        }, Component.translatable("container.crafting")));
        return true;
    }

    private boolean openNearestContainer(ServerPlayer player, @Nullable BlockPos interactPos,
            @Nullable AbilitySlot slot) {
        Level level = player.level();
        BlockPos origin = player.blockPosition();

        BlockPos best = null;
        if (interactPos != null) {
            // Clicked something else, don't search nearby
            if (isMatchingContainer(level.getBlockState(interactPos))) {
                best = interactPos;
            }
        } else {
            int scanRadius = Math.max(1, (int) radius.evaluate(player, null, slot));
            double bestDist = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-scanRadius, -scanRadius, -scanRadius),
                    origin.offset(scanRadius, scanRadius, scanRadius))) {
                if (isMatchingContainer(level.getBlockState(pos))) {
                    double dist = pos.distSqr(origin);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = pos.immutable();
                    }
                }
            }
        }

        if (best == null) {
            CreRaces.LOGGER.debug("[OpenGUIAction] No container found within {} blocks of {}.",
                    (int) radius.evaluate(player, null, slot), origin);
            return false;
        }
        MenuProvider menu = level.getBlockState(best).getMenuProvider(level, best);
        if (menu == null) {
            return false;
        }
        player.openMenu(menu);
        return true;
    }

    private boolean isMatchingContainer(BlockState state) {
        Block block = state.getBlock();
        return switch (guiId) {
            case "chest" -> block instanceof ChestBlock || block instanceof ShulkerBoxBlock;
            case "barrel" -> block instanceof BarrelBlock;
            case "furnace" -> block instanceof FurnaceBlock;
            case "smoker" -> block instanceof SmokerBlock;
            case "blast_furnace" -> block instanceof BlastFurnaceBlock;
            case "loom" -> block instanceof LoomBlock;
            case "cartography" -> block instanceof CartographyTableBlock;
            case "grindstone" -> block instanceof GrindstoneBlock;
            case "stonecutter" -> block instanceof StonecutterBlock;
            case "anvil" -> block instanceof AnvilBlock;
            default -> false;
        };
    }

    public static void register() {
        ActionRegistry.register(ID, json -> {
            String gui = GsonHelper.getAsString(json, "gui");
            if (!GUIS.contains(gui)) {
                throw new IllegalArgumentException("unknown gui '" + gui + "'; known: " + String.join(", ", GUIS));
            }
            ResourceLocation shop = null;
            if (gui.equals("shop")) {
                String shopText = GsonHelper.getAsString(json, "shop");
                shop = ResourceLocation.tryParse(shopText);
                if (shop == null) {
                    throw new IllegalArgumentException("malformed shop id '" + shopText + "'");
                }
            }
            return new OpenGUIAction(gui, ScalingValue.fromJson(json, "radius", 4.0), shop);
        });
    }
}
