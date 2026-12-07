package net.morthen.resourceconfigapi.client.screen.entry;

import net.morthen.resourceconfigapi.api.ColorMode;
import net.morthen.resourceconfigapi.api.ConfigFile;
import net.morthen.resourceconfigapi.api.ConfigOption;
import net.morthen.resourceconfigapi.api.Range;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;
import java.util.function.Function;

/** Creates the value list rows of a config, a new set for every screen. */
public final class ValueEntryFactory {
    private record NumberType(boolean decimal, Function<String, Number> parser, DoubleFunction<Number> converter) {}

    private static final NumberType INT = new NumberType(false, Integer::parseInt, value -> (int) Math.round(value));
    private static final NumberType LONG = new NumberType(false, Long::parseLong, Math::round);
    private static final NumberType SHORT = new NumberType(false, Short::parseShort, value -> (short) Math.round(value));
    private static final NumberType BYTE = new NumberType(false, Byte::parseByte, value -> (byte) Math.round(value));
    private static final NumberType DOUBLE = new NumberType(true, text -> requireFinite(Double.parseDouble(text)), value -> value);
    private static final NumberType FLOAT = new NumberType(true, text -> requireFinite(Float.parseFloat(text)), value -> (float) value);

    private static final Map<Class<?>, NumberType> NUMBER_TYPES = Map.ofEntries(
            Map.entry(int.class, INT), Map.entry(Integer.class, INT),
            Map.entry(long.class, LONG), Map.entry(Long.class, LONG),
            Map.entry(short.class, SHORT), Map.entry(Short.class, SHORT),
            Map.entry(byte.class, BYTE), Map.entry(Byte.class, BYTE),
            Map.entry(double.class, DOUBLE), Map.entry(Double.class, DOUBLE),
            Map.entry(float.class, FLOAT), Map.entry(Float.class, FLOAT)
    );

    private ValueEntryFactory() {}

    /** "NaN", "Infinity" and numbers like 1e999 can be parsed, but options don't accept them, so they are invalid input. */
    private static Number requireFinite(Number number) {
        if (!Double.isFinite(number.doubleValue())) throw new NumberFormatException("Not a finite number: " + number);
        return number;
    }

    /**
     * Options without category come first and get no header,
     * the categories follow in the order of their first option.
     */
    public static List<ValueListRow> create(ConfigFile config) {
        List<ValueListRow> rows = new ArrayList<>();

        for (ConfigOption<?> option : config.options()) {
            if (option.category().isEmpty()) rows.add(createEntry(option));
        }

        for (String category : config.categories()) {
            rows.add(new CategoryEntry(config, category));
            for (ConfigOption<?> option : config.options()) {
                if (option.category().equals(category)) rows.add(createEntry(option));
            }
        }

        return rows;
    }

    public static ValueListEntry<?> createEntry(ConfigOption<?> option) {
        Class<?> type = option.type();

        if (type == boolean.class || type == Boolean.class) return new BooleanValueEntry(option);
        if (type == String.class) return new TextValueEntry<>(option, text -> text, 150, false);
        if (type.isEnum()) return new EnumValueEntry(option);
        if (option.colorMode() != ColorMode.NONE) return new ColorValueEntry(option);

        NumberType number = NUMBER_TYPES.get(type);
        if (number != null) {
            // a percentage is always a slider, other ranges only if the slider can reach their values,
            // a range that is open to one side has no positions a slider could show
            Range range = option.range().orElse(null);
            boolean finite = range != null && Double.isFinite(range.max() - range.min());
            if (finite && (option.percentage() || SliderValueEntry.fits(range, number.decimal()))) {
                return new SliderValueEntry<>(option, range, number.decimal(), number.converter());
            }
            return new TextValueEntry<>(option, number.parser(), 100, true);
        }

        return new ValueListEntry.Unsupported(option);
    }
}
