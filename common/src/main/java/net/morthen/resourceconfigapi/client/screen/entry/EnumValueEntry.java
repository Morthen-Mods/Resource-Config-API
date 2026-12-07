package net.morthen.resourceconfigapi.client.screen.entry;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.morthen.resourceconfigapi.api.ConfigOption;
import net.morthen.resourceconfigapi.client.ui.widget.PopupWidget;
import net.morthen.resourceconfigapi.client.ui.widget.ThemedDropdown;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dropdown entry for enums. The constants are shown with the translation of
 * {@link ConfigOption#valueKey(Enum)}, or with their {@code toString()} if there is none.
 */
public class EnumValueEntry extends ValueListEntry<Object> {
    private final ThemedDropdown<Object> dropdown;

    public EnumValueEntry(ConfigOption<?> option) {
        super(option);

        List<Object> constants = Arrays.asList(option.type().getEnumConstants());
        Map<Object, Component> names = new HashMap<>();
        for (Object constant : constants) {
            names.put(constant, Component.translatableWithFallback(option.valueKey((Enum<?>) constant), constant.toString()));
        }

        this.dropdown = new ThemedDropdown<>(constants, ((Enum<?>) option.get()).ordinal());
        this.dropdown.setDisplayName(names::get);
        this.addChild(this.dropdown);
    }

    @Override
    public PopupWidget getPopup() {
        return this.dropdown;
    }

    @Override
    protected AbstractWidget getControl() {
        return this.dropdown;
    }

    @Override
    protected Object getWidgetValue() {
        return this.dropdown.getSelected();
    }

    @Override
    protected void setWidgetValue(Object value) {
        this.dropdown.setSelected(value);
    }
}
