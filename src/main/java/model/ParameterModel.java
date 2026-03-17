package model;

import java.util.ArrayList;
import java.util.List;

public class ParameterModel {
    private final String name;
    private final String originalValue;
    private String valueWithMarkers;
    private String autoValueWithMarkers;
    private String selectedDictionary;
    private boolean enabled;
    private final boolean isJsonBody;
    private final JsonValueType jsonValueType;
    private final ParamLocation location;
    private final List<String> autoReplacePayloads;
    private final List<String> autoAppendPayloads;
    private List<String> manualPayloads;
    private boolean manuallyEdited;

    public ParameterModel(String name, String originalValue, boolean isJsonBody,
                          JsonValueType jsonValueType, ParamLocation location) {
        this.name = name;
        this.originalValue = originalValue;
        this.valueWithMarkers = originalValue + "\u00a7\u00a7";
        this.autoValueWithMarkers = originalValue + "\u00a7\u00a7";
        this.selectedDictionary = "Default";
        this.enabled = true;
        this.isJsonBody = isJsonBody;
        this.jsonValueType = jsonValueType;
        this.location = location;
        this.autoReplacePayloads = new ArrayList<>();
        this.autoAppendPayloads = new ArrayList<>();
        this.manualPayloads = new ArrayList<>();
        this.manuallyEdited = false;
    }

    public String getName() {
        return name;
    }

    public String getOriginalValue() {
        return originalValue;
    }

    public String getValueWithMarkers() {
        return valueWithMarkers;
    }

    public void setValueWithMarkers(String valueWithMarkers) {
        this.valueWithMarkers = valueWithMarkers;
    }

    public String getAutoValueWithMarkers() {
        return autoValueWithMarkers;
    }

    public void setAutoValueWithMarkers(String autoValueWithMarkers) {
        this.autoValueWithMarkers = autoValueWithMarkers;
    }

    public String getSelectedDictionary() {
        return selectedDictionary;
    }

    public void setSelectedDictionary(String selectedDictionary) {
        this.selectedDictionary = selectedDictionary;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isJsonBody() {
        return isJsonBody;
    }

    public JsonValueType getJsonValueType() {
        return jsonValueType;
    }

    public ParamLocation getLocation() {
        return location;
    }

    public List<String> getAutoReplacePayloads() {
        return autoReplacePayloads;
    }

    public void setAutoReplacePayloads(List<String> payloads) {
        this.autoReplacePayloads.clear();
        this.autoReplacePayloads.addAll(payloads);
    }

    public List<String> getAutoAppendPayloads() {
        return autoAppendPayloads;
    }

    public void setAutoAppendPayloads(List<String> payloads) {
        this.autoAppendPayloads.clear();
        this.autoAppendPayloads.addAll(payloads);
    }

    public List<String> getManualPayloads() {
        return manualPayloads;
    }

    public void setManualPayloads(List<String> payloads) {
        this.manualPayloads = new ArrayList<>(payloads);
    }

    public boolean isManuallyEdited() {
        return manuallyEdited;
    }

    public void setManuallyEdited(boolean manuallyEdited) {
        this.manuallyEdited = manuallyEdited;
    }

    /**
     * Returns the flat payload list (strings only) for UI display.
     * Auto-replace payloads are shown first, then manual/dictionary payloads.
     */
    public List<String> getFinalPayloadList() {
        List<String> result = new ArrayList<>(autoReplacePayloads);
        result.addAll(manualPayloads);
        return result;
    }

    /**
     * Returns payload entries paired with the appropriate markers for attack execution.
     * Auto-replace payloads always use autoValueWithMarkers (replace value for numbers/dates).
     * All other payloads (autoAppend, dictionary, user-added) use valueWithMarkers (user markers).
     * Auto-replace payloads are always included, even when manually edited.
     */
    public List<PayloadEntry> getFinalPayloadEntries() {
        List<PayloadEntry> result = new ArrayList<>();

        // Auto-replace payloads always go first with replace markers
        for (String payload : autoReplacePayloads) {
            result.add(new PayloadEntry(payload, autoValueWithMarkers));
        }

        // All manual payloads use user-defined markers
        for (String payload : manualPayloads) {
            result.add(new PayloadEntry(payload, valueWithMarkers));
        }

        return result;
    }

    public void rebuildPayloads(List<String> dictionaryEntries) {
        manualPayloads.clear();
        manualPayloads.addAll(autoAppendPayloads);
        if (dictionaryEntries != null) {
            manualPayloads.addAll(dictionaryEntries);
        }
    }

    public String getAutoPayloadsPreview() {
        List<String> all = new ArrayList<>();
        all.addAll(autoReplacePayloads);
        all.addAll(autoAppendPayloads);
        if (all.isEmpty()) {
            return "";
        }
        return String.join(", ", all);
    }
}
