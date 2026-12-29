package tz.tante.property.manager.models.dtos.requests;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record BuildingCreateDTO(
  @NotBlank(message = "Building or block name is required")
  String name,
  @Min(value = 1, message = "Building or block number must be at least 1")
  int number,
  String description,
  @Min(value = 0, message = "Number of floors cannot be negative")
  int numberOfFloors,
  Long createdByUserAccountId
) {}
