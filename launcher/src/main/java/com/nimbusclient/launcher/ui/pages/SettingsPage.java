package com.nimbusclient.launcher.ui.pages;

import com.nimbusclient.launcher.AppContext;
import com.nimbusclient.launcher.model.LauncherProfile;
import com.nimbusclient.launcher.settings.LauncherSettings;
import com.nimbusclient.launcher.ui.LauncherPage;
import com.nimbusclient.launcher.ui.UiUtil;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;

public class SettingsPage implements LauncherPage {

    private final AppContext ctx = AppContext.INSTANCE;
    private final HomePage home;
    private final VBox root = new VBox(18);

    private final TextField profileNameField = new TextField();
    private final TextField minecraftVersionField = new TextField();
    private final TextField loaderVersionField = new TextField();
    private final Slider ramSlider = new Slider(1024, 16384, 4096);
    private final Label ramLabel = new Label();
    private final TextField widthField = new TextField();
    private final TextField heightField = new TextField();
    private final CheckBox fullscreenBox = new CheckBox("Launch fullscreen");
    private final TextField javaPathField = new TextField();
    private final TextField extraJvmArgsField = new TextField();
    private final TextField gameDirField = new TextField();
    private final TextField clientIdField = new TextField();

    public SettingsPage(HomePage home) {
        this.home = home;
        root.setPadding(new Insets(0));

        VBox header = new VBox(4, UiUtil.pageTitle("Settings"), UiUtil.subtitle("Per-profile launch settings, plus launcher-wide options below."));

        ramSlider.setShowTickMarks(true);
        ramSlider.setMajorTickUnit(2048);
        ramSlider.valueProperty().addListener((obs, oldV, newV) -> ramLabel.setText((newV.intValue() / 1024.0) + " GB allocated"));

        HBox resolutionRow = new HBox(10, labeled("Width", widthField), labeled("Height", heightField));

        HBox javaRow = new HBox(8);
        Button browseJava = UiUtil.secondaryButton("Browse...");
        browseJava.setOnAction(e -> browseJavaExecutable());
        javaRow.getChildren().addAll(javaPathField, browseJava);
        HBox.setHgrow(javaPathField, Priority.ALWAYS);

        HBox gameDirRow = new HBox(8);
        Button browseGameDir = UiUtil.secondaryButton("Browse...");
        browseGameDir.setOnAction(e -> browseGameDirectory());
        gameDirRow.getChildren().addAll(gameDirField, browseGameDir);
        HBox.setHgrow(gameDirField, Priority.ALWAYS);

        VBox profileCard = UiUtil.card(
                UiUtil.fieldLabel("Profile name"), profileNameField,
                UiUtil.fieldLabel("Minecraft version"), minecraftVersionField,
                UiUtil.fieldLabel("Fabric loader version (blank = resolve latest automatically)"), loaderVersionField,
                UiUtil.fieldLabel("Memory"), ramSlider, ramLabel,
                UiUtil.fieldLabel("Resolution"), resolutionRow,
                fullscreenBox,
                UiUtil.fieldLabel("Custom Java executable (blank = use the launcher's own JRE)"), javaRow,
                UiUtil.fieldLabel("Extra JVM arguments"), extraJvmArgsField
        );

        HBox profileButtons = new HBox(10);
        Button saveProfile = UiUtil.primaryButton("Save Profile Settings");
        saveProfile.setOnAction(e -> saveProfile());
        Button deleteProfile = UiUtil.dangerButton("Delete Profile");
        deleteProfile.setOnAction(e -> deleteProfile());
        profileButtons.getChildren().addAll(saveProfile, deleteProfile);

        VBox launcherCard = UiUtil.card(
                UiUtil.fieldLabel("Shared game directory override (blank = each profile gets its own folder)"), gameDirRow,
                UiUtil.fieldLabel("Microsoft application client ID (see BUILD.md \u2192 \"Microsoft sign-in setup\")"), clientIdField
        );
        Button saveLauncher = UiUtil.primaryButton("Save Launcher Settings");
        saveLauncher.setOnAction(e -> saveLauncherSettings());

        root.getChildren().addAll(header, UiUtil.fieldLabel("This profile"), profileCard, profileButtons,
                new Separator(), UiUtil.fieldLabel("Launcher-wide"), launcherCard, saveLauncher);
    }

