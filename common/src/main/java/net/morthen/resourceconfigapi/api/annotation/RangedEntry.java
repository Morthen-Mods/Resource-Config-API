package net.morthen.resourceconfigapi.api.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Limits a numeric {@link ConfigEntry} to a range. Values outside of it are clamped when the
 * config is loaded and when a value is set. Ranged options are shown as slider in the config screen.
 * If the range has too many values for a slider (whole numbers with more than 100 values, decimals
 * from a range of 1000 on), a text field that only accepts values inside the range is shown instead.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface RangedEntry {

    /** @return minimum value, inclusive */
    double minValue();

    /** @return maximum value, inclusive */
    double maxValue();

    /**
     * Shows the option as slider from 0% to 100% instead of its value, {@link #minValue()} is 0% and
     * {@link #maxValue()} is 100%. The slider moves in steps of 1%. This only changes how the option is
     * shown in the config screen, the value of the field and in the file stays the same.
     * <pre>{@code
     * @ConfigEntry
     * @RangedEntry(minValue = 0, maxValue = 1, percentage = true)
     * public static float volume = 0.8f;
     * }</pre>
     * @return true to show the value as percentage of the range
     */
    boolean percentage() default false;
}
