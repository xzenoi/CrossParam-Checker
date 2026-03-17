package payload;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public class DateDetector {

    public record DateResult(String format, Object parsedDate) {}

    private static final String[] OFFSET_DATE_TIME_FORMATS = {
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
    };

    private static final String[] DATE_TIME_FORMATS = {
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy/MM/dd HH:mm:ss",
            "yyyy/MM/dd HH:mm",
            "dd/MM/yyyy HH:mm:ss",
            "dd.MM.yyyy HH:mm:ss",
            "dd-MM-yyyy HH:mm:ss",
            "MM/dd/yyyy HH:mm:ss",
            "dd/MM/yyyy HH:mm",
            "dd.MM.yyyy HH:mm",
            "dd-MM-yyyy HH:mm",
            "MM/dd/yyyy HH:mm",
    };

    private static final String[] DATE_ONLY_FORMATS = {
            "yyyy-MM-dd",
            "yyyy/MM/dd",
            "dd/MM/yyyy",
            "dd.MM.yyyy",
            "dd-MM-yyyy",
            "MM/dd/yyyy",
            "MM-dd-yyyy",
    };

    private static final String[] RFC_DATE_TIME_FORMATS = {
            "EEE, dd MMM yyyy HH:mm:ss",
    };

    // Pre-compiled formatters
    private static final DateTimeFormatter[] OFFSET_FORMATTERS;
    private static final DateTimeFormatter[] DATE_TIME_FORMATTERS;
    private static final DateTimeFormatter[] DATE_ONLY_FORMATTERS;
    private static final DateTimeFormatter[] RFC_FORMATTERS;

    static {
        OFFSET_FORMATTERS = new DateTimeFormatter[OFFSET_DATE_TIME_FORMATS.length];
        for (int i = 0; i < OFFSET_DATE_TIME_FORMATS.length; i++) {
            OFFSET_FORMATTERS[i] = DateTimeFormatter.ofPattern(OFFSET_DATE_TIME_FORMATS[i]);
        }
        DATE_TIME_FORMATTERS = new DateTimeFormatter[DATE_TIME_FORMATS.length];
        for (int i = 0; i < DATE_TIME_FORMATS.length; i++) {
            DATE_TIME_FORMATTERS[i] = DateTimeFormatter.ofPattern(DATE_TIME_FORMATS[i]);
        }
        DATE_ONLY_FORMATTERS = new DateTimeFormatter[DATE_ONLY_FORMATS.length];
        for (int i = 0; i < DATE_ONLY_FORMATS.length; i++) {
            DATE_ONLY_FORMATTERS[i] = DateTimeFormatter.ofPattern(DATE_ONLY_FORMATS[i]);
        }
        RFC_FORMATTERS = new DateTimeFormatter[RFC_DATE_TIME_FORMATS.length];
        for (int i = 0; i < RFC_DATE_TIME_FORMATS.length; i++) {
            RFC_FORMATTERS[i] = DateTimeFormatter.ofPattern(RFC_DATE_TIME_FORMATS[i], Locale.ENGLISH);
        }
    }

    public DateResult detect(String value) {
        if (value == null || value.isBlank()) return null;

        // Try offset date-time formats (with timezone)
        for (int i = 0; i < OFFSET_FORMATTERS.length; i++) {
            try {
                OffsetDateTime odt = OffsetDateTime.parse(value, OFFSET_FORMATTERS[i]);
                return new DateResult(OFFSET_DATE_TIME_FORMATS[i], odt);
            } catch (DateTimeParseException ignored) {}
        }

        // Try date-time formats
        for (int i = 0; i < DATE_TIME_FORMATTERS.length; i++) {
            try {
                LocalDateTime dt = LocalDateTime.parse(value, DATE_TIME_FORMATTERS[i]);
                return new DateResult(DATE_TIME_FORMATS[i], dt);
            } catch (DateTimeParseException ignored) {}
        }

        // Try RFC 2822 style formats (English locale)
        for (int i = 0; i < RFC_FORMATTERS.length; i++) {
            try {
                LocalDateTime dt = LocalDateTime.parse(value, RFC_FORMATTERS[i]);
                return new DateResult(RFC_DATE_TIME_FORMATS[i], dt);
            } catch (DateTimeParseException ignored) {}
        }

        // Try date-only formats
        for (int i = 0; i < DATE_ONLY_FORMATTERS.length; i++) {
            try {
                LocalDate d = LocalDate.parse(value, DATE_ONLY_FORMATTERS[i]);
                return new DateResult(DATE_ONLY_FORMATS[i], d);
            } catch (DateTimeParseException ignored) {}
        }

        // Unix timestamp detection (seconds since epoch, reasonable range)
        try {
            long ts = Long.parseLong(value);
            if (ts > 100000000L && ts < 100000000000L) {
                return new DateResult("unix", ts);
            }
        } catch (NumberFormatException ignored) {}

        return null;
    }
}