    private HBox labeled(String label, TextField field) {
        VBox box = new VBox(4, UiUtil.fieldLabel(label), field);
        field.setPrefWidth(90);
        HBox wrapper = new HBox(box);
        return wrapper;
    }

    @Override
    public Node node() {
        return root;
    }

    @Override
    public void onShown() {
        LauncherProfile profile = home.selectedProfile();
        if (profile != null) {
            profileNameField.setText(profile.name);
            minecraftVersionField.setText(profile.minecraftVersion);
            loaderVersionField.setText(profile.fabricLoaderVersion);
            ramSlider.setValue(profile.ramMb);
            ramLabel.setText((profile.ramMb / 1024.0) + " GB allocated");
            widthField.setText(String.valueOf(profile.resolutionWidth));
            heightField.setText(String.valueOf(profile.resolutionHeight));
            fullscreenBox.setSelected(profile.fullscreen);
            javaPathField.setText(profile.customJavaPath);
            extraJvmArgsField.setText(profile.extraJvmArgs);
        }
        LauncherSettings settings = ctx.settings.settings();
        gameDirField.setText(settings.gameDirectory);
        clientIdField.setText(settings.microsoftClientId);
    }

    private void saveProfile() {
        LauncherProfile profile = home.selectedProfile();
        if (profile == null) {
            UiUtil.error("No profile selected", "Select or create a profile on the Home page first.");
            return;
        }
        profile.name = profileNameField.getText().isBlank() ? profile.name : profileNameField.getText();
        profile.minecraftVersion = minecraftVersionField.getText().trim();
        profile.fabricLoaderVersion = loaderVersionField.getText().trim();
        profile.ramMb = (int) ramSlider.getValue();
        profile.resolutionWidth = parseIntOr(widthField.getText(), profile.resolutionWidth);
        profile.resolutionHeight = parseIntOr(heightField.getText(), profile.resolutionHeight);
        profile.fullscreen = fullscreenBox.isSelected();
        profile.customJavaPath = javaPathField.getText().trim();
        profile.extraJvmArgs = extraJvmArgsField.getText().trim();
        ctx.settings.save();
        home.refreshProfiles();
        UiUtil.info("Saved", "Profile settings saved.");
    }

    private void deleteProfile() {
        LauncherProfile profile = home.selectedProfile();
        if (profile == null) {
            return;
        }
        LauncherSettings settings = ctx.settings.settings();
        if (settings.profiles.size() <= 1) {
            UiUtil.error("Can't delete", "You need at least one profile.");
            return;
        }
        boolean confirmed = UiUtil.confirm("Delete profile", "Delete \"" + profile.name + "\"?",
                "This removes the profile from the launcher. Its game folder (mods, saves, config) is left on disk in case you want it back - "
                        + "nothing is deleted from your computer.");
        if (!confirmed) {
            return;
        }
        settings.profiles.remove(profile);
        if (profile.id.equals(settings.selectedProfileId)) {
            settings.selectedProfileId = settings.profiles.get(0).id;
        }
        ctx.settings.save();
        home.refreshProfiles();
    }

    private void saveLauncherSettings() {
        LauncherSettings settings = ctx.settings.settings();
        settings.gameDirectory = gameDirField.getText().trim();
        settings.microsoftClientId = clientIdField.getText().trim();
        ctx.settings.save();
        UiUtil.info("Saved", "Launcher settings saved.");
    }

    private void browseJavaExecutable() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select java executable");
        var file = chooser.showOpenDialog(root.getScene().getWindow());
        if (file != null) {
            javaPathField.setText(file.getAbsolutePath());
        }
    }

    private void browseGameDirectory() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Select shared game directory");
        var dir = chooser.showDialog(root.getScene().getWindow());
        if (dir != null) {
            gameDirField.setText(dir.getAbsolutePath());
        }
    }

    private static int parseIntOr(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
