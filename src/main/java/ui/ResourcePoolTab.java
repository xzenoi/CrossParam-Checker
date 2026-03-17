package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import model.ResourcePoolConfig;
import persistence.ResourcePoolStore;

public class ResourcePoolTab extends JPanel {

    private final ResourcePoolStore poolStore;
    private final Frame ownerFrame;

    private JRadioButton useExistingRadio;
    private JRadioButton createNewRadio;
    private ResourcePoolTableModel tableModel;
    private JTable poolTable;
    private JButton deleteButton;

    // Create new pool fields
    private JTextField nameField;
    private JCheckBox concurrentCheckBox;
    private JTextField concurrentField;
    private JCheckBox delayCheckBox;
    private JTextField delayField;
    private JRadioButton fixedRadio;
    private JRadioButton randomRadio;

    public ResourcePoolTab(ResourcePoolStore poolStore, Frame ownerFrame) {
        this.poolStore = poolStore;
        this.ownerFrame = ownerFrame;
        setLayout(new BorderLayout());
        buildUI();
    }

    private void buildUI() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel description = new JLabel(
                "Specify the resource pool in which the attack will be run. "
                + "Resource pools are used to manage the usage of system resources across multiple tasks.");
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(description);
        mainPanel.add(Box.createVerticalStrut(10));

        // Radio buttons
        useExistingRadio = new JRadioButton("Use existing resource pool", true);
        createNewRadio = new JRadioButton("Create new resource pool");
        ButtonGroup group = new ButtonGroup();
        group.add(useExistingRadio);
        group.add(createNewRadio);

        useExistingRadio.setAlignmentX(Component.LEFT_ALIGNMENT);
        createNewRadio.setAlignmentX(Component.LEFT_ALIGNMENT);

        useExistingRadio.addActionListener(e -> toggleMode());
        createNewRadio.addActionListener(e -> toggleMode());

        mainPanel.add(useExistingRadio);
        mainPanel.add(Box.createVerticalStrut(5));

        // Table — no vertical grid lines, row click selects radio
        tableModel = new ResourcePoolTableModel(poolStore);
        poolTable = new JTable(tableModel);
        poolTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        poolTable.setShowVerticalLines(false);
        poolTable.setIntercellSpacing(new Dimension(0, poolTable.getIntercellSpacing().height));
        poolTable.setRowSelectionAllowed(true);
        poolTable.getTableHeader().setReorderingAllowed(false);

        // Render first column as radio button
        poolTable.getColumnModel().getColumn(0).setCellRenderer(new RadioButtonRenderer());
        poolTable.getColumnModel().getColumn(0).setMaxWidth(30);
        poolTable.getColumnModel().getColumn(0).setMinWidth(30);

