package tz.tante.property.manager.controllers;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tz.tante.property.manager.enums.UnitStatus;
import tz.tante.property.manager.enums.UnitType;
import tz.tante.property.manager.models.dtos.ApiResponse;
import tz.tante.property.manager.models.dtos.requests.UnitCreateDTO;
import tz.tante.property.manager.models.dtos.requests.UnitListingUpdateDTO;
import tz.tante.property.manager.models.dtos.responses.PageDTO;
import tz.tante.property.manager.models.dtos.responses.UnitDetailsDTO;
import tz.tante.property.manager.models.dtos.responses.UnitSummaryDTO;
import tz.tante.property.manager.models.dtos.responses.UnitImageDTO;
import tz.tante.property.manager.services.UnitService;

import java.math.BigDecimal;
import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/v1/units")
public class UnitController
{
  private final UnitService unitService;

  @GetMapping("/agent/{agentId}")
  public ResponseEntity<ApiResponse<List<UnitSummaryDTO>>> getUnitsByAgentId(@PathVariable Long agentId)
  {
    List<UnitSummaryDTO> response = unitService.getUnitsByAgentId(agentId);
    return ResponseEntity.ok(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @GetMapping("/owner/{ownerId}")
  public ResponseEntity<ApiResponse<List<UnitSummaryDTO>>> getUnitsByOwnerId(@PathVariable Long ownerId)
  {
    List<UnitSummaryDTO> response = unitService.getUnitsByOwnerId(ownerId);
    return ResponseEntity.ok(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @GetMapping
  public ResponseEntity<ApiResponse<PageDTO<UnitSummaryDTO>>> getFilteredUnits(
    @RequestParam(required = false, defaultValue = "0") Integer page,
    @RequestParam(required = false, defaultValue = "20") Integer size,
    @RequestParam(required = false, defaultValue = "rentAmount") String sortBy,
    @RequestParam(required = false, defaultValue = "desc") String direction,
    @RequestParam(required = false) Boolean isListed,
    @RequestParam(required = false) UnitType type,
    @RequestParam(required = false) UnitStatus status,
    @RequestParam(required = false) Integer minBedrooms,
    @RequestParam(required = false) Integer maxBedrooms,
    @RequestParam(required = false) Integer minBathrooms,
    @RequestParam(required = false) Integer maxBathrooms,
    @RequestParam(required = false) BigDecimal minRent,
    @RequestParam(required = false) BigDecimal maxRent,
    @RequestParam(required = false) String query,
    @RequestParam(required = false) String location
  )
  {
    PageDTO<UnitSummaryDTO> response = unitService.getFilteredUnits(
     page,
     size,
     sortBy,
     direction,
     isListed,
     type,
     status,
     location,
     minBedrooms,
     maxBedrooms,
     minBathrooms,
     maxBathrooms,
     minRent,
     maxRent,
     query
    );

    return ResponseEntity.ok(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @GetMapping("/{unitId}")
  public ResponseEntity<ApiResponse<UnitDetailsDTO>> getUnitDetails(@PathVariable Long unitId)
  {
    UnitDetailsDTO response = unitService.getUnitDetails(unitId);
    return ResponseEntity.ok(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @GetMapping("/nearby")
  public ResponseEntity<ApiResponse<PageDTO<UnitSummaryDTO>>> getNearbyUnitsByCoordinates(
    @RequestParam Double latitude,
    @RequestParam Double longitude,
    @RequestParam Double radiusKm,
    @RequestParam(required = false, defaultValue = "0") Integer page,
    @RequestParam(required = false, defaultValue = "20") Integer size,
    @RequestParam(required = false, defaultValue = "rentAmount") String sortBy,
    @RequestParam(required = false, defaultValue = "desc") String direction,
    @RequestParam(required = false) Boolean isListed
  )
  {
    PageDTO<UnitSummaryDTO> response = unitService.getNearbyUnitsByCoordinates(
     page,
     size,
     sortBy,
     direction,
     isListed,
     latitude,
     longitude,
     radiusKm
    );

    return ResponseEntity.ok(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/building/{buildingId}")
  public ResponseEntity<ApiResponse<UnitSummaryDTO>> createUnit(@PathVariable Long buildingId, @Valid @RequestBody UnitCreateDTO request)
  {
    UnitSummaryDTO response = unitService.createUnit(buildingId, request);
    return ResponseEntity.status(HttpStatus.CREATED)
      .body(ApiResponse.success(response, HttpStatus.CREATED.value()));
  }

  @PostMapping("/{unitId}/agents/{agentId}")
  public ResponseEntity<ApiResponse<UnitSummaryDTO>> addAgentToUnit(
    @PathVariable Long unitId,
    @PathVariable Long agentId
  )
  {
    UnitSummaryDTO response = unitService.addAgentToUnit(unitId, agentId);
    return ResponseEntity.ok(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/{unitId}/owners/{ownerId}")
  public ResponseEntity<ApiResponse<UnitSummaryDTO>> addOwnerToUnit(
    @PathVariable Long unitId,
    @PathVariable Long ownerId
  )
  {
    return ResponseEntity.ok(ApiResponse.success(unitService.addOwnerToUnit(unitId, ownerId), HttpStatus.OK.value()));
  }

  @DeleteMapping("/{unitId}/owners/{ownerId}")
  public ResponseEntity<ApiResponse<UnitSummaryDTO>> removeOwnerFromUnit(
    @PathVariable Long unitId,
    @PathVariable Long ownerId
  )
  {
    return ResponseEntity.ok(ApiResponse.success(unitService.removeOwnerFromUnit(unitId, ownerId), HttpStatus.OK.value()));
  }

  @GetMapping("/{unitId}/status")
  public ResponseEntity<ApiResponse<UnitStatus>> getUnitStatus(@PathVariable Long unitId)
  {
    UnitStatus status = unitService.getUnitStatus(unitId);
    return ResponseEntity.ok(ApiResponse.success(status, HttpStatus.OK.value()));
  }

  @PatchMapping("/{unitId}/status")
  public ResponseEntity<ApiResponse<UnitStatus>> updateUnitStatus(@PathVariable Long unitId, @RequestParam UnitStatus status)
  {
    UnitStatus updatedStatus = unitService.updateUnitStatus(unitId, status);
    return ResponseEntity.ok(ApiResponse.success(updatedStatus, HttpStatus.OK.value()));
  }

  @PatchMapping("/{unitId}/listing/status")
  public ResponseEntity<ApiResponse<Boolean>> updateUnitListingStatus(@PathVariable Long unitId, @RequestBody UnitListingUpdateDTO request)
  {
    Boolean isListed = unitService.updateUnitListingStatus(unitId, request.isListed());
    return ResponseEntity.ok(ApiResponse.success(isListed, HttpStatus.OK.value()));
  }

  @PostMapping("/{unitId}/images")
  public ResponseEntity<ApiResponse<UnitImageDTO>> uploadUnitImage(
    @PathVariable Long unitId,
    @RequestParam("file") MultipartFile file,
    @RequestParam(required = false) Long createdByUserId
  )
  {
    UnitImageDTO response = unitService.uploadUnitImage(unitId, file, createdByUserId);
    return ResponseEntity.status(HttpStatus.CREATED)
      .body(ApiResponse.success(response, HttpStatus.CREATED.value()));
  }

  @GetMapping("/{unitId}/images")
  public ResponseEntity<ApiResponse<List<UnitImageDTO>>> getUnitImages(@PathVariable Long unitId)
  {
    List<UnitImageDTO> response = unitService.getUnitImages(unitId);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @DeleteMapping("/{unitId}/images/{imageId}")
  public ResponseEntity<ApiResponse<Void>> deleteUnitImage(@PathVariable Long unitId, @PathVariable Long imageId)
  {
    unitService.deleteUnitImage(unitId, imageId);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(null, HttpStatus.OK.value()));
  }

}
