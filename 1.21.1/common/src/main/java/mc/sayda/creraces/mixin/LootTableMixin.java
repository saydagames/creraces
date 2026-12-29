package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.LootTableRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Consumer;

// creraces:loot_table (see LootTableRules)
@Mixin(LootTable.class)
public abstract class LootTableMixin {
    // Used as the table's id, which vanilla doesn't store
    @Shadow
    @Final
    private Optional<ResourceLocation> randomSequence;

    @Inject(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$replaceTable(LootContext context, Consumer<ItemStack> output, CallbackInfo ci) {
        if (randomSequence.isEmpty()) {
            return;
        }
        ResourceLocation replacement = LootTableRules.replacement(context, randomSequence.get());
        if (replacement == null) {
            return;
        }
        LootTable table = context.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, replacement));
        LootTableRules.rollInstead(() -> table.getRandomItemsRaw(context, output));
        ci.cancel();
    }
}
