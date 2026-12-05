package sample.service;

import sample.model.Sale;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

public class SalesService {

    private static final String SALES_FILE_PATH = "Data/sales.txt";

    public List<Sale> loadSales() {

        synchronized (FileStorageLock.LOCK) {
            List<Sale> sales = new ArrayList<>();
            File salesFile = new File(SALES_FILE_PATH);
            if (!salesFile.exists()) {
                return sales;
            }

            try (BufferedReader reader =
                         new BufferedReader(new FileReader(salesFile))) {

                String record;

                while ((record = reader.readLine()) != null) {

                    String[] fields = record.split(",");

                    sales.add(new Sale(
                            fields[0],
                            Double.parseDouble(fields[1]),
                            Integer.parseInt(fields[2])
                    ));
                }

            } catch (IOException e) {
                e.printStackTrace();
            }

            return sales;
        }
    }

    public boolean addSale(Sale sale) {

        synchronized (FileStorageLock.LOCK) {
            File salesFile = new File(SALES_FILE_PATH);

            try (BufferedWriter writer =
                         new BufferedWriter(
                                 new FileWriter(SALES_FILE_PATH, true))) {
                writeRecordSeparatorIfNeeded(writer, salesFile);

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

    private static void writeRecordSeparatorIfNeeded(
            BufferedWriter writer,
            File salesFile) throws IOException {
        if (salesFile.length() == 0) {
            return;
        }

        try (RandomAccessFile reader = new RandomAccessFile(salesFile, "r")) {
            reader.seek(reader.length() - 1);
            int lastCharacter = reader.read();
            if (lastCharacter != '\n' && lastCharacter != '\r') {
                writer.newLine();
            }
        }
    }
}
