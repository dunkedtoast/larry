package app.morphe.extension.newx.misc;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Set;

public final class NotificationTabFilterTest {
    private static final String ALL = "Tab(notificationTabType=All, title=a)";
    private static final String MENTIONS = "Tab(notificationTabType=Mentions, title=b)";
    private static final String VERIFIED = "Tab(notificationTabType=Verified, title=c)";
    private final Object[] tabs = {ALL, MENTIONS, VERIFIED};

    @Test public void hidesChosenTabs() {
        assertArrayEquals(new Object[]{ALL, MENTIONS}, NotificationTabFilter.filter(tabs, Set.of("Verified")));
        assertArrayEquals(new Object[]{ALL}, NotificationTabFilter.filter(tabs, Set.of("Verified", "Mentions")));
    }

    @Test public void keepsAllAndUnknownTabs() {
        assertSame(tabs, NotificationTabFilter.filter(tabs, Set.of()));
        assertSame(tabs, NotificationTabFilter.filter(tabs, Set.of("All")));
        Object[] unknown = {"Something(else)", null};
        assertSame(unknown, NotificationTabFilter.filter(unknown, Set.of("Verified")));
    }
}
