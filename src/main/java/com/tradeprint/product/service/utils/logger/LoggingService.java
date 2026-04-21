package com.tradeprint.product.service.utils.logger;

import static com.tradeprint.product.service.constant.CommonConstant.START_TIME;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Request;
import okio.Buffer;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.stereotype.Component;

/** LoggingService to log request and response across project. */
@Slf4j
@Component
public class LoggingService {
  private final Set<String> removeFields = Set.of("access_token", "client_secret");

  /**
   * Prepares a JSON object containing details from the HttpServletRequest for logging purposes.
   *
   * @param req The HttpServletRequest object containing details of the HTTP request.
   * @return A JSONObject containing request details such as method, URL.
   */
  private JSONObject prepareLog(HttpServletRequest req) {
    JSONObject request = new JSONObject();
    request.put("type", "request ");
    request.put("method", String.format("%-6s", req.getMethod()));
    request.put("URL", req.getRequestURL());

    return request;
  }

  /**
   * Logs details from the HttpServletRequest.
   *
   * @param req The HttpServletRequest object containing details of the HTTP request to log.
   */
  public void log(HttpServletRequest req) {
    log.info(
        "Request  || PRODUCT-SERVICE  || {} || {} \n",
        String.format("%-6s", req.getMethod()),
        req.getRequestURI());
  }

  public void log(HttpServletRequest req, HttpServletResponse res) {
    Long start = (Long) req.getAttribute(START_TIME);
    long duration = System.currentTimeMillis() - start;
    log.info(
        "Response || PRODUCT-SERVICE  || {} || {} || {} ||  {}  \n",
        String.format("%-6s", req.getMethod()),
        String.format("%-7s", duration + "ms"),
        req.getRequestURI(),
        res.getStatus());
  }

  /**
   * Logs details from the HttpServletRequest.
   *
   * @param req The HttpServletRequest object containing details of the HTTP request to log.
   * @param body The Body object containing details of the POST/PUT request body.
   */
  public void log(HttpServletRequest req, Object body) {
    JSONObject jsonBody = prepareJson(body);

    log.info(
        "Request  || PRODUCT-SERVICE  || {} || {} \n{}\n{}\n",
        String.format("%-6s", req.getMethod()),
        req.getRequestURI(),
        prepareLog(req),
        jsonBody.toString());
  }

  /**
   * Logs details from the okhttp's Request.
   *
   * @param req The Request object containing details of the HTTP request to log.
   */
  public void log(Request req, String etag) {
    try {
      JSONObject logReq = null;
      if (req.body() != null) {
        Buffer buffer = new Buffer();
        req.body().writeTo(buffer);
        String requestBodyString = buffer.readUtf8();
        logReq = prepareJson(requestBodyString);
        maskFields(logReq);
      }
      if (logReq == null) {
        logReq = new JSONObject();
      }
      String method = req.method();
      String paddedMethod = String.format("%-6s", method);

      logReq.put("type", "request");
      logReq.put("method", paddedMethod);
      logReq.put("URL", req.url());
      log.info("Request  || {} || {} || {} ||\n{}\n", etag, paddedMethod, req.url(), logReq);
    } catch (IOException exception) {
      log.error("Request  ||{}||\n\n{}", etag, exception.getMessage());
    }
  }

  /**
   * Logs details from the okhttp's Response.
   *
   * @param body object containing details of the POST/PUT request body.
   * @param status status code for okhttp's Response.
   */
  public void log(String body, int status, String etag, Long duration, String requestUrl) {
    JSONObject logReq = null;
    if (body != null) {
      logReq = prepareJson(body);
      maskFields(logReq);
    }
    if (logReq == null) {
      logReq = new JSONObject();
    }
    logReq.put("type", "response");
    logReq.put("status", status);
    logReq.put("URL", requestUrl);
    log.info(
        "Response || {} || {}|| {} ||  {}  \n{}\n",
        etag,
        String.format("%-7s", duration + "ms"),
        requestUrl,
        status,
        logReq);
  }

  /**
   * Provide functionality to mask secrets from log.
   *
   * @param jsonObject object from which data will be masked
   */
  private void maskFields(JSONObject jsonObject) {
    removeFields.forEach(
        field -> {
          if (jsonObject.has(field)) {
            jsonObject.put(field, "masked");
          }
        });
  }

  public JSONObject prepareJson(Object logObj) {
    JSONObject logJson = new JSONObject();
    if (logObj instanceof String logObjString) {
      try {
        JSONObject body = new JSONObject(logObjString);
        maskFields(body);
        logJson.put("body", body);
      } catch (JSONException exception) {
        logJson.put("body", logObj);
        return logJson;
      }
    } else {
      JSONObject body = new JSONObject(logObj);
      logJson.put("body", body);
    }
    String responseAsNotNull = removeNullFieldsFromBody(logJson.get("body").toString());
    try {
      JSONObject cleanBody = new JSONObject(responseAsNotNull);
      logJson.put("body", cleanBody);
    } catch (JSONException e) {
      // Fallback to original body in case cleaning process breaks the structure
    }
    return logJson;
  }

  public String removeNullFieldsFromBody(String bodyAsString) {
    while (bodyAsString.contains(":null")) {
      int nullIndex = bodyAsString.indexOf("null");
      int keyIndex = 0;
      for (int i = nullIndex; i >= 0; i--) {
        if (bodyAsString.charAt(i) == '{' || bodyAsString.charAt(i) == ',') {
          keyIndex = i;
          break;
        }
      }
      keyIndex += 1;
      String toBeReplaced = bodyAsString.substring(keyIndex, nullIndex + 4);
      bodyAsString = bodyAsString.replace(toBeReplaced, "");
      bodyAsString =
          bodyAsString
              .replace(",}", "}")
              .replace(",]", "]")
              .replace("{,", "{")
              .replace("[,", "[")
              .replace(",,", ",")
              .replace("\\,", "\\");
    }
    return bodyAsString;
  }
}
