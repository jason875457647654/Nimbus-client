package com.nimbusclient.launcher.ui;

import javafx.scene.Node;

/** One page of the launcher's sidebar navigation. */
public interface LauncherPage {
    Node node();

    /** Called every time the user navigates to this page, so it can refresh its data. */
    default void onShown() {
    }
}
