package com.nimbusclient.launcher.ui.pages;

import com.nimbusclient.launcher.AppContext;
import com.nimbusclient.launcher.auth.MicrosoftAuthService;
import com.nimbusclient.launcher.install.MinecraftInstaller;
import com.nimbusclient.launcher.install.ResolvedVersion;
import com.nimbusclient.launcher.model.Account;
import com.nimbusclient.launcher.model.LauncherProfile;
import com.nimbusclient.launcher.settings.LauncherSettings;
import com.nimbusclient.launcher.ui.LauncherPage;
import com.nimbusclient.launcher.ui.UiUtil;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.nio.file.Path;

public class HomePage implements LauncherPage {

    private final AppContext ctx = AppContext.INSTANCE;
    private final VBox root = new VBox(18);
    private final ComboBox<LauncherProfile> profileCombo = new ComboBox<>();
    private final Label accountLabel = new Label();
    private final Label statusLabel = new Label("Ready.");
    private final ProgressBar progressBar = new ProgressBar(0);
    private final Button playButton = UiUtil.primaryButton("PLAY");

    private volatile Process runningProcess;

    public HomePage() {
        root.setPadding(new Insets(0));

        VBox header = new VBox(4, UiUtil.pageTitle("Home"),
                UiUtil.subtitle("Pick a profile and press Play. Nimbus Client will download anything it needs the first time."));

        HBox profileRow = new HBox(10);
        profileRow.setAlignment(Pos.CENTER_LEFT);
        profileCombo.setPrefWidth(260);
        profileCombo.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(LauncherProfile p) {
                return p == null ? "" : p.name + "  (" + p.minecraftVersion + ")";
            }

            @Override
            public LauncherProfile fromString(String string) {
                return null;
            }
        });
        profileCombo.setOnAction(e -> {
            LauncherProfile selected = profileCombo.getValue();
            if (selected != null) {
                ctx.settings.settings().selectedProfileId = selected.id;
                ctx.settings.save();
            }
        });
        Button newProfileBtn = UiUtil.secondaryButton("+ New Profile");
        newProfileBtn.setOnAction(e -> createProfile());
        profileRow.getChildren().addAll(new Label("Profile:"), profileCombo, newProfileBtn);

        accountLabel.getStyleClass().add("field-label");

        playButton.setPrefWidth(220);
        playButton.setPrefHeight(46);
        playButton.setStyle("-fx-font-size: 15px;");
        playButton.setOnAction(e -> onPlayPressed());

        progressBar.setPrefWidth(420);
        progressBar.setVisible(false);
        statusLabel.getStyleClass().add("field-label");

        VBox playCard = UiUtil.card(accountLabel, playButton, progressBar, statusLabel);
        playCard.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        root.getChildren().addAll(header, profileRow, playCard, spacer);
    }

    @Override
    public Node node() {
        return root;
    }

    @Override
    public void onShown() {
        refreshProfiles();
        refreshAccountLabel();
    }

    public void refreshProfiles() {
        LauncherSettings settings = ctx.settings.settings();
        if (settings.profiles.isEmpty()) {
            LauncherProfile defaultProfile = new LauncherProfile();
            settings.profiles.add(defaultProfile);
            settings.selectedProfileId = defaultProfile.id;
            ctx.settings.save();
        }
        profileCombo.getItems().setAll(settings.profiles);
        LauncherProfile selected = settings.profiles.stream()
                .filter(p -> p.id.equals(settings.selectedProfileId))
                .findFirst()
                .orElse(settings.profiles.get(0));
        profileCombo.setValue(selected);
    }

    public void refreshAccountLabel() {
        Account account = currentAccount();
        accountLabel.setText(account != null ? "Playing as " + account.username : "No Microsoft account signed in - visit the Account page first.");
    }

    public LauncherProfile selectedProfile() {
        return profileCombo.getValue();
    }

    public Path gameDirFor(LauncherProfile profile) {
        LauncherSettings settings = ctx.settings.settings();
        if (settings.gameDirectory != null && !settings.gameDirectory.isBlank()) {
            return Path.of(settings.gameDirectory);
        }
        return ctx.settings.instancesDir().resolve(profile.id);
    }

    private Account currentAccount() {
        LauncherSettings settings = ctx.settings.settings();
        return settings.accounts.stream()
                .filter(a -> a.minecraftUuid.equals(settings.selectedAccountUuid))
                .findFirst()
                .orElse(null);
    }

    private void createProfile() {
        TextInputDialog dialog = new TextInputDialog("New Profile");
        dialog.setTitle("New Profile");
        dialog.setHeaderText("Profile name");
        dialog.setContentText("Name:");
        dialog.showAndWait().ifPresent(name -> {
            LauncherProfile profile = new LauncherProfile();
            profile.name = name.isBlank() ? "New Profile" : name;
            ctx.settings.settings().profiles.add(profile);
            ctx.settings.settings().selectedProfileId = profile.id;
            ctx.settings.save();
            refreshProfiles();
        });
    }

    private void onPlayPressed() {
        if (runningProcess != null && runningProcess.isAlive()) {
            UiUtil.error("Already running", "Nimbus Client is already running for this profile.");
            return;
        }
        LauncherProfile profile = selectedProfile();
        Account account = currentAccount();
        LauncherSettings settings = ctx.settings.settings();

        if (profile == null) {
            UiUtil.error("No profile selected", "Create or select a profile first.");
            return;
        }
        if (account == null) {
            UiUtil.error("Not signed in", "Sign in with a Microsoft account on the Account page before playing - "
                    + "Mojang requires a verified Minecraft purchase to launch the game.");
            return;
        }
        if (settings.microsoftClientId == null || settings.microsoftClientId.isBlank()) {
            UiUtil.error("Launcher not configured", "No Microsoft application client ID is set. Add one on the Settings page - see BUILD.md for how to get one.");
            return;
        }

        playButton.setDisable(true);
        progressBar.setVisible(true);
        progressBar.setProgress(-1);

        UiUtil.runAsync(ctx.ioExecutor, () -> doInstallAndLaunch(profile, account, settings),
                process -> {
                    runningProcess = process;
                    status("Minecraft is running.");
                    progressBar.setVisible(false);
                    playButton.setDisable(false);
                    profile.lastPlayedEpochMillis = System.currentTimeMillis();
                    ctx.settings.save();
                    watchProcess(process);
                },
                error -> {
                    progressBar.setVisible(false);
                    playButton.setDisable(false);
                    status("Failed: " + rootMessage(error));
                    UiUtil.error("Couldn't launch Minecraft", rootMessage(error));
                });
    }

    private Process doInstallAndLaunch(LauncherProfile profile, Account account, LauncherSettings settings) throws Exception {
        status("Refreshing sign-in...");
        MicrosoftAuthService.AuthSession session = reauthenticate(account, settings);

        Path gameDir = gameDirFor(profile);
        MinecraftInstaller.ProgressListener listener = this::status;

        ResolvedVersion resolved = ctx.minecraftInstaller.install(profile.minecraftVersion, listener);

        if (profile.fabricLoaderVersion == null || profile.fabricLoaderVersion.isBlank()) {
            status("Resolving latest Fabric loader...");
            profile.fabricLoaderVersion = ctx.fabricInstaller.latestStableLoader(profile.minecraftVersion);
            Platform.runLater(ctx.settings::save);
        }
        ctx.fabricInstaller.install(profile.minecraftVersion, profile.fabricLoaderVersion, resolved, listener);

        status("Installing Nimbus Client mod...");
        ModInstaller.ensureBundledModInstalled(gameDir);

        status("Starting Minecraft...");
        return ctx.gameLauncher.launch(profile, gameDir, resolved, session.account(), session.minecraftAccessToken(),
                line -> {
                    // Game stdout/stderr - not surfaced in the UI yet beyond liveness, but kept for a future console view.
                });
    }

    private MicrosoftAuthService.AuthSession reauthenticate(Account account, LauncherSettings settings) throws MicrosoftAuthService.AuthException {
        String[] tokens = ctx.authService.refreshAccessToken(settings.microsoftClientId, account.microsoftRefreshToken);
        MicrosoftAuthService.AuthSession session = ctx.authService.completeLoginChain(tokens[0], tokens[1]);
        account.microsoftRefreshToken = session.account().microsoftRefreshToken;
        Platform.runLater(ctx.settings::save);
        return session;
    }

    private void watchProcess(Process process) {
        Thread watcher = new Thread(() -> {
            try {
                int exit = process.waitFor();
                Platform.runLater(() -> status("Minecraft exited (code " + exit + ")."));
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }, "nimbus-process-watch");
        watcher.setDaemon(true);
        watcher.start();
    }

    private void status(String text) {
        Platform.runLater(() -> statusLabel.setText(text));
    }

    private static String rootMessage(Throwable t) {
        Throwable cause = t;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() != null ? cause.getMessage() : cause.toString();
    }
}
