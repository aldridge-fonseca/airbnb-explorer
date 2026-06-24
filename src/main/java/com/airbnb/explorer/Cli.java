package com.airbnb.explorer;

import com.airbnb.explorer.model.Listing;
import com.airbnb.explorer.service.AggregationService;
import com.airbnb.explorer.service.GeoService;
import com.airbnb.explorer.service.IndexAnalysisService;
import com.airbnb.explorer.service.ListingService;
import com.airbnb.explorer.service.SearchService;
import com.airbnb.explorer.util.Importer;
import com.airbnb.explorer.util.MongoConfig;
import org.bson.Document;

import java.util.InputMismatchException;
import java.util.List;
import java.util.Scanner;

/**
 * Command-line interface for Airbnb Explorer. Presents a menu of CRUD,
 * aggregation, geospatial, text search, and indexing analysis operations
 * against a MongoDB collection of San Francisco Airbnb listings.
 */
public class Cli {

    private final MongoConfig mongoConfig;
    private final ListingService listingService;
    private final AggregationService aggregationService;
    private final GeoService geoService;
    private final SearchService searchService;
    private final IndexAnalysisService indexAnalysisService;
    private final Scanner scanner;

    public Cli(MongoConfig mongoConfig) {
        this.mongoConfig = mongoConfig;
        this.listingService = new ListingService(mongoConfig.getCollection());
        this.aggregationService = new AggregationService(mongoConfig.getCollection());
        this.geoService = new GeoService(mongoConfig.getCollection());
        this.searchService = new SearchService(mongoConfig.getCollection());
        this.indexAnalysisService = new IndexAnalysisService(mongoConfig.getCollection());
        this.scanner = new Scanner(System.in);
    }

    public static void main(String[] args) {
        System.out.println("+-------------------------------------------+");
        System.out.println("|           Airbnb Explorer                 |");
        System.out.println("|  San Francisco Listings / MongoDB CLI     |");
        System.out.println("+-------------------------------------------+");

        try (MongoConfig config = MongoConfig.create()) {
            System.out.println("Connected to MongoDB: " + MongoConfig.DATABASE_NAME + "." + MongoConfig.COLLECTION_NAME);
            System.out.println("Documents in collection: " + config.getCollection().countDocuments());

            Cli cli = new Cli(config);
            cli.run();
        } catch (Exception e) {
            System.err.println("Fatal error: " + e.getMessage());
            System.exit(1);
        }
    }

    public void run() {
        int choice = 0;
        while (choice != 12) {
            displayMenu();
            try {
                choice = scanner.nextInt();
                scanner.nextLine();

                switch (choice) {
                    case 0 -> importData();
                    case 1 -> createListing();
                    case 2 -> findByNeighbourhood();
                    case 3 -> updateHostName();
                    case 4 -> deleteListing();
                    case 5 -> averagePriceByNeighbourhood();
                    case 6 -> topHostsByListingCount();
                    case 7 -> reviewStatsHistogram();
                    case 8 -> priceDistributionBuckets();
                    case 9 -> geoSearch();
                    case 10 -> textSearch();
                    case 11 -> indexAnalysis();
                    case 12 -> {
                        System.out.println("Exiting Airbnb Explorer.");
                        return;
                    }
                    default -> System.out.println("Invalid choice. Enter a number from 0 to 12.");
                }
            } catch (InputMismatchException e) {
                System.err.println("Invalid input. Please enter a number.");
                scanner.nextLine();
                choice = 0;
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                choice = 0;
            }

            if (choice != 12) {
                System.out.print("\nPress Enter to continue...");
                scanner.nextLine();
            }
        }
    }

    private void displayMenu() {
        System.out.println("\n+-------------------------------------------+");
        System.out.println("|           Airbnb Explorer                 |");
        System.out.println("+-------------------------------------------+");
        System.out.println("|  0. Import CSV data into MongoDB         |");
        System.out.println("|  1. Create listing                        |");
        System.out.println("|  2. Find listings by neighbourhood       |");
        System.out.println("|  3. Update host name                      |");
        System.out.println("|  4. Delete listing by id                 |");
        System.out.println("|  5. Average price by neighbourhood       |");
        System.out.println("|  6. Top 10 hosts by listing count        |");
        System.out.println("|  7. Review count histogram               |");
        System.out.println("|  8. Price distribution buckets           |");
        System.out.println("|  9. Geospatial: listings near a point    |");
        System.out.println("| 10. Text search by keyword               |");
        System.out.println("| 11. Indexing analysis (explain plans)    |");
        System.out.println("| 12. Exit                                  |");
        System.out.println("+-------------------------------------------+");
        System.out.print("Choose an operation (0-12): ");
    }

