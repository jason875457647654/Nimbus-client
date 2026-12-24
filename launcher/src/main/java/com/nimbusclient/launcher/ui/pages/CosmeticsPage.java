package com.nimbusclient.launcher.ui.pages;

import com.nimbusclient.common.config.CosmeticSelection;
import com.nimbusclient.common.util.JsonIO;
import com.nimbusclient.launcher.model.LauncherProfile;
import com.nimbusclient.launcher.ui.LauncherPage;
import com.nimbusclient.launcher.ui.UiUtil;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CosmeticsPage implements LauncherPage {

    // Original, placeholder cosmetic IDs - not copies of any existing client's cosmetics.
    // Actual artwork/models for these don't exist yet; this page just records the player's
    // choice so the mod (and, if a server adds one later, a network layer) has something
    // real to read.
    private static final List<String> CAPES = List.of("none", "Nimbus Drift", "Ember Trail", "Starlight Weave");
    private static final List<String> WINGS = List.of("none", "Glass Glider", "Monarch Wings");
    private static final List<String> EMOTES = List.of("Wave", "Bow", "Dance", "Salute");

    private final HomePage home;
    private final VBox root = new VBox(16);
    private final ChoiceBox<String> capeChoice = new ChoiceBox<>();
    private final ChoiceBox<String> wingsChoice = new ChoiceBox<>();
    private final List<CheckBox> emoteBoxes = new ArrayList<>();

    public CosmeticsPage(HomePage home) {
        this.home = home;
        root.setPadding(new Insets(0));

        VBox header = new VBox(4, UiUtil.pageTitle("Cosmetics"),
                UiUtil.subtitle("These are only visible to you right now: showing a cape or emote on other players needs a matching "
                        + "server-side component, which this client-only mod doesn't include yet. Your selection is still saved, "
                        + "so it's ready the moment server support exists."));

        capeChoice.getItems().setAll(CAPES);
        wingsChoice.getItems().setAll(WINGS);

        VBox emoteBox = new VBox(6);
        for (String emote : EMOTES) {
            CheckBox box = new CheckBox(emote);
            emoteBoxes.add(box);
            emoteBox.getChildren().add(box);
        }

        VBox form = UiUtil.card(
                UiUtil.fieldLabel("Cape"), capeChoice,
                UiUtil.fieldLabel("Wings"), wingsChoice,
                UiUtil.fieldLabel("Equipped emotes"), emoteBox
        );

        var saveButton = UiUtil.primaryButton("Save");
        saveButton.setOnAction(e -> save());

        root.getChildren().addAll(header, form, saveButton);
    }

    @Override
    public Node node() {
        return root;
    }

    @Override
    public void onShown() {
        load();
    }

    private Path cosmeticsFile() {
        LauncherProfile profile = home.selectedProfile();
        if (profile == null) {
            return null;
        }
        return home.gameDirFor(profile).resolve("config").resolve("nimbusclient").resolve("cosmetics.json");
    }

    private void load() {
        Path file = cosmeticsFile();
        if (file == null) {
            return;
        }
        CosmeticSelection selection = JsonIO.readOrDefault(file, CosmeticSelection.class, new CosmeticSelection());
        capeChoice.setValue(selection.capeId == null || selection.capeId.isBlank() ? "none" : selection.capeId);
        wingsChoice.setValue(selection.wingsId == null || selection.wingsId.isBlank() ? "none" : selection.wingsId);
        for (CheckBox box : emoteBoxes) {
            box.setSelected(selection.equippedEmotes != null && selection.equippedEmotes.contains(box.getText()));
        }
    }

    private void save() {
        Path file = cosmeticsFile();
        if (file == null) {
            UiUtil.error("No profile selected", "Select a profile on the Home page first.");
            return;
        }
        CosmeticSelection selection = new CosmeticSelection();
        selection.capeId = capeChoice.getValue();
        selection.wingsId = wingsChoice.getValue();
        selection.equippedEmotes = new ArrayList<>();
        for (CheckBox box : emoteBoxes) {
            if (box.isSelected()) {
                selection.equippedEmotes.add(box.getText());
            }
        }
        try {
            JsonIO.write(file, selection);
            UiUtil.info("Saved", "Cosmetic selection saved for this profile.");
        } catch (IOException e) {
            UiUtil.error("Couldn't save", e.getMessage());
        }
    }
}
