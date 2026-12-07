package net.morthen.resourceconfigapi.client.screen.entry;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.morthen.resourceconfigapi.api.ConfigOption;
import net.morthen.resourceconfigapi.api.Range;
import net.morthen.resourceconfigapi.client.ui.widget.ThemedSlider;

import java.math.BigDecimal;
import java.util.function.DoubleFunction;

/**
 * Slider entry for numbers with a range. The slider shows the value, or the position inside
 * the range from 0% to 100% for options marked as percentage.
 */
public class SliderValueEntry<T extends Number> extends ValueListEntry<T> {
    /** Sliders for whole numbers have to reach every value, ranges with more steps get a text field. */
    private static final int MAX_WHOLE_STEPS = 100;
    /** Decimal ranges from this size on would need steps larger than 1, they get a text field. */
    private static final double MAX_DECIMAL_SPAN = 1000;
    private static final int PERCENT_STEPS = 100;

    private final ThemedSlider slider;
    private final DoubleFunction<T> converter;
    private final Range range;
    private final boolean decimal;
    private final boolean percentage;
    private final int decimals;

    /**
     * @param decimal false for whole numbers
     * @param converter converts the slider value into the option type
     */
    public SliderValueEntry(ConfigOption<?> option, Range range, boolean decimal, DoubleFunction<T> converter) {
        super(option);
        this.converter = converter;
        this.range = range;
        this.decimal = decimal;
        this.percentage = option.percentage();

        double step = stepFor(range, decimal, this.percentage);
        this.decimals = Math.max(0, BigDecimal.valueOf(step).stripTrailingZeros().scale());

        this.slider = new ThemedSlider(100, 18, range.min(), range.max(), step, this::format);
        this.slider.setRealValue(toDouble(this.option.get()));
        this.addChild(this.slider);
    }

    /** @return true if a slider is precise enough for the range, otherwise the value has to be typed */
    public static boolean fits(Range range, boolean decimal) {
        double span = range.max() - range.min();
        return decimal ? span < MAX_DECIMAL_SPAN : span <= MAX_WHOLE_STEPS;
    }

    /**
     * Whole numbers snap to steps of 1. Decimals snap to the power of ten that splits the range into
     * 100 to 1000 steps, 0.01 for a range of 1 and 0.1 for a range of 10. Percentages snap to 1% of the
     * range, but whole numbers never to less than 1.
     * @return the step of the slider, 0 for no snapping
     */
    public static double stepFor(Range range, boolean decimal, boolean percentage) {
        double span = range.max() - range.min();
        if (percentage) return decimal ? span / PERCENT_STEPS : Math.max(1, span / PERCENT_STEPS);
        if (!decimal) return 1;
        if (span <= 0) return 0;

        int exponent = (int) Math.floor(Math.log10(span)) - 2;
        return BigDecimal.ONE.scaleByPowerOfTen(exponent).doubleValue();
    }

    /** The shortest decimal that is the same float, {@code doubleValue()} of 0.1f is 0.10000000149011612. */
    private static double toDouble(Number value) {
        return value instanceof Float ? Double.parseDouble(value.toString()) : value.doubleValue();
    }

    private Component format(double value) {
        if (this.percentage) {
            double span = this.range.max() - this.range.min();
            return Component.literal((span > 0 ? Math.round((value - this.range.min()) / span * 100) : 0) + "%");
        }
        if (!this.decimal) return Component.literal(String.valueOf(Math.round(value)));

        // always the decimals of the step, a value from the file that lies between two steps keeps all of its own
        BigDecimal number = BigDecimal.valueOf(value).stripTrailingZeros();
        if (number.scale() < this.decimals) number = number.setScale(this.decimals);
        return Component.literal(number.toPlainString());
    }

    @Override
    protected AbstractWidget getControl() {
        return this.slider;
    }

    @Override
    protected T getWidgetValue() {
        return this.converter.apply(this.slider.getRealValue());
    }

    @Override
    protected void setWidgetValue(T value) {
        this.slider.setRealValue(toDouble(value));
    }
}
