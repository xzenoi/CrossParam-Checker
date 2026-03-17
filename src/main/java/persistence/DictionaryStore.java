package persistence;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.persistence.Preferences;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import util.JsonMapper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class DictionaryStore {

    private static final String NAMES_KEY = "crossparamchecker.dictionaries.names";
    private static final String ENTRY_PREFIX = "crossparamchecker.dictionary.";
    private static final String DEFAULT_NAME = "Default";

    private final Preferences prefs;
    private final MontoyaApi api;

    public DictionaryStore(MontoyaApi api) {
        this.api = api;
        this.prefs = api.persistence().preferences();
        init();
    }

    private void init() {
        if (!exists(DEFAULT_NAME)) {
            List<String> defaults = loadDefaultStrings();
            addDictionary(DEFAULT_NAME);
            saveEntries(DEFAULT_NAME, defaults);
        }
    }

    private List<String> loadDefaultStrings() {
        List<String> entries = new ArrayList<>();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("strings.txt")) {
            if (is == null) return entries;
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                int commentIdx = line.indexOf("//");
                if (commentIdx >= 0) {
                    line = line.substring(0, commentIdx);
                }
                line = line.trim();
                if (!line.isEmpty()) {
                    entries.add(line);
                }
            }
        } catch (Exception e) {
            api.logging().logToError("DictionaryStore: failed to load strings.txt: " + e.getMessage());
        }
        return entries;
    }

    public synchronized List<String> getDictionaryNames() {
        String json = prefs.getString(NAMES_KEY);
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return JsonMapper.get().readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }

    public synchronized List<String> getEntries(String dictionaryName) {
        String json = prefs.getString(ENTRY_PREFIX + sanitizeKey(dictionaryName) + ".entries");
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return JsonMapper.get().readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }

    public synchronized void saveEntries(String dictionaryName, List<String> entries) {
        try {
            String json = JsonMapper.get().writeValueAsString(entries);
            prefs.setString(ENTRY_PREFIX + sanitizeKey(dictionaryName) + ".entries", json);
        } catch (JsonProcessingException e) {
            api.logging().logToError("DictionaryStore: failed to serialize entries for " + dictionaryName);
        }
    }

    public synchronized void addDictionary(String name) {
        List<String> names = getDictionaryNames();
        if (names.stream().noneMatch(n -> n.equalsIgnoreCase(name))) {
            names.add(name);
            saveNames(names);
            saveEntries(name, new ArrayList<>());
        }
    }

    public synchronized void deleteDictionary(String name) {
        if (DEFAULT_NAME.equalsIgnoreCase(name)) return;
        List<String> names = getDictionaryNames();
        names.removeIf(n -> n.equalsIgnoreCase(name));
        saveNames(names);
        prefs.setString(ENTRY_PREFIX + sanitizeKey(name) + ".entries", null);
    }

    public synchronized boolean exists(String name) {
        return getDictionaryNames().stream().anyMatch(n -> n.equalsIgnoreCase(name));
    }

    private void saveNames(List<String> names) {
        try {
            String json = JsonMapper.get().writeValueAsString(names);
            prefs.setString(NAMES_KEY, json);
        } catch (JsonProcessingException e) {
            api.logging().logToError("DictionaryStore: failed to serialize names");
        }
    }

    private String sanitizeKey(String name) {
        return name.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    }
}
