package net.morthen.resourceconfigapi.client.ui.widget;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.morthen.resourceconfigapi.client.ui.Themes;

import java.util.function.Predicate;

/**
 * Vanilla edit box with the control background of the theme instead of the sprite.
 * {@link #setError(boolean)} marks the input as invalid with a red border and text,
 * {@link #setFilter(Predicate)} rejects input that doesn't match.
 */
public class ThemedEditBox extends EditBox {
    private boolean error;
    // only used after setTextColor was called, otherwise the text has the color of the current theme
    private int textColor;
    private boolean customTextColor;
    private Predicate<String> filter = _ -> true;

    public ThemedEditBox(Font font, int width, int height, Component narration) {
        super(font, width, height, narration);
    }

    /** Typed or pasted text is rejected if the resulting value doesn't match the filter. */
    public void setFilter(Predicate<String> filter) {
        this.filter = filter;
    }

    @Override
    public void insertText(String input) {
        String old = this.getValue();
        int cursor = this.getCursorPosition();
        super.insertText(input);

        if (!this.filter.test(this.getValue())) {
            this.setValue(old);
            this.setCursorPosition(cursor);
        }
    }

    public void setError(boolean error) {
        this.error = error;
        super.setTextColor(this.currentTextColor());
    }

    /** Read from the theme on every use, so the box follows a theme that is switched while it is shown. */
    private int currentTextColor() {
        // vanilla only grays out the text of non editable boxes, disabled ones should look the same
        if (!this.isActive()) return Themes.get().textDisabled;
        if (this.error) return Themes.get().invalid;
        return this.customTextColor ? this.textColor : Themes.get().text;
    }

    public boolean hasError() {
        return this.error;
    }

    @Override
    public void setTextColor(int textColor) {
        this.textColor = textColor;
        this.customTextColor = true;
        super.setTextColor(this.currentTextColor());
    }

    // The vanilla sprite is only drawn while isBordered() returns true, the text position still uses
    // the bordered padding, because it reads the field directly. So the inner width has to match it.
    @Override
    public boolean isBordered() {
        return false;
    }

    @Override
    public int getInnerWidth() {
        return this.width - 8;
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        if (this.isVisible()) {
            Themes.get().control(graphics, this.getX(), this.getY(), this.getRight(), this.getBottom(),
                    this.isHovered(), this.isFocused(), this.isActive(), this.error ? Themes.get().invalid : 0);
        }

        super.setTextColor(this.currentTextColor());
        super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
    }
}
