package com.tradeprint.product.service.services.edopriceevaluation;

import static com.tradeprint.product.service.constant.CommonConstant.ECOMMERCE_DELIVERY_GROUP_ID;
import static com.tradeprint.product.service.enums.ServiceNames.EDO_SERVICE;

import com.tradeprint.product.service.clients.retrofit.EcommerceDeliveryOptionClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.cartevaluation.CartDeliveryOption;
import com.tradeprint.product.service.models.cartevaluation.CartEvaluation;
import com.tradeprint.product.service.models.cartevaluation.CartEvaluationDraft;
import com.tradeprint.product.service.models.cartevaluation.CartEvaluationItem;
import com.tradeprint.product.service.models.pricegrid.DraftAddress;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Response;

@Service
@Slf4j
@AllArgsConstructor
public class CartEdoPriceEvaluationService {

  private final EcommerceDeliveryOptionClient edoClient;
  private final RetrofitResponseCodeHandler retrofitResponseHandler;

  @SneakyThrows
  public List<CartDeliveryOption> getDeliveryOptions(
      List<CartEvaluationItem> cartEvaluationItemList, DraftAddress address) {

    CartEvaluationDraft cartEvaluationDraft =
        CartEvaluationDraft.builder()
            .country(address.getCountryCode())
            .postalCode(address.getPostalCode())
            .isPOBox(false)
            .enablePricing(false)
            .storeTracingRecord(true)
            .items(cartEvaluationItemList)
            .build();

    Response<CartEvaluation> cartEvaluationResponse =
        edoClient.getCartEvaluation(ECOMMERCE_DELIVERY_GROUP_ID, cartEvaluationDraft).execute();
    retrofitResponseHandler.throwErrorIfResponseNotOk(
        cartEvaluationResponse, EDO_SERVICE.getServiceName(), null);
    CartEvaluation cartEvaluation = cartEvaluationResponse.body();
    return cartEvaluation.getDeliveryOptions();
  }
}
