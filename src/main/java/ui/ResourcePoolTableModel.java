package ui;

import model.ResourcePoolConfig;
import persistence.ResourcePoolStore;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class ResourcePoolTableModel extends AbstractTableModel {

    private static final String[] COLUMN_NAMES = {"", "Resource pool", "Concurrent requests", "Request delay", "Random delay"};
    private static final Class<?>[] COLUMN_CLASSES = {Boolean.class, String.class, Integer.class, String.class, String.class};

    private final ResourcePoolStore store;
    private final List<String> poolNames = new ArrayList<>();
    private final List<ResourcePoolConfig> configs = new ArrayList<>();
    private int selectedIndex = 0;

    public ResourcePoolTableModel(ResourcePoolStore store) {
        this.store = store;
        refresh();
    }

    public void refresh() {
        poolNames.clear();
        configs.clear();
        List<String> names = store.getPoolNames();
        for (String name : names) {
            poolNames.add(name);
            configs.add(store.getPool(name));
        }
        // Restore persisted selection
        String savedName = store.getSelectedPoolName();
        selectedIndex = 0;
        for (int i = 0; i < poolNames.size(); i++) {
            if (poolNames.get(i).equals(savedName)) {
                selectedIndex = i;
                break;
            }
        }
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return poolNames.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMN_NAMES.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMN_NAMES[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return COLUMN_CLASSES[columnIndex];
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        ResourcePoolConfig config = configs.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> rowIndex == selectedIndex;
            case 1 -> poolNames.get(rowIndex);
            case 2 -> config.maxConcurrentRequests();
            case 3 -> config.delayMs() > 0 ? config.delayMs() + " ms" : "-";
            case 4 -> config.randomDelay() ? "Yes" : "-";
            default -> null;
        };
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int index) {
        if (index >= 0 && index < poolNames.size()) {
            selectedIndex = index;
            store.saveSelectedPoolName(poolNames.get(index));
            fireTableDataChanged();
        }
    }

    public String getSelectedPoolName() {
        if (selectedIndex >= 0 && selectedIndex < poolNames.size()) {
            return poolNames.get(selectedIndex);
        }
        return "Default resource pool";
    }

    public ResourcePoolConfig getSelectedConfig() {
        if (selectedIndex >= 0 && selectedIndex < configs.size()) {
            return configs.get(selectedIndex);
        }
        return ResourcePoolConfig.defaultPool();
    }

    public String getPoolNameAt(int row) {
        if (row >= 0 && row < poolNames.size()) {
            return poolNames.get(row);
        }
        return null;
    }
}
