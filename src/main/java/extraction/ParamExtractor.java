package extraction;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.requests.HttpRequest;
import model.ParameterModel;
import model.ScopeMode;
import payload.PayloadGenerator;

import java.util.ArrayList;
import java.util.List;

public class ParamExtractor {

    private final UrlParamExtractor urlExtractor = new UrlParamExtractor();
    private final FormBodyExtractor formExtractor = new FormBodyExtractor();
    private final JsonBodyExtractor jsonExtractor = new JsonBodyExtractor();
    private final MultipartBodyExtractor multipartExtractor = new MultipartBodyExtractor();
    private final CookieExtractor cookieExtractor = new CookieExtractor();
    private final MontoyaApi api;

    public ParamExtractor(MontoyaApi api) {
        this.api = api;
    }

    public List<ParameterModel> extract(HttpRequest request, ScopeMode mode) {
        List<ParameterModel> params = new ArrayList<>();

        if (mode != ScopeMode.COOKIES_ONLY) {
            params.addAll(urlExtractor.extract(request));
            params.addAll(extractBodyParams(request));
        }

        if (mode != ScopeMode.PARAMS_ONLY) {
            params.addAll(cookieExtractor.extract(request));
        }

        PayloadGenerator generator = new PayloadGenerator();
        for (ParameterModel param : params) {
            PayloadGenerator.Result result = generator.generate(param);
            param.setAutoReplacePayloads(result.replacePayloads());
            param.setAutoAppendPayloads(result.appendPayloads());
            if (!result.replacePayloads().isEmpty()) {
                param.setAutoValueWithMarkers("\u00a7" + param.getOriginalValue() + "\u00a7");
            }
        }

        return params;
    }

    private List<ParameterModel> extractBodyParams(HttpRequest request) {
        String contentType = getContentType(request);
        if (contentType == null) return new ArrayList<>();

        if (contentType.contains("application/json")) {
            return extractJsonBody(request);
        } else if (contentType.contains("application/x-www-form-urlencoded")) {
            return formExtractor.extract(request);
        } else if (contentType.contains("multipart/form-data")) {
            return multipartExtractor.extract(request);
        }

        return new ArrayList<>();
    }

    private List<ParameterModel> extractJsonBody(HttpRequest request) {
        try {
            byte[] body = request.body().getBytes();
            if (body.length == 0) return new ArrayList<>();
            return jsonExtractor.extract(body);
        } catch (Exception e) {
            api.logging().logToError("ParamExtractor: failed to parse JSON body: " + e.getMessage());
            api.logging().logToOutput("[CrossParamChecker] Warning: failed to parse JSON body. " +
                    "Only URL and cookie parameters were extracted.");
            return new ArrayList<>();
        }
    }

    private String getContentType(HttpRequest request) {
        if (request.hasHeader("Content-Type")) {
            return request.headerValue("Content-Type").toLowerCase();
        }
        return null;
    }
}
