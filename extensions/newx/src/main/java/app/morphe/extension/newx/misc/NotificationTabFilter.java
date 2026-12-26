package app.morphe.extension.newx.misc;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import app.morphe.extension.crimera.settings.SettingsRegistry;
import app.morphe.extension.newx.settings.NewXLogger;

/** Removes the chosen tabs from the notifications screen. The All tab always stays. */
public final class NotificationTabFilter {
    private static final String SETTING = "newx.navigation.hidden_notification_tabs";
    private static final String TAB_PREFIX = "Tab(notificationTabType=";

    private NotificationTabFilter() {
    }

    /** Injection point. The patched caller casts the result back to an array. */
    public static Object filter(Object tabs) {
        if (!(tabs instanceof Object[] array)) return tabs;
        try {
            return filter(array, SettingsRegistry.getStringSetOrDefault(SETTING));
        } catch (RuntimeException exception) {
            NewXLogger.printException(() -> "Failed to filter the notification tabs", exception);
            return tabs;
        }
    }

    static Object[] filter(Object[] tabs, Set<String> hidden) {
        if (hidden == null || hidden.isEmpty()) return tabs;
        List<Object> kept = new ArrayList<>(tabs.length);
        for (Object tab : tabs) {
            String name = nameOf(tab);
            if (name == null || name.equals("All") || !hidden.contains(name)) kept.add(tab);
        }
        return kept.isEmpty() || kept.size() == tabs.length ? tabs : kept.toArray();
    }

    private static String nameOf(Object tab) {
        String value = String.valueOf(tab);
        if (!value.startsWith(TAB_PREFIX)) return null;
        int end = value.indexOf(',', TAB_PREFIX.length());
        return end < 0 ? null : value.substring(TAB_PREFIX.length(), end);
    }
}
