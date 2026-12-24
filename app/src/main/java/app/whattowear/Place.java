package app.whattowear;

final class Place {
    static final Place DEFAULT = new Place("Sydney", "New South Wales", -33.87, 151.21, "Australia/Sydney");
    final String name, region, zone;
    final double lat, lon;

    Place(String name, String region, double lat, double lon, String zone) {
        this.name = name; this.region = region; this.lat = lat; this.lon = lon; this.zone = zone;
    }
}
