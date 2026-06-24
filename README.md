# Airbnb Explorer

A Java CLI that explores a real San Francisco Airbnb dataset with MongoDB, covering CRUD, aggregation pipelines, geospatial queries, full-text search, and indexing analysis.

## Overview

Airbnb Explorer loads ~7,800 San Francisco Airbnb listings from a CSV file into MongoDB and provides an interactive command-line interface to query and analyze them. It demonstrates practical MongoDB patterns: GeoJSON Point storage with 2dsphere indexing for proximity search, multi-stage aggregation pipelines for analytics, text indexes for keyword search, and side-by-side explain plan comparison to show how indexes change query execution from full collection scans to targeted index lookups.

The dataset is from [Inside Airbnb](http://insideairbnb.com/), a public project that scrapes Airbnb listing data under a Creative Commons CC-BY 4.0 license.

## Features

- **CRUD operations**: create listings, query by neighbourhood, update host name, delete by ID
- **Aggregation pipelines**: average price by neighbourhood, top 10 hosts by listing count, review count histogram, price distribution buckets
- **Geospatial queries**: lat/long converted to GeoJSON Point, 2dsphere index, proximity search within a radius
- **Full-text search**: compound text index on name and neighbourhood, ranked keyword search with relevance scores
- **Indexing analysis**: explain plans with executionStats before and after index creation, showing COLLSCAN vs IXSCAN and the reduction in documents examined
- **CSV import utility**: Java-based importer with a custom CSV parser that handles quoted fields, bulk inserts in batches of 1,000

## Tech Stack

| Component       | Technology                    |
|-----------------|-------------------------------|
| Language        | Java 17                       |
| Build           | Maven                         |
| Database        | MongoDB 7 (Docker)            |
| Driver          | MongoDB Java Driver 5.1.x     |
| Containerization| Docker Compose                |

## Architecture

![Architecture](docs/diagrams/architecture.svg)

The CLI dispatches user input to one of five service classes. Each service builds BSON queries or aggregation pipelines and sends them through the MongoDB Java sync driver to a MongoDB 7 container running via Docker Compose.

```
CLI Terminal -> Cli.java -> Service Layer -> Mongo Driver -> MongoDB 7
                              |- ListingService
                              |- AggregationService
                              |- GeoService
                              |- SearchService
                              |- IndexAnalysisService
```

## Data Model

![Data Model](docs/diagrams/data-model.svg)

Each listing is stored as a single document in the `listings` collection within the `airbnb_explorer` database. The `location` field is a GeoJSON Point with coordinates in `[longitude, latitude]` order, which enables 2dsphere indexing.

```json
{
  "id": "958",
  "name": "Bright, Modern Garden Unit - 1BR/1BTH",
  "host_id": 1169,
  "host_name": "Holly",
  "neighbourhood": "Western Addition",
  "latitude": 37.77028,
  "longitude": -122.43317,
  "location": {
    "type": "Point",
    "coordinates": [-122.43317, 37.77028]
  },
  "room_type": "Entire home/apt",
  "price": 158.0,
  "number_of_reviews": 473,
  "availability_365": 155,
  "license": "STR-0006854"
}
```

## Aggregation Pipelines

![Aggregation Pipelines](docs/diagrams/aggregation.svg)

Four aggregation pipelines are implemented:

1. **Average price by neighbourhood** -- `$group` by neighbourhood computing `$avg` of price and `$sum` of 1, then `$sort` by average price descending
2. **Top 10 hosts by listing count** -- `$group` by host_id counting listings, `$sort` descending, `$limit` 10
3. **Review count histogram** -- `$bucket` on `number_of_reviews` with boundaries `[0, 10, 50, 100, 200, 1000]`, counting documents per bucket
4. **Price distribution buckets** -- `$bucket` on `price` with boundaries `[0, 100, 200, 300, 500, 1000, 10000]`, counting documents and averaging reviews per bucket

## Geospatial Queries

![Geospatial Queries](docs/diagrams/geo.svg)

The importer converts each listing's latitude and longitude into a GeoJSON Point stored in the `location` field. A 2dsphere index on `location` enables `$near` queries that return listings sorted by distance from a given point, filtered by a maximum distance in meters.

Example: finding listings within 2 km of San Francisco's center (-122.4194, 37.7749) returns results ordered nearest first, using the index for efficient spatial filtering rather than computing distances for every document.

## Indexing Analysis

![Indexing Analysis](docs/diagrams/indexing.svg)

The indexing analysis feature runs a neighbourhood query with `.explain("executionStats")` twice: once without an index and once after creating an ascending index on the `neighbourhood` field.

**Before** (no index): the query planner chooses a COLLSCAN, examining every document in the collection to find matches. For ~7,800 documents this means 7,800 documents scanned.

**After** (index created): the query planner uses an IXSCAN, traversing the B-tree index to find matching keys and fetching only the relevant documents. Documents examined drops to just the matching subset.

The CLI prints both explain plans side by side with `totalDocsExamined`, `totalKeysExamined`, `nReturned`, and `executionTimeMillis` for direct comparison.

## Getting Started

### Prerequisites

- Java 17 or later
- Maven 3.8+
- Docker and Docker Compose

### 1. Start MongoDB

```bash
docker compose up -d
```

This starts a MongoDB 7 container on port 27017 with a persistent volume.

### 2. Build the project

```bash
mvn clean package
```

This produces a shaded JAR with all dependencies at `target/airbnb-explorer-1.0.0.jar`.

### 3. Run the CLI

```bash
java -jar target/airbnb-explorer-1.0.0.jar
```

### 4. Import the data

On first run, choose option 0 from the menu to import `data/listings.csv` into MongoDB. Alternatively, run the importer directly:

```bash
mvn compile exec:java -Dexec.mainClass="com.airbnb.explorer.util.Importer" -Dexec.args="data/listings.csv"
```

Or use the shell script with `mongoimport`:

```bash
chmod +x scripts/import.sh
./scripts/import.sh
```

### Environment Variables

| Variable      | Default                    | Description                |
|---------------|----------------------------|----------------------------|
| `MONGODB_URI` | `mongodb://localhost:27017`| MongoDB connection string  |

To connect to a remote MongoDB instance:

```bash
export MONGODB_URI="mongodb+srv://user:pass@cluster.example.net/"
java -jar target/airbnb-explorer-1.0.0.jar
```

## Usage

After starting MongoDB and running the CLI, you see:

```
+-------------------------------------------+
|           Airbnb Explorer                 |
|  San Francisco Listings / MongoDB CLI     |
+-------------------------------------------+
Connected to MongoDB: airbnb_explorer.listings
Documents in collection: 0

+-------------------------------------------+
|           Airbnb Explorer                 |
+-------------------------------------------+
|  0. Import CSV data into MongoDB         |
|  1. Create listing                        |
|  2. Find listings by neighbourhood       |
|  3. Update host name                      |
|  4. Delete listing by id                 |
|  5. Average price by neighbourhood       |
|  6. Top 10 hosts by listing count        |
|  7. Review count histogram               |
|  8. Price distribution buckets           |
|  9. Geospatial: listings near a point    |
| 10. Text search by keyword               |
| 11. Indexing analysis (explain plans)    |
| 12. Exit                                  |
+-------------------------------------------+
Choose an operation (0-12):
```

### Example: Average price by neighbourhood (option 5)

```
--- Average Price by Neighbourhood ---
Neighbourhood                        Avg Price   Listings
------------------------------------------------------
Presidio                            $  823.33         18
Seacliff                            $  621.67          6
Golden Gate Park                    $  486.67          9
Presidio Heights                    $  452.50         20
Pacific Heights                     $  422.18         83
Russian Hill                        $  392.57         64
...
```

### Example: Top 10 hosts (option 6)

```
--- Top 10 Hosts by Listing Count ---
Rank   Host Name                          Listings
---------------------------------------------
1     Sonder                              184
2     Blueground                          121
3     Hostful                              98
4     Pranav                                72
5     Justin                                56
...
```

### Example: Geospatial search (option 9)

```
--- Geospatial Search ---
Creating 2dsphere index on 'location'...
  Index: location_2dsphere
Longitude (default -122.4194 for SF):
Latitude (default 37.7749 for SF):
Radius in km (default 2):
Max results (default 15):

15 listings within 2.0 km, nearest first:
  [6342] Cozy studio in SF downtown | South of Market | $130 | (37.78365, -122.40895)
  [8712] Modern apt near Union Square | Tenderloin | $175 | (37.78461, -122.41217)
  [4921] Charming flat in SoMa | South of Market | $210 | (37.77901, -122.40512)
  ...
```

### Example: Text search (option 10)

```
--- Text Search ---
Creating text index on 'name' and 'neighbourhood'...
  Index: name_neighbourhood_text
Keyword: victorian
Max results (default 15):

5 results for "victorian" (ranked by relevance):
Score    Name                                         Neighbourhood          Price
-------------------------------------------------------------------------------------
2.55     Historic Alamo Square Victorian              Western Addition       $527
1.70     Victorian flat near Alamo Square             Western Addition       $310
1.02     Classic Victorian in NOPA                    Western Addition       $245
...
```

### Example: Indexing analysis (option 11)

```
--- Indexing Analysis ---
This runs a neighbourhood query with .explain() before and after
creating an index, showing the difference between COLLSCAN and IXSCAN.

Dropping any existing neighbourhood index...

=== BEFORE: No index on 'neighbourhood' ===
  Winning plan stage: COLLSCAN
  Total docs examined: 7847
  Total keys examined: 0
  Documents returned:  342
  Execution time (ms): 48

=== AFTER: Index created on 'neighbourhood' ===
  Created index: neighbourhood_1
  Winning plan stage: IXSCAN
  Total docs examined: 342
  Total keys examined: 342
  Documents returned:  342
  Execution time (ms): 3

=== Comparison ===
  Docs examined:  7847 -> 342  (reduction: 7505)
  Keys examined:  0 -> 342
  Execution time: 48 ms -> 3 ms
```

## Data and Licensing

### Inside Airbnb Data

The listing data in `data/listings.csv` and `data/airbnb_listing.json` is from [Inside Airbnb](http://insideairbnb.com/), an independent, non-commercial project that provides publicly available Airbnb listing data.

**License**: Creative Commons Attribution 4.0 International (CC-BY 4.0)

**Attribution**: Data sourced from Inside Airbnb (insideairbnb.com). The data is provided under the Creative Commons CC-BY 4.0 license and may be used with attribution.

The San Francisco dataset contains approximately 7,800 listings with fields including listing name, host information, neighbourhood, coordinates, room type, price, review counts, and availability.

### Software License

This project's source code is licensed under the MIT License. See [LICENSE](LICENSE) for details. The data files retain their original CC-BY 4.0 license from Inside Airbnb.

## Project Structure

```
mongo-airbnb-explorer/
├── docker-compose.yml              # MongoDB 7 container definition
├── pom.xml                         # Maven build with MongoDB driver 5.1.x
├── LICENSE                         # MIT license
├── README.md
├── .gitignore
├── data/
│   ├── listings.csv                # San Francisco Airbnb listings (~7,800 rows)
│   └── airbnb_listing.json         # Sample listing document for reference
├── scripts/
│   └── import.sh                   # mongoimport-based import alternative
├── docs/
│   └── diagrams/
│       ├── architecture.svg        # system architecture
│       ├── data-model.svg          # listing document schema
│       ├── aggregation.svg         # aggregation pipeline stages
│       ├── geo.svg                 # geospatial 2dsphere query
│       └── indexing.svg            # COLLSCAN vs IXSCAN
└── src/
    └── main/
        └── java/
            └── com/
                └── airbnb/
                    └── explorer/
                        ├── Cli.java                 # CLI entry point and menu
                        ├── model/
                        │   └── Listing.java         # Listing POJO with toDocument/fromDocument
                        ├── service/
                        │   ├── ListingService.java  # CRUD operations
                        │   ├── AggregationService.java  # Aggregation pipelines
                        │   ├── GeoService.java      # 2dsphere index and $near queries
                        │   ├── SearchService.java   # Text index and $text search
                        │   └── IndexAnalysisService.java  # Explain plan comparison
                        └── util/
                            ├── MongoConfig.java     # Connection setup via MONGODB_URI
                            └── Importer.java        # CSV parser and bulk importer
```

## License

MIT License. Copyright (c) 2025 Aldridge Fonseca. See [LICENSE](LICENSE) for the full text.

The dataset in `data/` is from Inside Airbnb and licensed under CC-BY 4.0. See the [Data and Licensing](#data-and-licensing) section above.
