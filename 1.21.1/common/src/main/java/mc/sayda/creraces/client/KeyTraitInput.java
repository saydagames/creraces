package mc.sayda.creraces.client;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.OnKeyTrait;
import mc.sayda.creraces.network.BoundaryHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Tells the server when a key of a creraces:on_key trait is pressed, or held for continuous ones.
 * The key keeps its normal use.
 */
public final class KeyTraitInput {
    private static final Set<String> held = new HashSet<>();

    private KeyTraitInput() {
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null) {
            held.clear();
            return;
        }
        Set<String> heldNow = new HashSet<>();
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (!(trait instanceof OnKeyTrait onKey)) {
                continue;
            }
            KeyMapping binding = binding(minecraft, onKey.key());
            if (binding == null || !binding.isDown()) {
                continue;
            }
            String id = onKey.getTraitId();
            heldNow.add(id);
            if (onKey.continuous() || !held.contains(id)) {
                BoundaryHandler.sendKeyPress(id);
            }
        }
        held.clear();
        held.addAll(heldNow);
    }

    @Nullable
    private static KeyMapping binding(Minecraft minecraft, String name) {
        for (KeyMapping binding : minecraft.options.keyMappings) {
            if (binding.getName().equals(name)) {
                return binding;
            }
        }
        return null;
    }
}
