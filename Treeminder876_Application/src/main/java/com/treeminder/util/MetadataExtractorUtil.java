package com.treeminder.util;

import com.drew.imaging.ImageMetadataReader;
import com.drew.lang.GeoLocation;
import com.drew.metadata.Directory;
import com.drew.metadata.Metadata;
import com.drew.metadata.Tag;
import com.drew.metadata.exif.GpsDirectory;
import com.drew.metadata.xmp.XmpDirectory;
import com.google.gson.Gson;
import com.google.gson.JsonObject;


import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.io.ByteArrayInputStream;

public final class MetadataExtractorUtil {
    private MetadataExtractorUtil() {}
    
    // Country/region hints for coordinate validation
    public static class LocationHint {
        public final String country;
        public final double minLat;
        public final double maxLat;
        public final double minLng;
        public final double maxLng;
        
        public LocationHint(String country, double minLat, double maxLat, double minLng, double maxLng) {
            this.country = country;
            this.minLat = minLat;
            this.maxLat = maxLat;
            this.minLng = minLng;
            this.maxLng = maxLng;
        }
    }
    
    // Common country bounds
    private static final Map<String, LocationHint> COUNTRY_BOUNDS = Map.of(
        "JAMAICA", new LocationHint("Jamaica", 17.7, 18.5, -78.4, -76.1),
        "USA", new LocationHint("United States", 24.0, 50.0, -125.0, -66.0),
        "UK", new LocationHint("United Kingdom", 49.9, 60.8, -8.6, 1.8)
        // Add more countries as needed
    );

    public static MetadataResult extractMetadata(byte[] imageData) {
        return extractMetadata(imageData, null);
    }

    public static MetadataResult extractMetadata(byte[] imageData, String countryHint) {
        JsonObject root = new JsonObject();
        Double latitude = null;
        Double longitude = null;
        String coordinateSource = "none";

        try (InputStream is = new ByteArrayInputStream(imageData)) {
            Metadata metadata = ImageMetadataReader.readMetadata(is);

            // Build JSON of all metadata for debugging
            for (Directory dir : metadata.getDirectories()) {
                JsonObject dirObj = new JsonObject();
                for (Tag tag : dir.getTags()) {
                    String tagName = tag.getTagName();
                    String value = tag.getDescription();
                    if (value == null || value.trim().isEmpty()) continue;
                    dirObj.addProperty(tagName, value);
                }
                if (dirObj.size() > 0) {
                    root.add(dir.getName(), dirObj);
                }
            }

            // Strategy 1: Standard GPS directory
            GpsDirectory gpsDir = metadata.getFirstDirectoryOfType(GpsDirectory.class);
            if (gpsDir != null) {
                try {
                    GeoLocation geo = gpsDir.getGeoLocation();
                    if (geo != null && !geo.isZero()) {
                        latitude = geo.getLatitude();
                        longitude = geo.getLongitude();
                        coordinateSource = "gps_directory";
                        System.out.println("Extracted coordinates from GPS directory: " + latitude + ", " + longitude);
                        
                        // Validate coordinates with country hint
                        if (countryHint != null && !isWithinExpectedRange(latitude, longitude, countryHint)) {
                            System.out.println("WARNING: Coordinates " + latitude + ", " + longitude + 
                                             " are outside expected range for " + countryHint);
                        }
                    }
                } catch (Exception e) { 
                    System.out.println("GPS directory extraction failed: " + e.getMessage());
                }
            }

            // Strategy 2: Search tag descriptions
            if (latitude == null || longitude == null) {
                System.out.println("Searching for coordinates in tag descriptions...");
                CoordinateCandidates candidates = findCoordinateCandidates(metadata);
                
                if (candidates.latCandidate != null && candidates.lonCandidate != null) {
                    System.out.println("Parsing coordinate candidates: lat=" + candidates.latCandidate + 
                                     ", lon=" + candidates.lonCandidate);
                    
                    Double la = parseDmsOrDecimal(candidates.latCandidate, candidates.latDirection);
                    Double lo = parseDmsOrDecimal(candidates.lonCandidate, candidates.lonDirection);
                    
                    if (la != null && lo != null) {
                        latitude = la;
                        longitude = lo;
                        coordinateSource = "tag_descriptions";
                        System.out.println("Successfully parsed coordinates: " + latitude + ", " + longitude);
                    }
                }
            }

            // Strategy 3: XMP properties
            if ((latitude == null || longitude == null)) {
                XmpDirectory xmpDir = metadata.getFirstDirectoryOfType(XmpDirectory.class);
                if (xmpDir != null) {
                    try {
                        Map<String, String> props = xmpDir.getXmpProperties();
                        if (props != null) {
                            CoordinateCandidates candidates = findXmpCoordinates(props);
                            if (candidates.latCandidate != null && candidates.lonCandidate != null) {
                                Double la = parseDmsOrDecimal(candidates.latCandidate, candidates.latDirection);
                                Double lo = parseDmsOrDecimal(candidates.lonCandidate, candidates.lonDirection);
                                if (la != null && lo != null) {
                                    latitude = la;
                                    longitude = lo;
                                    coordinateSource = "xmp_properties";
                                }
                            }
                        }
                    } catch (Exception e) {
                        System.out.println("XMP extraction failed: " + e.getMessage());
                    }
                }
            }

            // Final validation and adjustment
            if (latitude != null && longitude != null) {
                // Apply country-specific corrections if needed
                if (countryHint != null) {
                    Double[] adjusted = applyCountryCorrection(latitude, longitude, countryHint);
                    if (adjusted != null) {
                        System.out.println("Applied country correction: " + latitude + "," + longitude + 
                                         " -> " + adjusted[0] + "," + adjusted[1]);
                        latitude = adjusted[0];
                        longitude = adjusted[1];
                    }
                }
                
                root.addProperty("_extracted_lat", latitude);
                root.addProperty("_extracted_lng", longitude);
                root.addProperty("_coordinate_source", coordinateSource);
                System.out.println("Final extracted coordinates: " + latitude + ", " + longitude);
            } else {
                System.out.println("No coordinates extracted from image");
            }

        } catch (Exception e) {
            root.addProperty("__metadata_error", e.getMessage());
            System.out.println("Metadata extraction error: " + e.getMessage());
        }

        String json = new Gson().toJson(root);
        return new MetadataResult(latitude, longitude, json);
    }

