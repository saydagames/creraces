package mc.sayda.creraces.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import javax.annotation.Nonnull;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Removes wikitext like [[Page|Title]], {{Template|Option}} and '''bold''' from fetched docs. */
public class WikitextUtil {
    private static final Pattern LINK_TITLED = Pattern.compile("\\[\\[[^|]+\\|([^\\]]+)\\]\\]");
    private static final Pattern LINK_SIMPLE = Pattern.compile("\\[\\[([^\\]]+)\\]\\]");
    /** {{Name|...}} without another template inside, options are in group 1. */
    private static final Pattern TEMPLATE = Pattern.compile("\\{\\{[^{}|]+\\|([^{}]*)\\}\\}");
    private static final Pattern NAMED_OPTION = Pattern.compile("^[\\w\\s-]+=");
    private static final Pattern WIKI_BOLD = Pattern.compile("'''");
    private static final Pattern WIKI_ITALIC = Pattern.compile("''");
    private static final Pattern WIKI_LIST = Pattern.compile("(?m)^[\\t ]*\\*[\\t ]+");
    private static final Pattern HTML_BOLD = Pattern.compile("<(b|strong)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_BOLD_END = Pattern.compile("</(b|strong)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_ITALIC = Pattern.compile("<(i|em)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_ITALIC_END = Pattern.compile("</(i|em)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_BR = Pattern.compile("<br\\s*/?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_SPAN_COLOR = Pattern.compile("<span style=\"color:#([0-9a-fA-F]{6})\">",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_SPAN_END = Pattern.compile("</span>", Pattern.CASE_INSENSITIVE);
    private static final Pattern FILE_OR_CATEGORY = Pattern.compile("\\[\\[(File|Category):[^\\]]+\\]\\]",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern REMAINING_HTML = Pattern.compile("<[^>]+>");

    public static String clean(String wikitext) {
        // Removes File and Category links, [[Page|Title]] becomes Title and [[Page]] becomes Page
        String cleaned = FILE_OR_CATEGORY.matcher(wikitext).replaceAll("");
        cleaned = LINK_TITLED.matcher(cleaned).replaceAll("$1");
        cleaned = LINK_SIMPLE.matcher(cleaned).replaceAll("$1");
        cleaned = renderTemplates(cleaned);

        // * becomes an indented grey bullet
        cleaned = WIKI_LIST.matcher(cleaned).replaceAll("  \u00A77\u2022 \u00A7r ");

        // Bold first, since ''' contains ''
        cleaned = pairUp(cleaned, WIKI_BOLD, "\u00A7l");
        cleaned = pairUp(cleaned, WIKI_ITALIC, "\u00A7o");
        cleaned = HTML_BOLD.matcher(cleaned).replaceAll("\u00A7l");
        cleaned = HTML_BOLD_END.matcher(cleaned).replaceAll("\u00A7r");
        cleaned = HTML_ITALIC.matcher(cleaned).replaceAll("\u00A7o");
        cleaned = HTML_ITALIC_END.matcher(cleaned).replaceAll("\u00A7r");
        cleaned = HTML_BR.matcher(cleaned).replaceAll("\n");

        Matcher colorMatcher = HTML_SPAN_COLOR.matcher(cleaned);
        StringBuilder sb = new StringBuilder();
        int lastEnd = 0;
        while (colorMatcher.find()) {
            sb.append(cleaned, lastEnd, colorMatcher.start());
            String hex = colorMatcher.group(1).toLowerCase(Locale.ROOT);
            // Hex colours are \u00A7x and then \u00A7 before each digit
            sb.append("\u00A7x");
            for (char c : hex.toCharArray()) {
                sb.append("\u00A7").append(c);
            }
            lastEnd = colorMatcher.end();
        }
        sb.append(cleaned.substring(lastEnd));
        cleaned = sb.toString();

        cleaned = HTML_SPAN_END.matcher(cleaned).replaceAll("\u00A7r");
        cleaned = REMAINING_HTML.matcher(cleaned).replaceAll("");

        return cleaned.trim();
    }

    /**
     * Bold and italic have the same mark for start and end, so they alternate in each line. Closes
     * open ones at the end of the line, like the wiki.
     */
    private static String pairUp(String text, Pattern mark, String on) {
        StringBuilder out = new StringBuilder();
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            Matcher marks = mark.matcher(lines[i]);
            boolean open = false;
            while (marks.find()) {
                open = !open;
                marks.appendReplacement(out, open ? on : "\u00A7r");
            }
            marks.appendTail(out);
            if (open) {
                out.append("\u00A7r");
            }
            if (i < lines.length - 1) {
                out.append('\n');
            }
        }
        return out.toString();
    }

    /**
     * Replaces {{Template|...}} with its last unnamed option, {{Effect|Boiling}} becomes Boiling.
     * Keeps templates that only have named ones.
     */
    private static String renderTemplates(String text) {
        // Starts with the innermost ones
        String previous;
        do {
            previous = text;
            text = TEMPLATE.matcher(text).replaceAll(template -> Matcher.quoteReplacement(lastUnnamedOption(template)));
        } while (!text.equals(previous));
        return text;
    }

    private static String lastUnnamedOption(MatchResult template) {
        String[] options = template.group(1).split("\\|");
        for (int i = options.length - 1; i >= 0; i--) {
            String option = options[i].trim();
            if (!option.isEmpty() && !NAMED_OPTION.matcher(option).find()) {
                return option;
            }
        }
        return template.group();
    }

    /** Converts text with \u00A7 codes to a Component. */
    @Nonnull
    public static Component toComponent(String text) {
        if (text.isEmpty())
            return Component.empty();

        MutableComponent root = Component.literal("");
        Style currentStyle = Style.EMPTY;
        StringBuilder currentText = new StringBuilder();

        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\u00A7' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(i + 1));

                if (code == 'x' && i + 13 < text.length()) {
                    boolean isHex = true;
                    StringBuilder hex = new StringBuilder();
                    for (int j = 0; j < 6; j++) {
                        if (text.charAt(i + 2 + j * 2) == '\u00A7') {
                            hex.append(text.charAt(i + 3 + j * 2));
                        } else {
                            isHex = false;
                            break;
                        }
                    }
                    if (isHex) {
                        try {
                            int colorValue = Integer.parseInt(hex.toString(), 16);
                            flushBufferedText(root, currentText, currentStyle);
                            currentStyle = currentStyle.withColor(colorValue);
                            i += 14;
                            continue;
                        } catch (NumberFormatException ignored) {
                            // Not a hex colour, keep it as text
                        }
                    }
                }

                flushBufferedText(root, currentText, currentStyle);

                switch (code) {
                    case '0' -> currentStyle = currentStyle.withColor(0x000000);
                    case '1' -> currentStyle = currentStyle.withColor(0x0000AA);
                    case '2' -> currentStyle = currentStyle.withColor(0x00AA00);
                    case '3' -> currentStyle = currentStyle.withColor(0x00AAAA);
                    case '4' -> currentStyle = currentStyle.withColor(0xAA0000);
                    case '5' -> currentStyle = currentStyle.withColor(0xAA00AA);
                    case '6' -> currentStyle = currentStyle.withColor(0xFFAA00);
                    case '7' -> currentStyle = currentStyle.withColor(0xAAAAAA);
                    case '8' -> currentStyle = currentStyle.withColor(0x555555);
                    case '9' -> currentStyle = currentStyle.withColor(0x5555FF);
                    case 'a' -> currentStyle = currentStyle.withColor(0x55FF55);
                    case 'b' -> currentStyle = currentStyle.withColor(0x55FFFF);
                    case 'c' -> currentStyle = currentStyle.withColor(0xFF5555);
                    case 'd' -> currentStyle = currentStyle.withColor(0xFF55FF);
                    case 'e' -> currentStyle = currentStyle.withColor(0xFFFF55);
                    case 'f' -> currentStyle = currentStyle.withColor(0xFFFFFF);
                    case 'l' -> currentStyle = currentStyle.withBold(true);
                    case 'm' -> currentStyle = currentStyle.withStrikethrough(true);
                    case 'n' -> currentStyle = currentStyle.withUnderlined(true);
                    case 'o' -> currentStyle = currentStyle.withItalic(true);
                    case 'k' -> currentStyle = currentStyle.withObfuscated(true);
                    case 'r' -> currentStyle = Style.EMPTY;
                    default -> currentText.append(c).append(text.charAt(i + 1)); // unknown codes stay as text
                }
                i += 2;
            } else {
                currentText.append(c);
                i++;
            }
        }

        flushBufferedText(root, currentText, currentStyle);

        return root;
    }

    private static void flushBufferedText(MutableComponent root, StringBuilder buffer,
            Style style) {
        if (buffer.length() > 0) {
            root.append(Component.literal(buffer.toString()).withStyle(style));
            buffer.setLength(0);
        }
    }
}
