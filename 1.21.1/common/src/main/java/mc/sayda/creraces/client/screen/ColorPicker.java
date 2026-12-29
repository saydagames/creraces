package mc.sayda.creraces.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import java.util.function.Consumer;

/** A colour picker shown on top of a screen, which forwards its mouse events. Picks are passed on as "#RRGGBB". */
public class ColorPicker {
    private static final int SQUARE = 96;
    private static final int STRIP_WIDTH = 10;
    private static final int GAP = 4;
    private static final int PADDING = 4;
    private static final int TEXT_HEIGHT = 10;
    /** Mth.hsvToRgb needs a hue below 1. */
    private static final float MAX_HUE = 0.9999F;
    public static final int WIDTH = PADDING + SQUARE + GAP + STRIP_WIDTH + PADDING;
    public static final int HEIGHT = PADDING + SQUARE + GAP + TEXT_HEIGHT + PADDING;

    private enum Drag { NONE, SQUARE, STRIP }

    private final int x;
    private final int y;
    private final Consumer<String> onPick;
    private float hue;
    private float saturation;
    private float brightness;
    private Drag drag = Drag.NONE;

    public ColorPicker(int x, int y, int startColor, Consumer<String> onPick) {
        this.x = x;
        this.y = y;
        this.onPick = onPick;
        float[] hsv = toHsv(startColor);
        this.hue = hsv[0];
        this.saturation = hsv[1];
        this.brightness = hsv[2];
    }

    /** Returns whether the click was on the picker. */
    public boolean mouseClicked(double mouseX, double mouseY) {
        if (!inside(mouseX, mouseY, x, y, WIDTH, HEIGHT)) {
            return false;
        }
        if (inside(mouseX, mouseY, squareX(), squareY(), SQUARE, SQUARE)) {
            drag = Drag.SQUARE;
        } else if (inside(mouseX, mouseY, stripX(), squareY(), STRIP_WIDTH, SQUARE)) {
            drag = Drag.STRIP;
        }
        mouseDragged(mouseX, mouseY);
        return true;
    }

    public boolean mouseDragged(double mouseX, double mouseY) {
        switch (drag) {
            case SQUARE -> {
                saturation = fraction(mouseX, squareX());
                brightness = 1 - fraction(mouseY, squareY());
            }
            case STRIP -> hue = Math.min(fraction(mouseY, squareY()), MAX_HUE);
            default -> {
                return false;
            }
        }
        onPick.accept(toHex(color()));
        return true;
    }

    public void mouseReleased() {
        drag = Drag.NONE;
    }

    public void render(GuiGraphics graphics, Font font) {
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, 0xFFA0A0A0);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xF0101010);

        int sx = squareX();
        int sy = squareY();
        // One column at a time, from full brightness to black
        for (int i = 0; i < SQUARE; i++) {
            int top = 0xFF000000 | Mth.hsvToRgb(hue, i / (float) (SQUARE - 1), 1.0F);
            graphics.fillGradient(sx + i, sy, sx + i + 1, sy + SQUARE, top, 0xFF000000);
        }
        int stripX = stripX();
        for (int j = 0; j < SQUARE; j++) {
            int color = 0xFF000000 | Mth.hsvToRgb(j / (float) SQUARE, 1.0F, 1.0F);
            graphics.fill(stripX, sy + j, stripX + STRIP_WIDTH, sy + j + 1, color);
        }

        int markerX = sx + Math.round(saturation * (SQUARE - 1));
        int markerY = sy + Math.round((1 - brightness) * (SQUARE - 1));
        graphics.renderOutline(markerX - 2, markerY - 2, 5, 5, brightness > 0.5F ? 0xFF000000 : 0xFFFFFFFF);
        int hueY = sy + Math.round(hue * (SQUARE - 1));
        graphics.renderOutline(stripX - 1, hueY - 1, STRIP_WIDTH + 2, 3, 0xFFFFFFFF);

        int textY = sy + SQUARE + GAP;
        graphics.fill(sx, textY, sx + TEXT_HEIGHT, textY + TEXT_HEIGHT, 0xFF000000 | color());
        graphics.drawString(font, toHex(color()), sx + TEXT_HEIGHT + 4, textY + 1, 0xFFFFFFFF);
    }

    private int color() {
        return Mth.hsvToRgb(hue, saturation, brightness);
    }

    private int squareX() {
        return x + PADDING;
    }

    private int squareY() {
        return y + PADDING;
    }

    private int stripX() {
        return squareX() + SQUARE + GAP;
    }

    private static boolean inside(double mouseX, double mouseY, int left, int top, int width, int height) {
        return mouseX >= left && mouseX < left + width && mouseY >= top && mouseY < top + height;
    }

    /** From 0 to 1. */
    private static float fraction(double mouse, int start) {
        return Mth.clamp((float) (mouse - start) / (SQUARE - 1), 0.0F, 1.0F);
    }

    public static String toHex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    /** Accepts "#RRGGBB" and "RRGGBB". */
    public static int parse(String hex, int fallback) {
        String digits = hex.startsWith("#") ? hex.substring(1) : hex;
        if (digits.isEmpty() || digits.length() > 6) {
            return fallback;
        }
        try {
            return Integer.parseInt(digits, 16);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Each from 0 to 1. */
    private static float[] toHsv(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float delta = max - Math.min(r, Math.min(g, b));
        float hue = 0;
        if (delta > 0) {
            if (max == r) {
                hue = (g - b) / delta;
            } else if (max == g) {
                hue = (b - r) / delta + 2;
            } else {
                hue = (r - g) / delta + 4;
            }
            hue /= 6;
            if (hue < 0) {
                hue += 1;
            }
        }
        return new float[] { hue, max == 0 ? 0 : delta / max, max };
    }
}