    // --- Data import ---

    private void importData() {
        System.out.println("\n--- Import CSV Data ---");
        System.out.print("Path to listings.csv (default: data/listings.csv): ");
        String path = scanner.nextLine().trim();
        if (path.isEmpty()) path = "data/listings.csv";

        System.out.print("This will drop the existing collection. Continue? (yes/no): ");
        String confirm = scanner.nextLine().trim();
        if (!"yes".equalsIgnoreCase(confirm)) {
            System.out.println("Import cancelled.");
            return;
        }

        Importer importer = new Importer(mongoConfig.getCollection());
        int count = importer.importCsv(path);
        System.out.println("Collection now has " + mongoConfig.getCollection().countDocuments() + " documents.");
    }

    // --- CRUD ---

    private void createListing() {
        System.out.println("\n--- Create New Listing ---");
        try {
            System.out.print("ID: ");
            String id = scanner.nextLine();
            System.out.print("Name: ");
            String name = scanner.nextLine();
            System.out.print("Host ID (number): ");
            long hostId = Long.parseLong(scanner.nextLine().trim());
            System.out.print("Host Name: ");
            String hostName = scanner.nextLine();
            System.out.print("Neighbourhood Group (or empty): ");
            String group = scanner.nextLine();
            System.out.print("Neighbourhood: ");
            String neighbourhood = scanner.nextLine();
            System.out.print("Latitude: ");
            double latitude = Double.parseDouble(scanner.nextLine().trim());
            System.out.print("Longitude: ");
            double longitude = Double.parseDouble(scanner.nextLine().trim());
            System.out.print("Room Type: ");
            String roomType = scanner.nextLine();
            System.out.print("Price: ");
            double price = Double.parseDouble(scanner.nextLine().trim());
            System.out.print("Minimum Nights: ");
            int minNights = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Number of Reviews: ");
            int numReviews = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Last Review (YYYY-MM-DD or empty): ");
            String lastReview = scanner.nextLine();
            System.out.print("Reviews Per Month (or empty): ");
            String rpmStr = scanner.nextLine().trim();
            Double reviewsPerMonth = rpmStr.isEmpty() ? null : Double.parseDouble(rpmStr);
            System.out.print("Calculated Host Listings Count: ");
            int hostListingsCount = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Availability 365: ");
            int availability = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Number of Reviews LTM: ");
            int reviewsLtm = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("License: ");
            String license = scanner.nextLine();

            Listing listing = new Listing(id, name, hostId, hostName, group,
                    neighbourhood, latitude, longitude, roomType, price,
                    minNights, numReviews, lastReview, reviewsPerMonth,
                    hostListingsCount, availability, reviewsLtm, license);
            listingService.createListing(listing);
            System.out.println("Listing created successfully.");

        } catch (NumberFormatException e) {
            System.err.println("Invalid numeric input: " + e.getMessage());
        }
    }

    private void findByNeighbourhood() {
        System.out.println("\n--- Find Listings by Neighbourhood ---");
        System.out.print("Neighbourhood: ");
        String neighbourhood = scanner.nextLine();
        System.out.print("Max results (default 20): ");
        String limitStr = scanner.nextLine().trim();
        int limit = limitStr.isEmpty() ? 20 : Integer.parseInt(limitStr);

        List<Listing> results = listingService.findByNeighbourhood(neighbourhood, limit);
        if (results.isEmpty()) {
            System.out.println("No listings found in " + neighbourhood + ".");
            return;
        }
        System.out.println("\nFound " + results.size() + " listings in " + neighbourhood + ":");
        for (Listing l : results) {
            System.out.printf("  [%s] %s | %s | $%.0f | %d reviews%n",
                    l.getId(), l.getName(), l.getRoomType(), l.getPrice(), l.getNumberOfReviews());
        }
    }

    private void updateHostName() {
        System.out.println("\n--- Update Host Name ---");
        System.out.print("Listing ID: ");
        String id = scanner.nextLine();
        System.out.print("New host name: ");
        String newHostName = scanner.nextLine();

        boolean updated = listingService.updateHostName(id, newHostName);
        if (updated) {
            System.out.println("Host name updated for listing " + id + ".");
            Listing l = listingService.findById(id);
            if (l != null) {
                System.out.println("  New host name: " + l.getHostName());
            }
        } else {
            System.out.println("No listing was modified. Check that the ID exists and the name is different.");
        }
    }

