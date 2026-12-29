package mc.sayda.creraces.commands;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.spellcraft.SpellBook;
import mc.sayda.creraces.spellcraft.SpellCaster;
import mc.sayda.creraces.spellcraft.SpellPool;
import mc.sayda.creraces.spellcraft.Spellcasting;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

/**
 * /creraces spell, for listing and forgetting spells and spending points. Operators can also learn
 * and cast any spell and change levels.
 */
@SuppressWarnings("null")
final class SpellCommands {
    private SpellCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> spell() {
        return Commands.literal("spell")
                .then(Commands.literal("list")
                        .executes(ctx -> list(ctx.getSource())))
                .then(Commands.literal("forget")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> forget(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("spend")
                        .then(Commands.argument("pool", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    for (SpellPool pool : SpellPool.values()) {
                                        builder.suggest(pool.key());
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> spend(ctx.getSource(), StringArgumentType.getString(ctx, "pool")))))
                .then(Commands.literal("learn")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("spell", ResourceLocationArgument.id())
                                .executes(ctx -> learnPremade(ctx.getSource(),
                                        ResourceLocationArgument.getId(ctx, "spell")))))
                .then(Commands.literal("learnjson")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("json", StringArgumentType.greedyString())
                                .executes(ctx -> learnJson(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "json")))))
                .then(Commands.literal("cast")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> cast(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("level")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("level", IntegerArgumentType.integer(1))
                                .executes(ctx -> setLevel(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "level")))));
    }

    private static int list(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        SpellBook book = Spellcasting.book(player);
        source.sendSuccess(() -> Component.translatable("cmd.creraces.spell_list", book.level(), book.unspentPoints(),
                book.spells().size()), false);
        for (SpellBook.Entry entry : book.spells()) {
            source.sendSuccess(() -> Component.literal(" - " + entry.name())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
        return book.spells().size();
    }

    private static int forget(CommandSourceStack source, String name) {
        ServerPlayer player = source.getPlayer();
        SpellBook.Entry entry = player != null ? byName(player, name) : null;
        if (entry == null) {
            source.sendFailure(Component.translatable("cmd.creraces.spell_unknown", name));
            return 0;
        }
        Spellcasting.forget(player, entry.id());
        source.sendSuccess(() -> Component.translatable("cmd.creraces.spell_forgotten", entry.name()), false);
        return 1;
    }

    private static int spend(CommandSourceStack source, String poolName) {
        ServerPlayer player = source.getPlayer();
        SpellPool pool = SpellPool.byKey(poolName);
        if (player == null || pool == null || !Spellcasting.spendPoint(Spellcasting.book(player), pool)) {
            source.sendFailure(Component.translatable("cmd.creraces.spell_cannot_spend"));
            return 0;
        }
        BoundaryHandler.resyncVariables(player, player);
        source.sendSuccess(() -> Component.translatable("cmd.creraces.spell_point_spent",
                Component.translatable("spellcraft.creraces.pool." + pool.key())), false);
        return 1;
    }

    private static int learnPremade(CommandSourceStack source, ResourceLocation id) {
        JsonObject json = SpellcraftingData.current().premadeSpell(id);
        if (json == null) {
            source.sendFailure(Component.translatable("cmd.creraces.spell_no_premade", id.toString()));
            return 0;
        }
        ServerPlayer player = source.getPlayer();
        return player != null && Spellcasting.learn(player, json) ? 1 : 0;
    }

    private static int learnJson(CommandSourceStack source, String text) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        try {
            return Spellcasting.learn(player, JsonParser.parseString(text).getAsJsonObject()) ? 1 : 0;
        } catch (JsonParseException | IllegalStateException e) {
            source.sendFailure(Component.translatable("msg.creraces.spell_unreadable"));
            return 0;
        }
    }

    private static int cast(CommandSourceStack source, String name) {
        ServerPlayer player = source.getPlayer();
        SpellBook.Entry entry = player != null ? byName(player, name) : null;
        if (entry == null) {
            source.sendFailure(Component.translatable("cmd.creraces.spell_unknown", name));
            return 0;
        }
        return SpellCaster.cast(player, entry, null) ? 1 : 0;
    }

    private static int setLevel(CommandSourceStack source, int level) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        SpellBook book = Spellcasting.book(player);
        // Keep the unspent points in line with the level
        book.setUnspentPoints(Math.max(0, book.unspentPoints() + level - book.level()));
        book.setLevel(level);
        book.setXp(0);
        BoundaryHandler.resyncVariables(player, player);
        source.sendSuccess(() -> Component.translatable("cmd.creraces.spell_level_set", level), true);
        return 1;
    }

    @Nullable
    private static SpellBook.Entry byName(ServerPlayer player, String name) {
        for (SpellBook.Entry entry : Spellcasting.book(player).spells()) {
            if (entry.name().equalsIgnoreCase(name.strip())) {
                return entry;
            }
        }
        return null;
    }
}
