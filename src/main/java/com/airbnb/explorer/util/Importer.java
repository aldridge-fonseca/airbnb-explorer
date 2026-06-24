package com.airbnb.explorer.util;

import com.airbnb.explorer.model.Listing;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.InsertManyOptions;
import org.bson.Document;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads listings.csv and bulk-inserts documents into MongoDB. Each row becomes
 * a document with a GeoJSON Point derived from the latitude/longitude columns
 * so that a 2dsphere index can be created afterward.
 *
 * Run standalone:
 *   mvn compile exec:java -Dexec.mainClass="com.airbnb.explorer.util.Importer" \
 *       -Dexec.args="data/listings.csv"
 *
 * Or invoke from the CLI menu (option 0).
 */
public class Importer {

    private static final int BATCH_SIZE = 1000;

    private final MongoCollection<Document> collection;

    public Importer(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    /**
     * Imports the CSV file at the given path into the configured collection.
     * Drops the collection first so repeated imports produce a clean dataset.
     *
     * @param csvPath path to listings.csv
     * @return number of documents inserted
     */
    public int importCsv(String csvPath) {
        Path path = Paths.get(csvPath);
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("CSV file not found: " + path.toAbsolutePath());
        }

        System.out.println("Dropping existing collection for a clean import...");
        collection.drop();

        int total = 0;
        List<Document> batch = new ArrayList<>(BATCH_SIZE);

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IllegalArgumentException("CSV file is empty: " + path);
            }

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                Listing listing = parseLine(line);
                if (listing != null) {
                    batch.add(listing.toDocument());
                    if (batch.size() >= BATCH_SIZE) {
                        collection.insertMany(batch, new InsertManyOptions().ordered(false));
                        total += batch.size();
                        System.out.printf("  Inserted %d documents...%n", total);
                        batch.clear();
                    }
                }
            }

            if (!batch.isEmpty()) {
                collection.insertMany(batch, new InsertManyOptions().ordered(false));
                total += batch.size();
            }

            System.out.printf("Import complete. %d documents inserted into %s.%n",
                    total, collection.getNamespace().getFullName());
            return total;

        } catch (IOException e) {
            throw new RuntimeException("Failed to read CSV: " + e.getMessage(), e);
        }
    }

    /**
     * Parses a single CSV line into a Listing. Handles quoted fields that may
     * contain commas. Returns null for malformed rows.
     */
    static Listing parseLine(String line) {
        List<String> fields = splitCsv(line);
        if (fields.size() < 18) return null;

        try {
            String id = fields.get(0);
            String name = fields.get(1);
            long hostId = parseLong(fields.get(2));
            String hostName = fields.get(3);
            String neighbourhoodGroup = emptyToNull(fields.get(4));
            String neighbourhood = fields.get(5);
            double latitude = parseDouble(fields.get(6));
            double longitude = parseDouble(fields.get(7));
            String roomType = fields.get(8);
            double price = parseDouble(fields.get(9));
            int minimumNights = parseInt(fields.get(10));
            int numberOfReviews = parseInt(fields.get(11));
            String lastReview = emptyToNull(fields.get(12));
            Double reviewsPerMonth = emptyToNullDouble(fields.get(13));
            int calculatedHostListingsCount = parseInt(fields.get(14));
            int availability365 = parseInt(fields.get(15));
            int numberOfReviewsLtm = parseInt(fields.get(16));
            String license = emptyToNull(fields.get(17));

            return new Listing(id, name, hostId, hostName, neighbourhoodGroup,
                    neighbourhood, latitude, longitude, roomType, price,
                    minimumNights, numberOfReviews, lastReview, reviewsPerMonth,
                    calculatedHostListingsCount, availability365,
                    numberOfReviewsLtm, license);
        } catch (Exception e) {
            System.err.println("  Skipping malformed row: " + e.getMessage());
            return null;
        }
    }

    /**
     * Splits a CSV line respecting double-quoted fields. A quoted field may
     * contain commas and escaped quotes ("").
     */
    static List<String> splitCsv(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    result.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        result.add(current.toString());
        return result;
    }

    private static String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    private static Double emptyToNullDouble(String s) {
        String cleaned = emptyToNull(s);
        return cleaned != null ? Double.parseDouble(cleaned) : null;
    }

    private static long parseLong(String s) {
        String cleaned = s.trim();
        return cleaned.isEmpty() ? 0L : Long.parseLong(cleaned);
    }

    private static double parseDouble(String s) {
        String cleaned = s.trim();
        return cleaned.isEmpty() ? 0.0 : Double.parseDouble(cleaned);
    }

    private static int parseInt(String s) {
        String cleaned = s.trim();
        return cleaned.isEmpty() ? 0 : Integer.parseInt(cleaned);
    }

    /**
     * Standalone entry point for running the importer directly.
     */
    public static void main(String[] args) {
        String csvPath = args.length > 0 ? args[0] : "data/listings.csv";

        try (MongoConfig config = MongoConfig.create()) {
            Importer importer = new Importer(config.getCollection());
            int count = importer.importCsv(csvPath);
            System.out.printf("Done. %d listings loaded.%n", count);
        } catch (Exception e) {
            System.err.println("Import failed: " + e.getMessage());
            System.exit(1);
        }
    }
}
