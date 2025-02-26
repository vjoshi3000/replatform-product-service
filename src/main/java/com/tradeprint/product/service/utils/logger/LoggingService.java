package com.tradeprint.product.service.utils.logger;

import jakarta.servlet.http.HttpServletRequest;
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
   * @return A JSONObject containing request details such as method, URL, and correlation ID.
   */
  private JSONObject prepareLog(HttpServletRequest req) {
    JSONObject request = new JSONObject();
    request.put("type", "request");
    request.put("method", req.getMethod());
    request.put("URL", req.getRequestURL());
    if (req.getHeader("X-Correlation-ID") != null) {
      request.put("correlation-id", req.getHeader("X-Correlation-ID"));
    }
    return request;
  }

  /**
   * Logs details from the HttpServletRequest.
   *
   * @param req The HttpServletRequest object containing details of the HTTP request to log.
   */
  public void log(HttpServletRequest req) {
    String correlationId =
        req.getHeader("X-Correlation-ID") != null ? req.getHeader("X-Correlation-ID") : "";
    log.info(
        "Request: || "
            + correlationId
            + " || "
            + req.getMethod()
            + " || "
            + req.getRequestURI()
            + " ||\n"
            + prepareLog(req)
            + "\n");
  }

  /**
   * Logs details from the HttpServletRequest.
   *
   * @param req The HttpServletRequest object containing details of the HTTP request to log.
   * @param body The Body object containing details of the POST/PUT request body.
   */
  public void log(HttpServletRequest req, Object body) {
    JSONObject jsonBody = prepareJson(body);
    String correlationId =
        req.getHeader("X-Correlation-ID") != null ? req.getHeader("X-Correlation-ID") : "";
    log.info(
        "Request: ||"
            + correlationId
            + "||"
            + req.getMethod()
            + "||"
            + req.getRequestURI()
            + "||\n\n"
            + prepareLog(req)
            + "\n\n"
            + jsonBody.toString());
  }

  /**
   * Logs details from the HttpServletResponse.
   *
   * @param res The HttpServletResponse object containing details of the HTTP request to log.
   * @param body object containing details of the POST/PUT request body.
   */
  //  public void log(
  //      HttpServletResponse res, Object body, String eTag, String requestUrl, long duration)
  //  {
  //    JSONObject logObj = prepareJson(body);
  //    logObj.put("status", res.getStatus());
  //    logObj.put("URL", requestUrl);
  //
  //    String durationMessage = duration < 0 ? "" : "Duration(ms):" + duration;
  //    if (res.getStatus() >= 200 && res.getStatus() <= 299) {
  //      log.info(
  //          "Response: ||"
  //              + eTag
  //              + "|| "
  //              + requestUrl
  //              + " ||"
  //              + res.getStatus()
  //              + durationMessage
  //              + "||\n\n"
  //              + logObj);
  //    } else if (res.getStatus() >= 500) {
  //      log.error(
  //          "Response: ||"
  //              + eTag
  //              + "|| "
  //              + requestUrl
  //              + " ||"
  //              + res.getStatus()
  //              + durationMessage
  //              + "||\n\n"
  //              + logObj);
  //    } else {
  //      log.warn(
  //          "Response: ||"
  //              + eTag
  //              + "|| "
  //              + requestUrl
  //              + " ||"
  //              + res.getStatus()
  //              + durationMessage
  //              + "||\n\n"
  //              + logObj);
  //    }
  //  }

  /**
   * Logs details from the okhttp's Request.
   *
   * @param req The Request object containing details of the HTTP request to log.
   */
  public void log(Request req, String eTag) {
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

      logReq.put("type", "request");
      logReq.put("method", req.method());
      logReq.put("URL", req.url());

      String correlationId = req.header("X-Correlation-ID");
      String correlationIdLogMessage =
          correlationId != null && !correlationId.isBlank()
              ? String.format("%s || ", correlationId)
              : "";

      log.info(
          "Request: || "
              + eTag
              + " || "
              + correlationIdLogMessage
              + req.method()
              + " || "
              + req.url()
              + " ||\n"
              + logReq
              + "\n");
    } catch (IOException exception) {
      log.error("Request: ||" + eTag + "||\n\n" + exception.getMessage());
    }
  }

  /**
   * Logs details from the okhttp's Response.
   *
   * @param body object containing details of the POST/PUT request body.
   * @param status status code for okhttp's Response.
   */
  public void log(
      String body,
      int status,
      String eTag,
      String correlationId,
      Long duration,
      String requestUrl) {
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
    String correlationIdLogMessage =
        correlationId != null && !correlationId.isBlank()
            ? String.format("%s || ", correlationId)
            : "";
    log.info(
        "Response: || "
            + eTag
            + " || "
            + correlationIdLogMessage
            + requestUrl
            + " || "
            + status
            + " || "
            + "Duration(ms): "
            + duration
            + "  \n"
            + logReq
            + "\n");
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
    //    log.info(
    //        "Log Obj before json prep , Class => " + logObj.getClass() + ", ToString => " +
    // logObj);
    if (logObj instanceof String) {
      try {
        JSONObject body = new JSONObject((String) logObj);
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
    logJson.put("body", new JSONObject(responseAsNotNull));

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
