package com.tradeprint.product.service.models.interfaces;

import java.util.Map;

public interface CoreAddress {
  String getApartment();

  String getBuilding();

  String getCity();

  String getCompany();

  String getCountry();

  String getDepartment();

  String getEmail();

  String getExternalId();

  String getFax();

  String getFirstName();

  String getLastName();

  String getMobile();

  String getPhone();

  String getPoBox();

  String getPostalCode();

  String getRegion();

  String getSalutation();

  String getState();

  String getStreetName();

  String getStreetNumber();

  String getTitle();

  String getAdditionalAddressInfo();

  String getAdditionalStreetInfo();

  Map<String, Object> getMetadata();
}
