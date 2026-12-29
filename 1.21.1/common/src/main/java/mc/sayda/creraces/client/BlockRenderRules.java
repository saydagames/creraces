package mc.sayda.creraces.client;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.BlockRenderTrait;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The blocks swapped by the player's creraces:block_render traits. Read from the chunk builder threads. */
public final class BlockRenderRules {
    private record Swap(Set<Block> blocks, List<TagKey<Block>> tags, BlockState renderAs) {
        boolean matches(BlockState state) {
            if (blocks.contains(state.getBlock())) {
                return true;
            }
            for (TagKey<Block> tag : tags) {
                if (state.is(tag)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static volatile List<Swap> swaps = List.of();

    private BlockRenderRules() {
    }

    public static void tick(Minecraft minecraft) {
        List<Swap> now = new ArrayList<>();
        if (minecraft.player != null) {
            for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(minecraft.player)) {
                if (trait instanceof BlockRenderTrait render) {
                    now.add(swapOf(render));
                }
            }
        }
        if (!now.equals(swaps)) {
            swaps = List.copyOf(now);
            if (minecraft.level != null) {
                minecraft.levelRenderer.allChanged();
            }
        }
    }

    /** What the player sees instead of {@code state}. */
    public static BlockState shown(BlockState state) {
        for (Swap swap : swaps) {
            if (swap.matches(state)) {
                return swap.renderAs();
            }
        }
        return state;
    }

    public static boolean active() {
        return !swaps.isEmpty();
    }

    private static Swap swapOf(BlockRenderTrait trait) {
        Set<Block> blocks = new HashSet<>();
        List<TagKey<Block>> tags = new ArrayList<>();
        for (String entry : trait.blocks()) {
            ResourceLocation id = ResourceLocation.tryParse(entry.startsWith("#") ? entry.substring(1) : entry);
            if (id == null) {
                continue;
            }
            if (entry.startsWith("#")) {
                tags.add(TagKey.create(Registries.BLOCK, id));
            } else {
                BuiltInRegistries.BLOCK.getOptional(id).ifPresent(blocks::add);
            }
        }
        return new Swap(blocks, tags, trait.renderAs());
    }
}
