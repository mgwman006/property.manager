package tz.tante.property.manager.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tz.tante.property.manager.exceptions.GlobalExceptionHandler;
import tz.tante.property.manager.models.dtos.responses.PropertyDetailsDTO;
import tz.tante.property.manager.repositories.PropertyImageRepository;
import tz.tante.property.manager.repositories.PropertyRepository;
import tz.tante.property.manager.repositories.PropertySequenceRepository;
import tz.tante.property.manager.services.PropertyService;
import tz.tante.property.manager.services.S3StorageService;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PropertySearchControllerTest
{
  @Test
  void exposesKeywordSearchWithExistingResponseEnvelope() throws Exception
  {
    PropertyService service = mock(PropertyService.class);
    PropertyDetailsDTO property = new PropertyDetailsDTO(1L, "TNT-1", null, "Home", null,
      null, null, null, null, List.of(), List.of());
    when(service.searchProperties("Home")).thenReturn(List.of(property));
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new PropertyController(service)).build();

    mvc.perform(get("/v1/properties/search").param("query", "Home"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.success").value(true))
      .andExpect(jsonPath("$.data[0].name").value("Home"));
    verify(service).searchProperties("Home");
  }

  @Test
  void rejectsMissingAndBlankKeywords() throws Exception
  {
    PropertyService service = new PropertyService(mock(PropertyRepository.class),
      mock(PropertySequenceRepository.class), mock(PropertyImageRepository.class), mock(S3StorageService.class));
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new PropertyController(service))
      .setControllerAdvice(new GlobalExceptionHandler())
      .build();

    mvc.perform(get("/v1/properties/search"))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.success").value(false));
    mvc.perform(get("/v1/properties/search").param("query", "  "))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.success").value(false));
  }
}
