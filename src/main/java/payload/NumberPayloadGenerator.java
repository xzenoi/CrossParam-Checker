package payload;

import java.util.ArrayList;
import java.util.List;

public class NumberPayloadGenerator {

    public List<String> generate(String value, boolean isJsonBody) {
        List<String> payloads = new ArrayList<>();

        try {
            if (value.contains(".")) {
                double n = Double.parseDouble(value);
                payloads.add(String.valueOf(n - 1));
                payloads.add(String.valueOf(n + 1));
                payloads.add(String.valueOf(n / 2));
            } else {
                long n = Long.parseLong(value);
                payloads.add(String.valueOf(n - 1));
                payloads.add(String.valueOf(n + 1));
                payloads.add(String.valueOf(n / 2));
            }
        } catch (NumberFormatException e) {
            return payloads;
        }

        payloads.add("0");
        payloads.add("-1");
        payloads.add("null");
        payloads.add("1/0");

        if (isJsonBody) {
            payloads.add("[Json:quoted:" + value + "]");
        }

        return payloads;
    }
}