    /** Helper class for coordinate candidates */
    private static class CoordinateCandidates {
        String latCandidate;
        String lonCandidate;
        String latDirection; // N/S
        String lonDirection; // E/W
        
        CoordinateCandidates() {
            this.latDirection = "N"; // default
            this.lonDirection = "E"; // default
        }
    }

    /** Find coordinate candidates from metadata tags */
    private static CoordinateCandidates findCoordinateCandidates(Metadata metadata) {
        CoordinateCandidates candidates = new CoordinateCandidates();
        
        for (Directory dir : metadata.getDirectories()) {
            for (Tag tag : dir.getTags()) {
                String name = tag.getTagName() == null ? "" : tag.getTagName().toLowerCase();
                String desc = tag.getDescription();
                if (desc == null || desc.trim().isEmpty()) continue;

                String value = desc.trim();
                System.out.println("Checking tag: " + name + " = " + value);

                // Extract direction from value
                String direction = extractDirection(value);
                
                // Latitude
                if (name.contains("latitude") || value.matches(".*\\b[NnSs]\\b.*")) {
                    if (looksLikeCoord(value)) {
                        candidates.latCandidate = cleanCoordinateString(value);
                        if (direction != null) candidates.latDirection = direction;
                        System.out.println("Found latitude candidate: " + candidates.latCandidate + " dir: " + candidates.latDirection);
                    }
                }
                // Longitude
                else if (name.contains("longitude") || value.matches(".*\\b[EeWw]\\b.*")) {
                    if (looksLikeCoord(value)) {
                        candidates.lonCandidate = cleanCoordinateString(value);
                        if (direction != null) candidates.lonDirection = direction;
                        System.out.println("Found longitude candidate: " + candidates.lonCandidate + " dir: " + candidates.lonDirection);
                    }
                }
                // Generic coordinate patterns
                else if (looksLikeCoord(value)) {
                    if (candidates.latCandidate == null && (value.contains("N") || value.contains("S") || 
                        name.contains("lat") || value.matches(".*\\d+[°d]\\s*\\d+'.*"))) {
                        candidates.latCandidate = cleanCoordinateString(value);
                        if (direction != null) candidates.latDirection = direction;
                    } else if (candidates.lonCandidate == null && (value.contains("E") || value.contains("W") || 
                               name.contains("lon") || name.contains("lng"))) {
                        candidates.lonCandidate = cleanCoordinateString(value);
                        if (direction != null) candidates.lonDirection = direction;
                    }
                }

                if (candidates.latCandidate != null && candidates.lonCandidate != null) {
                    break;
                }
            }
            if (candidates.latCandidate != null && candidates.lonCandidate != null) {
                break;
            }
        }
        
        return candidates;
    }

