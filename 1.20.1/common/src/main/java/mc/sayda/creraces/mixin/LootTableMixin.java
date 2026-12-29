package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.LootTableRules;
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

import java.util.function.Consumer;

// creraces:loot_table (see LootTableRules)
@Mixin(LootTable.class)
public abstract class LootTableMixin {
    // Used as the table's id, which vanilla doesn't store
    @Shadow
    @Final
    ResourceLocation randomSequence;

    @Inject(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$replaceTable(LootContext context, Consumer<ItemStack> output, CallbackInfo ci) {
        if (randomSequence == null) {
            return;
        }
        ResourceLocation replacement = LootTableRules.replacement(context, randomSequence);
        if (replacement == null) {
            return;
        }
        LootTable table = context.getResolver().getLootTable(replacement);
        LootTableRules.rollInstead(() -> table.getRandomItemsRaw(context, output));
        ci.cancel();
    }
}
