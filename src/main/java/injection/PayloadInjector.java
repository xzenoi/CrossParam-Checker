package injection;

import burp.api.montoya.http.message.params.HttpParameter;
import burp.api.montoya.http.message.params.HttpParameterType;
import burp.api.montoya.http.message.requests.HttpRequest;
import model.InjectionPosition;
import model.ParamLocation;
import model.ParameterModel;

import java.util.List;

public class PayloadInjector {

    private final JsonStructuralInjector jsonInjector = new JsonStructuralInjector();

    public HttpRequest inject(HttpRequest original, ParameterModel param,
                              String payload, String markersToUse,
                              int positionIndex) throws Exception {
        List<InjectionPosition> positions = MarkerParser.parse(markersToUse);
        if (positionIndex >= positions.size()) {
            return original;
        }

        InjectionPosition pos = positions.get(positionIndex);
        String newValue = pos.prefix() + payload + pos.suffix();

        if (param.getLocation() == ParamLocation.BODY_JSON) {
            return injectJson(original, param, payload, newValue);
        }

        HttpParameterType paramType = toMontoyaParamType(param.getLocation());
        return original.withUpdatedParameters(
                HttpParameter.parameter(param.getName(), newValue, paramType)
        );
    }

    private HttpRequest injectJson(HttpRequest original, ParameterModel param,
                                    String payload, String newValue) throws Exception {
        byte[] bodyBytes = original.body().getBytes();

        boolean isJsonMarker = "[Json:unquoted:1]".equals(payload) ||
                payload.matches("\\[Json:quoted:.*]");

        String markerValue = isJsonMarker ? payload : newValue;
        String newBody = jsonInjector.inject(bodyBytes, param.getName(), markerValue);

        return original.withBody(newBody);
    }

    private HttpParameterType toMontoyaParamType(ParamLocation location) {
        return switch (location) {
            case URL_QUERY -> HttpParameterType.URL;
            case BODY_FORM, BODY_MULTIPART -> HttpParameterType.BODY;
            case COOKIE -> HttpParameterType.COOKIE;
            default -> HttpParameterType.BODY;
        };
    }
}
