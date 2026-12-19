package tz.tante.property.manager.controllers;

import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tz.tante.property.manager.models.dtos.ApiResponse;
import tz.tante.property.manager.models.dtos.responses.PropertyAppSummaryDTO;
import tz.tante.property.manager.repositories.BuildingRepository;
import tz.tante.property.manager.repositories.PropertyRepository;
import tz.tante.property.manager.repositories.UnitRepository;

@RestController
@RequestMapping("/v1/summary")
@AllArgsConstructor
public class SummaryController
{
  private final PropertyRepository propertyRepository;
  private final BuildingRepository buildingRepository;
  private final UnitRepository unitRepository;

  @GetMapping
  public ResponseEntity<ApiResponse<PropertyAppSummaryDTO>> getSummary()
  {
    return ResponseEntity.ok(ApiResponse.success(
      new PropertyAppSummaryDTO(
        propertyRepository.count(),
        buildingRepository.count(),
        unitRepository.count(),
        unitRepository.countByIsListedTrue()
      ),
      200
    ));
  }
}
