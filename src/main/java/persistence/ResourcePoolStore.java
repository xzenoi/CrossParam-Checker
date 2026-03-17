package persistence;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.persistence.Preferences;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import model.ResourcePoolConfig;
import util.JsonMapper;

import java.util.ArrayList;
import java.util.List;

public class ResourcePoolStore {

    private static final String NAMES_KEY = "crossparamchecker.pools.names";
    private static final String POOL_PREFIX = "crossparamchecker.pool.";
    private static final String SELECTED_KEY = "crossparamchecker.pools.selected";
    private static final String DEFAULT_NAME = "Default resource pool";

    private final Preferences prefs;
    private final MontoyaApi api;

    public ResourcePoolStore(MontoyaApi api) {
        this.api = api;
        this.prefs = api.persistence().preferences();
        init();
    }

    private void init() {
        if (!exists(DEFAULT_NAME)) {
            addPool(DEFAULT_NAME, ResourcePoolConfig.defaultPool());
        }
    }

    public synchronized List<String> getPoolNames() {
        String json = prefs.getString(NAMES_KEY);
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return JsonMapper.get().readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }

    public synchronized ResourcePoolConfig getPool(String name) {
        String json = prefs.getString(POOL_PREFIX + sanitizeKey(name) + ".config");
        if (json == null) return ResourcePoolConfig.defaultPool();
        try {
            return JsonMapper.get().readValue(json, ResourcePoolConfig.class);
        } catch (JsonProcessingException e) {
            api.logging().logToError("ResourcePoolStore: corrupt config for pool " + name);
            return ResourcePoolConfig.defaultPool();
        }
    }

    public synchronized void savePool(String name, ResourcePoolConfig config) {
        try {
            String json = JsonMapper.get().writeValueAsString(config);
            prefs.setString(POOL_PREFIX + sanitizeKey(name) + ".config", json);
        } catch (JsonProcessingException e) {
            api.logging().logToError("ResourcePoolStore: failed to serialize pool " + name);
        }
    }

    public synchronized void addPool(String name, ResourcePoolConfig config) {
        List<String> names = getPoolNames();
        if (names.stream().noneMatch(n -> n.equalsIgnoreCase(name))) {
            names.add(name);
            saveNames(names);
        }
        savePool(name, config);
    }

    public synchronized void deletePool(String name) {
        if (DEFAULT_NAME.equalsIgnoreCase(name)) return;
        List<String> names = getPoolNames();
        names.removeIf(n -> n.equalsIgnoreCase(name));
        saveNames(names);
        prefs.setString(POOL_PREFIX + sanitizeKey(name) + ".config", null);
    }

    public synchronized boolean exists(String name) {
        return getPoolNames().stream().anyMatch(n -> n.equalsIgnoreCase(name));
    }

    private void saveNames(List<String> names) {
        try {
            String json = JsonMapper.get().writeValueAsString(names);
            prefs.setString(NAMES_KEY, json);
        } catch (JsonProcessingException e) {
            api.logging().logToError("ResourcePoolStore: failed to serialize names");
        }
    }

    public synchronized void saveSelectedPoolName(String name) {
        prefs.setString(SELECTED_KEY, name);
    }

    public synchronized String getSelectedPoolName() {
        String name = prefs.getString(SELECTED_KEY);
        if (name == null || !exists(name)) return DEFAULT_NAME;
        return name;
    }

    private String sanitizeKey(String name) {
        return name.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    }
}
