package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class MarkerEditorDialog extends JDialog {

    private static final char MARKER = '\u00a7';
    private final JTextField valueField;
    private boolean confirmed = false;
    private String result;

    public MarkerEditorDialog(Frame owner, String paramName, String currentValue) {
        super(owner, "Edit Payload Position", true);
        setLayout(new BorderLayout(10, 10));
        setMinimumSize(new Dimension(500, 230));

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel paramLabel = new JLabel("Parameter: " + paramName);
        paramLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(paramLabel);
        contentPanel.add(Box.createVerticalStrut(10));

        JLabel valueLabel = new JLabel("Value with markers:");
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(valueLabel);
        contentPanel.add(Box.createVerticalStrut(5));

        valueField = new JTextField(currentValue);
        valueField.setAlignmentX(Component.LEFT_ALIGNMENT);
        valueField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        contentPanel.add(valueField);
        contentPanel.add(Box.createVerticalStrut(5));

        // Marker action buttons
        JPanel markerButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        markerButtonPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton addMarkerButton = new JButton("Add marker");
        addMarkerButton.addActionListener(e -> onAddMarker());

        JButton clearButton = new JButton("Clear");
        clearButton.addActionListener(e -> onClearMarkers());

        markerButtonPanel.add(addMarkerButton);
        markerButtonPanel.add(clearButton);
        contentPanel.add(markerButtonPanel);
        contentPanel.add(Box.createVerticalStrut(10));

        JLabel syntaxLabel = new JLabel(
                "Syntax: use \u00a7 pairs to mark injection positions."
                + "Examples: value\u00a7\u00a7, \u00a7value\u00a7, "
                + "\u00a7\u00a7value, pre\u00a7part\u00a7suf");
        syntaxLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(syntaxLabel);

        add(contentPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");

        okButton.addActionListener(e -> onOk());
        cancelButton.addActionListener(e -> {
            confirmed = false;
            dispose();
        });

        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(owner);
    }

    private void onAddMarker() {
        String text = valueField.getText();
        int selStart = valueField.getSelectionStart();
        int selEnd = valueField.getSelectionEnd();

        if (selStart != selEnd) {
            // Text is selected — wrap selection with markers
            String newText = text.substring(0, selStart) + MARKER
                    + text.substring(selStart, selEnd) + MARKER
                    + text.substring(selEnd);
            valueField.setText(newText);
            valueField.setCaretPosition(selEnd + 2);
        } else {
            // No selection — insert paired markers at caret
            int caretPos = valueField.getCaretPosition();
            String newText = text.substring(0, caretPos) + MARKER + MARKER + text.substring(caretPos);
            valueField.setText(newText);
            valueField.setCaretPosition(caretPos + 1);
        }
        valueField.requestFocusInWindow();
    }

    private void onClearMarkers() {
        String text = valueField.getText();
        String cleaned = text.replace(String.valueOf(MARKER), "");
        valueField.setText(cleaned);
        valueField.requestFocusInWindow();
    }

    private void onOk() {
        String value = valueField.getText();
        long markerCount = value.chars().filter(c -> c == MARKER).count();
        if (markerCount % 2 != 0) {
            JOptionPane.showMessageDialog(this,
                    "Error: Unbalanced markers. The number of \u00a7 characters must be even.",
                    "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        result = value;
        confirmed = true;
        dispose();
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getResult() {
        return result;
    }
}
