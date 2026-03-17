package payload;

import model.ValueType;

public class ValueTypeDetector {

    private final DateDetector dateDetector;

    public ValueTypeDetector() {
        this.dateDetector = new DateDetector();
    }

    public ValueTypeDetector(DateDetector dateDetector) {
        this.dateDetector = dateDetector;
    }

    public ValueType detect(String value) {
        if (value == null || value.isBlank()) return ValueType.STRING;

        if (isNumber(value)) {
            // Check if it might be a unix timestamp first
            DateDetector.DateResult dateResult = dateDetector.detect(value);
            if (dateResult != null && "unix".equals(dateResult.format())) {
                return ValueType.DATE;
            }
            return ValueType.NUMBER;
        }

        if (dateDetector.detect(value) != null) {
            return ValueType.DATE;
        }

        return ValueType.STRING;
    }

    public static boolean isNumber(String value) {
        try {
            Double.parseDouble(value);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
