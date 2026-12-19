package tz.tante.property.manager.controllers;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tz.tante.property.manager.models.dtos.ApiResponse;
import tz.tante.property.manager.models.dtos.requests.BuildingCreateDTO;
import tz.tante.property.manager.models.dtos.requests.BuildingDetailsUpdateDTO;
import tz.tante.property.manager.models.dtos.responses.BuildingDetailsDTO;
import tz.tante.property.manager.services.BuildingService;

@RestController
@RequestMapping("/v1/buildings")
@AllArgsConstructor
public class BuildingController
{
  private final BuildingService buildingService;

  @PostMapping("/property/{propertyId}")
  public ResponseEntity<ApiResponse<BuildingDetailsDTO>> createBuilding(@PathVariable Long propertyId, @Valid @RequestBody BuildingCreateDTO request)
  {
    BuildingDetailsDTO building = buildingService.createBuilding(propertyId, request);
    return ResponseEntity.status(201).body(ApiResponse.success(building, 201));
  }

  @PatchMapping("/{buildingId}")
  public ResponseEntity<ApiResponse<BuildingDetailsDTO>> updateBuildingDetails(@PathVariable Long buildingId, @Valid @RequestBody BuildingDetailsUpdateDTO request)
  {
    BuildingDetailsDTO updatedBuilding = buildingService.updateBuildingDetails(buildingId, request);
    return ResponseEntity
      .status(200)
      .body(ApiResponse.success(updatedBuilding, 200));
  }
}
