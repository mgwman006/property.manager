package tz.tante.property.manager.services;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.JoinType;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import tz.tante.property.manager.exceptions.ResourceNotFoundException;
import tz.tante.property.manager.exceptions.TanteException;
import tz.tante.property.manager.models.dtos.AddressDTO;
import tz.tante.property.manager.models.dtos.requests.PropertyCreateDTO;
import tz.tante.property.manager.models.dtos.responses.*;
import tz.tante.property.manager.models.entities.*;
import tz.tante.property.manager.repositories.PropertyImageRepository;
import tz.tante.property.manager.repositories.PropertyRepository;
import tz.tante.property.manager.repositories.PropertySequenceRepository;
import tz.tante.property.manager.utilities.Utility;

@Getter
@Setter
@Service
@AllArgsConstructor
public class PropertyService
{
  /**
   * Constants
   */
  private static final ZoneId UTC = ZoneId.of("UTC");
  private static final String PROPERTY_WITH_ID = "Property with id ";
  private static final String NOT_FOUND = " not found";
  private static final String ASCENDING = "asc";
  private static final String CREATED_AT = "createdAt";

  private final PropertyRepository propertyRepository;
  private final PropertySequenceRepository propertySequenceRepository;
  private final PropertyImageRepository propertyImageRepository;
  private final S3StorageService s3StorageService;

  @Transactional
  public PropertyDetailsDTO registerProperty(Long rentalProfileId, PropertyCreateDTO request)
  {
    if (rentalProfileId == null || rentalProfileId <= 0)
    {
      throw new TanteException("Rental profile ID is required and must be greater than 0");
    }

    if (request.registeredBy() == null)
    {
      throw new TanteException("Registered by is required");
    }

    int currentYear = LocalDateTime.now(UTC).getYear();
    Property property = new Property();
    property.setRegisteredBy(request.registeredBy());
    property.setDescription(request.description());
    property.setCreatedByUserAccountId(request.createdByUserAccountId());
    property.setName(request.name());
    property.setLandSize(request.landSize());
    property.setLandSizeUnit(request.landSizeUnit());
    property.setType(request.type());
    property.setDevelopmentStatus(request.developmentStatus());

    switch (request.registeredBy())
    {
      case AGENT -> property.getAgents().add(rentalProfileId);
      case OWNER -> property.getOwners().add(rentalProfileId);
      case CONTRACTOR -> throw new TanteException("Properties can only be registered by an agent or owner");
    }

    Location location = mapToLocation(request);
    location.setCreatedByUserAccountId(request.createdByUserAccountId());
    location.setProperty(property);
    property.setLocation(location);

    PropertySequence propertySequence = propertySequenceRepository.findForUpdate(currentYear)
      .orElse(null);

    if (propertySequence == null)
    {
      propertySequence = createSequence(currentYear);
    }

    Long nextSequence = propertySequence.getLastSequence() + 1;
    propertySequence.setLastSequence(nextSequence);
    property.setCode(String.format("TNT-%d-%06d", currentYear, nextSequence));

    createBuildingsForProperty(property, request.numberOfBuildings());

    Property savedProperty = propertyRepository.save(property);
    return Utility.propertyToPropertyDetailsDTO(savedProperty);
  }

  @Transactional
  public PropertyDetailsDTO getPropertyDetailsById(Long id)
  {
    Property property = propertyRepository.findById(id)
      .orElseThrow(() -> new ResourceNotFoundException(PROPERTY_WITH_ID + id + NOT_FOUND));

    return Utility.propertyToPropertyDetailsDTO(property);
  }

