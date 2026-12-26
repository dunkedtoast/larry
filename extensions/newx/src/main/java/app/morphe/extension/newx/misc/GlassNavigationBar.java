package app.morphe.extension.newx.misc;

import app.morphe.extension.crimera.settings.SettingsRegistry;
import app.morphe.extension.newx.settings.NewXLogger;

/** Decides whether X uses its liquid-glass bottom bar. */
public final class GlassNavigationBar {
    private static final String SETTING = "newx.navigation.glass_navigation_bar";
    private static final String KEEP_EXPANDED_SETTING = "newx.navigation.glass_navigation_bar_keep_expanded";

    private static final int REPLY_BOX = 1;
    private static int replyBoxes;
    private static Object replyBoxOnScreen;
    private static volatile boolean stockHidden;

    private GlassNavigationBar() {
    }

    /** Injection point: receives X's own feature switch value. */
    public static boolean isEnabled(boolean stockEnabled) {
        try {
            return stockEnabled || SettingsRegistry.getBooleanOrDefault(SETTING, true);
        } catch (RuntimeException exception) {
            NewXLogger.printException(() -> "Failed to read the glass navigation bar setting", exception);
            return stockEnabled;
        }
    }

    /** Injection point: stops the bar from collapsing to the current tab while scrolling. */
    public static boolean keepExpanded() {
        try {
            return SettingsRegistry.getBooleanOrDefault(KEEP_EXPANDED_SETTING, true);
        } catch (RuntimeException exception) {
            NewXLogger.printException(() -> "Failed to read the glass navigation bar expansion setting", exception);
            return false;
        }
    }

    /** Injection point: the post button only shrinks along with the glass bar. */
    public static Object scalePostButton(Object modifier) {
        return isEnabled(false) ? scale(modifier) : modifier;
    }

    /** Injection point: the button sits in the bar's row whenever the bar stays expanded. */
    public static float collapsedFraction(float fraction) {
        return keepExpanded() ? 1f : fraction;
    }

    /** Injection point: sizes the bar and leaves room for the button beside it. */
    public static Object layoutBar(Object modifier) {
        return keepExpanded() ? padEnd(scaleFromLeft(modifier)) : scale(modifier);
    }

    /** Replaced by the patch. */
    public static Object scaleFromLeft(Object modifier) {
        return modifier;
    }

    /** Replaced by the patch. */
    public static Object padEnd(Object modifier) {
        return modifier;
    }

    /** Injection point: keeps the bar's tap shield off the button beside it. */
    public static Object layoutShield(Object modifier) {
        return keepExpanded() ? padShield(modifier) : modifier;
    }

    /** Replaced by the patch. */
    public static Object padShield(Object modifier) {
        return modifier;
    }

    /** Injection point: a reply box came on screen. */
    public static void onReplyBoxShown() {
        updateReplyBoxes(1);
    }

    /** Injection point: something that registers with the bar went away. */
    public static void onDisposed(int kind) {
        if (kind == REPLY_BOX) updateReplyBoxes(-1);
    }

    /** Effects run on the main thread. A re-registration ends on the same count, so nothing flickers. */
    private static void updateReplyBoxes(int change) {
        replyBoxes = Math.max(0, replyBoxes + change);
        if (replyBoxOnScreen != null) writeState(replyBoxOnScreen, replyBoxes > 0);
    }

    /** Replaced by the patch. */
    public static Object newState(Object value) {
        return null;
    }

    /** Replaced by the patch. */
    public static Object readState(Object state) {
        return null;
    }

    /** Replaced by the patch. */
    public static void writeState(Object state, Object value) {
    }

    /** Injection point: X's own flag at the start of a composition. Runs on the main thread only. */
    public static void rememberHidden(boolean hidden) {
        stockHidden = hidden;
    }

    /** Injection point: puts X's own flag back before Compose stores it for the next composition. */
    public static boolean stockHidden() {
        return stockHidden;
    }

    /** Injection point: hides the bar while a reply box is on screen. */
    public static boolean isHidden(boolean stockHidden) {
        if (replyBoxOnScreen == null) replyBoxOnScreen = newState(replyBoxes > 0);
        // Always read the state, so that Compose knows this composition depends on it.
        boolean replyBox = Boolean.TRUE.equals(readState(replyBoxOnScreen));
        return stockHidden || (replyBox && keepExpanded());
    }

    /** The patch replaces this with a call to Compose's scale modifier. */
    public static Object scale(Object modifier) {
        return modifier;
    }
}
