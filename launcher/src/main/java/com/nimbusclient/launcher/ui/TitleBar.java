package com.nimbusclient.launcher.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

/** A minimal custom title bar (drag-to-move, minimize, close) since the stage itself is undecorated. */
public class TitleBar extends HBox {

    private double dragOffsetX;
    private double dragOffsetY;

    public TitleBar(Stage stage) {
        getStyleClass().add("title-bar");

        Label title = new Label("Nimbus Client");
        title.getStyleClass().add("title-bar-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button minimize = new Button("\u2013");
        minimize.getStyleClass().add("window-button");
        minimize.setOnAction(e -> stage.setIconified(true));

        Button close = new Button("\u2715");
        close.getStyleClass().addAll("window-button", "close-button");
        close.setOnAction(e -> stage.close());

        getChildren().addAll(title, spacer, minimize, close);
        setPadding(new Insets(0));

        setOnMousePressed(e -> {
            dragOffsetX = e.getSceneX();
            dragOffsetY = e.getSceneY();
        });
        setOnMouseDragged(e -> {
            stage.setX(e.getScreenX() - dragOffsetX);
            stage.setY(e.getScreenY() - dragOffsetY);
        });
    }
}
