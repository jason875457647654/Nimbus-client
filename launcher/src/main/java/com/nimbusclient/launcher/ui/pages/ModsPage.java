package com.nimbusclient.launcher.ui.pages;

import com.nimbusclient.launcher.model.LauncherProfile;
import com.nimbusclient.launcher.mods.ModInfo;
import com.nimbusclient.launcher.mods.ModManager;
import com.nimbusclient.launcher.ui.LauncherPage;
import com.nimbusclient.launcher.ui.UiUtil;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class ModsPage implements LauncherPage {

    private final HomePage home;
    private final VBox root = new VBox(16);
    private final VBox modListBox = new VBox(8);
    private final Label emptyLabel = UiUtil.subtitle("No mods installed for this profile yet.");
    private ModManager modManager;
    private Path modsDir;

    public ModsPage(HomePage home) {
        this.home = home;
        root.setPadding(new Insets(0));

        VBox header = new VBox(4, UiUtil.pageTitle("Mods"),
                UiUtil.subtitle("Fabric mods for the selected profile. Disabling a mod keeps its file on disk; removing it deletes the jar after you confirm."));

        HBox toolbar = new HBox(10);
        Button installButton = UiUtil.primaryButton("Install Mod (.jar)");
        installButton.setOnAction(e -> installMod());
        Button openFolderButton = UiUtil.secondaryButton("Open Mods Folder");
        openFolderButton.setOnAction(e -> openModsFolder());
        Button refreshButton = UiUtil.secondaryButton("Refresh");
        refreshButton.setOnAction(e -> refresh());
        toolbar.getChildren().addAll(installButton, openFolderButton, refreshButton);

        ScrollPane scrollPane = new ScrollPane(modListBox);
        scrollPane.setFitToWidth(true);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        root.getChildren().addAll(header, toolbar, scrollPane);
    }

    @Override
    public Node node() {
        return root;
    }

    @Override
    public void onShown() {
        refresh();
    }

    private void refresh() {
        LauncherProfile profile = home.selectedProfile();
        if (profile == null) {
            modListBox.getChildren().setAll(UiUtil.subtitle("Select or create a profile on the Home page first."));
            return;
        }
        modsDir = home.gameDirFor(profile).resolve("mods");
        modManager = new ModManager(home.gameDirFor(profile));
        try {
            List<ModInfo> mods = modManager.scan();
            modListBox.getChildren().clear();
            if (mods.isEmpty()) {
                modListBox.getChildren().add(emptyLabel);
                return;
            }
            for (ModInfo mod : mods) {
                modListBox.getChildren().add(buildRow(mod));
            }
        } catch (IOException e) {
            modListBox.getChildren().setAll(UiUtil.subtitle("Couldn't read the mods folder: " + e.getMessage()));
        }
    }

    private Node buildRow(ModInfo mod) {
        CheckBox enabled = new CheckBox();
        enabled.setSelected(mod.enabled);
        enabled.setOnAction(e -> {
            try {
                modManager.setEnabled(mod, enabled.isSelected());
            } catch (IOException ex) {
                UiUtil.error("Couldn't change mod state", ex.getMessage());
                enabled.setSelected(mod.enabled);
            }
        });

        VBox info = new VBox(2);
        String title = mod.couldNotRead ? mod.file.getFileName().toString() + "  (couldn't read fabric.mod.json)" : mod.displayName() + "  " + mod.version;
        Label nameLabel = new Label(title);
        nameLabel.setStyle("-fx-font-weight: bold;");
        Label descLabel = UiUtil.subtitle(mod.description == null ? "" : mod.description);
        info.getChildren().addAll(nameLabel, descLabel);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button removeButton = UiUtil.dangerButton("Remove");
        removeButton.setOnAction(e -> {
            boolean confirmed = UiUtil.confirm("Remove mod", "Delete " + mod.displayName() + "?",
                    "This permanently deletes " + mod.file.getFileName() + " from your mods folder. This can't be undone.");
            if (confirmed) {
                try {
                    modManager.remove(mod);
                    refresh();
                } catch (IOException ex) {
                    UiUtil.error("Couldn't remove mod", ex.getMessage());
                }
            }
        });

        HBox row = new HBox(14, enabled, info, removeButton);
        row.setAlignment(Pos.CENTER_LEFT);
        return UiUtil.card(row);
    }

    private void installMod() {
        if (modManager == null) {
            UiUtil.error("No profile selected", "Select or create a profile on the Home page first.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select a Fabric mod jar");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Mod jar", "*.jar"));
        var file = chooser.showOpenDialog(root.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            modManager.install(file.toPath());
            refresh();
        } catch (IOException e) {
            UiUtil.error("Couldn't install mod", e.getMessage());
        }
    }

    private void openModsFolder() {
        if (modsDir == null) {
            return;
        }
        try {
            java.nio.file.Files.createDirectories(modsDir);
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(modsDir.toFile());
            }
        } catch (Exception e) {
            UiUtil.info("Mods folder", modsDir.toAbsolutePath().toString());
        }
    }
}
