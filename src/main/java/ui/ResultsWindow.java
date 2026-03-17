package ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import burp.api.montoya.ui.editor.HttpResponseEditor;
import attack.AttackRunner;
import model.AttackResult;

import javax.swing.*;
import java.awt.*;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ResultsWindow extends JFrame {

    private final MontoyaApi api;
    private final ResultsTableModel tableModel;
    private final JTable resultsTable;
    private final HttpRequestEditor requestEditor;
    private final HttpResponseEditor responseEditor;
    private final JProgressBar progressBar;
    private final JLabel progressLabel;
    private final JButton pauseResumeButton;
    private final JButton exportButton;

    // Filter controls
    private final JCheckBox show2xx;
    private final JCheckBox show3xx;
    private final JCheckBox show4xx;
    private final JCheckBox show5xx;
    private final JCheckBox showError;
    private final JTextField matchField;
    private final JCheckBox caseSensitive;
    private final JCheckBox negative;

    private AttackRunner runner;
    private int totalRequests = 0;
    private boolean autoScroll = true;

    public ResultsWindow(MontoyaApi api, Frame owner) {
        super("CrossParamChecker \u2014 Results");
        this.api = api;

        if (owner != null) {
            setLocationRelativeTo(owner);
        }

        setSize(1100, 700);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        // Top panel: filter on the left, control buttons on the right
        JPanel topPanel = new JPanel(new BorderLayout());

        // Filter panel (left)
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filterPanel.add(new JLabel("Show only:"));
        show2xx = new JCheckBox("2xx", true);
        show3xx = new JCheckBox("3xx", true);
        show4xx = new JCheckBox("4xx", true);
        show5xx = new JCheckBox("5xx", true);
        showError = new JCheckBox("ERROR", true);
        filterPanel.add(show2xx);
        filterPanel.add(show3xx);
        filterPanel.add(show4xx);
        filterPanel.add(show5xx);
        filterPanel.add(showError);
        filterPanel.add(Box.createHorizontalStrut(15));
        filterPanel.add(new JLabel("Match string:"));
        matchField = new JTextField(15);
        filterPanel.add(matchField);
        caseSensitive = new JCheckBox("Case sensitive");
        negative = new JCheckBox("Negative");
        filterPanel.add(caseSensitive);
        filterPanel.add(negative);
        JButton applyFilter = new JButton("Apply");
        applyFilter.addActionListener(e -> applyFilter());
        filterPanel.add(applyFilter);

        // Auto-apply on checkbox change
        show2xx.addActionListener(e -> applyFilter());
        show3xx.addActionListener(e -> applyFilter());
        show4xx.addActionListener(e -> applyFilter());
        show5xx.addActionListener(e -> applyFilter());
        showError.addActionListener(e -> applyFilter());

        // Control buttons (right)
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        pauseResumeButton = new JButton("Pause");
        pauseResumeButton.addActionListener(e -> onPauseResume());
        exportButton = new JButton("Export CSV");
        exportButton.addActionListener(e -> exportCsv());
        controlPanel.add(pauseResumeButton);
        controlPanel.add(exportButton);

        topPanel.add(filterPanel, BorderLayout.CENTER);
        topPanel.add(controlPanel, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        // Results table
        tableModel = new ResultsTableModel();
        resultsTable = new JTable(tableModel);
        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsTable.setAutoCreateRowSorter(true);
        resultsTable.setShowVerticalLines(false);
        resultsTable.setIntercellSpacing(new Dimension(0, resultsTable.getIntercellSpacing().height));

        resultsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onRowSelected();
                autoScroll = false;
            }
        });

        JScrollPane tableScroll = new JScrollPane(resultsTable);

        // Request/Response editors
        requestEditor = api.userInterface().createHttpRequestEditor();
        responseEditor = api.userInterface().createHttpResponseEditor();

        JSplitPane editorSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                requestEditor.uiComponent(), responseEditor.uiComponent());
        editorSplit.setResizeWeight(0.5);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                tableScroll, editorSplit);
        mainSplit.setResizeWeight(0.5);

        add(mainSplit, BorderLayout.CENTER);

        // Bottom bar: progress only
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        progressBar = new JProgressBar(0, 100);
        progressBar.setPreferredSize(new Dimension(300, 20));
        progressLabel = new JLabel("0 / 0 requests");
        bottomPanel.add(progressBar);
        bottomPanel.add(progressLabel);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    public void setAttackRunner(AttackRunner runner) {
        this.runner = runner;
    }

    public void setTotalRequests(int total) {
        this.totalRequests = total;
        progressBar.setMaximum(total);
        progressLabel.setText("0 / " + total + " requests");
    }

    public void addResult(AttackResult result, int completedCount) {
        tableModel.addResult(result);
        progressBar.setValue(completedCount);
        progressLabel.setText(completedCount + " / " + totalRequests + " requests");

        if (autoScroll && resultsTable.getRowCount() > 0) {
            int lastRow = resultsTable.getRowCount() - 1;
            resultsTable.scrollRectToVisible(resultsTable.getCellRect(lastRow, 0, true));
        }
    }

    public void onAttackFinished() {
        pauseResumeButton.setText("Finished");
        pauseResumeButton.setEnabled(false);
    }

    private void onRowSelected() {
        int viewRow = resultsTable.getSelectedRow();
        if (viewRow < 0) return;

        int modelRow = resultsTable.convertRowIndexToModel(viewRow);
        AttackResult result = tableModel.getResultAt(modelRow);
        if (result == null) return;

        int reqNum = result.requestNumber();
        byte[] requestBytes = tableModel.getRequestBytes(reqNum);
        byte[] responseBytes = tableModel.getResponseBytes(reqNum);

        if (requestBytes.length > 0) {
            try {
                HttpRequest req = HttpRequest.httpRequest(
                        burp.api.montoya.core.ByteArray.byteArray(requestBytes));
                requestEditor.setRequest(req);
            } catch (Exception e) {
                // Failed to parse request
            }
        }

        if ("ERROR".equals(result.statusCode()) || responseBytes.length == 0) {
            try {
                responseEditor.setResponse(HttpResponse.httpResponse(""));
            } catch (Exception e) {
                // ignore
            }
        } else {
            try {
                HttpResponse resp = HttpResponse.httpResponse(
                        burp.api.montoya.core.ByteArray.byteArray(responseBytes));
                responseEditor.setResponse(resp);
            } catch (Exception e) {
                // Failed to parse response
            }
        }
    }

    private void onPauseResume() {
        if (runner == null) return;

        if (runner.getState() == AttackRunner.State.RUNNING) {
            runner.pause();
            pauseResumeButton.setText("Resume");
        } else if (runner.getState() == AttackRunner.State.PAUSED) {
            runner.resume();
            pauseResumeButton.setText("Pause");
        }
    }

    private void applyFilter() {
        tableModel.applyFilter(
                show2xx.isSelected(), show3xx.isSelected(),
                show4xx.isSelected(), show5xx.isSelected(),
                showError.isSelected(),
                matchField.getText(), caseSensitive.isSelected(),
                negative.isSelected()
        );
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("results.csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            java.io.File file = chooser.getSelectedFile();
            try (FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8)) {
                writer.write("#,Parameter,Position,Payload,Status,Length,Time(ms),Time of day\r\n");
                List<AttackResult> results = tableModel.getFilteredResults();
                for (AttackResult r : results) {
                    writer.write(String.format("%s,%s,%s,%s,%s,%s,%s,%s\r\n",
                            escapeCsv(String.valueOf(r.requestNumber())),
                            escapeCsv(r.parameterName()),
                            escapeCsv(r.markerPosition()),
                            escapeCsv(r.payload()),
                            escapeCsv(r.statusCode()),
                            escapeCsv(String.valueOf(r.responseLength())),
                            escapeCsv(String.valueOf(r.timeMs())),
                            escapeCsv(r.timeOfDay())
                    ));
                }
                JOptionPane.showMessageDialog(this, "Exported " + results.size() + " rows.",
                        "Export CSV", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private String escapeCsv(String value) {
        if (value == null) value = "";
        // Protect against CSV injection: prefix dangerous characters with a single quote
        if (!value.isEmpty() && "=+@-".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
