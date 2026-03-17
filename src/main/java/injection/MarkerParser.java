package injection;

import model.InjectionPosition;

import java.util.ArrayList;
import java.util.List;

public class MarkerParser {

    private static final char MARKER = '\u00a7';

    public static List<InjectionPosition> parse(String valueWithMarkers) {
        List<InjectionPosition> positions = new ArrayList<>();

        if (valueWithMarkers == null || valueWithMarkers.isEmpty()) {
            return positions;
        }

        List<Integer> markerIndices = new ArrayList<>();
        for (int i = 0; i < valueWithMarkers.length(); i++) {
            if (valueWithMarkers.charAt(i) == MARKER) {
                markerIndices.add(i);
            }
        }

        if (markerIndices.size() % 2 != 0) {
            // Unbalanced markers — ignore last one
            markerIndices.removeLast();
        }

        if (markerIndices.isEmpty()) {
            return positions;
        }

        for (int i = 0; i < markerIndices.size(); i += 2) {
            int start = markerIndices.get(i);
            int end = markerIndices.get(i + 1);

            String prefix = valueWithMarkers.substring(0, start);
            String replaced = valueWithMarkers.substring(start + 1, end);
            String suffix = valueWithMarkers.substring(end + 1);

            // Remove markers from prefix and suffix for this position
            String cleanPrefix = removeMarkers(prefix);
            String cleanSuffix = removeMarkersExceptPair(valueWithMarkers, i, markerIndices);

            positions.add(new InjectionPosition(cleanPrefix, replaced, cleanSuffix));
        }

        return positions;
    }

    private static String removeMarkers(String text) {
        return text.replace(String.valueOf(MARKER), "");
    }

    private static String removeMarkersExceptPair(String full, int currentPairIndex,
                                                   List<Integer> markerIndices) {
        int endMarker = markerIndices.get(currentPairIndex + 1);
        String suffix = full.substring(endMarker + 1);
        return suffix.replace(String.valueOf(MARKER), "");
    }

    public static String getCleanValue(String valueWithMarkers) {
        if (valueWithMarkers == null) return "";
        return valueWithMarkers.replace(String.valueOf(MARKER), "");
    }

    public static String getSinglePositionMarkers(String valueWithMarkers, int posIdx) {
        if (valueWithMarkers == null) return "";

        List<Integer> markerIndices = new ArrayList<>();
        for (int i = 0; i < valueWithMarkers.length(); i++) {
            if (valueWithMarkers.charAt(i) == MARKER) {
                markerIndices.add(i);
            }
        }

        if (markerIndices.size() % 2 != 0) {
            markerIndices.removeLast();
        }

        if (posIdx * 2 + 1 >= markerIndices.size()) {
            return getCleanValue(valueWithMarkers);
        }

        int keepStart = markerIndices.get(posIdx * 2);
        int keepEnd = markerIndices.get(posIdx * 2 + 1);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valueWithMarkers.length(); i++) {
            if (valueWithMarkers.charAt(i) == MARKER && i != keepStart && i != keepEnd) {
                continue;
            }
            sb.append(valueWithMarkers.charAt(i));
        }
        return sb.toString();
    }
}
