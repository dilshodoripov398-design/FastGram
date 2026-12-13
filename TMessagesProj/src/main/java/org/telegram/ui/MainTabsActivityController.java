package org.telegram.ui;

public interface MainTabsActivityController {
    void setTabsVisible(boolean visible);

    /** FastGram: chap menyuni ochadi. */
    default void openSideMenu() {
    }
}
