package com.tradeprint.product.service.models.common.Address;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.tradeprint.product.service.models.interfaces.CoreAddress;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Represents an detailed address")
public class Address implements CoreAddress {
  @Schema(description = "Apartment number", example = "12B")
  private String apartment;

  @Schema(description = "Building name or number", example = "Building A")
  private String building;

  @Schema(description = "City name", example = "New York")
  private String city;

  @Schema(description = "Company name", example = "Acme Corp.")
  private String company;

  @Schema(description = "Country name", example = "USA")
  @NotNull
  private String country;

  @Schema(description = "Department name", example = "Sales")
  private String department;

  @Schema(description = "Email address", example = "john.doe@example.com")
  private String email;

  @Schema(description = "External identifier", example = "ext123")
  private String externalId;

  @Schema(description = "Fax number", example = "+1-234-567-890")
  private String fax;

  @Schema(description = "First name", example = "John")
  private String firstName;

  @Schema(description = "Last name", example = "Doe")
  private String lastName;

  @Schema(description = "Mobile number", example = "+1-234-567-8901")
  private String mobile;

  @Schema(description = "Phone number", example = "+1-234-567-8902")
  private String phone;

  @Schema(description = "PO Box number", example = "PO123")
  private String poBox;

  @Schema(description = "Postal code", example = "10001")
  @NotNull
  private String postalCode;

  @Schema(description = "Region name", example = "NY")
  private String region;

  @Schema(description = "Salutation", example = "Mr.")
  private String salutation;

  @Schema(description = "State name", example = "New York")
  private String state;

  @Schema(description = "Street name", example = "5th Avenue")
  private String streetName;

  @Schema(description = "Street number", example = "123")
  private String streetNumber;

  @Schema(description = "Title", example = "Dr.")
  private String title;

  @Schema(description = "Additional address information", example = "Near Central Park")
  private String additionalAddressInfo;

  @Schema(description = "Additional street information", example = "Suite 5")
  private String additionalStreetInfo;

  @Schema(description = "Metadata associated with the address", example = "{}")
  private Map<String, Object> metadata;

  public Address(CoreAddress address) {
    this.additionalStreetInfo = address.getAdditionalStreetInfo();
    this.additionalAddressInfo = address.getAdditionalAddressInfo();
    this.apartment = address.getApartment();
    this.building = address.getBuilding();
    this.city = address.getCity();
    this.company = address.getCompany();
    this.department = address.getDepartment();
    this.email = address.getEmail();
    this.externalId = address.getExternalId();
    this.fax = address.getFax();
    this.firstName = address.getFirstName();
    this.lastName = address.getLastName();
    this.mobile = address.getMobile();
    this.phone = address.getPhone();
    this.poBox = address.getPoBox();
    this.postalCode = address.getPostalCode();
    this.region = address.getRegion();
    this.salutation = address.getSalutation();
    this.state = address.getState();
    this.streetName = address.getStreetName();
    this.streetNumber = address.getStreetNumber();
    this.title = address.getTitle();
    this.metadata = address.getMetadata();
    this.country = address.getCountry();
  }
}
