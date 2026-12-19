package tz.tante.property.manager.models.dtos.responses;

public record PropertyAppSummaryDTO(
  long propertyCount,
  long buildingCount,
  long unitCount,
  long listedUnitCount
)
{
}
