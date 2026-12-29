package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gameevent.GameEvent;

/** Causes the game event "event" at an entity, for sculk sensors. */
public final class GameEventAction {
    private GameEventAction() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("game_event"), json -> {
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            ResourceLocation event = ResourceLocation.tryParse(GsonHelper.getAsString(json, "event"));
            if (event == null) {
                throw new IllegalArgumentException("\"event\" must be an id");
            }
            return (player, target, slot, pos) -> {
                LivingEntity entity = subject.resolve(player, target);
                Holder<GameEvent> gameEvent = BuiltInRegistries.GAME_EVENT.getHolder(event).orElse(null);
                if (entity == null || gameEvent == null) {
                    return false;
                }
                entity.gameEvent(gameEvent);
                return true;
            };
        });
    }
}
