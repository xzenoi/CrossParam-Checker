package payload;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DatePayloadGenerator {

    public List<String> generate(String value, DateDetector.DateResult dateResult) {
        List<String> payloads = new ArrayList<>();
        if (dateResult == null) return payloads;

        String format = dateResult.format();
        Object parsed = dateResult.parsedDate();

        if ("unix".equals(format)) {
            long ts = (long) parsed;
            Instant instant = Instant.ofEpochSecond(ts);
            LocalDateTime dt = LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
            payloads.add(String.valueOf(dt.minusDays(1).toEpochSecond(ZoneOffset.UTC)));
            payloads.add(String.valueOf(dt.plusDays(1).toEpochSecond(ZoneOffset.UTC)));
            payloads.add(String.valueOf(dt.minusMonths(1).toEpochSecond(ZoneOffset.UTC)));
        } else if (parsed instanceof LocalDateTime dt) {
            DateTimeFormatter formatter = buildFormatter(format);
            payloads.add(dt.minusDays(1).format(formatter));
            payloads.add(dt.plusDays(1).format(formatter));
            payloads.add(dt.minusMonths(1).format(formatter));
        } else if (parsed instanceof OffsetDateTime odt) {
            DateTimeFormatter formatter = buildFormatter(format);
            payloads.add(odt.minusDays(1).format(formatter));
            payloads.add(odt.plusDays(1).format(formatter));
            payloads.add(odt.minusMonths(1).format(formatter));
        } else if (parsed instanceof LocalDate d) {
            DateTimeFormatter formatter = buildFormatter(format);
            payloads.add(d.minusDays(1).format(formatter));
            payloads.add(d.plusDays(1).format(formatter));
            payloads.add(d.minusMonths(1).format(formatter));
        }

        return payloads;
    }

    private static DateTimeFormatter buildFormatter(String format) {
        if (format.contains("EEE") || format.contains("MMM")) {
            return DateTimeFormatter.ofPattern(format, Locale.ENGLISH);
        }
        return DateTimeFormatter.ofPattern(format);
    }
}
