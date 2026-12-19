package tz.tante.property.manager.models.dtos.requests;

import jakarta.validation.constraints.Min;

public record BuildingDetailsUpdateDTO(
  String name,
  int number,
  String code,
  String description,
  @Min(value = 0, message = "Number of floors above ground cannot be negative")
  int numberOfFloors)
{
}

