package extraction;

import burp.api.montoya.http.message.params.HttpParameter;
import burp.api.montoya.http.message.params.HttpParameterType;
import burp.api.montoya.http.message.requests.HttpRequest;
import model.JsonValueType;
import model.ParamLocation;
import model.ParameterModel;

import java.util.ArrayList;
import java.util.List;

public class MultipartBodyExtractor {

    public List<ParameterModel> extract(HttpRequest request) {
        List<ParameterModel> result = new ArrayList<>();
        for (HttpParameter param : request.parameters()) {
            if (param.type() == HttpParameterType.BODY) {
                result.add(new ParameterModel(
                        param.name(),
                        param.value(),
                        false,
                        null,
                        ParamLocation.BODY_MULTIPART
                ));
            }
        }
        return result;
    }
}
