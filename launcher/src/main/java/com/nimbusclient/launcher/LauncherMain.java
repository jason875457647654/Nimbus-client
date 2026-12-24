package com.nimbusclient.launcher;

import com.nimbusclient.launcher.ui.MainView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class LauncherMain extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        stage.initStyle(StageStyle.TRANSPARENT);

        MainView mainView = new MainView(stage);
        mainView.setEffect(new DropShadow(18, Color.rgb(0, 0, 0, 0.5)));

        Scene scene = new Scene(mainView, 1040, 680);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(getClass().getResource("/com/nimbusclient/launcher/style.css").toExternalForm());

        stage.setScene(scene);
        stage.setTitle("Nimbus Client");
        stage.setMinWidth(860);
        stage.setMinHeight(560);
        stage.show();

        stage.setOnCloseRequest(e -> {
            AppContext.INSTANCE.ioExecutor.shutdownNow();
            Platform.exit();
            System.exit(0);
        });
    }
}
