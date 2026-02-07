package com.coffeeshop.dto;

import com.coffeeshop.enums.CustomerType;
import com.coffeeshop.enums.DrinkType;
import com.coffeeshop.enums.LoyaltyType;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating a new coffee order")
public class OrderRequest {

    @Schema(description = "Name of the customer", example = "Alice")
    private String customerName;

    @NotNull(message = "Drink type is required")
    @Schema(description = "Type of drink to order", example = "LATTE")
    private DrinkType drinkType;

    @Schema(description = "Type of customer", example = "REGULAR", defaultValue = "NEW")
    private CustomerType customerType;

    @JsonProperty("loyaltyStatus")
    @JsonAlias("loyaltyType")
    @Schema(description = "Loyalty tier of the customer", example = "GOLD", defaultValue = "NONE")
    private LoyaltyType loyaltyStatus;
}
