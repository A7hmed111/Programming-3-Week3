package sample.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import sample.model.Medicine;
import sample.model.Sale;
import sample.service.FileStorageLock;
import sample.service.MedicineService;
import sample.service.SalesService;
import sample.view.SalesView;

public class SalesController {

    private final ObservableList<Medicine> medicines;
    private final ObservableList<Sale> sales;
    private final MedicineService medicineService;
    private final SalesService salesService;
    private final SalesView view;
    private final Runnable onSaleCompleted;

    public SalesController(ObservableList<Medicine> medicines) {
        this(medicines, null);
    }

    public SalesController(
            ObservableList<Medicine> medicines,
            Runnable onSaleCompleted) {

        this.medicines = medicines;
        this.onSaleCompleted = onSaleCompleted;

        medicineService = new MedicineService();
        salesService = new SalesService();

        sales = FXCollections.observableArrayList(
                salesService.loadSales()
        );

        view = new SalesView(sales);

        refreshMedicineBox();
        updateTotal();

        view.getSellButton().setOnAction(event -> sellMedicine());

        view.show();
    }

    private void refreshMedicineBox() {

        view.getMedicineBox().getItems().clear();

        for (Medicine medicine : medicines) {
            view.getMedicineBox().getItems().add(
                    medicine.getName()
            );
        }
    }

    private void sellMedicine() {

        String name = view.getMedicineBox().getValue();

        if (name == null) {
            showAlert("Please select a medicine.");
            return;
        }

        try {

            int amount = Integer.parseInt(
                    view.getQuantityField().getText()
            );

            if (amount <= 0) {
                showAlert("Amount must be greater than zero.");
                return;
            }

            Medicine selected = null;

            for (Medicine medicine : medicines) {
                if (medicine.getName().equals(name)) {
                    selected = medicine;
                    break;
                }
            }

            if (selected == null || amount > selected.getQuantity()) {
                showAlert("Not enough stock available.");
                return;
            }

            Medicine updated = new Medicine(
                    selected.getName(),
                    selected.getPrice(),
                    selected.getQuantity() - amount
            );
            Medicine selectedMedicine = selected;

            Sale sale = new Sale(
                    selectedMedicine.getName(),
                    selectedMedicine.getPrice(),
                    amount
            );

            view.getSellButton().setDisable(true);

            Thread saleThread = new Thread(() -> {
                boolean saleCompleted = false;
                String resultMessage = "Sale failed.";

                synchronized (FileStorageLock.LOCK) {
                    boolean stockUpdated = false;
                    boolean saleRecorded = false;

                    try {
                        stockUpdated = medicineService.updateMedicine(
                                selectedMedicine,
                                updated
                        );

                        if (!stockUpdated) {
                            resultMessage =
                                    "The stock changed or could not be saved. Please try again.";
                        } else {
                            saleRecorded = salesService.addSale(sale);

                            if (saleRecorded) {
                                saleCompleted = true;
                                resultMessage = "Sale completed successfully.";
                            } else {
                                boolean stockRestored =
                                        medicineService.updateMedicine(
                                                updated,
                                                selectedMedicine
                                        );
                                resultMessage = stockRestored
                                        ? "The sale could not be recorded. Stock was restored."
                                        : "The sale could not be recorded and stock could not be restored. Check the inventory file.";
                            }
                        }
                    } catch (RuntimeException e) {
                        if (stockUpdated && !saleRecorded) {
                            boolean stockRestored =
                                    medicineService.updateMedicine(
                                            updated,
                                            selectedMedicine
                                    );
                            resultMessage = stockRestored
                                    ? "Sale failed and stock was restored: " + e.getMessage()
                                    : "Sale failed and stock could not be restored. Check the inventory file.";
                        } else if (saleRecorded) {
                            resultMessage =
                                    "The sale was recorded, but the display could not be refreshed: "
                                            + e.getMessage();
                        } else {
                            resultMessage = "Sale failed: " + e.getMessage();
                        }
                    }

                    boolean completed = saleCompleted;
                    String message = resultMessage;

                    Platform.runLater(() -> {
                        view.getSellButton().setDisable(false);

                        if (!completed) {
                            showAlert(message);
                            return;
                        }

                        int index = medicines.indexOf(selectedMedicine);
                        if (index == -1) {
                            for (int i = 0; i < medicines.size(); i++) {
                                if (medicines.get(i).getName().equalsIgnoreCase(
                                        updated.getName())) {
                                    index = i;
                                    break;
                                }
                            }
                        }
                        if (index != -1) {
                            medicines.set(index, updated);
                        }

                        sales.add(sale);
                        view.getSalesTable().refresh();
                        updateTotal();
                        view.getQuantityField().clear();

                        if (onSaleCompleted != null) {
                            onSaleCompleted.run();
                        }

                        showAlert(message);
                    });
                }
            });

            saleThread.setDaemon(true);
            saleThread.setName("medicine-sale");
            saleThread.start();

        } catch (NumberFormatException e) {
            showAlert("Enter a valid quantity.");
        }
    }

    private void updateTotal() {

        double total = 0;

        for (Sale sale : sales) {
            total += sale.getTotalPrice();
        }

        view.updateTotal(total);
    }

    private void showAlert(String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}