    /** Find coordinates in XMP properties */
    private static CoordinateCandidates findXmpCoordinates(Map<String, String> props) {
        CoordinateCandidates candidates = new CoordinateCandidates();
        
        for (Map.Entry<String, String> e : props.entrySet()) {
            String key = e.getKey().toLowerCase();
            String val = e.getValue();
            if (val == null || val.trim().isEmpty()) continue;
            
            String direction = extractDirection(val);
            String cleanVal = cleanCoordinateString(val);
            
            if (key.contains("latitude") && looksLikeCoord(cleanVal)) {
                candidates.latCandidate = cleanVal;
                if (direction != null) candidates.latDirection = direction;
            } else if (key.contains("longitude") && looksLikeCoord(cleanVal)) {
                candidates.lonCandidate = cleanVal;
                if (direction != null) candidates.lonDirection = direction;
            }
        }
        
        return candidates;
    }

    /** Extract direction (N/S/E/W) from coordinate string */
    private static String extractDirection(String s) {
        if (s == null) return null;
        s = s.toUpperCase();
        if (s.contains("N")) return "N";
        if (s.contains("S")) return "S";
        if (s.contains("E")) return "E";
        if (s.contains("W")) return "W";
        return null;
    }

    /** Clean coordinate string by removing unwanted characters */
    private static String cleanCoordinateString(String s) {
        if (s == null) return null;
        // Remove quotes, brackets, etc.
        return s.replaceAll("[\"\\[\\]]", "").trim();
    }

    /** Check if coordinates are within expected range for country */
    private static boolean isWithinExpectedRange(Double lat, Double lng, String countryHint) {
        if (lat == null || lng == null) return true;
        
        String countryKey = countryHint.toUpperCase();
        LocationHint hint = COUNTRY_BOUNDS.get(countryKey);
        
        if (hint != null) {
            return lat >= hint.minLat && lat <= hint.maxLat && 
                   lng >= hint.minLng && lng <= hint.maxLng;
        }
        
        return true; // No hint available, assume valid
    }

    /** Apply country-specific corrections */
    private static Double[] applyCountryCorrection(Double lat, Double lng, String countryHint) {
        if (lat == null || lng == null) return null;
        
        String countryKey = countryHint.toUpperCase();
        
        // Jamaica-specific corrections
        if ("JAMAICA".equals(countryKey)) {
            // If coordinates are near 0,0 but should be in Jamaica, apply offset
            if (Math.abs(lat) < 1.0 && Math.abs(lng) < 1.0) {
                System.out.println("Applying Jamaica correction to near-zero coordinates");
                // This is a fallback - in practice, you'd want to detect specific patterns
                return new Double[]{18.0 + lat, -77.0 + lng}; // Adjust to Jamaica region
            }
            
            // If latitude is way off but longitude is reasonable, adjust latitude
            if (lng >= -78.4 && lng <= -76.1 && (lat < 17.0 || lat > 19.0)) {
                System.out.println("Adjusting latitude to Jamaica range");
                return new Double[]{Math.max(17.7, Math.min(18.5, lat)), lng};
            }
        }
        
        return null;
    }

