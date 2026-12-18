package tz.tante.property.manager.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tz.tante.property.manager.models.dtos.AddressDTO;
import tz.tante.property.manager.models.dtos.requests.LocationCreateDTO;
import tz.tante.property.manager.models.dtos.requests.PropertyCreateDTO;
import tz.tante.property.manager.models.entities.Property;
import tz.tante.property.manager.models.entities.PropertySequence;
import tz.tante.property.manager.repositories.PropertyImageRepository;
import tz.tante.property.manager.repositories.PropertyRepository;
import tz.tante.property.manager.repositories.PropertySequenceRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PropertyAddressTest
{
  @Test
  void preservesDistrictFromRequestToResponse() throws Exception
  {
    assertAddressRoundTrip("{\"ward\":\"Ward\",\"district\":\"Ilala\",\"city\":\"Dar\"}", "Ilala");
  }

  @Test
  void acceptsLegacyAddressWithoutDistrict() throws Exception
  {
    assertAddressRoundTrip("{\"ward\":\"Ward\",\"city\":\"Dar\"}", null);
  }

  private void assertAddressRoundTrip(String json, String district) throws Exception
  {
    AddressDTO address = new ObjectMapper().readValue(json, AddressDTO.class);
    PropertyRepository properties = mock(PropertyRepository.class);
    PropertySequenceRepository sequences = mock(PropertySequenceRepository.class);
    when(sequences.findForUpdate(any(Integer.class))).thenReturn(Optional.of(new PropertySequence()));
    when(properties.save(any(Property.class))).thenAnswer(invocation -> invocation.getArgument(0));
    PropertyService service = new PropertyService(properties, sequences, mock(PropertyImageRepository.class), mock(S3StorageService.class));
    PropertyCreateDTO request = new PropertyCreateDTO(null, 1L, "Home", null, null,
      new LocationCreateDTO(null, 0, 0, address), null, 1, null, null);

    var result = service.registerPropertyByRentalProfileId(1L, request);

    ArgumentCaptor<Property> saved = ArgumentCaptor.forClass(Property.class);
    verify(properties).save(saved.capture());
    assertEquals(district, saved.getValue().getLocation().getAddress().getDistrict());
    assertEquals(district, result.location().address().district());
    assertEquals("Dar", result.location().address().city());
  }
}
