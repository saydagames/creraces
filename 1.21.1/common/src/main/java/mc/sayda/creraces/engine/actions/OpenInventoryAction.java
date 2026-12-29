package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.IdRef;
import mc.sayda.creraces.race.RaceInventories;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** Opens an inventory from the creraces:inventory trait. */
public class OpenInventoryAction implements ActionRegistry.RaceAction {
    private final ResourceLocation inventory;

    private OpenInventoryAction(ResourceLocation inventory) {
        this.inventory = inventory;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        return player instanceof ServerPlayer serverPlayer && RaceInventories.open(serverPlayer, inventory);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("open_inventory"), json -> {
            ResourceLocation inventory = IdRef.parse(GsonHelper.getAsString(json, "inventory", ""));
            if (inventory == null) {
                throw new IllegalArgumentException("\"inventory\" must name the inventory with an id");
            }
            return new OpenInventoryAction(inventory);
        });
    }
}
