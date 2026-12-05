
package sample.controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;

import sample.model.Medicine;
import sample.service.FileStorageLock;
import sample.service.MedicineService;
import sample.view.AddMedicineView;
import sample.view.EditMedicineView;
import sample.view.MedicinesPageView;
import sample.view.SettingsView;
import sample.view.MedicineView;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.Label;

public class MedicineController {

    private final MedicineView view;
    private final MedicineService service;

    private final ObservableList<Medicine> allMedicines;

    private final List<MedicinesPageView> openMedicinesPages =
            new ArrayList<>();

    public MedicineController() {

        view = new MedicineView();

        service = new MedicineService();

        allMedicines = FXCollections.observableArrayList(
                service.loadMedicines()
        );

        view.getMedicineTable().setItems(allMedicines);

        System.out.println("Medicines loaded: " + allMedicines.size());

        updateMainStatistics();

        setupSearch();
        setupAddButton();
        setupEditButton();
        setupMedicinesButton();
        setupReportsButton();
        setupSalesButton();
        setupSettingsButton();
    }

    // =========================================================
    // STATISTICS
    // =========================================================

    private void updateMainStatistics() {

        int total = allMedicines.size();
        int available = 0;
        int outOfStock = 0;

        for (Medicine medicine : allMedicines) {

            if (medicine.getQuantity() > 0) {
                available++;
            } else {
                outOfStock++;
            }
        }

        view.updateStatistics(total, available, outOfStock);
    }

    // =========================================================
    // MEDICINES BUTTON
    // =========================================================

    private void setupMedicinesButton() {

        view.getMedicinesButton().setOnAction(event -> {

            MedicinesPageView pageView =
                    new MedicinesPageView(allMedicines);

            pageView.refreshStatistics(allMedicines);

            openMedicinesPages.add(pageView);

            pageView.getStage().setOnHidden(e -> {
                openMedicinesPages.remove(pageView);
            });

            pageView.getSearchField()
                    .textProperty()
                    .addListener((observable, oldValue, newValue) -> {
                        filterPageMedicines(pageView, newValue);
                    });

            pageView.getSearchButton().setOnAction(e -> {
                filterPageMedicines(
                        pageView,
                        pageView.getSearchField().getText()
                );
            });

            pageView.show();
        });
    }

    private void filterPageMedicines(
            MedicinesPageView pageView,
            String searchText) {

        ObservableList<Medicine> filtered =
                FXCollections.observableArrayList();

        String search = searchText.toLowerCase().trim();

        for (Medicine medicine : allMedicines) {

            if (medicine.getName().toLowerCase().startsWith(search)) {
                filtered.add(medicine);
            }
        }

        pageView.getMedicineTable().setItems(filtered);
    }

    private void refreshOpenMedicinesPages() {

        for (MedicinesPageView pageView : openMedicinesPages) {

            pageView.refreshStatistics(allMedicines);

            filterPageMedicines(
                    pageView,
                    pageView.getSearchField().getText()
            );

            pageView.getMedicineTable().refresh();
        }
    }

    // =========================================================
    // SEARCH
    // =========================================================

    private void setupSearch() {

        view.getSearchField()
                .textProperty()
                .addListener((observable, oldValue, newValue) -> {
                    filterMedicines(newValue);
                });
    }

    private void filterMedicines(String searchText) {

        ObservableList<Medicine> filtered =
                FXCollections.observableArrayList();

        String search = searchText.toLowerCase().trim();

        for (Medicine medicine : allMedicines) {

            if (medicine.getName().toLowerCase().startsWith(search)) {
                filtered.add(medicine);
            }
        }

        view.getMedicineTable().setItems(filtered);
    }

    // =========================================================
    // ADD MEDICINE
    // =========================================================

    private void setupAddButton() {

        view.getAddButton().setOnAction(event -> {
            addMedicine();
        });
    }

    private void addMedicine() {

        AddMedicineView addView = new AddMedicineView();

        addView.getSaveButton().setOnAction(event -> {
            saveNewMedicine(addView);
        });

        addView.getCancelButton().setOnAction(event -> {
            addView.getStage().close();
        });

        addView.show();
    }

    private void saveNewMedicine(AddMedicineView addView) {

        try {

            String name = addView.getNameField().getText().trim();

            String priceText = addView.getPriceField().getText().trim();

            String quantityText = addView.getQuantityField().getText().trim();

            if (name.isEmpty()) {
                showAlert("Invalid Data", "Medicine name cannot be empty.");
                return;
            }

            double price = Double.parseDouble(priceText);

            if (!Double.isFinite(price) || price < 0) {
                showAlert(
                        "Invalid Data",
                        "Price must be a finite, non-negative number."
                );
                return;
            }

            int quantity = Integer.parseInt(quantityText);

            if (quantity < 0) {
                showAlert("Invalid Data", "Quantity cannot be negative.");
                return;
            }

            Medicine medicine = new Medicine(name, price, quantity);

            Thread addThread = new Thread(() -> {
                try {
                    synchronized (FileStorageLock.LOCK) {
                        boolean added =
                                service.addMedicineWithSynchronization(medicine);

                        Platform.runLater(() -> {
                            if (!added) {
                                addView.getSaveButton().setDisable(false);
                                addView.getCancelButton().setDisable(false);
                                showAlert(
                                        "Save Failed",
                                        "The medicine may already exist or the inventory file could not be updated."
                                );
                                return;
                            }

                            allMedicines.add(medicine);

                            view.getMedicineTable().setItems(allMedicines);
                            view.getMedicineTable().refresh();

                            updateMainStatistics();
                            refreshOpenMedicinesPages();

                            addView.getStage().close();

                            showAlert("Success", "Medicine added successfully.");
                        });
                    }
                } catch (RuntimeException e) {
                    Platform.runLater(() -> {
                        addView.getSaveButton().setDisable(false);
                        addView.getCancelButton().setDisable(false);
                        showAlert("Save Failed", e.getMessage());
                    });
                }
            });

            addThread.setDaemon(true);
            addView.getSaveButton().setDisable(true);
            addView.getCancelButton().setDisable(true);
            addThread.start();

        } catch (NumberFormatException e) {

            showAlert(
                    "Invalid Data",
                    "Price must be a number and quantity must be an integer."
            );
        }
    }