    private void deleteListing() {
        System.out.println("\n--- Delete Listing ---");
        System.out.print("Listing ID: ");
        String id = scanner.nextLine();
        System.out.print("Are you sure? (yes/no): ");
        String confirm = scanner.nextLine().trim();
        if (!"yes".equalsIgnoreCase(confirm)) {
            System.out.println("Deletion cancelled.");
            return;
        }
        boolean deleted = listingService.deleteById(id);
        if (deleted) {
            System.out.println("Listing " + id + " deleted.");
        } else {
            System.out.println("No listing found with ID " + id + ".");
        }
    }

    // --- Aggregations ---

    private void averagePriceByNeighbourhood() {
        System.out.println("\n--- Average Price by Neighbourhood ---");
        List<Document> results = aggregationService.averagePriceByNeighbourhood();
        System.out.printf("%-30s %12s %10s%n", "Neighbourhood", "Avg Price", "Listings");
        System.out.println("-".repeat(54));
        for (Document d : results) {
            System.out.printf("%-30s $%10.2f %10d%n",
                    d.getString("_id"),
                    d.getDouble("avg_price"),
                    d.getInteger("listing_count"));
        }
    }

    private void topHostsByListingCount() {
        System.out.println("\n--- Top 10 Hosts by Listing Count ---");
        List<Document> results = aggregationService.topHostsByListingCount();
        System.out.printf("%-6s %-25s %12s%n", "Rank", "Host Name", "Listings");
        System.out.println("-".repeat(45));
        int rank = 1;
        for (Document d : results) {
            System.out.printf("%-6d %-25s %12d%n",
                    rank++,
                    d.getString("host_name"),
                    d.getInteger("listing_count"));
        }
    }

    private void reviewStatsHistogram() {
        System.out.println("\n--- Review Count Histogram ---");
        List<Document> results = aggregationService.reviewStatsHistogram();
        System.out.printf("%-20s %10s %s%n", "Review Range", "Count", "Bar");
        System.out.println("-".repeat(60));
        for (Document d : results) {
            Object id = d.get("_id");
            String range = formatBucketRange(id);
            int count = d.getInteger("count", 0);
            String bar = "*".repeat(Math.min(count / 50, 40));
            System.out.printf("%-20s %10d %s%n", range, count, bar);
        }
    }

    private void priceDistributionBuckets() {
        System.out.println("\n--- Price Distribution Buckets ---");
        List<Document> results = aggregationService.priceDistributionBuckets();
        System.out.printf("%-20s %10s %12s %s%n", "Price Range", "Count", "Avg Reviews", "Bar");
        System.out.println("-".repeat(65));
        for (Document d : results) {
            Object id = d.get("_id");
            String range = formatBucketRange(id);
            int count = d.getInteger("count", 0);
            Double avgReviews = d.getDouble("avg_reviews");
            String bar = "*".repeat(Math.min(count / 50, 40));
            System.out.printf("%-20s %10d %12.1f %s%n",
                    range, count, avgReviews != null ? avgReviews : 0.0, bar);
        }
    }

    // --- Geospatial ---

    private void geoSearch() {
        System.out.println("\n--- Geospatial Search ---");
        System.out.println("Creating 2dsphere index on 'location'...");
        String indexName = geoService.createGeoIndex();
        System.out.println("  Index: " + indexName);

        System.out.print("Longitude (default -122.4194 for SF): ");
        String lonStr = scanner.nextLine().trim();
        double longitude = lonStr.isEmpty() ? -122.4194 : Double.parseDouble(lonStr);

        System.out.print("Latitude (default 37.7749 for SF): ");
        String latStr = scanner.nextLine().trim();
        double latitude = latStr.isEmpty() ? 37.7749 : Double.parseDouble(latStr);

        System.out.print("Radius in km (default 2): ");
        String radStr = scanner.nextLine().trim();
        double radius = radStr.isEmpty() ? 2.0 : Double.parseDouble(radStr);

        System.out.print("Max results (default 15): ");
        String limStr = scanner.nextLine().trim();
        int limit = limStr.isEmpty() ? 15 : Integer.parseInt(limStr);

        List<Listing> results = geoService.findNear(longitude, latitude, radius, limit);
        if (results.isEmpty()) {
            System.out.println("No listings found within " + radius + " km of (" + longitude + ", " + latitude + ").");
            return;
        }
        System.out.println("\n" + results.size() + " listings within " + radius + " km, nearest first:");
        for (Listing l : results) {
            System.out.printf("  [%s] %s | %s | $%.0f | (%.5f, %.5f)%n",
                    l.getId(), l.getName(), l.getNeighbourhood(),
                    l.getPrice(), l.getLatitude(), l.getLongitude());
        }
    }

