package tz.tante.property.manager.controllers;

import org.junit.jupiter.api.Test;
import tz.tante.property.manager.models.dtos.responses.PropertyAppSummaryDTO;
import tz.tante.property.manager.repositories.BuildingRepository;
import tz.tante.property.manager.repositories.PropertyRepository;
import tz.tante.property.manager.repositories.UnitRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SummaryControllerTest
{
  @Test
  void summaryIncludesListedOnlyCount()
  {
    PropertyRepository properties = mock(PropertyRepository.class);
    BuildingRepository buildings = mock(BuildingRepository.class);
    UnitRepository units = mock(UnitRepository.class);
    when(properties.count()).thenReturn(2L);
    when(buildings.count()).thenReturn(3L);
    when(units.count()).thenReturn(5L);
    when(units.countByIsListedTrue()).thenReturn(2L);

    var response = new SummaryController(properties, buildings, units).getSummary();

    assertNotNull(response.getBody());
    assertEquals(new PropertyAppSummaryDTO(2L, 3L, 5L, 2L), response.getBody().getData());
    verify(units).countByIsListedTrue();
  }
}
