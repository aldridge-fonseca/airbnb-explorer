package com.airbnb.explorer.service;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Sorts;
import org.bson.Document;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Runs aggregation pipelines against the listings collection. Each method
 * builds and executes a specific pipeline and returns results as a list of
 * documents for the CLI to format.
 */
public class AggregationService {

    private final MongoCollection<Document> collection;

    public AggregationService(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    /**
     * Average price and listing count grouped by neighbourhood, sorted by
     * average price descending.
     *
     * Pipeline: $group -> $sort
     */
    public List<Document> averagePriceByNeighbourhood() {
        List<Document> results = new ArrayList<>();
        try (MongoCursor<Document> cursor = collection.aggregate(Arrays.asList(
                Aggregates.group(
                        "$neighbourhood",
                        Accumulators.avg("avg_price", "$price"),
                        Accumulators.sum("listing_count", 1)
                ),
                Aggregates.sort(Sorts.descending("avg_price"))
        )).iterator()) {
            while (cursor.hasNext()) {
                results.add(cursor.next());
            }
        }
        return results;
    }

    /**
     * Top 10 hosts by number of listings, sorted by listing count descending.
     *
     * Pipeline: $group -> $sort -> $limit
     */
    public List<Document> topHostsByListingCount() {
        List<Document> results = new ArrayList<>();
        try (MongoCursor<Document> cursor = collection.aggregate(Arrays.asList(
                Aggregates.group(
                        "$host_id",
                        Accumulators.sum("listing_count", 1),
                        Accumulators.first("host_name", "$host_name")
                ),
                Aggregates.sort(Sorts.descending("listing_count")),
                Aggregates.limit(10)
        )).iterator()) {
            while (cursor.hasNext()) {
                results.add(cursor.next());
            }
        }
        return results;
    }

    /**
     * Review count histogram: groups listings into buckets based on their
     * number_of_reviews value and counts how many listings fall into each
     * bucket.
     *
     * Pipeline: $bucket -> $sort
     */
    public List<Document> reviewStatsHistogram() {
        List<Document> results = new ArrayList<>();
        try (MongoCursor<Document> cursor = collection.aggregate(Arrays.asList(
                Aggregates.bucket(
                        "$number_of_reviews",
                        Arrays.asList(0, 10, 50, 100, 200, 1000),
                        Accumulators.sum("count", 1)
                ),
                Aggregates.sort(Sorts.ascending("_id"))
        )).iterator()) {
            while (cursor.hasNext()) {
                results.add(cursor.next());
            }
        }
        return results;
    }

    /**
     * Price distribution: groups listings into price buckets and counts how
     * many fall into each range.
     *
     * Pipeline: $bucket -> $sort
     */
    public List<Document> priceDistributionBuckets() {
        List<Document> results = new ArrayList<>();
        try (MongoCursor<Document> cursor = collection.aggregate(Arrays.asList(
                Aggregates.bucket(
                        "$price",
                        Arrays.asList(0, 100, 200, 300, 500, 1000, 10000),
                        Accumulators.sum("count", 1),
                        Accumulators.avg("avg_reviews", "$number_of_reviews")
                ),
                Aggregates.sort(Sorts.ascending("_id"))
        )).iterator()) {
            while (cursor.hasNext()) {
                results.add(cursor.next());
            }
        }
        return results;
    }
}
