package com.airbnb.explorer.util;

import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

/**
 * Centralizes MongoDB connection setup. The connection URI is read from the
 * MONGODB_URI environment variable, defaulting to localhost on port 27017.
 *
 * Usage:
 *   MongoConfig config = MongoConfig.create();
 *   MongoCollection<Document> listings = config.getCollection();
 *   ...
 *   config.close();
 */
public class MongoConfig implements AutoCloseable {

    public static final String DEFAULT_URI = "mongodb://localhost:27017";
    public static final String DATABASE_NAME = "airbnb_explorer";
    public static final String COLLECTION_NAME = "listings";

    private final MongoClient client;
    private final MongoDatabase database;
    private final MongoCollection<Document> collection;

    private MongoConfig(MongoClient client, MongoDatabase database, MongoCollection<Document> collection) {
        this.client = client;
        this.database = database;
        this.collection = collection;
    }

    /**
     * Creates a MongoConfig using the MONGODB_URI env var if set, otherwise
     * the localhost default.
     */
    public static MongoConfig create() {
        return create(resolveUri());
    }

    /**
     * Creates a MongoConfig with an explicit URI. Useful for testing.
     */
    public static MongoConfig create(String uri) {
        try {
            MongoClientSettings settings = MongoClientSettings.builder()
                    .applyConnectionString(new com.mongodb.ConnectionString(uri))
                    .build();
            MongoClient client = MongoClients.create(settings);
            MongoDatabase database = client.getDatabase(DATABASE_NAME);
            MongoCollection<Document> collection = database.getCollection(COLLECTION_NAME);
            return new MongoConfig(client, database, collection);
        } catch (Exception e) {
            throw new RuntimeException("Failed to connect to MongoDB at " + uri + ": " + e.getMessage(), e);
        }
    }

    private static String resolveUri() {
        String env = System.getenv("MONGODB_URI");
        return (env != null && !env.isBlank()) ? env : DEFAULT_URI;
    }

    public MongoDatabase getDatabase() {
        return database;
    }

    public MongoCollection<Document> getCollection() {
        return collection;
    }

    /**
     * Returns the collection with a specific name, for cases where a different
     * collection is needed (e.g. a staging collection during import).
     */
    public MongoCollection<Document> getCollection(String name) {
        return database.getCollection(name);
    }

    @Override
    public void close() {
        if (client != null) {
            client.close();
        }
    }
}
