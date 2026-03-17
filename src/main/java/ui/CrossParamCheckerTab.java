package ui;

import burp.api.montoya.MontoyaApi;
import attack.AttackRunner;
import persistence.DictionaryStore;
import persistence.ResourcePoolStore;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class CrossParamCheckerTab extends JPanel {

    private final ParametersTab parametersTab;
    private final ResourcePoolTab resourcePoolTab;
    private final SettingsTab settingsTab;

    private final List<AttackRunner> activeRunners = new CopyOnWriteArrayList<>();
    private final List<ResultsWindow> openWindows = new CopyOnWriteArrayList<>();

    public CrossParamCheckerTab(MontoyaApi api, DictionaryStore dictionaryStore,
                                 ResourcePoolStore poolStore) {
        setLayout(new BorderLayout());

        Frame suiteFrame = api.userInterface().swingUtils().suiteFrame();

        parametersTab = new ParametersTab(api, dictionaryStore, poolStore, activeRunners, openWindows);
        resourcePoolTab = new ResourcePoolTab(poolStore, suiteFrame);
        settingsTab = new SettingsTab(dictionaryStore, suiteFrame);

        parametersTab.setResourcePoolTab(resourcePoolTab);
        settingsTab.setParametersTab(parametersTab);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Parameters", parametersTab);
        tabbedPane.addTab("Resource Pool", resourcePoolTab);
        tabbedPane.addTab("Settings", settingsTab);

        add(tabbedPane, BorderLayout.CENTER);
    }

    public ParametersTab getParametersTab() {
        return parametersTab;
    }

    public List<AttackRunner> getActiveRunners() {
        return activeRunners;
    }

    public List<ResultsWindow> getOpenWindows() {
        return openWindows;
    }

    public void shutdown() {
        for (AttackRunner runner : activeRunners) {
            runner.stop();
        }
        for (ResultsWindow window : openWindows) {
            window.dispose();
        }
        activeRunners.clear();
        openWindows.clear();
    }
}
