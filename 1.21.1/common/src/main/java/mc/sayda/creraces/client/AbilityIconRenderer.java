package mc.sayda.creraces.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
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

    public static void render(GuiGraphics graphics, ResourceLocation icon, int x, int y, int size) {
        if (icon == null)
            return;

        if (isTexturePath(icon)) {
            graphics.blit(icon, x, y, 0, 0, size, size, size, size);
        } else {
            // Items always draw at 16x16, so scale the pose
            Item item = BuiltInRegistries.ITEM.get(icon);
            if (item == Items.AIR) {
                item = Items.BARRIER;
            }
            float scale = size / 16f;
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(x, y, 0);
            pose.scale(scale, scale, 1f);
            graphics.renderItem(new ItemStack(item), 0, 0);
            pose.popPose();
            // Item rendering turns blending off, which later textures need
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    /**
     * Like {@link #render(GuiGraphics, ResourceLocation, int, int, int)} with a tint.
     *
     * @param color 0xRRGGBB, alpha is ignored
     */
    public static void render(GuiGraphics graphics, ResourceLocation icon, int x, int y, int size, int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        RenderSystem.setShaderColor(r, g, b, 1f);
        render(graphics, icon, x, y, size);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    public static boolean isTexturePath(ResourceLocation icon) {
        String path = icon.getPath();
        return path.contains("textures/") || path.endsWith(".png");
    }

    /**
     * Draws the shade and the seconds left over an icon on cooldown. Raised, because items render
     * towards the screen.
     */
    public static void renderCooldown(GuiGraphics graphics, int x, int y, int size, int remaining, int full) {
        if (remaining <= 0)
            return;
        float left = full > 0 ? Math.min(1f, (float) remaining / full) : 1f;
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);
        graphics.fill(x, y + (int) (size * (1 - left)), x + size, y + size, 0x80000000);
        graphics.drawCenteredString(Minecraft.getInstance().font, String.valueOf(Math.max(1, remaining / 20)),
                x + size / 2, y + size / 2 - 4, 0xFFFFFF);
        pose.popPose();
    }

    /** The upgrade level, 1 to 5. */
    public static void renderLevel(GuiGraphics graphics, int level, int x, int y, int size) {
        if (level < 1 || level > 5)
            return;
        ResourceLocation overlay = ResourceLocation.fromNamespaceAndPath("creraces",
                "textures/item/upgrade_" + level + ".png");
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);
        graphics.blit(overlay, x, y, 0, 0, size, size, size, size);
        pose.popPose();
    }
}
