package ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;

import persistence.DictionaryStore;

public class SettingsTab extends JPanel {

    private final DictionaryStore dictionaryStore;
    private final Frame ownerFrame;
    private final DefaultListModel<String> dictListModel;
    private final JList<String> dictList;
    private PayloadListPanel payloadPanel;
    private ParametersTab parametersTab;

    public SettingsTab(DictionaryStore dictionaryStore, Frame ownerFrame) {
        this.dictionaryStore = dictionaryStore;
        this.ownerFrame = ownerFrame;
        setLayout(new BorderLayout());

        // Top area: dictionary management (takes all available space)
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createTitledBorder("Dictionaries"));

        dictListModel = new DefaultListModel<>();
        refreshDictList();
        dictList = new JList<>(dictListModel);
        dictList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        dictList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onDictSelected();
            }
        });

        leftPanel.add(new JScrollPane(dictList), BorderLayout.CENTER);

        JPanel dictButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addBtn = new JButton("Add");
        JButton deleteBtn = new JButton("Delete");

        addBtn.addActionListener(e -> onAddDictionary());
        deleteBtn.addActionListener(e -> onDeleteDictionary());

        dictButtons.add(addBtn);
        dictButtons.add(deleteBtn);
        leftPanel.add(dictButtons, BorderLayout.SOUTH);

        // Right: payload list panel
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createTitledBorder("Dictionary entries"));

        payloadPanel = new PayloadListPanel(PayloadListPanel.Config.SETTINGS, dictionaryStore, ownerFrame);
        payloadPanel.setOnModified(v -> onEntriesModified());
        rightPanel.add(payloadPanel, BorderLayout.CENTER);

        JSplitPane topSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        topSplit.setResizeWeight(0.3);

        // Bottom area: reserved, fixed height
        JPanel reservedPanel = new JPanel();
        reservedPanel.setBorder(BorderFactory.createTitledBorder("")); //Reserved for future settings
        reservedPanel.setPreferredSize(new Dimension(0, 100));
        reservedPanel.setMinimumSize(new Dimension(0, 100));
        reservedPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        // Use BorderLayout — top area stretches, bottom is fixed
        add(topSplit, BorderLayout.CENTER);
        add(reservedPanel, BorderLayout.SOUTH);

        // Select Default initially
        if (dictListModel.getSize() > 0) {
            dictList.setSelectedIndex(0);
        }
    }

    public void setParametersTab(ParametersTab tab) {
        this.parametersTab = tab;
    }

    private void refreshDictList() {
        dictListModel.clear();
        for (String name : dictionaryStore.getDictionaryNames()) {
            dictListModel.addElement(name);
        }
    }

    private void onDictSelected() {
        String selected = dictList.getSelectedValue();
        if (selected != null) {
            List<String> entries = dictionaryStore.getEntries(selected);
            payloadPanel.setPayloads(entries);
        }
    }

    private void onEntriesModified() {
        String selected = dictList.getSelectedValue();
        if (selected != null) {
            dictionaryStore.saveEntries(selected, payloadPanel.getPayloads());
        }
    }

    private void onAddDictionary() {
        String name = JOptionPane.showInputDialog(ownerFrame, "Dictionary name:", "Add Dictionary",
                JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.trim().isEmpty()) {
            return;
        }
        name = name.trim();

        if (dictionaryStore.exists(name)) {
            JOptionPane.showMessageDialog(ownerFrame,
                    "A dictionary with name \"" + name + "\" already exists.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        dictionaryStore.addDictionary(name);
        refreshDictList();
        // Select the new dictionary
        for (int i = 0; i < dictListModel.getSize(); i++) {
            if (name.equals(dictListModel.getElementAt(i))) {
                dictList.setSelectedIndex(i);
                break;
            }
        }

        if (parametersTab != null) {
            parametersTab.refreshDictionaryColumn();
            parametersTab.refreshPayloadDictionaryCombo();
        }
    }

    private void onDeleteDictionary() {
        String selected = dictList.getSelectedValue();
        if (selected == null) {
            return;
        }

        if ("Default".equalsIgnoreCase(selected)) {
            JOptionPane.showMessageDialog(ownerFrame,
                    "The Default dictionary cannot be deleted.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int result = JOptionPane.showConfirmDialog(ownerFrame,
                "Delete dictionary \"" + selected + "\"?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            dictionaryStore.deleteDictionary(selected);
            refreshDictList();
            payloadPanel.setPayloads(List.of());

            if (parametersTab != null) {
                parametersTab.onDictionaryDeleted(selected);
                parametersTab.refreshPayloadDictionaryCombo();
            }

            if (dictListModel.getSize() > 0) {
                dictList.setSelectedIndex(0);
            }
        }
    }
}
