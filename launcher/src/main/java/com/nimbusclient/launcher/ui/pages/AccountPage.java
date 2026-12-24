package com.nimbusclient.launcher.ui.pages;

import com.nimbusclient.launcher.AppContext;
import com.nimbusclient.launcher.auth.MicrosoftAuthService;
import com.nimbusclient.launcher.model.Account;
import com.nimbusclient.launcher.settings.LauncherSettings;
import com.nimbusclient.launcher.ui.LauncherPage;
import com.nimbusclient.launcher.ui.UiUtil;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.awt.Desktop;
import java.net.URI;
import java.util.List;

public class AccountPage implements LauncherPage {

    private final AppContext ctx = AppContext.INSTANCE;
    private final HomePage home;
    private final VBox root = new VBox(16);
    private final VBox accountListBox = new VBox(8);

    public AccountPage(HomePage home) {
        this.home = home;
        root.setPadding(new Insets(0));

        VBox header = new VBox(4, UiUtil.pageTitle("Account"),
                UiUtil.subtitle("Sign in with the Microsoft account that owns Minecraft. Nimbus Client never sees or stores your password - "
                        + "sign-in happens through Microsoft's own device code page, the same official flow every Minecraft launcher uses."));

        Button signInButton = UiUtil.primaryButton("Sign in with Microsoft");
        signInButton.setOnAction(e -> startSignIn());

        root.getChildren().addAll(header, signInButton, new Separator(), UiUtil.fieldLabel("Signed-in accounts"), accountListBox);
        refreshAccountList();
    }

    @Override
    public Node node() {
        return root;
    }

    @Override
    public void onShown() {
        refreshAccountList();
    }

    private void refreshAccountList() {
        LauncherSettings settings = ctx.settings.settings();
        accountListBox.getChildren().clear();
        if (settings.accounts.isEmpty()) {
            accountListBox.getChildren().add(UiUtil.subtitle("No accounts signed in yet."));
            return;
        }
        for (Account account : List.copyOf(settings.accounts)) {
            boolean selected = account.minecraftUuid.equals(settings.selectedAccountUuid);
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            Label name = new Label(account.username + (selected ? "  (active)" : ""));
            Button useButton = UiUtil.secondaryButton("Use this account");
            useButton.setDisable(selected);
            useButton.setOnAction(e -> {
                settings.selectedAccountUuid = account.minecraftUuid;
                ctx.settings.save();
                refreshAccountList();
                home.refreshAccountLabel();
            });
            Button removeButton = UiUtil.dangerButton("Sign out");
            removeButton.setOnAction(e -> {
                settings.accounts.remove(account);
                if (account.minecraftUuid.equals(settings.selectedAccountUuid)) {
                    settings.selectedAccountUuid = settings.accounts.isEmpty() ? "" : settings.accounts.get(0).minecraftUuid;
                }
                ctx.settings.save();
                refreshAccountList();
                home.refreshAccountLabel();
            });
            row.getChildren().addAll(name, useButton, removeButton);
            accountListBox.getChildren().add(UiUtil.card(row));
        }
    }

    private void startSignIn() {
        LauncherSettings settings = ctx.settings.settings();
        if (settings.microsoftClientId == null || settings.microsoftClientId.isBlank()) {
            UiUtil.error("Set up sign-in first", "No Microsoft application client ID is configured yet. Go to Settings and "
                    + "add one - BUILD.md explains how to register a free Azure AD application to get one.");
            return;
        }

        Stage dialog = new Stage(StageStyle.UNDECORATED);
        dialog.initModality(Modality.APPLICATION_MODAL);
        Label codeLabel = new Label("Requesting a sign-in code...");
        codeLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label instructions = new Label();
        instructions.setWrapText(true);
        instructions.getStyleClass().add("field-label");
        Button openBrowser = new Button("Open sign-in page");
        openBrowser.getStyleClass().add("button-primary");
        openBrowser.setDisable(true);
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setMaxSize(28, 28);
        Button cancel = UiUtil.secondaryButton("Cancel");

        VBox box = new VBox(14, codeLabel, instructions, openBrowser, spinner, cancel);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(28));
        box.getStyleClass().add("app-root");
        box.setStyle(box.getStyle() + "-fx-background-color: #1b1e25;");
        dialog.setScene(new javafx.scene.Scene(box, 380, 300));
        dialog.getScene().getStylesheets().add(getClass().getResource("/com/nimbusclient/launcher/style.css").toExternalForm());

        final boolean[] cancelled = {false};
        cancel.setOnAction(e -> {
            cancelled[0] = true;
            dialog.close();
        });

        dialog.show();

        UiUtil.runAsync(ctx.ioExecutor, () -> {
            MicrosoftAuthService.DeviceCodeInfo device = ctx.authService.requestDeviceCode(settings.microsoftClientId);
            Platform.runLater(() -> {
                codeLabel.setText(device.userCode());
                instructions.setText("Go to " + device.verificationUri() + " on any device and enter the code above. "
                        + "This window will continue automatically once you've signed in.");
                openBrowser.setDisable(false);
                openBrowser.setOnAction(e -> openInBrowser(device.verificationUri()));
            });
            String[] tokens = ctx.authService.pollForToken(settings.microsoftClientId, device, waitedSeconds -> {
            });
            if (cancelled[0]) {
                return null;
            }
            return ctx.authService.completeLoginChain(tokens[0], tokens[1]);
        }, session -> {
            dialog.close();
            if (session == null) {
                return;
            }
            LauncherSettings s = ctx.settings.settings();
            s.accounts.removeIf(a -> a.minecraftUuid.equals(session.account().minecraftUuid));
            s.accounts.add(session.account());
            s.selectedAccountUuid = session.account().minecraftUuid;
            ctx.settings.save();
            refreshAccountList();
            home.refreshAccountLabel();
            UiUtil.info("Signed in", "Signed in as " + session.account().username + ".");
        }, error -> {
            dialog.close();
            if (!cancelled[0]) {
                UiUtil.error("Sign-in failed", error.getMessage());
            }
        });
    }

    private void openInBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            } else {
                UiUtil.info("Open manually", "Open this address in your browser: " + url);
            }
        } catch (Exception e) {
            UiUtil.info("Open manually", "Open this address in your browser: " + url);
        }
    }
}
