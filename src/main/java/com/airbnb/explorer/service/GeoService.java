package com.airbnb.explorer.service;

import com.airbnb.explorer.model.Listing;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Geospatial query support. Each listing document stores a GeoJSON Point in
 * the "location" field. This service creates a 2dsphere index on that field
 * and runs $near queries to find listings within a given radius.
 */
public class GeoService {

    private final MongoCollection<Document> collection;

    public GeoService(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    /**
     * Creates a 2dsphere index on the "location" field if one does not already
     * exist. Returns the index name.
     */
    public String createGeoIndex() {
        return collection.createIndex(Indexes.geo2dsphere("location"));
    }

    /**
     * Finds listings within maxDistanceKm kilometers of the given coordinate.
     * MongoDB's $near expects distances in radians when using legacy
     * coordinates, but with a 2dsphere index and GeoJSON Point, $maxDistance
     * is in meters.
     *
     * @param longitude     longitude of the center point
     * @param latitude      latitude of the center point
     * @param maxDistanceKm radius in kilometers
     * @param limit         maximum number of results
     * @return matching listings, sorted nearest first
     */
    public List<Listing> findNear(double longitude, double latitude, double maxDistanceKm, int limit) {
        double maxDistanceMeters = maxDistanceKm * 1000.0;

        Document nearQuery = new Document("location",
                new Document("$near",
                        new Document("$geometry",
                                new Document("type", "Point")
                                        .append("coordinates", List.of(longitude, latitude)))
                                .append("$maxDistance", maxDistanceMeters)));

        FindIterable<Document> docs = collection.find(nearQuery).limit(limit);
        List<Listing> results = new ArrayList<>();

        try (MongoCursor<Document> cursor = docs.iterator()) {
            while (cursor.hasNext()) {
                results.add(Listing.fromDocument(cursor.next()));
            }
        }
        return results;
    }

    /**
     * Drops the 2dsphere index on the "location" field if it exists. Useful
     * for index analysis comparisons.
     */
    public void dropGeoIndex() {
        try {
            collection.dropIndex("location_2dsphere");
        } catch (Exception ignored) {
            // Index may not exist; safe to ignore.
        }
    }
}
