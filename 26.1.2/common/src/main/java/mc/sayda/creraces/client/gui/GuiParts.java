package mc.sayda.creraces.client.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import mc.sayda.creraces.CreRaces;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Draws the GUI parts in assets/creraces/textures/gui/parts/. Each is a nine-slice, tiled or
 * stretched, with its border width in parts.json, so resource packs can change them.
 * <pre>{ "panel": { "border": 4 }, "bar_fill": { "border": 1, "fill": "stretch" } }</pre>
 */
public final class GuiParts {
    public static final String PANEL = "panel";
    public static final String INSET = "inset";
    public static final String SLOT = "slot";
    public static final String SLOT_LOCKED = "slot_locked";
    public static final String BUTTON = "button";
    public static final String BUTTON_HOVER = "button_hover";
    public static final String BUTTON_DISABLED = "button_disabled";
    public static final String TAB = "tab";
    public static final String TAB_SELECTED = "tab_selected";
    public static final String TAB_SELECTED_FIRST = "tab_selected_first";
    public static final String FIELD = "field";
    public static final String FIELD_FOCUSED = "field_focused";
    public static final String SCROLLBAR = "scrollbar";
    public static final String SCROLL_THUMB = "scroll_thumb";
    public static final String BAR = "bar";
    public static final String BAR_FILL = "bar_fill";
    public static final String PROGRESS = "progress";
    public static final String PROGRESS_LIT = "progress_lit";
    public static final String DIVIDER = "divider";
    public static final String DIVIDER_VERTICAL = "divider_vertical";

    private static final String FOLDER = "textures/gui/parts/";
    // Drawn if a texture is missing
    private static final int MISSING_COLOR = 0xFF8B8B8B;

    private static Map<String, Part> parts = Map.of();

    private GuiParts() {
    }

    private record Part(Identifier texture, int width, int height, int border, boolean stretch) {
    }

    /** Draws a part in the box at (x, y). */
    public static void draw(GuiGraphicsExtractor graphics, String name, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        Part part = parts.get(name);
        if (part == null) {
            graphics.fill(x, y, x + width, y + height, MISSING_COLOR);
            return;
        }
        // Cut both borders evenly if the box is too small
        int bx = Math.min(part.border(), width / 2);
        int by = Math.min(part.border(), height / 2);
        int b = part.border();
        int middleU = part.width() - 2 * b;
        int middleV = part.height() - 2 * b;
        int rightU = part.width() - bx;
        int bottomV = part.height() - by;
        int right = x + width - bx;
        int bottom = y + height - by;
        int innerWidth = width - 2 * bx;
        int innerHeight = height - 2 * by;

        piece(graphics, part, x, y, bx, by, 0, 0, bx, by);
        piece(graphics, part, right, y, bx, by, rightU, 0, bx, by);
        piece(graphics, part, x, bottom, bx, by, 0, bottomV, bx, by);
        piece(graphics, part, right, bottom, bx, by, rightU, bottomV, bx, by);
        piece(graphics, part, x + bx, y, innerWidth, by, b, 0, middleU, by);
        piece(graphics, part, x + bx, bottom, innerWidth, by, b, bottomV, middleU, by);
        piece(graphics, part, x, y + by, bx, innerHeight, 0, b, bx, middleV);
        piece(graphics, part, right, y + by, bx, innerHeight, rightU, b, bx, middleV);
        piece(graphics, part, x + bx, y + by, innerWidth, innerHeight, b, b, middleU, middleV);
    }

    /** Slot background for an item at (slotX, slotY). */
    public static void slot(GuiGraphicsExtractor graphics, int slotX, int slotY, boolean locked) {
        draw(graphics, locked ? SLOT_LOCKED : SLOT, slotX - 1, slotY - 1, 18, 18);
    }

    /** {@code progress} goes from 0 to 1. */
    public static void bar(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float progress) {
        draw(graphics, BAR, x, y, width, height);
        int filled = Math.round((width - 2) * Math.max(0, Math.min(1, progress)));
        draw(graphics, BAR_FILL, x + 1, y + 1, filled, height - 2);
    }

