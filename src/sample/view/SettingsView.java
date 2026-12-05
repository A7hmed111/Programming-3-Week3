
package sample.view;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import sample.service.UserService;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class SettingsView {

    private Stage stage;

    private PasswordField oldPasswordField;
    private PasswordField newPasswordField;
    private PasswordField confirmPasswordField;

    private TextField pharmacyNameField;

    private final String userName;
    private final MedicineView medicineView;

    private final UserService userService = new UserService();

    private final String settingsFile = "Data/pharmacy.txt";

    public SettingsView(String userName, MedicineView medicineView) {
        this.userName = userName;
        this.medicineView = medicineView;
        stage = new Stage();
    }

    public void show() {

        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));

        Label title = new Label("Settings");

        Label pharmacyLabel = new Label("Pharmacy Name");

        pharmacyNameField = new TextField();
        pharmacyNameField.setPromptText("Enter Pharmacy Name");

        loadPharmacyName();

        oldPasswordField = new PasswordField();
        oldPasswordField.setPromptText("Enter Current Password");

        newPasswordField = new PasswordField();
        newPasswordField.setPromptText("Enter New Password");

        confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Confirm New Password");

        Button savePharmacyButton = new Button("Save Pharmacy Name");
        Button saveButton = new Button("Change Password");
        Button clearButton = new Button("Clear Fields");
        Button aboutButton = new Button("About Application");
        Button closeButton = new Button("Close");

        savePharmacyButton.setOnAction(event -> savePharmacyName());

        saveButton.setOnAction(event -> changePassword());

        clearButton.setOnAction(event -> clearFields());

        aboutButton.setOnAction(event -> showAbout());

        closeButton.setOnAction(event -> stage.close());

        layout.getChildren().addAll(
                title,
                pharmacyLabel,
                pharmacyNameField,
                savePharmacyButton,
                oldPasswordField,
                newPasswordField,
                confirmPasswordField,
                saveButton,
                clearButton,
                aboutButton,
                closeButton
        );

        Scene scene = new Scene(layout, 400, 500);

        stage.setTitle("Settings");
        stage.setScene(scene);
        stage.show();
    }

    // =========================================
    // LOAD PHARMACY NAME
    // =========================================

    private void loadPharmacyName() {

        try (BufferedReader reader =
                     new BufferedReader(new FileReader(settingsFile))) {

            String name = reader.readLine();

            if (name != null && !name.trim().isEmpty()) {
                pharmacyNameField.setText(name);
            } else {
                pharmacyNameField.setText("FCI PHARMA CARE");
            }

        } catch (IOException e) {

            pharmacyNameField.setText("FCI PHARMA CARE");
        }
    }

    // =========================================
    // SAVE PHARMACY NAME
    // =========================================

    private void savePharmacyName() {

        String pharmacyName = pharmacyNameField.getText().trim();

        if (pharmacyName.isEmpty()) {
            showAlert("Error", "Pharmacy name cannot be empty!");
            return;
        }

        try (BufferedWriter writer =
                     new BufferedWriter(new FileWriter(settingsFile))) {

            writer.write(pharmacyName);

            medicineView.setPharmacyName(pharmacyName);

            showAlert("Success", "Pharmacy name saved successfully!");

        } catch (IOException e) {

            showAlert("Error", "Could not save pharmacy name!");
        }
    }

    // =========================================
    // CHANGE PASSWORD
    // =========================================

    private void changePassword() {

        String oldPassword = oldPasswordField.getText();
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (oldPassword.isEmpty() || newPassword.isEmpty()
                || confirmPassword.isEmpty()) {

            showAlert("Error", "Please fill all fields!");
            return;
        }

        if (newPassword.length() < 4) {
            showAlert("Error", "Password must be at least 4 characters!");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            showAlert("Error", "New passwords do not match!");
            return;
        }

        boolean changed = userService.changePassword(
                userName,
                oldPassword,
                newPassword
        );

        if (changed) {

            showAlert("Success", "Password changed successfully!");

            stage.close();

        } else {

            showAlert(
                    "Error",
                    "Current password is incorrect or the password could not be saved."
            );
        }
    }

    // =========================================
    // CLEAR FIELDS
    // =========================================

    private void clearFields() {

        oldPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
    }

    // =========================================
    // ABOUT
    // =========================================

    private void showAbout() {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("About Application");
        alert.setHeaderText("Pharmacy Management System");

        alert.setContentText(
                "This application helps manage pharmacy medicines.\n\n" +
                "Version: 1.0\n" +
                "Developed using Java and JavaFX."
        );

        alert.showAndWait();
    }

    // =========================================
    // ALERT
    // =========================================

    private void showAlert(String title, String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}