    // =========================================================
    // EDIT MEDICINE
    // =========================================================

    private void setupEditButton() {

        view.getEditButton().setOnAction(event -> {
            editSelectedMedicine();
        });
    }

    private void editSelectedMedicine() {

        Medicine selectedMedicine =
                view.getMedicineTable()
                        .getSelectionModel()
                        .getSelectedItem();

        if (selectedMedicine == null) {
            showAlert(
                    "No Medicine Selected",
                    "Please select a medicine first."
            );
            return;
        }

        EditMedicineView editView =
                new EditMedicineView(selectedMedicine);

        editView.getSaveButton().setOnAction(event -> {
            saveEditedMedicine(selectedMedicine, editView);
        });

        editView.getCancelButton().setOnAction(event -> {
            editView.getStage().close();
        });

        editView.show();
    }

    private void saveEditedMedicine(
            Medicine oldMedicine,
            EditMedicineView editView) {

        try {

            String name = editView.getNameField().getText().trim();

            double price = Double.parseDouble(
                    editView.getPriceField().getText().trim()
            );

            int quantity = Integer.parseInt(
                    editView.getQuantityField().getText().trim()
            );

            if (name.isEmpty()) {
                showAlert("Invalid Data", "Medicine name cannot be empty.");
                return;
            }

            if (!Double.isFinite(price) || price < 0) {
                showAlert(
                        "Invalid Data",
                        "Price must be a finite, non-negative number."
                );
                return;
            }

            if (quantity < 0) {
                showAlert("Invalid Data", "Quantity cannot be negative.");
                return;
            }

            Medicine updatedMedicine =
                    new Medicine(name, price, quantity);

            Thread editThread = new Thread(() -> {
                try {
                    synchronized (FileStorageLock.LOCK) {
                        boolean updated =
                                service.updateMedicineWithSynchronization(
                                        oldMedicine,
                                        updatedMedicine
                                );

                        Platform.runLater(() -> {
                            if (!updated) {
                                editView.getSaveButton().setDisable(false);
                                editView.getCancelButton().setDisable(false);
                                showAlert(
                                        "Update Failed",
                                        "The medicine may already exist or the inventory file could not be updated."
                                );
                                return;
                            }

                            int index = allMedicines.indexOf(oldMedicine);

                            if (index != -1) {
                                allMedicines.set(index, updatedMedicine);
                            }

                            view.getMedicineTable().refresh();

                            updateMainStatistics();
                            refreshOpenMedicinesPages();

                            editView.getStage().close();

                            showAlert(
                                    "Success",
                                    "Medicine updated successfully."
                            );
                        });
                    }
                } catch (RuntimeException e) {
                    Platform.runLater(() -> {
                        editView.getSaveButton().setDisable(false);
                        editView.getCancelButton().setDisable(false);
                        showAlert("Update Failed", e.getMessage());
                    });
                }
            });

            editThread.setDaemon(true);
            editView.getSaveButton().setDisable(true);
            editView.getCancelButton().setDisable(true);
            editThread.start();

        } catch (NumberFormatException e) {

            showAlert(
                    "Invalid Data",
                    "Price must be a number and quantity must be an integer."
            );
        }
    }

    // =========================================================
    // ALERT
    // =========================================================

    
     
private void showAlert(String title, String message) {

    Alert alert = new Alert(Alert.AlertType.INFORMATION);

    alert.setTitle(title);
    alert.setHeaderText(null);

    Label messageLabel = new Label(message);
    messageLabel.setStyle(
            "-fx-text-fill: black;" +
            "-fx-font-size: 14px;"
    );
    messageLabel.setWrapText(true);
    messageLabel.setMinWidth(300);

    alert.getDialogPane().setContent(messageLabel);
    alert.getDialogPane().setMinHeight(100);

    alert.showAndWait();
}


    // =========================================================
    // REPORTS BUTTON
    // =========================================================

    private void setupReportsButton() {

        view.getReportsButton().setOnAction(event -> {

            ReportsController reportsController =
                    new ReportsController(allMedicines);

            reportsController.openReports();
        });
    }

    // =========================================================
    // SALES BUTTON
    // =========================================================

    private void setupSalesButton() {

        view.getSalesButton().setOnAction(event -> {
            new SalesController(allMedicines);
        });
    }

    // =========================================================
    // GET VIEW
    // =========================================================

    public MedicineView getView() {
        return view;
    }

    // =========================================================
    // SETTINGS BUTTON
    // =========================================================

    private void setupSettingsButton() {

        view.getSettingsButton().setOnAction(event -> {

            String userName = view.getUserName();

            SettingsView settingsView =
                    new SettingsView(userName, view);

            settingsView.show();
        });
    }
}