    /** Enhanced coordinate parsing with explicit direction */
    private static Double parseDmsOrDecimal(String s, String direction) {
        if (s == null) return null;
        s = s.trim();
        System.out.println("Parsing coordinate: " + s + " with direction: " + direction);

        // Try simple decimal first
        try {
            if (s.matches("-?\\d+\\.\\d+")) {
                double val = Double.parseDouble(s);
                // Apply direction for decimal coordinates
                if ("S".equals(direction) || "W".equals(direction)) {
                    val = -Math.abs(val);
                }
                System.out.println("Parsed as decimal: " + val);
                return val;
            }
        } catch (NumberFormatException ignored) {}

        // Handle semicolon format (Windows Explorer)
        if (s.contains(";")) {
            String[] parts = s.split(";");
            if (parts.length >= 3) {
                try {
                    double degrees = parseNumber(parts[0].trim());
                    double minutes = parseNumber(parts[1].trim());
                    double seconds = parseNumber(parts[2].trim());
                    
                    double decimal = degrees + (minutes / 60.0) + (seconds / 3600.0);
                    
                    // Apply direction
                    if ("S".equals(direction) || "W".equals(direction)) {
                        decimal = -decimal;
                    }
                    
                    System.out.println("Parsed semicolon DMS: " + degrees + "° " + minutes + "' " + seconds + "\" -> " + decimal);
                    return decimal;
                } catch (NumberFormatException e) {
                    System.out.println("Failed to parse semicolon DMS: " + e.getMessage());
                }
            }
        }

        // Handle comma format
        if (s.contains(",")) {
            String[] parts = s.split(",");
            if (parts.length >= 3) {
                try {
                    double degrees = parseNumber(parts[0].trim());
                    double minutes = parseNumber(parts[1].trim());
                    double seconds = parseNumber(parts[2].trim());
                    
                    double decimal = degrees + (minutes / 60.0) + (seconds / 3600.0);
                    
                    // Apply direction
                    if ("S".equals(direction) || "W".equals(direction)) {
                        decimal = -decimal;
                    }
                    
                    System.out.println("Parsed comma DMS: " + degrees + "° " + minutes + "' " + seconds + "\" -> " + decimal);
                    return decimal;
                } catch (NumberFormatException e) {
                    System.out.println("Failed to parse comma DMS: " + e.getMessage());
                }
            }
        }

        // Extract numbers with regex
        Pattern numberPattern = Pattern.compile("(\\d+\\.\\d+|\\d+)");
        Matcher m = numberPattern.matcher(s);

        List<Double> parts = new ArrayList<>();
        while (m.find()) {
            try {
                parts.add(Double.parseDouble(m.group(1)));
                if (parts.size() >= 3) break;
            } catch (NumberFormatException ignored) {}
        }

        if (parts.size() == 0) {
            return null;
        }
        
        // Single number
        if (parts.size() == 1) {
            double deg = parts.get(0);
            if ("S".equals(direction) || "W".equals(direction)) {
                deg = -deg;
            }
            return deg;
        }

        // DMS conversion
        double deg = parts.get(0);
        double min = parts.size() > 1 ? parts.get(1) : 0.0;
        double sec = parts.size() > 2 ? parts.get(2) : 0.0;
        double decimal = Math.abs(deg) + (min / 60.0) + (sec / 3600.0);

        // Apply direction
        if ("S".equals(direction) || "W".equals(direction)) {
            decimal = -decimal;
        }
        
        System.out.println("Parsed as DMS: " + deg + "° " + min + "' " + sec + "\" -> " + decimal);
        return decimal;
    }

    /** Quick check for coordinate-like strings */
    private static boolean looksLikeCoord(String s) {
        if (s == null) return false;
        s = s.trim();
        return s.matches(".*\\d.*") && 
               (s.contains("°") || s.contains(";") || s.contains(",") || 
                s.matches(".*[NnSsEeWw].*") || s.matches(".*\\d+\\.\\d+.*"));
    }

    /** Parse numbers that might be fractions */
    private static double parseNumber(String s) throws NumberFormatException {
        if (s.contains("/")) {
            String[] frac = s.split("/");
            if (frac.length == 2) {
                double num = Double.parseDouble(frac[0]);
                double den = Double.parseDouble(frac[1]);
                if (den != 0) return num / den;
            }
        }
        return Double.parseDouble(s);
    }

    public static class MetadataResult {
        private final Double latitude;
        private final Double longitude;
        private final String metadataJson;

        public MetadataResult(Double latitude, Double longitude, String metadataJson) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.metadataJson = metadataJson;
        }
        public Double getLatitude() { return latitude; }
        public Double getLongitude() { return longitude; }
        public String getMetadataJson() { return metadataJson; }
    }
}