  @Transactional
  public PropertyImageDTO uploadPropertyImage(Long propertyId, MultipartFile file, Long createdByUserAccountId)
  {
    Property property = propertyRepository.findById(propertyId)
      .orElseThrow(() -> new ResourceNotFoundException(PROPERTY_WITH_ID + propertyId + NOT_FOUND));

    S3StorageService.StoredImage storedImage = s3StorageService.uploadFile(file, property.getCode());

    PropertyImage image = new PropertyImage();
    image.setObjectKey(storedImage.objectKey());
    image.setUrl(storedImage.url());
    image.setFileName(storedImage.fileName());
    image.setContentType(storedImage.contentType());
    image.setSize(storedImage.size());
    image.setCreatedByUserAccountId(createdByUserAccountId);
    image.setPrimaryImage(property.getImages().isEmpty());
    property.addImage(image);

    PropertyImage savedImage = propertyImageRepository.save(image);
    return mapToPropertyImageDTO(savedImage);
  }

  @Transactional
  public List<PropertyImageDTO> getPropertyImages(Long propertyId)
  {
    Property property = propertyRepository.findById(propertyId)
      .orElseThrow(() -> new ResourceNotFoundException(PROPERTY_WITH_ID + propertyId + NOT_FOUND));

    return property.getImages().stream()
      .map(this::mapToPropertyImageDTO)
      .toList();
  }

  @Transactional
  public void deletePropertyImage(Long propertyId, Long imageId)
  {
    Property property = propertyRepository.findById(propertyId)
      .orElseThrow(() -> new ResourceNotFoundException(PROPERTY_WITH_ID + propertyId + NOT_FOUND));

    PropertyImage image = propertyImageRepository.findById(imageId)
      .orElseThrow(() -> new ResourceNotFoundException("Property image with id " + imageId + NOT_FOUND));

    if (!image.getProperty().getId().equals(property.getId()))
    {
      throw new TanteException("Property image does not belong to this property");
    }

    property.getImages().remove(image);
    s3StorageService.deleteFile(image.getObjectKey());
    propertyImageRepository.delete(image);
  }

  @Transactional
  public List<PropertyDetailsDTO> getAllProperties()
  {
    return propertyRepository.findAll()
      .stream()
      .map(Utility::propertyToPropertyDetailsDTO)
      .toList();
  }

  @Transactional
  public PageDTO<PropertyDetailsDTO> searchProperties(String queryKeyword, Integer page, Integer size,
                                                      String sortBy, String direction)
  {
    if (StringUtils.isBlank(queryKeyword))
    {
      throw new TanteException("Query keyword is required");
    }

    String keyword = queryKeyword.trim().toLowerCase(Locale.ROOT)
      .replace("!", "!!")
      .replace("%", "!%")
      .replace("_", "!_");

    String pattern = "%" + keyword + "%";

    int safePage = page == null ? 0 : Math.max(page, 0);
    int safeSize = size == null ? 20 : Math.clamp(size, 1, 100);
    String safeSortBy = resolvePropertySortField(sortBy);

    Sort.Direction sortDirection = ASCENDING.equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
    Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(sortDirection, safeSortBy, "id"));

