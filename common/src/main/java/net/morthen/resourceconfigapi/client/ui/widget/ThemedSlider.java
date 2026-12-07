package net.morthen.resourceconfigapi.client.ui.widget;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.morthen.resourceconfigapi.client.ui.Themes;

import java.math.BigDecimal;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

/**
 * Slider over a real value range with a track, a filled part left of the handle and a beveled knob.
 * <pre>
 * ThemedSlider slider = new ThemedSlider(100, 18, 0, 10, 0.5, value -> Component.literal(value + " blocks"));
 * slider.setRealValue(2.5);
 * slider.setResponder(value -> ...);
 * </pre>
 */
public class ThemedSlider extends AbstractSliderButton {
    private final double min;
    private final double max;
    private final double step;
    private final DoubleFunction<Component> formatter;
    private DoubleConsumer responder;

    // the value given to setRealValue, returned unchanged until the user moves the slider
    private double exactValue;
    private boolean exact;

    /**
     * @param step the value snaps to multiples of it starting at {@code min}, 0 for no snapping
     * @param formatter creates the text shown on the slider from the current value
     */
    public ThemedSlider(int width, int height, double min, double max, double step, DoubleFunction<Component> formatter) {
        super(0, 0, width, height, Component.empty(), 0);
        this.min = min;
        this.max = max;
        this.step = step;
        this.formatter = formatter;
        this.updateMessage();
    }

    /**
     * @return the value set with {@link #setRealValue}, or the value at the position of the knob
     *         snapped to the step once the user moved the slider
     */
    public double getRealValue() {
        if (this.exact) return this.exactValue;

        double value = Mth.lerp(this.value, this.min, this.max);
        if (this.step > 0) value = this.snap(value);
        return Mth.clamp(value, this.min, this.max);
    }

    /**
     * Calculated with decimals, {@code min + steps * step} with doubles returns values like
     * 0.30000000000000004 instead of 0.3 for a step of 0.1.
     */
    private double snap(double value) {
        long steps = Math.round((value - this.min) / this.step);
        return BigDecimal.valueOf(this.step).multiply(BigDecimal.valueOf(steps)).add(BigDecimal.valueOf(this.min)).doubleValue();
    }

    /**
     * Sets the value without calling the responder. A value between two steps is kept as it is,
     * it only snaps to the step when the user moves the slider.
     */
    public void setRealValue(double value) {
        this.exactValue = Mth.clamp(value, this.min, this.max);
        this.exact = true;
        this.value = this.max > this.min ? (this.exactValue - this.min) / (this.max - this.min) : 0;
        this.updateMessage();
    }

    /**
     * The arrow keys move the value by exactly one step. Vanilla moves the knob by one pixel,
     * which skips values as soon as the slider has more steps than pixels.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.canChangeValue && this.step > 0 && this.max > this.min && (event.isLeft() || event.isRight())) {
            double next = this.snap(this.getRealValue() + (event.isLeft() ? -this.step : this.step));
            this.setValue((Mth.clamp(next, this.min, this.max) - this.min) / (this.max - this.min));
            return true;
        }
        return super.keyPressed(event);
    }

    /** Called with the new value whenever the user moves the slider. */
    public void setResponder(DoubleConsumer responder) {
        this.responder = responder;
    }

    @Override
    protected void updateMessage() {
        this.setMessage(this.formatter.apply(this.getRealValue()));
    }

    @Override
    protected void applyValue() {
        // only called when the user moved the knob, from here on the value comes from its position
        this.exact = false;
        if (this.responder != null) this.responder.accept(this.getRealValue());
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        int left = this.getX(), top = this.getY(), right = this.getRight(), bottom = this.getBottom();
        boolean highlighted = this.isHovered() || this.canChangeValue;

        Themes.get().control(graphics, left, top, right, bottom, this.isHovered(), this.isFocused(), this.active);

        int handleX = left + (int) (this.value * (this.width - HANDLE_WIDTH));
        if (this.active) {
            // the right end is hidden below the knob, so the fill only has to match the border on the left
            Themes.get().fillInner(graphics, left, top, handleX + HANDLE_WIDTH / 2 + 1, bottom, Themes.get().sliderFill);
        }
        Themes.get().knob(graphics, handleX, top, handleX + HANDLE_WIDTH, bottom, highlighted, this.active);

        this.extractScrollingStringOverContents(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE),
                this.getMessage(), 2);
        this.handleCursor(graphics);
    }
}
