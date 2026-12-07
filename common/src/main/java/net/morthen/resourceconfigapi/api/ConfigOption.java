package net.morthen.resourceconfigapi.api;

import java.util.Optional;

/**
 * A single option of a {@link ConfigFile}, backed by a {@code public static} field.
 * @param <T> the boxed type of the field
 */
public interface ConfigOption<T> {

    ConfigFile file();

    /** @return the field name, also used as key in the json file */
    String key();

    /** @return the field type, for primitive fields the primitive class like {@code int.class} */
    Class<?> type();

    /** @return the category, empty if the option has none */
    String category();

    T get();

    /**
     * Sets the value of the field. Numbers are converted to the type of the field and clamped
     * to the {@link #range()}. The file is not written, call {@link ConfigFile#save()} for that.
     * @throws IllegalArgumentException if the value is null, NaN, infinite or can't be converted to the field type
     */
    void set(T value);

    T defaultValue();

    Optional<Range> range();

    /** @return true if the config screen shows the value as percentage of its {@link #range()}, false without a range */
    boolean percentage();

    RestartRequirement restartRequirement();

    /** @return the color mode, {@link ColorMode#NONE} if the option isn't a color */
    ColorMode colorMode();

    String labelKey();

    String tooltipKey();

    /**
     * Translation key for the name of an enum constant of this option, the config screen shows
     * {@code toString()} of the constant if it isn't translated.
     * @return the {@link #labelKey()} with {@code .value.{name}} instead of {@code .label}, the name of the constant in lowercase
     */
    String valueKey(Enum<?> value);
}
