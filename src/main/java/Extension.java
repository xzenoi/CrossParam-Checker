import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import extraction.ParamExtractor;
import persistence.DictionaryStore;
import persistence.ResourcePoolStore;
import ui.ContextMenuProvider;
import ui.CrossParamCheckerTab;

public class Extension implements BurpExtension {

    private CrossParamCheckerTab mainTab;

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName("CrossParamChecker");

        DictionaryStore dictionaryStore = new DictionaryStore(api);
        ResourcePoolStore poolStore = new ResourcePoolStore(api);
        ParamExtractor paramExtractor = new ParamExtractor(api);

        mainTab = new CrossParamCheckerTab(api, dictionaryStore, poolStore);

        api.userInterface().registerSuiteTab("CrossParamChecker", mainTab);

        api.userInterface().registerContextMenuItemsProvider(
                new ContextMenuProvider(api, paramExtractor, mainTab));

        api.extension().registerUnloadingHandler(() -> {
            if (mainTab != null) {
                mainTab.shutdown();
            }
        });

        api.logging().logToOutput("CrossParamChecker extension loaded successfully.");
    }
}
