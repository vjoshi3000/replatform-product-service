package com.tradeprint.product.service.exceptions;

import java.util.ArrayList;
import java.util.List;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.configurationprocessor.json.JSONArray;
import org.springframework.boot.configurationprocessor.json.JSONObject;
import org.springframework.stereotype.Service;
import retrofit2.Response;

/**
 * Handler class to check Retrofit response codes and throw BusinessException if the response is not
 * successful.
 */
@Slf4j
@Service
public class RetrofitResponseCodeHandler {

  /**
   * Throws a BusinessException if the Retrofit response code indicates an error.
   *
   * @param response The Retrofit Response object.
   * @param serviceName The name of the service that made the HTTP call.
   * @param customMessage A custom error message to include in the BusinessException.
   */
  @SneakyThrows
  public void throwErrorIfResponseNotOk(
      Response response, String serviceName, String customMessage) {
    if (!(response.code() >= 200 && response.code() <= 299)) {
      Details details = new Details();
      List<String> errorMessages = new ArrayList<>();

      String errorBody = response.errorBody() != null ? response.errorBody().string() : null;
      try {
        JSONObject errorObj = new JSONObject(errorBody);

        if (errorObj.has("errors")) {
          JSONArray errors = errorObj.getJSONArray("errors");
          if (response.code() == 404) {
            for (int i = 0; i < errors.length(); i++) {
              if (errors.getJSONObject(i).has("message")) {
                errorMessages.add(errors.getJSONObject(i).getString("message"));
              }
            }
          } else {
            if (errors != null) {
              for (int i = 0; i < errors.length(); i++) {
                if (errors.getJSONObject(i).has("detailedErrorMessage")) {
                  errorMessages.add(errors.getJSONObject(i).getString("detailedErrorMessage"));

                } else if (errors.getJSONObject(i).has("message")) {
                  errorMessages.add(errors.getJSONObject(i).getString("message"));
                }
              }
            }
          }
        } else if (errorObj.has("details")) {
          if (errorObj.has("message")) {
            customMessage += " -> " + errorObj.getString("message");
          }
          JSONObject detailsObj = errorObj.getJSONObject("details");
          if (detailsObj.has("serviceName")) {
            serviceName += " -> " + detailsObj.getString("serviceName");
          }
          JSONArray errors = detailsObj.optJSONArray("errors");
          if (errors != null) {
            for (int i = 0; i < errors.length(); i++) {
              Object errElem = errors.get(i);
              if (errElem instanceof String) {
                errorMessages.add((String) errElem);
              } else {
                errorMessages.add(errElem.toString());
              }
            }
          }
        } else if (errorObj.has("detail")) {
          errorMessages.add(errorObj.getString("detail"));
        } else if (errorObj.has("message")) {
          errorMessages.add(errorObj.getString("message"));
        }
      } catch (Exception e) {
        // If JSON parsing fails, treat it as a plain text error message
        errorMessages.add(errorBody);
      }
      details.setErrors(errorMessages);
      details.setServiceName(serviceName);
      log.error("Retrofit http call response not ok, Error code: {}", response.code());

      for (ErrorCode code : ErrorCode.values()) {
        if (code.getCode() == response.code()) {
          throw new BusinessException(code, customMessage, details);
        }
      }
    }
  }
}
