package tz.tante.property.manager.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tz.tante.property.manager.exceptions.GlobalExceptionHandler;
import tz.tante.property.manager.models.dtos.responses.PageDTO;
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
  void exposesPaginatedKeywordSearchWithDefaults() throws Exception
  {
    PropertyService service = mock(PropertyService.class);
    PropertyDetailsDTO property = new PropertyDetailsDTO(1L, "TNT-1", null, "Home", null,
      null, null, null, null, List.of(), List.of());
    when(service.searchProperties("Home", 0, 20, "createdAt", "desc"))
      .thenReturn(new PageDTO<>(List.of(property), 0, 20, 1, 1, false, false));
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new PropertyController(service)).build();

    mvc.perform(get("/v1/properties/search").param("query", "Home"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.success").value(true))
      .andExpect(jsonPath("$.data.items[0].name").value("Home"))
      .andExpect(jsonPath("$.data.page").value(0))
      .andExpect(jsonPath("$.data.size").value(20))
      .andExpect(jsonPath("$.data.totalElements").value(1))
      .andExpect(jsonPath("$.data.totalPages").value(1))
      .andExpect(jsonPath("$.data.hasNext").value(false))
      .andExpect(jsonPath("$.data.hasPrevious").value(false));
    verify(service).searchProperties("Home", 0, 20, "createdAt", "desc");
  }

  @Test
  void passesCustomPaginationAndSorting() throws Exception
  {
    PropertyService service = mock(PropertyService.class);
    when(service.searchProperties("Home", 1, 2, "name", "asc"))
      .thenReturn(new PageDTO<>(List.of(), 1, 2, 5, 3, true, true));
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new PropertyController(service)).build();

    mvc.perform(get("/v1/properties/search").param("query", "Home")
        .param("page", "1").param("size", "2").param("sortBy", "name").param("direction", "asc"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.items").isEmpty())
      .andExpect(jsonPath("$.data.totalElements").value(5))
      .andExpect(jsonPath("$.data.totalPages").value(3))
      .andExpect(jsonPath("$.data.hasNext").value(true))
      .andExpect(jsonPath("$.data.hasPrevious").value(true));
    verify(service).searchProperties("Home", 1, 2, "name", "asc");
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
