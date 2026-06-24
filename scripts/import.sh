#!/usr/bin/env bash
#
# Imports listings.csv into MongoDB using mongoimport. This is an alternative
# to the Java Importer class for environments where the Mongo shell tools are
# available but a JVM is not.
#
# Usage:
#   ./scripts/import.sh                     # uses default data/listings.csv
#   ./scripts/import.sh /path/to/listings.csv
#
# Requires: mongoimport (part of MongoDB Database Tools)
#
# The CSV columns map directly to document fields. Note that this script does
# NOT add a GeoJSON Point field; use the Java Importer for that. To add the
# location field after importing with mongoimport, run:
#
#   mongosh airbnb_explorer --eval '
#     db.listings.aggregate([
#       { $addFields: { location: { type: "Point", coordinates: ["$longitude", "$latitude"] } } },
#       { $out: "listings" }
#     ])
#   '
#
set -euo pipefail

MONGODB_URI="${MONGODB_URI:-mongodb://localhost:27017}"
DB="airbnb_explorer"
COLLECTION="listings"
CSV_PATH="${1:-data/listings.csv}"

if [ ! -f "$CSV_PATH" ]; then
  echo "Error: CSV file not found at $CSV_PATH"
  exit 1
fi

echo "Dropping existing collection..."
mongosh "$MONGODB_URI/$DB" --eval "db.$COLLECTION.drop()" --quiet

echo "Importing $CSV_PATH into $DB.$COLLECTION..."
mongoimport --uri="$MONGODB_URI" \
  --db="$DB" \
  --collection="$COLLECTION" \
  --file="$CSV_PATH" \
  --type=csv \
  --headerline \
  --drop

echo "Adding GeoJSON Point location field..."
mongosh "$MONGODB_URI/$DB" --eval '
  db.listings.aggregate([
    { $match: { latitude: { $exists: true }, longitude: { $exists: true } } },
    { $addFields: {
        location: {
          type: "Point",
          coordinates: ["$longitude", "$latitude"]
        }
      }
    },
    { $out: "listings" }
  ])
' --quiet

COUNT=$(mongosh "$MONGODB_URI/$DB" --eval "db.$COLLECTION.countDocuments({})" --quiet | tail -1)
echo "Import complete. $COUNT documents in $DB.$COLLECTION."
