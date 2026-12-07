package net.morthen.resourceconfigapi.client.screen.entry;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.morthen.resourceconfigapi.api.ConfigOption;
import net.morthen.resourceconfigapi.api.Range;
import net.morthen.resourceconfigapi.client.ui.Theme;
import net.morthen.resourceconfigapi.client.ui.widget.ThemedEditBox;

import java.math.BigDecimal;
import java.util.function.Function;

/**
 * Edit box entry for strings and numbers, the text is converted with the parser. Numbers of an option
 * with a range have to be inside of it, the range is shown as tooltip of the edit box.
 */
public class TextValueEntry<T> extends ValueListEntry<T> {
    private final ThemedEditBox editBox;
    private final Function<String, T> parser;
    private final Range range;
    private final Component rangeText;

    /**
     * @param parser converts the text into the option type, throws a {@link RuntimeException} for invalid input
     * @param numeric true to only accept input that is a valid number or the start of one
     */
    public TextValueEntry(ConfigOption<?> option, Function<String, T> parser, int width, boolean numeric) {
        super(option);
        this.parser = parser;
        this.range = numeric ? option.range().orElse(null) : null;
        this.rangeText = this.range == null ? null
                : Component.translatable("config.resourceconfigapi.screen.range", formatBound(this.range.min()), formatBound(this.range.max()));

        this.editBox = new ThemedEditBox(this.font, width, 18, Component.empty());
        this.editBox.setMaxLength(numeric ? 32 : 999);
        // the range isn't part of the filter, a number outside of it can be the start of a valid one
        if (numeric) this.editBox.setFilter(text -> text.isEmpty() || text.equals("-") || this.parse(text) != null);
        this.editBox.setResponder(_ -> this.editBox.setError(!this.isValid()));
        this.editBox.setValue(String.valueOf(this.option.get()));
        this.addChild(this.editBox);
    }

    /** Whole numbers without decimals, 1000 instead of 1000.0. A range can be open to one side. */
    private static String formatBound(double bound) {
        if (Double.isInfinite(bound)) return bound > 0 ? "\u221E" : "-\u221E";
        return BigDecimal.valueOf(bound).stripTrailingZeros().toPlainString();
    }

    /** @return the value of the text, or null if it can't be parsed */
    private T parse(String text) {
        try {
            return this.parser.apply(text);
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    protected void updateTooltips(Theme theme) {
        super.updateTooltips(theme);
        this.editBox.setTooltip(this.rangeText == null ? null : theme.tooltip(this.rangeText));
    }

    @Override
    public boolean isValid() {
        return this.getWidgetValue() != null;
    }

    @Override
    protected AbstractWidget getControl() {
        return this.editBox;
    }

    /** @return the value of the text, or null if it can't be parsed or is outside of the range */
    @Override
    protected T getWidgetValue() {
        T value = this.parse(this.editBox.getValue());
        if (this.range != null && value instanceof Number number && !this.range.contains(number.doubleValue())) return null;
        return value;
    }

    @Override
    protected void setWidgetValue(T value) {
        this.editBox.setValue(String.valueOf(value));
    }
}
