package com.airbnb.explorer.model;

import org.bson.Document;

import java.util.List;

/**
 * Plain Java object representing a single Airbnb listing imported from the
 * Inside Airbnb San Francisco dataset. Fields map directly to the columns in
 * listings.csv plus a GeoJSON Point derived from latitude/longitude.
 */
public class Listing {

    private String id;
    private String name;
    private long hostId;
    private String hostName;
    private String neighbourhoodGroup;
    private String neighbourhood;
    private double latitude;
    private double longitude;
    private String roomType;
    private double price;
    private int minimumNights;
    private int numberOfReviews;
    private String lastReview;
    private Double reviewsPerMonth;
    private int calculatedHostListingsCount;
    private int availability365;
    private int numberOfReviewsLtm;
    private String license;

    public Listing() {
    }

    public Listing(String id, String name, long hostId, String hostName,
                   String neighbourhoodGroup, String neighbourhood,
                   double latitude, double longitude, String roomType,
                   double price, int minimumNights, int numberOfReviews,
                   String lastReview, Double reviewsPerMonth,
                   int calculatedHostListingsCount, int availability365,
                   int numberOfReviewsLtm, String license) {
        this.id = id;
        this.name = name;
        this.hostId = hostId;
        this.hostName = hostName;
        this.neighbourhoodGroup = neighbourhoodGroup;
        this.neighbourhood = neighbourhood;
        this.latitude = latitude;
        this.longitude = longitude;
        this.roomType = roomType;
        this.price = price;
        this.minimumNights = minimumNights;
        this.numberOfReviews = numberOfReviews;
        this.lastReview = lastReview;
        this.reviewsPerMonth = reviewsPerMonth;
        this.calculatedHostListingsCount = calculatedHostListingsCount;
        this.availability365 = availability365;
        this.numberOfReviewsLtm = numberOfReviewsLtm;
        this.license = license;
    }

    /**
     * Converts this listing to a BSON Document for insertion into MongoDB.
     * The location field is a GeoJSON Point so a 2dsphere index can be built
     * on it. GeoJSON stores coordinates as [longitude, latitude].
     */
    public Document toDocument() {
        Document doc = new Document("id", id)
                .append("name", name)
                .append("host_id", hostId)
                .append("host_name", hostName)
                .append("neighbourhood_group", neighbourhoodGroup)
                .append("neighbourhood", neighbourhood)
                .append("latitude", latitude)
                .append("longitude", longitude)
                .append("location", new Document("type", "Point")
                        .append("coordinates", List.of(longitude, latitude)))
                .append("room_type", roomType)
                .append("price", price)
                .append("minimum_nights", minimumNights)
                .append("number_of_reviews", numberOfReviews)
                .append("last_review", lastReview)
                .append("reviews_per_month", reviewsPerMonth)
                .append("calculated_host_listings_count", calculatedHostListingsCount)
                .append("availability_365", availability365)
                .append("number_of_reviews_ltm", numberOfReviewsLtm)
                .append("license", license);
        return doc;
    }

