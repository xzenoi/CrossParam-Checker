package ui;

import model.AttackResult;

import javax.swing.table.AbstractTableModel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ResultsTableModel extends AbstractTableModel {

    private static final int MAX_BYTES_CACHE = 5000;

    private static final String[] COLUMN_NAMES = {
            "#", "Parameter", "Position", "Payload", "Status", "Length", "Time (ms)", "Time of day"
    };
    private static final Class<?>[] COLUMN_CLASSES = {
            Integer.class, String.class, String.class, String.class,
            String.class, Integer.class, Long.class, String.class
    };

    private final List<AttackResult> allResults = new ArrayList<>();
    private List<AttackResult> filteredResults = new ArrayList<>();

    /** LRU cache: requestNumber -> {requestBytes, responseBytes}. Evicts oldest entries beyond MAX_BYTES_CACHE. */
    private final LinkedHashMap<Integer, byte[][]> bytesCache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, byte[][]> eldest) {
            return size() > MAX_BYTES_CACHE;
        }
    };

    // Filter state
    private boolean show2xx = true;
    private boolean show3xx = true;
    private boolean show4xx = true;
    private boolean show5xx = true;
    private boolean showError = true;
    private String matchString = "";
    private boolean caseSensitive = false;
    private boolean negative = false;

    @Override
    public int getRowCount() {
        return filteredResults.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMN_NAMES.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMN_NAMES[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return COLUMN_CLASSES[columnIndex];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        AttackResult result = filteredResults.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> result.requestNumber();
            case 1 -> result.parameterName();
            case 2 -> result.markerPosition();
            case 3 -> result.payload();
            case 4 -> result.statusCode();
            case 5 -> result.responseLength();
            case 6 -> result.timeMs();
            case 7 -> result.timeOfDay();
            default -> null;
        };
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    public void addResult(AttackResult result) {
        // Cache heavy byte arrays separately
        bytesCache.put(result.requestNumber(),
                new byte[][]{result.requestBytes(), result.responseBytes()});

        // Store slim result (no byte arrays) in the main list
        allResults.add(result.slim());

        // Use full result for initial filter check (bytes still available)
        if (matchesFilter(result)) {
            filteredResults.add(allResults.get(allResults.size() - 1));
            int row = filteredResults.size() - 1;
            fireTableRowsInserted(row, row);
        }
    }

    public void applyFilter(boolean show2xx, boolean show3xx, boolean show4xx, boolean show5xx,
                             boolean showError, String matchString, boolean caseSensitive,
                             boolean negative) {
        this.show2xx = show2xx;
        this.show3xx = show3xx;
        this.show4xx = show4xx;
        this.show5xx = show5xx;
        this.showError = showError;
        this.matchString = matchString;
        this.caseSensitive = caseSensitive;
        this.negative = negative;

        filteredResults = allResults.stream()
                .filter(this::matchesFilter)
                .collect(Collectors.toList());
        fireTableDataChanged();
    }

    private boolean matchesFilter(AttackResult result) {
        if (!statusGroupMatches(result.statusCode())) return false;
        if (!matchStringMatches(result)) return false;
        return true;
    }

    private boolean statusGroupMatches(String statusCode) {
        if ("ERROR".equals(statusCode)) return showError;
        try {
            int code = Integer.parseInt(statusCode);
            if (code >= 200 && code < 300) return show2xx;
            if (code >= 300 && code < 400) return show3xx;
            if (code >= 400 && code < 500) return show4xx;
            if (code >= 500 && code < 600) return show5xx;
        } catch (NumberFormatException e) {
            return true;
        }
        return true;
    }

    private boolean matchStringMatches(AttackResult result) {
        if (matchString == null || matchString.isEmpty()) return true;

        byte[] requestBytes = result.requestBytes();
        byte[] responseBytes = result.responseBytes();

        // Try cache if slim result has empty bytes
        if (requestBytes.length == 0 || responseBytes.length == 0) {
            byte[][] cached = bytesCache.get(result.requestNumber());
            if (cached != null) {
                if (requestBytes.length == 0) requestBytes = cached[0];
                if (responseBytes.length == 0) responseBytes = cached[1];
            } else {
                // Bytes evicted from cache — include result permissively
                return !negative;
            }
        }

        String search = caseSensitive ? matchString : matchString.toLowerCase();

        String requestText = new String(requestBytes, StandardCharsets.UTF_8);
        String responseText = new String(responseBytes, StandardCharsets.UTF_8);
        if (!caseSensitive) {
            requestText = requestText.toLowerCase();
            responseText = responseText.toLowerCase();
        }

        boolean found = requestText.contains(search) || responseText.contains(search);
        return negative != found;
    }

    public AttackResult getResultAt(int row) {
        if (row >= 0 && row < filteredResults.size()) {
            return filteredResults.get(row);
        }
        return null;
    }

    /** Returns cached request bytes for the given request number, or empty array if evicted. */
    public byte[] getRequestBytes(int requestNumber) {
        byte[][] cached = bytesCache.get(requestNumber);
        return cached != null ? cached[0] : new byte[0];
    }

    /** Returns cached response bytes for the given request number, or empty array if evicted. */
    public byte[] getResponseBytes(int requestNumber) {
        byte[][] cached = bytesCache.get(requestNumber);
        return cached != null ? cached[1] : new byte[0];
    }

    public List<AttackResult> getFilteredResults() {
        return new ArrayList<>(filteredResults);
    }

    public void clear() {
        allResults.clear();
        filteredResults.clear();
        bytesCache.clear();
        fireTableDataChanged();
    }
}
