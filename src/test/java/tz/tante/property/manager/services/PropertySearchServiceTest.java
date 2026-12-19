package tz.tante.property.manager.services;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.data.jpa.domain.Specification;
import tz.tante.property.manager.exceptions.TanteException;
import tz.tante.property.manager.models.entities.Property;
import tz.tante.property.manager.repositories.PropertyImageRepository;
import tz.tante.property.manager.repositories.PropertyRepository;
import tz.tante.property.manager.repositories.PropertySequenceRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PropertySearchServiceTest
{
  @Test
  void mapsSpecificationResults()
  {
    PropertyRepository properties = mock(PropertyRepository.class);
    Property property = new Property();
    property.setName("Home");
    when(properties.findAll(ArgumentMatchers.<Specification<Property>>any())).thenReturn(List.of(property));
    PropertyService service = service(properties);

    var results = service.searchProperties("  HOME%_!  ");

    assertEquals(1, results.size());
    assertEquals("Home", results.getFirst().name());
    verify(properties).findAll(ArgumentMatchers.<Specification<Property>>any());
  }

  @Test
  void rejectsBlankKeyword()
  {
    PropertyRepository properties = mock(PropertyRepository.class);
    PropertyService service = service(properties);

    assertThrows(TanteException.class, () -> service.searchProperties(null));
    assertThrows(TanteException.class, () -> service.searchProperties("  "));
    verifyNoInteractions(properties);
  }

  private PropertyService service(PropertyRepository properties)
  {
    return new PropertyService(properties, mock(PropertySequenceRepository.class),
      mock(PropertyImageRepository.class), mock(S3StorageService.class));
  }
}