    /** A furnace-like arrow. {@code progress} goes from 0 to 1. */
    public static void progress(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float progress) {
        draw(graphics, PROGRESS, x, y, width, height);
        Part lit = parts.get(PROGRESS_LIT);
        int litWidth = Math.round(width * Math.max(0, Math.min(1, progress)));
        if (lit == null || litWidth <= 0) {
            return;
        }
        // Scaled to the texture, which may be larger in resource packs
        int litU = Math.round(lit.width() * (float) litWidth / width);
        graphics.blit(RenderPipelines.GUI_TEXTURED, lit.texture(), x, y, 0, 0, litWidth, height, litU, lit.height(),
                lit.width(), lit.height());
    }

    /** One piece: texture area (u, v, uWidth, vHeight), drawn in the box on screen. */
    private static void piece(GuiGraphicsExtractor graphics, Part part, int x, int y, int width, int height,
            int u, int v, int uWidth, int vHeight) {
        if (width <= 0 || height <= 0 || uWidth <= 0 || vHeight <= 0) {
            return;
        }
        if (part.stretch()) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, part.texture(), x, y, u, v, width, height, uWidth, vHeight,
                    part.width(), part.height());
            return;
        }
        for (int dy = 0; dy < height; dy += vHeight) {
            int h = Math.min(vHeight, height - dy);
            for (int dx = 0; dx < width; dx += uWidth) {
                int w = Math.min(uWidth, width - dx);
                graphics.blit(RenderPipelines.GUI_TEXTURED, part.texture(), x + dx, y + dy, u, v, w, h, part.width(),
                        part.height());
            }
        }
    }

    /** Reads parts.json from every resource pack. Later packs override single parts. */
    public static final class Loader extends SimplePreparableReloadListener<Map<String, Part>> {
        @Override
        @Nonnull
        protected Map<String, Part> prepare(@Nonnull ResourceManager resources, @Nonnull ProfilerFiller profiler) {
            JsonObject settings = new JsonObject();
            for (Resource resource : resources.getResourceStack(CreRaces.id(FOLDER + "parts.json"))) {
                try (Reader reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                    JsonParser.parseReader(reader).getAsJsonObject().entrySet()
                            .forEach(entry -> settings.add(entry.getKey(), entry.getValue()));
                } catch (IOException | RuntimeException e) {
                    CreRaces.LOGGER.warn("Skipping GUI parts file from {}: {}", resource.sourcePackId(),
                            e.getMessage());
                }
            }
            Map<String, Part> loaded = new HashMap<>();
            for (Map.Entry<String, JsonElement> entry : settings.entrySet()) {
                Identifier texture = CreRaces.id(FOLDER + entry.getKey() + ".png");
                Optional<Resource> image = resources.getResource(texture);
                int[] size = image.map(GuiParts::imageSize).orElse(null);
                if (size == null) {
                    CreRaces.LOGGER.warn("GUI part '{}' has no readable texture at {}", entry.getKey(), texture);
                    continue;
                }
                JsonObject json = entry.getValue().getAsJsonObject();
                int border = json.has("border") ? json.get("border").getAsInt() : 0;
                boolean stretch = json.has("fill") && "stretch".equals(json.get("fill").getAsString());
                loaded.put(entry.getKey(), new Part(texture, size[0], size[1], Math.max(0, border), stretch));
            }
            return loaded;
        }

        @Override
        protected void apply(@Nonnull Map<String, Part> loaded, @Nonnull ResourceManager resources,
                @Nonnull ProfilerFiller profiler) {
            parts = Map.copyOf(loaded);
        }
    }

    /** Read from the PNG header. */
    @Nullable
    private static int[] imageSize(Resource resource) {
        try (InputStream in = resource.open()) {
            byte[] header = in.readNBytes(24);
            if (header.length < 24 || header[1] != 'P' || header[2] != 'N' || header[3] != 'G') {
                return null;
            }
            return new int[] { readInt(header, 16), readInt(header, 20) };
        } catch (IOException e) {
            return null;
        }
    }

    private static int readInt(byte[] bytes, int at) {
        return (bytes[at] & 0xFF) << 24 | (bytes[at + 1] & 0xFF) << 16 | (bytes[at + 2] & 0xFF) << 8 | bytes[at
                + 3] & 0xFF;
    }
}
