package sample.service;

import sample.model.Sale;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class SalesService {

    private static final Object FILE_LOCK = new Object();
    private final String filePath = "Data/sales.txt";

    public List<Sale> loadSales() {

        synchronized (FILE_LOCK) {
            List<Sale> sales = new ArrayList<>();
            File file = new File(filePath);
            if (!file.exists()) {
                return sales;
            }

            try (BufferedReader reader =
                         new BufferedReader(new FileReader(file))) {

                String line;

                while ((line = reader.readLine()) != null) {

                    String[] parts = line.split(",");

                    sales.add(new Sale(
                            parts[0],
                            Double.parseDouble(parts[1]),
                            Integer.parseInt(parts[2])
                    ));
                }

            } catch (IOException e) {
                e.printStackTrace();
            }

            return sales;
        }
    }

    public boolean addSale(Sale sale) {

        synchronized (FILE_LOCK) {
            try (BufferedWriter writer =
                         new BufferedWriter(new FileWriter(filePath, true))) {

                writer.write(
                        sale.getMedicineName() + "," +
                        sale.getPrice() + "," +
                        sale.getAmountSold()
                );

                writer.newLine();
                return true;

            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }
        }
    }
}