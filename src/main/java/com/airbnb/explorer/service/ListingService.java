package com.airbnb.explorer.service;

import com.airbnb.explorer.model.Listing;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles CRUD operations on the listings collection: create a listing, query
 * by neighbourhood, update host name, and delete by id.
 */
public class ListingService {

    private final MongoCollection<Document> collection;

    public ListingService(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    /**
     * Inserts a single listing document.
     */
    public void createListing(Listing listing) {
        collection.insertOne(listing.toDocument());
    }

    /**
     * Returns all listings in the given neighbourhood, limited to maxResults.
     */
    public List<Listing> findByNeighbourhood(String neighbourhood, int maxResults) {
        List<Listing> results = new ArrayList<>();
        FindIterable<Document> docs = collection
                .find(Filters.eq("neighbourhood", neighbourhood))
                .limit(maxResults);

        try (MongoCursor<Document> cursor = docs.iterator()) {
            while (cursor.hasNext()) {
                results.add(Listing.fromDocument(cursor.next()));
            }
        }
        return results;
    }

    /**
     * Returns a single listing by its string id field.
     */
    public Listing findById(String id) {
        Document doc = collection.find(Filters.eq("id", id)).first();
        return doc != null ? Listing.fromDocument(doc) : null;
    }

    /**
     * Updates the host_name field on the listing with the given id.
     * Returns true if a document was modified.
     */
    public boolean updateHostName(String listingId, String newHostName) {
        UpdateResult result = collection.updateOne(
                Filters.eq("id", listingId),
                Updates.set("host_name", newHostName)
        );
        return result.getModifiedCount() > 0;
    }

    /**
     * Deletes the listing with the given id. Returns true if a document was
     * deleted.
     */
    public boolean deleteById(String listingId) {
        DeleteResult result = collection.deleteOne(Filters.eq("id", listingId));
        return result.getDeletedCount() > 0;
    }

    /**
     * Returns the total document count in the collection.
     */
    public long count() {
        return collection.countDocuments();
    }
}
