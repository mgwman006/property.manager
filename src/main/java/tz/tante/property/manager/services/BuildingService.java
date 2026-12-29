package tz.tante.property.manager.services;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.tante.property.manager.exceptions.ResourceNotFoundException;
import tz.tante.property.manager.models.dtos.requests.BuildingCreateDTO;
import tz.tante.property.manager.models.dtos.requests.BuildingDetailsUpdateDTO;
import tz.tante.property.manager.models.dtos.responses.BuildingDetailsDTO;
import tz.tante.property.manager.models.entities.Building;
import tz.tante.property.manager.repositories.BuildingRepository;
import tz.tante.property.manager.repositories.PropertyRepository;
import tz.tante.property.manager.exceptions.TanteException;
import tz.tante.property.manager.utilities.Utility;


@Service
@AllArgsConstructor
public class BuildingService
{
  private final BuildingRepository buildingRepository;
  private final PropertyRepository propertyRepository;

  @Transactional
  public BuildingDetailsDTO createBuilding(Long propertyId, BuildingCreateDTO request)
  {
    if (propertyId == null || propertyId <= 0)
    {
      throw new TanteException("Property ID is required");
    }

    var property = propertyRepository.findById(propertyId)
      .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + propertyId + " not found"));

    Building building = new Building();
    building.setName(request.name().trim());
    building.setNumber(request.number());
    building.setCode(property.getCode() + "-B" + request.number());
    building.setDescription(request.description());
    building.setNumberOfFloors(request.numberOfFloors());
    building.setCreatedByUserAccountId(request.createdByUserAccountId());
    property.addBuilding(building);

    building = buildingRepository.save(building);
    return mapToBuildingDetailsDTO(building);
  }

  @Transactional
  public BuildingDetailsDTO updateBuildingDetails(Long buildingId, BuildingDetailsUpdateDTO request)
  {
    if (request.numberOfFloors() < 0)
    {
      throw new TanteException("Number of floors above ground cannot be negative");
    }

    Building building = buildingRepository.findById(buildingId)
      .orElseThrow(() -> new ResourceNotFoundException("Building with ID " + buildingId + " not found"));

    building.setName(request.name());
    building.setNumber(request.number());
    building.setCode(request.code());
    building.setDescription(request.description());
    building.setNumberOfFloors(request.numberOfFloors());
    building = buildingRepository.save(building);

    return mapToBuildingDetailsDTO(building);
  }

  private BuildingDetailsDTO mapToBuildingDetailsDTO(tz.tante.property.manager.models.entities.Building building)
  {
    return new BuildingDetailsDTO(
      building.getId(),
      building.getName(),
      building.getNumber(),
      building.getCode(),
      building.getDescription(),
      building.getNumberOfFloors(),
      Utility.propertyToPropertySummaryDTO(building.getProperty()),
      building.getUnits().stream().map(Utility::unitToUnitSummaryDTO).toList()
    );
  }
}
