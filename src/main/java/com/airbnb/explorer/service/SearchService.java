package com.airbnb.explorer.service;

import com.airbnb.explorer.model.Listing;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.Indexes;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Full-text search on listing name and neighbourhood. Creates a text index
 * spanning both fields and runs $text queries for keyword searches.
 */
public class SearchService {

    private final MongoCollection<Document> collection;

    public SearchService(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    /**
     * Creates a compound text index on name and neighbourhood. Returns the
     * index name.
     */
    public String createTextIndex() {
        return collection.createIndex(Indexes.text("name", "neighbourhood"));
    }

    /**
     * Searches listings whose name or neighbourhood contain the given keyword.
     * Uses MongoDB's $text operator which stems words and ranks results by
     * relevance score.
     *
     * @param keyword search term
     * @param limit   maximum number of results
     * @return matching listings with a textScore metadata field
     */
    public List<Document> searchByKeyword(String keyword, int limit) {
        Document textSearch = new Document("$text",
                new Document("$search", keyword));

        FindIterable<Document> docs = collection.find(textSearch)
                .limit(limit)
                .projection(new Document()
                        .append("id", 1)
                        .append("name", 1)
                        .append("neighbourhood", 1)
                        .append("price", 1)
                        .append("host_name", 1)
                        .append("score", new Document("$meta", "textScore")))
                .sort(new Document("score", new Document("$meta", "textScore")));

        List<Document> results = new ArrayList<>();
        try (MongoCursor<Document> cursor = docs.iterator()) {
            while (cursor.hasNext()) {
                results.add(cursor.next());
            }
        }
        return results;
    }
}
