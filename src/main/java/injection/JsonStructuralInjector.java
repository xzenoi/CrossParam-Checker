package injection;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import util.JsonMapper;

public class JsonStructuralInjector {

    public String inject(byte[] bodyBytes, String paramPath, String newValue) throws Exception {
        ObjectMapper mapper = JsonMapper.get();
        JsonNode rootNode = mapper.readTree(bodyBytes);

        String[] parts = splitPath(paramPath);
        JsonNode parent = navigateToParent(rootNode, parts);
        String leafKey = parts[parts.length - 1];

        // Handle array index notation: key[0] -> key at index 0
        int arrayIndex = -1;
        if (leafKey.contains("[")) {
            int bracketStart = leafKey.indexOf('[');
            int bracketEnd = leafKey.indexOf(']');
            arrayIndex = Integer.parseInt(leafKey.substring(bracketStart + 1, bracketEnd));
            leafKey = leafKey.substring(0, bracketStart);

            if (parent instanceof ObjectNode objNode) {
                parent = objNode.get(leafKey);
            }
        }

        if (parent == null) {
            return mapper.writeValueAsString(rootNode);
        }

        if ("[Json:unquoted:1]".equals(newValue)) {
            if (arrayIndex >= 0 && parent instanceof ArrayNode arrNode) {
                arrNode.set(arrayIndex, mapper.valueToTree(1));
            } else if (parent instanceof ObjectNode objNode) {
                objNode.put(leafKey, 1);
            }
        } else if (newValue.matches("\\[Json:quoted:.*]")) {
            String n = newValue.replaceAll("\\[Json:quoted:(.*?)]", "$1");
            if (arrayIndex >= 0 && parent instanceof ArrayNode arrNode) {
                arrNode.set(arrayIndex, mapper.valueToTree(n));
            } else if (parent instanceof ObjectNode objNode) {
                objNode.put(leafKey, n);
            }
        } else {
            if (arrayIndex >= 0 && parent instanceof ArrayNode arrNode) {
                arrNode.set(arrayIndex, mapper.valueToTree(newValue));
            } else if (parent instanceof ObjectNode objNode) {
                objNode.put(leafKey, newValue);
            }
        }

        return mapper.writeValueAsString(rootNode);
    }

    private String[] splitPath(String path) {
        // Split by dots, but not inside brackets
        // e.g. "user.address.city" -> ["user", "address", "city"]
        // e.g. "tags[0]" -> ["tags[0]"]
        // e.g. "user.tags[0]" -> ["user", "tags[0]"]
        return path.split("\\.");
    }

    private JsonNode navigateToParent(JsonNode root, String[] parts) {
        JsonNode current = root;
        for (int i = 0; i < parts.length - 1; i++) {
            String part = parts[i];
            int arrayIndex = -1;
            String key = part;

            if (part.contains("[")) {
                int bracketStart = part.indexOf('[');
                int bracketEnd = part.indexOf(']');
                arrayIndex = Integer.parseInt(part.substring(bracketStart + 1, bracketEnd));
                key = part.substring(0, bracketStart);
            }

            if (current instanceof ObjectNode) {
                current = current.get(key);
            }

            if (arrayIndex >= 0 && current != null && current.isArray()) {
                current = current.get(arrayIndex);
            }

            if (current == null) return null;
        }
        return current;
    }
}
