package extraction;

import com.fasterxml.jackson.databind.JsonNode;
import model.JsonValueType;
import model.ParamLocation;
import model.ParameterModel;
import util.JsonMapper;

import java.util.ArrayList;
import java.util.List;

public class JsonBodyExtractor {

    public List<ParameterModel> extract(byte[] bodyBytes) throws Exception {
        JsonNode root = JsonMapper.get().readTree(bodyBytes);
        List<ParameterModel> result = new ArrayList<>();
        walkNode(root, "", result);
        return result;
    }

    private void walkNode(JsonNode node, String path, List<ParameterModel> result) {
        if (node.isObject()) {
            node.fields().forEachRemaining(entry -> {
                String childPath = path.isEmpty() ? entry.getKey() : path + "." + entry.getKey();
                walkNode(entry.getValue(), childPath, result);
            });
        } else if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                walkNode(node.get(i), path + "[" + i + "]", result);
            }
        } else {
            JsonValueType type = resolveJsonValueType(node);
            String textValue = node.isNull() ? "null" : node.asText();
            result.add(new ParameterModel(path, textValue, true, type, ParamLocation.BODY_JSON));
        }
    }

    private JsonValueType resolveJsonValueType(JsonNode node) {
        if (node.isNumber()) return JsonValueType.NUMBER;
        if (node.isBoolean()) return JsonValueType.BOOLEAN;
        if (node.isNull()) return JsonValueType.NULL;
        return JsonValueType.STRING;
    }
}
