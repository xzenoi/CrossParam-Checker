package payload;

import model.JsonValueType;
import model.ParameterModel;
import model.ValueType;

import java.util.ArrayList;
import java.util.List;

public class PayloadGenerator {

    public record Result(List<String> replacePayloads, List<String> appendPayloads) {}

    private final DateDetector dateDetector = new DateDetector();
    private final ValueTypeDetector valueTypeDetector = new ValueTypeDetector(dateDetector);
    private final NumberPayloadGenerator numberGenerator = new NumberPayloadGenerator();
    private final DatePayloadGenerator dateGenerator = new DatePayloadGenerator();

    public Result generate(ParameterModel param) {
        String value = param.getOriginalValue();

        if (param.isJsonBody() && param.getJsonValueType() == JsonValueType.NUMBER) {
            return new Result(numberGenerator.generate(value, true), List.of());
        }

        if (param.isJsonBody() && param.getJsonValueType() == JsonValueType.STRING) {
            List<String> replacePayloads = new ArrayList<>();
            replacePayloads.add("[Json:unquoted:1]");

            // Detect if the JSON string content looks like a number or date
            ValueType contentType = valueTypeDetector.detect(value);
            if (contentType == ValueType.NUMBER) {
                replacePayloads.addAll(numberGenerator.generate(value, true));
                return new Result(replacePayloads, List.of());
            } else if (contentType == ValueType.DATE) {
                DateDetector.DateResult dateResult = dateDetector.detect(value);
                replacePayloads.addAll(dateGenerator.generate(value, dateResult));
                return new Result(replacePayloads, List.of());
            }

            return new Result(replacePayloads, List.of());
        }

        ValueType type = valueTypeDetector.detect(value);

        switch (type) {
            case NUMBER:
                return new Result(numberGenerator.generate(value, param.isJsonBody()), List.of());
            case DATE:
                DateDetector.DateResult dateResult = dateDetector.detect(value);
                return new Result(dateGenerator.generate(value, dateResult), List.of());
            default:
                return new Result(List.of(), List.of());
        }
    }
}
