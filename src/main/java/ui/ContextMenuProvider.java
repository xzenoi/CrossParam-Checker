package ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import burp.api.montoya.ui.contextmenu.MessageEditorHttpRequestResponse;
import extraction.ParamExtractor;
import model.ParameterModel;
import model.ScopeMode;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ContextMenuProvider implements ContextMenuItemsProvider {

    private final MontoyaApi api;
    private final ParamExtractor paramExtractor;
    private final CrossParamCheckerTab mainTab;

    public ContextMenuProvider(MontoyaApi api, ParamExtractor paramExtractor,
                                CrossParamCheckerTab mainTab) {
        this.api = api;
        this.paramExtractor = paramExtractor;
        this.mainTab = mainTab;
    }

    @Override
    public List<Component> provideMenuItems(ContextMenuEvent event) {
        List<Component> items = new ArrayList<>();

        Optional<HttpRequest> requestOpt = getRequestFromEvent(event);
        if (requestOpt.isEmpty()) return items;

        HttpRequest request = requestOpt.get();

        JMenu menu = new JMenu("Send to CrossParamChecker");

        JMenuItem allParams = new JMenuItem("All parameters and cookies");
        allParams.addActionListener(e -> sendToTab(request, ScopeMode.PARAMS_AND_COOKIES));
        menu.add(allParams);

        JMenuItem paramsOnly = new JMenuItem("Parameters only");
        paramsOnly.addActionListener(e -> sendToTab(request, ScopeMode.PARAMS_ONLY));
        menu.add(paramsOnly);

        JMenuItem cookiesOnly = new JMenuItem("Cookies only");
        cookiesOnly.addActionListener(e -> sendToTab(request, ScopeMode.COOKIES_ONLY));
        menu.add(cookiesOnly);

        items.add(menu);
        return items;
    }

    private Optional<HttpRequest> getRequestFromEvent(ContextMenuEvent event) {
        Optional<MessageEditorHttpRequestResponse> editorOpt = event.messageEditorRequestResponse();
        if (editorOpt.isPresent()) {
            return Optional.ofNullable(editorOpt.get().requestResponse().request());
        }

        if (!event.selectedRequestResponses().isEmpty()) {
            return Optional.ofNullable(
                    event.selectedRequestResponses().get(0).request());
        }

        return Optional.empty();
    }

    private void sendToTab(HttpRequest request, ScopeMode mode) {
        Thread extractThread = new Thread(() -> {
            try {
                List<ParameterModel> params = paramExtractor.extract(request, mode);
                SwingUtilities.invokeLater(() ->
                        mainTab.getParametersTab().loadRequest(request, params));
            } catch (Exception e) {
                api.logging().logToError("ContextMenu extraction error: " + e.getMessage());
                StringBuilder sb = new StringBuilder();
                for (StackTraceElement el : e.getStackTrace()) {
                    sb.append("  at ").append(el).append("\n");
                }
                api.logging().logToError(sb.toString());
            }
        }, "CrossParamChecker-Extract");
        extractThread.setDaemon(true);
        extractThread.start();
    }
}
