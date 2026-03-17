package extraction;

import burp.api.montoya.http.message.params.HttpParameter;
import burp.api.montoya.http.message.params.HttpParameterType;
import burp.api.montoya.http.message.requests.HttpRequest;
import model.JsonValueType;
import model.ParamLocation;
import model.ParameterModel;

import java.util.ArrayList;
import java.util.List;

public class UrlParamExtractor {

    public List<ParameterModel> extract(HttpRequest request) {
        List<ParameterModel> result = new ArrayList<>();
        for (HttpParameter param : request.parameters()) {
            if (param.type() == HttpParameterType.URL) {
                result.add(new ParameterModel(
                        param.name(),
                        param.value(),
                        false,
                        null,
                        ParamLocation.URL_QUERY
                ));
            }
        }
        return result;
    }
}
