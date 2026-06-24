package com.airbnb.explorer.service;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.List;

/**
 * Demonstrates the performance impact of indexes by running the same query
 * with .explain("executionStats") before and after creating an index. The
 * before run typically shows a COLLSCAN (full collection scan), while the
 * after run shows an IXSCAN (index scan) with far fewer documents examined.
 */
public class IndexAnalysisService {

    private final MongoCollection<Document> collection;

    public IndexAnalysisService(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    /**
     * Runs a query on the "neighbourhood" field with executionStats and
     * returns the explain plan. If no index exists on neighbourhood, this
     * produces a COLLSCAN.
     */
    public Document explainBeforeIndex(String neighbourhood) {
        Bson query = Filters.eq("neighbourhood", neighbourhood);
        return collection.find(query).explain(Document.class);
    }

    /**
     * Creates an index on the "neighbourhood" field, then re-runs the same
     * query with executionStats. This should produce an IXSCAN.
     *
     * @return the explain plan after index creation
     */
    public Document explainAfterIndex(String neighbourhood) {
        String indexName = collection.createIndex(Indexes.ascending("neighbourhood"));
        System.out.println("  Created index: " + indexName);

        Bson query = Filters.eq("neighbourhood", neighbourhood);
        return collection.find(query).explain(Document.class);
    }

    /**
     * Drops the neighbourhood index so the before/after comparison can be
     * re-run cleanly.
     */
    public void dropNeighbourhoodIndex() {
        try {
            collection.dropIndex("neighbourhood_1");
        } catch (Exception ignored) {
            // Index may not exist.
        }
    }

    /**
     * Extracts the key execution statistics from a full explain document for
     * concise display.
     */
    public static String summarizeExecutionStats(Document explain) {
        StringBuilder sb = new StringBuilder();

        Document queryPlanner = explain.get("queryPlanner", Document.class);
        Document winningPlan = queryPlanner != null ? queryPlanner.get("winningPlan", Document.class) : null;
        String stage = winningPlan != null ? winningPlan.getString("stage") : "unknown";

        // For COLLSCAN, the stage is directly on winningPlan.
        // For IXSCAN, the stage is "IXSCAN" and may have a nested FETCH stage.
        String direction = winningPlan != null ? winningPlan.getString("direction") : null;

        sb.append("  Winning plan stage: ").append(stage);
        if (direction != null) {
            sb.append(" (").append(direction).append(")");
        }
        sb.append("\n");

        Document executionStats = explain.get("executionStats", Document.class);
        if (executionStats != null) {
            sb.append("  Total docs examined: ").append(executionStats.getInteger("totalDocsExamined", -1)).append("\n");
            sb.append("  Total keys examined: ").append(executionStats.getInteger("totalKeysExamined", -1)).append("\n");
            sb.append("  Documents returned:  ").append(executionStats.getInteger("nReturned", -1)).append("\n");
            sb.append("  Execution time (ms): ").append(executionStats.getInteger("executionTimeMillis", -1)).append("\n");
        }

        return sb.toString();
    }
}
