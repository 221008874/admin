// File: HelloController.java
package org.boda.admin;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.RotateTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.boda.admin.RemoteApiClient.API.AdminAPIImpl;
import org.boda.admin.RemoteApiClient.API.RemoteAdminAPI;
import org.boda.admin.RemoteApiClient.API.ServerConfig;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class HelloController {

    @FXML
    private ImageView wellcome_logo;
    private boolean setupCompleted = false;

    @FXML
    public void initialize() {
        // Fade-in Animation
        FadeTransition fadeIn = new FadeTransition(Duration.seconds(1), wellcome_logo);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.setCycleCount(1);
        fadeIn.setAutoReverse(false);

        // Rotation Animation
        RotateTransition rotate = new RotateTransition(Duration.seconds(5), wellcome_logo);
        rotate.setByAngle(360);
        rotate.setCycleCount(Timeline.INDEFINITE);
        rotate.setAutoReverse(true);

        // Start animations
        fadeIn.play();
        rotate.play();
        // After 5 seconds: stop animation and navigate
        Timeline navigationTimeline = new Timeline(new KeyFrame(Duration.seconds(5), event -> {
            try {
                RemoteAdminAPI adminAPI = new AdminAPIImpl();
                if (adminAPI.isAdminExists()) {
                    HelloApplication.setRoot("LoginAndReg/Login");
                } else {
                    HelloApplication.setRoot("LoginAndReg/Reg");
                }
            } catch (IOException e) {
                e.printStackTrace();
                // Fallback to registration
                try {
                    HelloApplication.setRoot("LoginAndReg/Reg");
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }
        }));
        navigationTimeline.play();
    }


}