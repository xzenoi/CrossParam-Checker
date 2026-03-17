package ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import model.ParameterModel;
import model.ResourcePoolConfig;
import persistence.DictionaryStore;
import persistence.ResourcePoolStore;
import attack.AttackRunner;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ParametersTab extends JPanel {

    private final MontoyaApi api;
    private final DictionaryStore dictionaryStore;
    private final ResourcePoolStore poolStore;
    private final List<AttackRunner> activeRunners;
    private final List<ResultsWindow> openWindows;

    private HttpRequest currentRequest;
    private HttpRequestEditor requestEditor;
    private ParameterTableModel paramTableModel;
    private JTable paramTable;
    private PayloadListPanel payloadPanel;
    private JButton startButton;
    private ResourcePoolTab resourcePoolTab;
    private int selectedParamRow = -1;

    public ParametersTab(MontoyaApi api, DictionaryStore dictionaryStore,
                         ResourcePoolStore poolStore,
                         List<AttackRunner> activeRunners,
                         List<ResultsWindow> openWindows) {
        this.api = api;
        this.dictionaryStore = dictionaryStore;
        this.poolStore = poolStore;
        this.activeRunners = activeRunners;
        this.openWindows = openWindows;

        setLayout(new BorderLayout());
        buildUI();
    }

    public void setResourcePoolTab(ResourcePoolTab tab) {
        this.resourcePoolTab = tab;
    }

    private void buildUI() {
        JPanel topPanel = new JPanel(new BorderLayout());
        JLabel disclaimer = new JLabel(
                "Sniper Attack. Payload will be applied to each parameter sequentially. " +
                "By default markers \u00a7\u00a7 are placed at the end of the parameter value.");
        disclaimer.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        startButton = new JButton("Start Check");
        startButton.setEnabled(false);
        startButton.addActionListener(e -> onStartCheck());

        JPanel startPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        startPanel.add(startButton);

        topPanel.add(disclaimer, BorderLayout.NORTH);
        topPanel.add(startPanel, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);

        // Left: Original Request
        requestEditor = api.userInterface().createHttpRequestEditor();
        Component requestComponent = requestEditor.uiComponent();

        // Center: Parameter table
        paramTableModel = new ParameterTableModel();
        paramTable = new JTable(paramTableModel);
        paramTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        paramTable.setShowVerticalLines(false);
        paramTable.setIntercellSpacing(new Dimension(0, paramTable.getIntercellSpacing().height));
        paramTable.getSelectionModel().addListSelectionListener(this::onParamSelected);

        // Setup Dictionary combo column
        setupDictionaryColumn();

        // When dictionary changes in table, update payloads
        paramTableModel.setDictionaryChangeListener(this::onDictionaryChanged);

        // Double-click on Value column opens marker editor
        paramTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int col = paramTable.columnAtPoint(e.getPoint());
                    int row = paramTable.rowAtPoint(e.getPoint());
                    if (col == 2 && row >= 0) {
                        openMarkerEditor(row);
                    }
                }
            }
        });

        // Tooltip for Value column
        paramTable.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (c instanceof JComponent jc && column == 2 && value != null) {
                    jc.setToolTipText(escapeHtml(value.toString()));
                }
                return c;
            }
        });

        JScrollPane paramScroll = new JScrollPane(paramTable);

        // Right: Payload Configuration
        Frame ownerFrame = (Frame) SwingUtilities.getAncestorOfClass(Frame.class, this);
        if (ownerFrame == null) {
            ownerFrame = api.userInterface().swingUtils().suiteFrame();
        }
        payloadPanel = new PayloadListPanel(PayloadListPanel.Config.PARAMETERS, dictionaryStore, ownerFrame);

        payloadPanel.setOnModified(v -> onPayloadManuallyEdited());
        payloadPanel.setResetCallback(this::onPayloadReset);

        // Layout with JSplitPane
        JSplitPane rightSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, paramScroll, payloadPanel);
        rightSplit.setResizeWeight(0.6);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, requestComponent, rightSplit);
        mainSplit.setResizeWeight(0.33);

        add(mainSplit, BorderLayout.CENTER);
    }

    private void setupDictionaryColumn() {
        // Will be reconfigured when dictionaries change
        refreshDictionaryColumn();
    }

    public void refreshDictionaryColumn() {
        List<String> dicts = new ArrayList<>();
        dicts.add("None");
        dicts.addAll(dictionaryStore.getDictionaryNames());

        JComboBox<String> combo = new JComboBox<>(dicts.toArray(new String[0]));
        TableColumn dictColumn = paramTable.getColumnModel().getColumn(3);
        dictColumn.setCellEditor(new DefaultCellEditor(combo));

        paramTableModel.setAvailableDictionaries(dictionaryStore.getDictionaryNames());
    }

    public void loadRequest(HttpRequest request, List<ParameterModel> parameters) {
        this.currentRequest = request;

        SwingUtilities.invokeLater(() -> {
            requestEditor.setRequest(request);

            // Reset selection to avoid saving stale payloads into new parameters
            selectedParamRow = -1;

            // Build initial payloads for each parameter
            for (ParameterModel param : parameters) {
                String dictName = param.getSelectedDictionary();
                List<String> dictEntries = "None".equals(dictName) ?
                        new ArrayList<>() : dictionaryStore.getEntries(dictName);
                param.rebuildPayloads(dictEntries);
            }

            paramTableModel.setParameters(parameters);
            refreshDictionaryColumn();
            updateStartButton();

            if (!parameters.isEmpty()) {
                paramTable.setRowSelectionInterval(0, 0);
            }
        });
    }

    private void onParamSelected(ListSelectionEvent e) {
        if (e.getValueIsAdjusting()) return;

        // Save current payloads if a parameter was previously selected
        saveCurrentPayloads();

        selectedParamRow = paramTable.getSelectedRow();
        if (selectedParamRow >= 0) {
            ParameterModel param = paramTableModel.getParameterAt(selectedParamRow);
            if (param != null) {
                payloadPanel.setPayloads(param.getFinalPayloadList());
            }
        }
    }

    private void saveCurrentPayloads() {
        if (selectedParamRow >= 0) {
            ParameterModel param = paramTableModel.getParameterAt(selectedParamRow);
            if (param != null) {
                param.setManualPayloads(stripAutoReplacePrefix(param, payloadPanel.getPayloads()));
            }
        }
    }

    private void onPayloadManuallyEdited() {
        if (selectedParamRow >= 0) {
            ParameterModel param = paramTableModel.getParameterAt(selectedParamRow);
            if (param != null) {
                param.setManuallyEdited(true);
                param.setManualPayloads(stripAutoReplacePrefix(param, payloadPanel.getPayloads()));
                paramTableModel.fireRowUpdated(selectedParamRow);
            }
        }
    }

    /**
     * The UI panel displays autoReplacePayloads + manualPayloads together.
     * When saving back, strip the autoReplace prefix so manualPayloads
     * contains only user/dictionary/autoAppend entries.
     */
    private List<String> stripAutoReplacePrefix(ParameterModel param, List<String> allPayloads) {
        int autoReplaceCount = param.getAutoReplacePayloads().size();
        if (autoReplaceCount >= allPayloads.size()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(allPayloads.subList(autoReplaceCount, allPayloads.size()));
    }

    private void onPayloadReset() {
        if (selectedParamRow >= 0) {
            ParameterModel param = paramTableModel.getParameterAt(selectedParamRow);
            if (param != null) {
                String dictName = param.getSelectedDictionary();
                List<String> dictEntries = "None".equals(dictName) ?
                        new ArrayList<>() : dictionaryStore.getEntries(dictName);
                param.rebuildPayloads(dictEntries);
                param.setManuallyEdited(false);
                payloadPanel.setPayloads(param.getFinalPayloadList());
                paramTableModel.fireRowUpdated(selectedParamRow);
            }
        }
    }

    private void openMarkerEditor(int row) {
        ParameterModel param = paramTableModel.getParameterAt(row);
        if (param == null) return;

        Frame owner = (Frame) SwingUtilities.getAncestorOfClass(Frame.class, this);
        if (owner == null) {
            owner = api.userInterface().swingUtils().suiteFrame();
        }

        MarkerEditorDialog dialog = new MarkerEditorDialog(owner, param.getName(), param.getValueWithMarkers());
        dialog.setVisible(true);

        if (dialog.isConfirmed()) {
            param.setValueWithMarkers(dialog.getResult());
            paramTableModel.fireRowUpdated(row);
        }
    }

    private void onStartCheck() {
        saveCurrentPayloads();

        List<ParameterModel> enabled = paramTableModel.getEnabledParameters();
        if (currentRequest == null) return;
        if (enabled.isEmpty()) {
            JOptionPane.showMessageDialog(
                    SwingUtilities.getAncestorOfClass(Frame.class, this),
                    "No parameters are enabled. Please enable at least one parameter.",
                    "CrossParamChecker", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Get resource pool config
        ResourcePoolConfig poolConfig = ResourcePoolConfig.defaultPool();
        if (resourcePoolTab != null) {
            poolConfig = resourcePoolTab.getSelectedOrCreatePoolConfig();
        }

        Frame suiteFrame = api.userInterface().swingUtils().suiteFrame();
        ResultsWindow window = new ResultsWindow(api, suiteFrame);
        openWindows.add(window);

        ResourcePoolConfig finalConfig = poolConfig;
        AttackRunner runner = new AttackRunner(
                currentRequest, enabled, finalConfig, api,
                (result, completed) -> SwingUtilities.invokeLater(() ->
                        window.addResult(result, completed)),
                () -> SwingUtilities.invokeLater(() -> {
                    window.onAttackFinished();
                    activeRunners.removeIf(r -> r.getState() == AttackRunner.State.FINISHED ||
                            r.getState() == AttackRunner.State.STOPPED ||
                            r.getState() == AttackRunner.State.ERROR);
                })
        );

        window.setAttackRunner(runner);
        window.setTotalRequests(runner.getTotalRequests());
        window.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                runner.stop();
                openWindows.remove(window);
            }
        });

        activeRunners.add(runner);
        Thread thread = new Thread(runner, "CrossParamChecker-Attack");
        thread.setDaemon(true);
        thread.start();

        window.setVisible(true);
    }

    private void updateStartButton() {
        boolean hasRequest = currentRequest != null;
        boolean hasEnabled = paramTableModel.hasEnabledParameters();
        startButton.setEnabled(hasRequest && hasEnabled);
    }

    public void onDictionaryChanged(String paramDictName, int paramRow) {
        ParameterModel param = paramTableModel.getParameterAt(paramRow);
        if (param == null) return;

        if (!param.isManuallyEdited()) {
            List<String> dictEntries = "None".equals(paramDictName) ?
                    new ArrayList<>() : dictionaryStore.getEntries(paramDictName);
            param.rebuildPayloads(dictEntries);
        }

        // Always update the payload panel if this is the currently selected row
        if (paramRow == selectedParamRow) {
            payloadPanel.setPayloads(param.getFinalPayloadList());
        }
    }

    public void onDictionaryDeleted(String deletedDictName) {
        for (int i = 0; i < paramTableModel.getRowCount(); i++) {
            ParameterModel param = paramTableModel.getParameterAt(i);
            if (param != null && deletedDictName.equals(param.getSelectedDictionary())) {
                param.setSelectedDictionary("None");
                if (!param.isManuallyEdited()) {
                    param.rebuildPayloads(new ArrayList<>());
                }
            }
        }
        paramTableModel.fireTableDataChanged();
        refreshDictionaryColumn();
    }

    public void refreshPayloadDictionaryCombo() {
        payloadPanel.refreshDictionaryCombo();
    }

    public ParameterTableModel getParamTableModel() {
        return paramTableModel;
    }

    private static String escapeHtml(String text) {
        if (text == null) return null;
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
}
