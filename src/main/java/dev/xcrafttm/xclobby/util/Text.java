package dev.xcrafttm.xclobby.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

public final class Text {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private Text() {
    }

    public static Component parse(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        return MINI_MESSAGE.deserialize(input);
    }

    public static Component parseItem(String input) {
        return parse(input).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static Component format(String template, Map<String, String> placeholders) {
        Component component = parse(template);
        return applyPlaceholders(component, placeholders);
    }

    public static Component formatItem(String template, Map<String, String> placeholders) {
        return format(template, placeholders).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static List<Component> formatLore(List<String> lines, Map<String, String> placeholders) {
        List<Component> result = new ArrayList<>();
        if (lines == null) {
            return result;
        }
        for (String line : lines) {
            result.add(formatItem(line, placeholders));
        }
        return result;
    }

    private static Component applyPlaceholders(Component base, Map<String, String> placeholders) {
        if (placeholders == null || placeholders.isEmpty()) {
            return base;
        }
        Component current = base;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String value = entry.getValue() != null ? entry.getValue() : "";
            current = current.replaceText(
                TextReplacementConfig.builder()
                    .matchLiteral("{" + entry.getKey() + "}")
                    .replacement(Component.text(value))
                    .build()
            );
        }
        return current;
    }
}
