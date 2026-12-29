package mc.sayda.creraces.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Draws ability icons. An icon is an item id such as {@code "minecraft:feather"}, or a texture path
 * containing {@code "textures/"} or ending in {@code ".png"}.
 */
public final class AbilityIconRenderer {

    private AbilityIconRenderer() {
    }

    public static void render(GuiGraphicsExtractor graphics, Identifier icon, int x, int y, int size) {
        render(graphics, icon, x, y, size, 0xFFFFFF);
    }

    /**
     * Like {@link #render(GuiGraphicsExtractor, Identifier, int, int, int)} with a tint. Items
     * can't be tinted in the GUI and keep their colours.
     *
     * @param color 0xRRGGBB, alpha is ignored
     */
    public static void render(GuiGraphicsExtractor graphics, Identifier icon, int x, int y, int size, int color) {
        if (icon == null)
            return;

        if (isTexturePath(icon)) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, icon, x, y, 0, 0, size, size, size, size, ARGB.opaque(color));
        } else {
            // Items always draw at 16x16, so scale the pose
            Item item = BuiltInRegistries.ITEM.getValue(icon);
            if (item == Items.AIR) {
                item = Items.BARRIER;
            }
            float scale = size / 16f;
            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(x, y);
            pose.scale(scale, scale);
            graphics.item(new ItemStack(item), 0, 0);
            pose.popMatrix();
        }
    }

    public static boolean isTexturePath(Identifier icon) {
        String path = icon.getPath();
        return path.contains("textures/") || path.endsWith(".png");
    }

    /** Draws the shade and the seconds left over an icon on cooldown. */
    public static void renderCooldown(GuiGraphicsExtractor graphics, int x, int y, int size, int remaining, int full) {
        if (remaining <= 0)
            return;
        float left = full > 0 ? Math.min(1f, (float) remaining / full) : 1f;
        graphics.fill(x, y + (int) (size * (1 - left)), x + size, y + size, 0x80000000);
        graphics.centeredText(Minecraft.getInstance().font, String.valueOf(Math.max(1, remaining / 20)),
                x + size / 2, y + size / 2 - 4, 0xFFFFFFFF);
    }

    /** The upgrade level, 1 to 5. */
    public static void renderLevel(GuiGraphicsExtractor graphics, int level, int x, int y, int size) {
        if (level < 1 || level > 5)
            return;
        Identifier overlay = Identifier.fromNamespaceAndPath("creraces", "textures/item/upgrade_" + level + ".png");
        graphics.blit(RenderPipelines.GUI_TEXTURED, overlay, x, y, 0, 0, size, size, size, size);
    }
}
