package ui;

import persistence.DictionaryStore;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Consumer;

public class PayloadListPanel extends JPanel {

    public enum Config {
        PARAMETERS,
        SETTINGS
    }

    private final Config config;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final DictionaryStore dictionaryStore;
    private final Frame ownerFrame;
    private JComboBox<String> dictCombo;
    private Consumer<Void> onModified;

    public PayloadListPanel(Config config, DictionaryStore dictionaryStore, Frame ownerFrame) {
        this.config = config;
        this.dictionaryStore = dictionaryStore;
        this.ownerFrame = ownerFrame;

        setLayout(new BorderLayout());

        tableModel = new DefaultTableModel(new Object[]{"Payload"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        JPanel buttonsPanel = new JPanel();
        buttonsPanel.setLayout(new BoxLayout(buttonsPanel, BoxLayout.Y_AXIS));
        buttonsPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 5));

        addButton(buttonsPanel, "Paste", this::onPaste);
        if (config == Config.SETTINGS) {
            addButton(buttonsPanel, "Load\u2026", this::onLoad);
        }
        addButton(buttonsPanel, "Remove", this::onRemove);
        if (config == Config.SETTINGS) {
            addButton(buttonsPanel, "Clear", this::onClear);
        }
        addButton(buttonsPanel, "Deduplicate", this::onDeduplicate);
        if (config == Config.PARAMETERS) {
            addButton(buttonsPanel, "Reset", this::onReset);
        }

        JPanel topArea = new JPanel(new BorderLayout());
        topArea.add(buttonsPanel, BorderLayout.WEST);
        topArea.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottomPanel = createBottomPanel();

        add(topArea, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));

        JPanel addRow = new JPanel(new BorderLayout(5, 0));
        JButton addBtn = new JButton("Add");
        JTextField addField = new JTextField();
        addField.setToolTipText("Enter a new item");

        addBtn.addActionListener(e -> {
            String text = addField.getText();
            if (!text.isEmpty()) {
                tableModel.addRow(new Object[]{text});
                addField.setText("");
                notifyModified();
            }
        });

        addField.addActionListener(e -> {
            String text = addField.getText();
            if (!text.isEmpty()) {
                tableModel.addRow(new Object[]{text});
                addField.setText("");
                notifyModified();
            }
        });

        addRow.add(addBtn, BorderLayout.WEST);
        addRow.add(addField, BorderLayout.CENTER);

        JPanel addFromListRow = new JPanel(new BorderLayout());
        dictCombo = new JComboBox<>();
        dictCombo.addItem("Add from list...");
        if (dictionaryStore != null) {
            for (String name : dictionaryStore.getDictionaryNames()) {
                dictCombo.addItem(name);
            }
        }
        dictCombo.addActionListener(e -> {
            int idx = dictCombo.getSelectedIndex();
            if (idx > 0) {
                String dictName = (String) dictCombo.getSelectedItem();
                if (dictionaryStore != null && dictName != null) {
                    List<String> entries = dictionaryStore.getEntries(dictName);
                    for (String entry : entries) {
                        tableModel.addRow(new Object[]{entry});
                    }
                    notifyModified();
                }
                dictCombo.setSelectedIndex(0);
            }
        });
        addFromListRow.add(dictCombo, BorderLayout.CENTER);

        panel.add(addRow, BorderLayout.NORTH);
        panel.add(addFromListRow, BorderLayout.SOUTH);

        return panel;
    }

    private void addButton(JPanel panel, String text, Runnable action) {
        JButton btn = new JButton(text);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(120, 28));
        btn.addActionListener(e -> action.run());
        panel.add(btn);
        panel.add(Box.createVerticalStrut(3));
    }

    private void onPaste() {
        try {
            String clip = (String) Toolkit.getDefaultToolkit()
                    .getSystemClipboard().getData(DataFlavor.stringFlavor);
            if (clip != null) {
                String[] lines = clip.split("\\r?\\n");
                for (String line : lines) {
                    if (!line.isEmpty()) {
                        tableModel.addRow(new Object[]{line});
                    }
                }
                notifyModified();
            }
        } catch (Exception ex) {
            // clipboard unavailable
        }
    }

    private void onLoad() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(ownerFrame) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.isEmpty()) {
                        tableModel.addRow(new Object[]{line});
                    }
                }
                notifyModified();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(ownerFrame, "Failed to load file: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void onRemove() {
        int[] rows = table.getSelectedRows();
        for (int i = rows.length - 1; i >= 0; i--) {
            tableModel.removeRow(rows[i]);
        }
        if (rows.length > 0) {
            notifyModified();
        }
    }

    private void onClear() {
        int result = JOptionPane.showConfirmDialog(ownerFrame,
                "Clear all entries?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            tableModel.setRowCount(0);
            notifyModified();
        }
    }

    private void onDeduplicate() {
        List<String> items = getPayloads();
        LinkedHashSet<String> unique = new LinkedHashSet<>(items);
        if (unique.size() < items.size()) {
            setPayloads(new ArrayList<>(unique));
            notifyModified();
        }
    }

    private Runnable resetCallback;

    public void setResetCallback(Runnable callback) {
        this.resetCallback = callback;
    }

    private void onReset() {
        if (resetCallback != null) {
            resetCallback.run();
        }
    }

    public List<String> getPayloads() {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            items.add((String) tableModel.getValueAt(i, 0));
        }
        return items;
    }

    public void setPayloads(List<String> payloads) {
        tableModel.setRowCount(0);
        for (String p : payloads) {
            tableModel.addRow(new Object[]{p});
        }
    }

    public void setOnModified(Consumer<Void> callback) {
        this.onModified = callback;
    }

    private void notifyModified() {
        if (onModified != null) {
            onModified.accept(null);
        }
    }

    public void refreshDictionaryCombo() {
        if (dictCombo == null || dictionaryStore == null) return;
        // Temporarily remove listeners to avoid side effects during rebuild
        java.awt.event.ActionListener[] listeners = dictCombo.getActionListeners();
        for (java.awt.event.ActionListener l : listeners) dictCombo.removeActionListener(l);
        dictCombo.removeAllItems();
        dictCombo.addItem("Add from list...");
        for (String name : dictionaryStore.getDictionaryNames()) {
            dictCombo.addItem(name);
        }
        for (java.awt.event.ActionListener l : listeners) dictCombo.addActionListener(l);
    }
}
