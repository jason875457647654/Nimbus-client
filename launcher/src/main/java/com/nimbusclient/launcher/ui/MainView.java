package com.nimbusclient.launcher.ui;

import com.nimbusclient.launcher.ui.pages.*;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.LinkedHashMap;
import java.util.Map;

public class MainView extends BorderPane {

    private final Map<String, LauncherPage> pages = new LinkedHashMap<>();
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final StackPane content = new StackPane();

    public MainView(Stage stage) {
        getStyleClass().add("app-root");
        setTop(new TitleBar(stage));

        HomePage home = new HomePage();
        pages.put("Home", home);
        pages.put("Mods", new ModsPage(home));
        pages.put("Modpacks", new ModpacksPage(home));
        pages.put("Cosmetics", new CosmeticsPage(home));
        pages.put("Account", new AccountPage(home));
        pages.put("Settings", new SettingsPage(home));

        VBox sidebar = buildSidebar();
        setLeft(sidebar);

        content.getStyleClass().add("content-area");
        setCenter(content);

        selectPage("Home");
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(4);
        sidebar.getStyleClass().add("sidebar");

        Label brand = new Label("NIMBUS CLIENT");
        brand.getStyleClass().add("sidebar-brand");
        sidebar.getChildren().add(brand);

        for (String name : pages.keySet()) {
            Button button = new Button(name);
            button.getStyleClass().add("nav-button");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(e -> selectPage(name));
            navButtons.put(name, button);
            sidebar.getChildren().add(button);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        sidebar.getChildren().add(spacer);

        Label version = new Label("v" + System.getProperty("nimbusclient.launcherVersion", "0.1.0"));
        version.getStyleClass().add("field-label");
        version.setPadding(new Insets(4, 8, 0, 8));
        sidebar.getChildren().add(version);

        return sidebar;
    }

    private void selectPage(String name) {
        navButtons.values().forEach(b -> b.getStyleClass().remove("selected"));
        navButtons.get(name).getStyleClass().add("selected");
        LauncherPage page = pages.get(name);
        page.onShown();
        content.getChildren().setAll(page.node());
    }
}
