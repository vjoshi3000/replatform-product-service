package com.tradeprint.product.service.models.interfaces;

public interface CorePrice {
  CoreMoney getNet();

  CoreMoney getGross();

  CoreMoney getTax();
}