    /**
     * Reconstructs a Listing from a BSON Document returned by MongoDB.
     */
    public static Listing fromDocument(Document doc) {
        Listing l = new Listing();
        l.id = doc.getString("id");
        l.name = doc.getString("name");
        l.hostId = doc.get("host_id") instanceof Number ? ((Number) doc.get("host_id")).longValue() : 0L;
        l.hostName = doc.getString("host_name");
        l.neighbourhoodGroup = doc.getString("neighbourhood_group");
        l.neighbourhood = doc.getString("neighbourhood");
        l.latitude = doc.get("latitude") instanceof Number ? ((Number) doc.get("latitude")).doubleValue() : 0.0;
        l.longitude = doc.get("longitude") instanceof Number ? ((Number) doc.get("longitude")).doubleValue() : 0.0;
        l.roomType = doc.getString("room_type");
        l.price = doc.get("price") instanceof Number ? ((Number) doc.get("price")).doubleValue() : 0.0;
        l.minimumNights = doc.getInteger("minimum_nights", 0);
        l.numberOfReviews = doc.getInteger("number_of_reviews", 0);
        l.lastReview = doc.getString("last_review");
        Object rpm = doc.get("reviews_per_month");
        l.reviewsPerMonth = rpm instanceof Number ? ((Number) rpm).doubleValue() : null;
        l.calculatedHostListingsCount = doc.getInteger("calculated_host_listings_count", 0);
        l.availability365 = doc.getInteger("availability_365", 0);
        l.numberOfReviewsLtm = doc.getInteger("number_of_reviews_ltm", 0);
        l.license = doc.getString("license");
        return l;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public long getHostId() { return hostId; }
    public void setHostId(long hostId) { this.hostId = hostId; }

    public String getHostName() { return hostName; }
    public void setHostName(String hostName) { this.hostName = hostName; }

    public String getNeighbourhoodGroup() { return neighbourhoodGroup; }
    public void setNeighbourhoodGroup(String neighbourhoodGroup) { this.neighbourhoodGroup = neighbourhoodGroup; }

    public String getNeighbourhood() { return neighbourhood; }
    public void setNeighbourhood(String neighbourhood) { this.neighbourhood = neighbourhood; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public int getMinimumNights() { return minimumNights; }
    public void setMinimumNights(int minimumNights) { this.minimumNights = minimumNights; }

    public int getNumberOfReviews() { return numberOfReviews; }
    public void setNumberOfReviews(int numberOfReviews) { this.numberOfReviews = numberOfReviews; }

    public String getLastReview() { return lastReview; }
    public void setLastReview(String lastReview) { this.lastReview = lastReview; }

    public Double getReviewsPerMonth() { return reviewsPerMonth; }
    public void setReviewsPerMonth(Double reviewsPerMonth) { this.reviewsPerMonth = reviewsPerMonth; }

    public int getCalculatedHostListingsCount() { return calculatedHostListingsCount; }
    public void setCalculatedHostListingsCount(int calculatedHostListingsCount) { this.calculatedHostListingsCount = calculatedHostListingsCount; }

    public int getAvailability365() { return availability365; }
    public void setAvailability365(int availability365) { this.availability365 = availability365; }

    public int getNumberOfReviewsLtm() { return numberOfReviewsLtm; }
    public void setNumberOfReviewsLtm(int numberOfReviewsLtm) { this.numberOfReviewsLtm = numberOfReviewsLtm; }

    public String getLicense() { return license; }
    public void setLicense(String license) { this.license = license; }

    @Override
    public String toString() {
        return "Listing {\n" +
                "  id='" + id + '\'' + ",\n" +
                "  name='" + name + '\'' + ",\n" +
                "  hostId=" + hostId + ",\n" +
                "  hostName='" + hostName + '\'' + ",\n" +
                "  neighbourhoodGroup='" + neighbourhoodGroup + '\'' + ",\n" +
                "  neighbourhood='" + neighbourhood + '\'' + ",\n" +
                "  latitude=" + latitude + ",\n" +
                "  longitude=" + longitude + ",\n" +
                "  roomType='" + roomType + '\'' + ",\n" +
                "  price=" + price + ",\n" +
                "  minimumNights=" + minimumNights + ",\n" +
                "  numberOfReviews=" + numberOfReviews + ",\n" +
                "  lastReview='" + lastReview + '\'' + ",\n" +
                "  reviewsPerMonth=" + reviewsPerMonth + ",\n" +
                "  calculatedHostListingsCount=" + calculatedHostListingsCount + ",\n" +
                "  availability365=" + availability365 + ",\n" +
                "  numberOfReviewsLtm=" + numberOfReviewsLtm + ",\n" +
                "  license='" + license + '\'' + "\n" +
                '}';
    }
}