        // Click on row selects the resource pool
        poolTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = poolTable.rowAtPoint(e.getPoint());
                if (row >= 0) {
                    tableModel.setSelectedIndex(row);
                    deleteButton.setEnabled(canDeleteSelected());
                }
            }
        });

        // Highlight selected row
        poolTable.setRowSelectionInterval(0, 0);

        JScrollPane tableScroll = new JScrollPane(poolTable);
        tableScroll.setPreferredSize(new Dimension(600, 120));
        tableScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(tableScroll);

        // Delete button
        JPanel deletePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        deleteButton = new JButton("Delete");
        deleteButton.addActionListener(e -> onDelete());
        deletePanel.add(deleteButton);
        deletePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(deletePanel);
        mainPanel.add(Box.createVerticalStrut(10));

        mainPanel.add(createNewRadio);
        mainPanel.add(Box.createVerticalStrut(5));

        // Create new panel — always visible
        JPanel createNewPanel = buildCreateNewPanel();
        createNewPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(createNewPanel);

        add(mainPanel, BorderLayout.NORTH);
        toggleMode();
    }

    private JPanel buildCreateNewPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));

        // Name
        JPanel namePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        namePanel.add(new JLabel("Name:"));
        nameField = new JTextField(25);
        namePanel.add(nameField);
        namePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(namePanel);
        panel.add(Box.createVerticalStrut(5));

        // Concurrent requests
        JPanel concurrentPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        concurrentCheckBox = new JCheckBox("Maximum concurrent requests:");
        concurrentField = new JTextField("10", 5);
        applyNumericFilter(concurrentField);
        concurrentCheckBox.addActionListener(e -> concurrentField.setEnabled(concurrentCheckBox.isSelected()));
        concurrentPanel.add(concurrentCheckBox);
        concurrentPanel.add(concurrentField);
        concurrentPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(concurrentPanel);
        panel.add(Box.createVerticalStrut(5));

        // Delay
        JPanel delayPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        delayCheckBox = new JCheckBox("Delay between requests:");
        delayField = new JTextField("1000", 8);
        applyNumericFilter(delayField);
        delayCheckBox.addActionListener(e -> {
            delayField.setEnabled(delayCheckBox.isSelected());
            fixedRadio.setEnabled(delayCheckBox.isSelected());
            randomRadio.setEnabled(delayCheckBox.isSelected());
        });
        delayPanel.add(delayCheckBox);
        delayPanel.add(delayField);
        delayPanel.add(new JLabel("milliseconds"));
        delayPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(delayPanel);

        // Delay type
        JPanel delayTypePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        delayTypePanel.setBorder(BorderFactory.createEmptyBorder(0, 30, 0, 0));
        fixedRadio = new JRadioButton("Fixed", true);
        randomRadio = new JRadioButton("With random variations");
        ButtonGroup delayGroup = new ButtonGroup();
        delayGroup.add(fixedRadio);
        delayGroup.add(randomRadio);
        delayTypePanel.add(fixedRadio);
        delayTypePanel.add(randomRadio);
        delayTypePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(delayTypePanel);

        // Initial state
        concurrentField.setEnabled(false);
        delayField.setEnabled(false);
        fixedRadio.setEnabled(false);
        randomRadio.setEnabled(false);

        return panel;
    }

    private void toggleMode() {
        boolean useExisting = useExistingRadio.isSelected();
        poolTable.setEnabled(useExisting);
        deleteButton.setEnabled(useExisting && canDeleteSelected());

        // Enable/disable create-new fields based on mode
        boolean createNew = createNewRadio.isSelected();
        nameField.setEnabled(createNew);
        concurrentCheckBox.setEnabled(createNew);
        concurrentField.setEnabled(createNew && concurrentCheckBox.isSelected());
        delayCheckBox.setEnabled(createNew);
        delayField.setEnabled(createNew && delayCheckBox.isSelected());
        fixedRadio.setEnabled(createNew && delayCheckBox.isSelected());
        randomRadio.setEnabled(createNew && delayCheckBox.isSelected());
    }

    private boolean canDeleteSelected() {
        String selected = tableModel.getSelectedPoolName();
        return !"Default resource pool".equals(selected);
    }

    private void onDelete() {
        String selected = tableModel.getSelectedPoolName();
        if ("Default resource pool".equals(selected)) {
            return;
        }

        int result = JOptionPane.showConfirmDialog(ownerFrame,
                "Delete resource pool \"" + selected + "\"?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            poolStore.deletePool(selected);
            tableModel.refresh();
            deleteButton.setEnabled(canDeleteSelected());
        }
    }

    public ResourcePoolConfig getSelectedOrCreatePoolConfig() {
        if (useExistingRadio.isSelected()) {
            return tableModel.getSelectedConfig();
        }

        // Create new pool
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            return tableModel.getSelectedConfig();
        }

        if (poolStore.exists(name)) {
            JOptionPane.showMessageDialog(ownerFrame,
                    "A resource pool with name \"" + name + "\" already exists.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return tableModel.getSelectedConfig();
        }

        int concurrent = 10;
        if (concurrentCheckBox.isSelected()) {
            try {
                concurrent = Integer.parseInt(concurrentField.getText().trim());
                concurrent = Math.max(1, Math.min(50, concurrent));
            } catch (NumberFormatException e) {
                concurrent = 10;
            }
        }

        int delay = -1;
        boolean random = false;
        if (delayCheckBox.isSelected()) {
            try {
                delay = Integer.parseInt(delayField.getText().trim());
                delay = Math.max(1, delay);
            } catch (NumberFormatException e) {
                delay = 1000;
            }
            random = randomRadio.isSelected();
        }

        ResourcePoolConfig config = new ResourcePoolConfig(concurrent, delay, random);
        poolStore.addPool(name, config);
        tableModel.refresh();

        // Switch to use existing and select the new pool
        useExistingRadio.setSelected(true);
        toggleMode();

        // Find and select the new pool
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (name.equals(tableModel.getPoolNameAt(i))) {
                tableModel.setSelectedIndex(i);
                break;
            }
        }

        // Reset create-new form to initial state
        resetCreateNewForm();

        return config;
    }

    private void resetCreateNewForm() {
        nameField.setText("");
        concurrentCheckBox.setSelected(false);
        concurrentField.setText("10");
        concurrentField.setEnabled(false);
        delayCheckBox.setSelected(false);
        delayField.setText("1000");
        delayField.setEnabled(false);
        fixedRadio.setSelected(true);
        fixedRadio.setEnabled(false);
        randomRadio.setEnabled(false);
    }

    private void applyNumericFilter(JTextField field) {
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string,
                    AttributeSet attr) throws BadLocationException {
                if (string.matches("\\d+")) {
                    super.insertString(fb, offset, string, attr);
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text,
                    AttributeSet attrs) throws BadLocationException {
                if (text.matches("\\d*")) {
                    super.replace(fb, offset, length, text, attrs);
                }
            }
        });
    }

    private static class RadioButtonRenderer extends DefaultTableCellRenderer {

        private final JRadioButton radioButton = new JRadioButton();

        RadioButtonRenderer() {
            radioButton.setHorizontalAlignment(SwingConstants.CENTER);
            radioButton.setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus,
                int row, int column) {
            radioButton.setSelected(Boolean.TRUE.equals(value));
            if (isSelected) {
                radioButton.setBackground(table.getSelectionBackground());
                radioButton.setForeground(table.getSelectionForeground());
            } else {
                radioButton.setBackground(table.getBackground());
                radioButton.setForeground(table.getForeground());
            }
            return radioButton;
        }
    }
}
