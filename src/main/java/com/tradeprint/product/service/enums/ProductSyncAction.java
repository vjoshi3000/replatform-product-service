package com.tradeprint.product.service.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Enum representing different product sync actions.
 */
public enum ProductSyncAction {
    SetCurrent,
    SetActive,
    SetRetired;

}