    // --- Text search ---

    private void textSearch() {
        System.out.println("\n--- Text Search ---");
        System.out.println("Creating text index on 'name' and 'neighbourhood'...");
        String indexName = searchService.createTextIndex();
        System.out.println("  Index: " + indexName);

        System.out.print("Keyword: ");
        String keyword = scanner.nextLine();
        System.out.print("Max results (default 15): ");
        String limStr = scanner.nextLine().trim();
        int limit = limStr.isEmpty() ? 15 : Integer.parseInt(limStr);

        List<Document> results = searchService.searchByKeyword(keyword, limit);
        if (results.isEmpty()) {
            System.out.println("No listings matched \"" + keyword + "\".");
            return;
        }
        System.out.println("\n" + results.size() + " results for \"" + keyword + "\" (ranked by relevance):");
        System.out.printf("%-8s %-45s %-20s %8s%n", "Score", "Name", "Neighbourhood", "Price");
        System.out.println("-".repeat(85));
        for (Document d : results) {
            Double score = d.getDouble("score");
            Object price = d.get("price");
            System.out.printf("%-8.2f %-45s %-20s $%7s%n",
                    score != null ? score : 0.0,
                    truncate(d.getString("name"), 45),
                    d.getString("neighbourhood"),
                    price != null ? price.toString() : "?");
        }
    }

    // --- Indexing analysis ---

    private void indexAnalysis() {
        System.out.println("\n--- Indexing Analysis ---");
        System.out.println("This runs a neighbourhood query with .explain() before and after");
        System.out.println("creating an index, showing the difference between COLLSCAN and IXSCAN.\n");

        System.out.print("Neighbourhood to query (default 'Western Addition'): ");
        String neighbourhood = scanner.nextLine().trim();
        if (neighbourhood.isEmpty()) neighbourhood = "Western Addition";

        System.out.println("Dropping any existing neighbourhood index...");
        indexAnalysisService.dropNeighbourhoodIndex();

        System.out.println("\n=== BEFORE: No index on 'neighbourhood' ===");
        Document before = indexAnalysisService.explainBeforeIndex(neighbourhood);
        System.out.println(IndexAnalysisService.summarizeExecutionStats(before));

        System.out.println("=== AFTER: Index created on 'neighbourhood' ===");
        Document after = indexAnalysisService.explainAfterIndex(neighbourhood);
        System.out.println(IndexAnalysisService.summarizeExecutionStats(after));

        System.out.println("=== Comparison ===");
        Document beforeStats = before.get("executionStats", Document.class);
        Document afterStats = after.get("executionStats", Document.class);
        if (beforeStats != null && afterStats != null) {
            int beforeDocs = beforeStats.getInteger("totalDocsExamined", 0);
            int afterDocs = afterStats.getInteger("totalDocsExamined", 0);
            int beforeKeys = beforeStats.getInteger("totalKeysExamined", 0);
            int afterKeys = afterStats.getInteger("totalKeysExamined", 0);
            int beforeTime = beforeStats.getInteger("executionTimeMillis", 0);
            int afterTime = afterStats.getInteger("executionTimeMillis", 0);

            System.out.printf("  Docs examined:  %d -> %d  (reduction: %d)%n", beforeDocs, afterDocs, beforeDocs - afterDocs);
            System.out.printf("  Keys examined:  %d -> %d%n", beforeKeys, afterKeys);
            System.out.printf("  Execution time: %d ms -> %d ms%n", beforeTime, afterTime);
        }
    }

    // --- Helpers ---

    private String formatBucketRange(Object id) {
        if (id instanceof Document d) {
            Object min = d.get("min");
            Object max = d.get("max");
            if (min != null && max != null) return min + " - " + max;
            if (min != null) return min + "+";
            if (max != null) return "< " + max;
        }
        return String.valueOf(id);
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
