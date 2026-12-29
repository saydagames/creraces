package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.recipe.SyncedRecipes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;
import java.util.function.Supplier;

/** S2C: the mod's own recipes, which vanilla doesn't send (see SyncedRecipes). */
public class SyncRecipesPacket {
    public static final Identifier ID = CreRaces.id("sync_recipes");
    private static final StreamCodec<RegistryFriendlyByteBuf, List<RecipeHolder<?>>> RECIPES_CODEC =
            RecipeHolder.STREAM_CODEC.apply(ByteBufCodecs.list());

    private final List<RecipeHolder<?>> recipes;

    public SyncRecipesPacket(List<RecipeHolder<?>> recipes) {
        this.recipes = recipes;
    }

    public SyncRecipesPacket(FriendlyByteBuf buf) {
        this.recipes = RECIPES_CODEC.decode((RegistryFriendlyByteBuf) buf);
    }

    public void encode(FriendlyByteBuf buf) {
        RECIPES_CODEC.encode((RegistryFriendlyByteBuf) buf, recipes);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> SyncedRecipes.receive(recipes));
    }
}
