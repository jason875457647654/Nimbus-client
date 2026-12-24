package com.nimbusclient.launcher.ui.pages;

import com.nimbusclient.common.modpack.ModpackManifest;
import com.nimbusclient.launcher.AppContext;
import com.nimbusclient.launcher.model.LauncherProfile;
import com.nimbusclient.launcher.ui.LauncherPage;
import com.nimbusclient.launcher.ui.UiUtil;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class ModpacksPage implements LauncherPage {

    private final AppContext ctx = AppContext.INSTANCE;
    private final HomePage home;
    private final VBox root = new VBox(16);
    private final VBox packListBox = new VBox(8);

    public ModpacksPage(HomePage home) {
        this.home = home;
        root.setPadding(new Insets(0));

        VBox header = new VBox(4, UiUtil.pageTitle("Modpacks"),
                UiUtil.subtitle("Export the selected profile's mods as a shareable .nimbuspack, or import one someone sent you."));

        HBox toolbar = new HBox(10);
        Button exportButton = UiUtil.primaryButton("Export Current Profile...");
        exportButton.setOnAction(e -> exportCurrentProfile());
        Button importButton = UiUtil.secondaryButton("Import Modpack...");
        importButton.setOnAction(e -> importModpack());
        Button duplicateButton = UiUtil.secondaryButton("Duplicate Current Profile");
        duplicateButton.setOnAction(e -> duplicateProfile());
        toolbar.getChildren().addAll(exportButton, importButton, duplicateButton);

        ScrollPane scrollPane = new ScrollPane(packListBox);
        scrollPane.setFitToWidth(true);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        root.getChildren().addAll(header, toolbar, UiUtil.fieldLabel("Saved packs"), scrollPane);
    }

    @Override
    public Node node() {
        return root;
    }

    @Override
    public void onShown() {
        refreshPackList();
    }

    private Path packsDir() {
        return ctx.settings.launcherDir().resolve("modpacks");
    }

    private void refreshPackList() {
        packListBox.getChildren().clear();
        Path dir = packsDir();
        if (!Files.isDirectory(dir)) {
            packListBox.getChildren().add(UiUtil.subtitle("No saved packs yet."));
            return;
        }
        try (var stream = Files.newDirectoryStream(dir, "*.nimbuspack")) {
            boolean any = false;
            for (Path pack : stream) {
                any = true;
                packListBox.getChildren().add(buildRow(pack));
            }
            if (!any) {
                packListBox.getChildren().add(UiUtil.subtitle("No saved packs yet."));
            }
        } catch (IOException e) {
            packListBox.getChildren().add(UiUtil.subtitle("Couldn't read modpacks folder: " + e.getMessage()));
        }
    }

    private Node buildRow(Path pack) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);
        Label name = new Label(pack.getFileName().toString());
        name.setStyle("-fx-font-weight: bold;");
        Button installButton = UiUtil.secondaryButton("Install into current profile");
        installButton.setOnAction(e -> installPackIntoCurrentProfile(pack));
        row.getChildren().addAll(name, installButton);
        return UiUtil.card(row);
    }

    private void exportCurrentProfile() {
        LauncherProfile profile = home.selectedProfile();
        if (profile == null) {
            UiUtil.error("No profile selected", "Select a profile on the Home page first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog(profile.name + " Pack");
        dialog.setTitle("Export Modpack");
        dialog.setHeaderText("Modpack name");
        Optional<String> name = dialog.showAndWait();
        if (name.isEmpty()) {
            return;
        }
        Path gameDir = home.gameDirFor(profile);
        Path modsDir = gameDir.resolve("mods");
        Path outputPack = packsDir().resolve(safeFileName(name.get()) + ".nimbuspack");

        UiUtil.runAsync(ctx.ioExecutor, () -> ctx.modpackManager.export(
                        name.get(), System.getProperty("user.name", "Unknown"), "",
                        profile.minecraftVersion, profile.fabricLoaderVersion, "", modsDir, outputPack),
                manifest -> {
                    refreshPackList();
                    UiUtil.info("Exported", "Saved " + outputPack.getFileName() + " with " + manifest.mods.size() + " mod(s).");
                },
                error -> UiUtil.error("Export failed", error.getMessage()));
    }

    private void importModpack() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select a .nimbuspack file");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Nimbus modpack", "*.nimbuspack"));
        var file = chooser.showOpenDialog(root.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            Files.createDirectories(packsDir());
            Path dest = packsDir().resolve(file.getName());
            Files.copy(file.toPath(), dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            refreshPackList();
            UiUtil.info("Imported", "Added " + file.getName() + " to your saved packs. Use \"Install into current profile\" to apply it.");
        } catch (IOException e) {
            UiUtil.error("Import failed", e.getMessage());
        }
    }

    private void installPackIntoCurrentProfile(Path pack) {
        LauncherProfile profile = home.selectedProfile();
        if (profile == null) {
            UiUtil.error("No profile selected", "Select a profile on the Home page first.");
            return;
        }
        boolean confirmed = UiUtil.confirm("Install modpack", "Install " + pack.getFileName() + " into " + profile.name + "?",
                "This copies the pack's mods into this profile's mods folder. Existing mods with the same file name will be overwritten.");
        if (!confirmed) {
            return;
        }
        Path modsDir = home.gameDirFor(profile).resolve("mods");
        UiUtil.runAsync(ctx.ioExecutor, () -> {
            ModpackManifest manifest = ctx.modpackManager.readManifest(pack);
            ctx.modpackManager.importPack(pack, modsDir, line -> {
            });
            return manifest;
        }, manifest -> UiUtil.info("Installed", "Installed " + manifest.mods.size() + " mod(s) from " + manifest.name + "."),
                error -> UiUtil.error("Install failed", error.getMessage()));
    }

    private void duplicateProfile() {
        LauncherProfile profile = home.selectedProfile();
        if (profile == null) {
            UiUtil.error("No profile selected", "Select a profile on the Home page first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog(profile.name + " (Copy)");
        dialog.setTitle("Duplicate Profile");
        dialog.setHeaderText("New profile name");
        Optional<String> name = dialog.showAndWait();
        if (name.isEmpty()) {
            return;
        }
        LauncherProfile copy = new LauncherProfile();
        copy.name = name.get();
        copy.minecraftVersion = profile.minecraftVersion;
        copy.fabricLoaderVersion = profile.fabricLoaderVersion;
        copy.ramMb = profile.ramMb;
        copy.resolutionWidth = profile.resolutionWidth;
        copy.resolutionHeight = profile.resolutionHeight;
        copy.fullscreen = profile.fullscreen;
        copy.customJavaPath = profile.customJavaPath;
        copy.extraJvmArgs = profile.extraJvmArgs;

        Path sourceDir = home.gameDirFor(profile);
        Path destDir = ctx.settings.instancesDir().resolve(copy.id);

        UiUtil.runAsync(ctx.ioExecutor, () -> {
            ctx.modpackManager.duplicateProfileFiles(sourceDir, destDir);
            return copy;
        }, created -> {
            ctx.settings.settings().profiles.add(created);
            ctx.settings.save();
            home.refreshProfiles();
            UiUtil.info("Duplicated", "Created \"" + created.name + "\" with a copy of this profile's mods and config.");
        }, error -> UiUtil.error("Duplicate failed", error.getMessage()));
    }

    private static String safeFileName(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }
}