    Specification<Property> specification = (root, query, builder) ->
    {
      var location = root.join("location", JoinType.LEFT);
      var address = location.get("address");

      return builder.or(
        builder.like(builder.lower(root.get("name")), pattern, '!'),
        builder.like(builder.lower(root.get("code")), pattern, '!'),
        builder.like(builder.lower(root.get("description")), pattern, '!'),
        builder.like(builder.lower(address.get("streetName")), pattern, '!'),
        builder.like(builder.lower(address.get("ward")), pattern, '!'),
        builder.like(builder.lower(address.get("district")), pattern, '!'),
        builder.like(builder.lower(address.get("city")), pattern, '!'),
        builder.like(builder.lower(address.get("region")), pattern, '!'),
        builder.like(builder.lower(address.get("country")), pattern, '!'),
        builder.like(builder.function("str", String.class, address.get("postalCode")), pattern, '!'),
        builder.like(builder.function("str", String.class, address.get("houseNumber")), pattern, '!')
      );
    };
    Page<Property> result = propertyRepository.findAll(specification, pageable);
    return new PageDTO<>(
      result.getContent().stream().map(Utility::propertyToPropertyDetailsDTO).toList(),
      result.getNumber(),
      result.getSize(),
      result.getTotalElements(),
      result.getTotalPages(),
      result.hasNext(),
      result.hasPrevious()
    );
  }

  private String resolvePropertySortField(String sortBy)
  {
    String safeSortBy = sortBy == null ? CREATED_AT : sortBy.trim();

    return switch (safeSortBy)
    {
      case "name", "code", "type", "landSize", CREATED_AT , "updatedAt" -> safeSortBy;
      default -> CREATED_AT;
    };
  }

  private void createBuildingsForProperty(Property property, int numberOfBuildings)
  {
    if (numberOfBuildings <= 0)
    {
      throw new TanteException("Number of buildings must be greater than 0");
    }

    for (int i = 1; i <= numberOfBuildings; i++)
    {
      String buildingName = "Building " + i;
      Building building = new Building();
      building.setName(buildingName);
      building.setCreatedByUserAccountId(property.getCreatedByUserAccountId());
      property.addBuilding(building);
    }
  }

  private Location mapToLocation(PropertyCreateDTO request)
  {
    Location location = new Location();
    location.setLatitude(request.location().latitude());
    location.setLongitude(request.location().longitude());
    location.setAddress(mapToAddress(request.location().address()));
    return location;
  }

  private Address mapToAddress(AddressDTO address)
  {
    if (address == null)
    {
      return null;
    }

    return new Address(
      address.postalCode(),
      address.houseNumber(),
      address.streetName(),
      address.ward(),
      address.district(),
      address.city(),
      address.region(),
      address.country());
  }



  private PropertyImageDTO mapToPropertyImageDTO(PropertyImage image)
  {
    if (image == null)
    {
      return null;
    }

    return new PropertyImageDTO(
      image.getId(),
      image.getUrl(),
      image.getFileName(),
      image.getContentType(),
      image.getSize(),
      image.isPrimaryImage()
    );
  }

  private PropertySequence createSequence(int year)
  {
    PropertySequence sequence = new PropertySequence();
    sequence.setYear(year);
    sequence.setLastSequence(0L);
    return propertySequenceRepository.save(sequence);
  }

  @Transactional
  public PropertyDetailsDTO addAgent(Long propertyId, Long agentId)
  {
    if (agentId == null || agentId <= 0)
    {
      throw new TanteException("Agent ID is required and must be greater than 0");
    }

    Property property = propertyRepository.findById(propertyId)
      .orElseThrow(() -> new ResourceNotFoundException(PROPERTY_WITH_ID + propertyId + NOT_FOUND));
    property.getAgents().add(agentId);

    return Utility.propertyToPropertyDetailsDTO(property);
  }

  @Transactional
  public PropertyDetailsDTO addOwner(Long propertyId, Long ownerId)
  {
    Property property = propertyRepository.findById(propertyId)
      .orElseThrow(() -> new ResourceNotFoundException(PROPERTY_WITH_ID + propertyId + NOT_FOUND));
    property.getOwners().add(ownerId);
    return Utility.propertyToPropertyDetailsDTO(property);
  }

  @Transactional
  public PropertyDetailsDTO removeOwner(Long propertyId, Long ownerId)
  {
    Property property = propertyRepository.findById(propertyId)
      .orElseThrow(() -> new ResourceNotFoundException(PROPERTY_WITH_ID + propertyId + NOT_FOUND));
    property.getOwners().remove(ownerId);
    return Utility.propertyToPropertyDetailsDTO(property);
  }

  @Transactional
  public List<PropertySummaryDTO> getByAgentId(Long id)
  {
    if (id == null || id <= 0)
    {
      throw new TanteException("Agent ID is required and must be greater than 0");
    }

    List<Property> properties = propertyRepository.findByAgentsContaining(id);
    return properties.stream()
      .map(Utility::propertyToPropertySummaryDTO)
      .toList();
  }

  @Transactional
  public List<PropertySummaryDTO> getByOwnerId(Long id)
  {
    if (id == null || id <= 0)
    {
      throw new TanteException("Owner ID is required and must be greater than 0");
    }

    List<Property> properties = propertyRepository.findAllByOwnersContaining(id);
    return properties.stream()
      .map(Utility::propertyToPropertySummaryDTO)
      .toList();
  }

}
