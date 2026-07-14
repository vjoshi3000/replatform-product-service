package com.tradeprint.product.service.services.shipping;

import com.tradeprint.product.service.models.shipping.LineItemScore;
import com.tradeprint.product.service.models.shipping.ShippingAddress;
import com.tradeprint.product.service.models.shipping.ShippingOptionsResponse;
import com.tradeprint.product.service.models.shipping.TaxAddress;
import com.tradeprint.product.service.models.shipping.VariableAttribute;
import com.tradeprint.product.service.models.shipping.ZoneScore;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

/** Created by atomar on 1/12/2018. */
public class ShippingJsonRequestBuilder {

  private static final String SCORE_TYPE = "score";

  public static ZoneScore buildScoreShippingPricingZone(
      String zoneId, String score, ShippingAddress address) {
    return ZoneScore.builder().zoneId(zoneId).score(score).address(address).build();
  }

  public static LineItemScore buildScoreShippingPricingLineItem(
      String lineItemId,
      String productKey,
      String productTypeId,
      String fulfillmentLocationId,
      List<ZoneScore> zonescores) {
    LineItemScore.LineItemScoreBuilder builder =
        LineItemScore.builder().productKey(productKey).lineItemId(lineItemId).zonescore(zonescores);
    if (StringUtils.isNotEmpty(fulfillmentLocationId) && !"null".equals(fulfillmentLocationId)) {
      builder.fulfillmentLocationId(fulfillmentLocationId);
    }
    if (StringUtils.isNotEmpty(productTypeId) && !"null".equals(productTypeId)) {
      builder.productTypeId(productTypeId);
    }
    return builder.build();
  }

  public static ShippingOptionsResponse buildScoreShippingPriceRequest(
      String cartId, List<LineItemScore> lineItems) {
    return ShippingOptionsResponse.builder()
        .type(SCORE_TYPE)
        .cartId(cartId)
        .lineItem(lineItems)
        .build();
  }

  public static Map<String, String> transformVariableAttribute(
      List<VariableAttribute> variableAttributes) {
    Map<String, String> result = new LinkedHashMap<>();
    if (variableAttributes == null) {
      return result;
    }
    for (VariableAttribute variableAttribute : variableAttributes) {
      result.put(variableAttribute.getName(), variableAttribute.getValue());
    }
    return result;
  }

  public static TaxAddress buildTaxAddress(String postalCode, String country) {
    return TaxAddress.builder().postalCode(postalCode).country(country).build();
  }
}
