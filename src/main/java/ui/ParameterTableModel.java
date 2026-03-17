package ui;

import model.ParameterModel;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

public class ParameterTableModel extends AbstractTableModel {

    private static final String[] COLUMN_NAMES = {"Enable", "Name", "Value", "Dictionary", "Additional Payloads"};
    private static final Class<?>[] COLUMN_CLASSES = {Boolean.class, String.class, String.class, String.class, String.class};

    private final List<ParameterModel> parameters = new ArrayList<>();
    private List<String> availableDictionaries = new ArrayList<>();
    private BiConsumer<String, Integer> dictionaryChangeListener;

    @Override
    public int getRowCount() {
        return parameters.size();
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
        if (columnIndex == 0) return true; // Enable checkbox
        if (columnIndex == 3) { // Dictionary combo
            ParameterModel param = parameters.get(rowIndex);
            return !param.isManuallyEdited();
        }
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        ParameterModel param = parameters.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> param.isEnabled();
            case 1 -> param.getName();
            case 2 -> param.getValueWithMarkers();
            case 3 -> param.getSelectedDictionary();
            case 4 -> param.getAutoPayloadsPreview();
            default -> null;
        };
    }

    @Override
    public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
        ParameterModel param = parameters.get(rowIndex);
        switch (columnIndex) {
            case 0 -> param.setEnabled((Boolean) aValue);
            case 3 -> {
                param.setSelectedDictionary((String) aValue);
                if (dictionaryChangeListener != null) {
                    dictionaryChangeListener.accept((String) aValue, rowIndex);
                }
            }
        }
        fireTableCellUpdated(rowIndex, columnIndex);
    }

    public void setDictionaryChangeListener(BiConsumer<String, Integer> listener) {
        this.dictionaryChangeListener = listener;
    }

    public void setParameters(List<ParameterModel> params) {
        this.parameters.clear();
        this.parameters.addAll(params);
        fireTableDataChanged();
    }

    public List<ParameterModel> getParameters() {
        return parameters;
    }

    public ParameterModel getParameterAt(int row) {
        if (row < 0 || row >= parameters.size()) return null;
        return parameters.get(row);
    }

    public List<ParameterModel> getEnabledParameters() {
        return parameters.stream().filter(ParameterModel::isEnabled).toList();
    }

    public boolean hasEnabledParameters() {
        return parameters.stream().anyMatch(ParameterModel::isEnabled);
    }

    public void setAvailableDictionaries(List<String> dictionaries) {
        this.availableDictionaries = new ArrayList<>(dictionaries);
    }

    public List<String> getAvailableDictionaries() {
        List<String> result = new ArrayList<>();
        result.add("None");
        result.addAll(availableDictionaries);
        return result;
    }

    public void fireRowUpdated(int row) {
        if (row >= 0 && row < parameters.size()) {
            fireTableRowsUpdated(row, row);
        }
    }
}
