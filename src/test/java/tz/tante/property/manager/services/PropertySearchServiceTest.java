package tz.tante.property.manager.services;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import tz.tante.property.manager.exceptions.TanteException;
import tz.tante.property.manager.models.entities.Property;
import tz.tante.property.manager.repositories.PropertyImageRepository;
import tz.tante.property.manager.repositories.PropertyRepository;
import tz.tante.property.manager.repositories.PropertySequenceRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PropertySearchServiceTest
{
  @Test
  void mapsPageResultsAndMetadata()
  {
    PropertyRepository properties = mock(PropertyRepository.class);
    Property property = new Property();
    property.setName("Home");
    Pageable requested = PageRequest.of(1, 2, Sort.by(Sort.Direction.ASC, "name", "id"));
    when(properties.findAll(ArgumentMatchers.<Specification<Property>>any(), ArgumentMatchers.any(Pageable.class)))
      .thenReturn(new PageImpl<>(List.of(property, new Property()), requested, 5));
    PropertyService service = service(properties);

    var results = service.searchProperties("  HOME%_!  ", 1, 2, "name", "asc");

    assertEquals(2, results.items().size());
    assertEquals("Home", results.items().getFirst().name());
    assertEquals(1, results.page());
    assertEquals(2, results.size());
    assertEquals(5, results.totalElements());
    assertEquals(3, results.totalPages());
    assertTrue(results.hasNext());
    assertTrue(results.hasPrevious());
    verify(properties).findAll(ArgumentMatchers.<Specification<Property>>any(), ArgumentMatchers.eq(requested));
  }

  @Test
  @SuppressWarnings("unchecked")
  void preservesNormalizedAndEscapedKeywordSpecification()
  {
    PropertyRepository properties = mock(PropertyRepository.class);
    Root<Property> root = mock(Root.class, RETURNS_DEEP_STUBS);
    CriteriaQuery<?> query = mock(CriteriaQuery.class);
    CriteriaBuilder builder = mock(CriteriaBuilder.class, RETURNS_DEEP_STUBS);
    when(properties.findAll(ArgumentMatchers.<Specification<Property>>any(), ArgumentMatchers.any(Pageable.class)))
      .thenAnswer(invocation -> {
        Specification<Property> specification = invocation.getArgument(0);
        specification.toPredicate(root, query, builder);
        return Page.empty(invocation.getArgument(1));
      });

    service(properties).searchProperties("  HOME%_!  ", 0, 20, "createdAt", "desc");

    verify(root).join("location", JoinType.LEFT);
    verify(builder, times(11)).like(ArgumentMatchers.<Expression<String>>any(),
      ArgumentMatchers.eq("%home!%!_!!%"), ArgumentMatchers.eq('!'));
  }

  @Test
  void appliesDefaultsAndBoundsWithSafeSorting()
  {
    PropertyRepository properties = mock(PropertyRepository.class);
    when(properties.findAll(ArgumentMatchers.<Specification<Property>>any(), ArgumentMatchers.any(Pageable.class)))
      .thenAnswer(invocation -> Page.empty(invocation.getArgument(1)));
    PropertyService service = service(properties);

    var empty = service.searchProperties("home", null, null, null, null);
    var outOfRange = service.searchProperties("home", 7, 1000, "invalid", "invalid");
    service.searchProperties("home", -1, 0, " code ", "ASC");

    assertTrue(empty.items().isEmpty());
    assertEquals(0, empty.page());
    assertEquals(20, empty.size());
    assertEquals(0, empty.totalElements());
    assertFalse(empty.hasNext());
    assertFalse(empty.hasPrevious());
    assertTrue(outOfRange.items().isEmpty());
    assertEquals(7, outOfRange.page());
    assertTrue(outOfRange.hasPrevious());

    ArgumentCaptor<Pageable> pages = ArgumentCaptor.forClass(Pageable.class);
    verify(properties, times(3))
      .findAll(ArgumentMatchers.<Specification<Property>>any(), pages.capture());
    assertEquals(PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id")), pages.getAllValues().get(0));
    assertEquals(PageRequest.of(7, 100, Sort.by(Sort.Direction.DESC, "createdAt", "id")), pages.getAllValues().get(1));
    assertEquals(PageRequest.of(0, 1, Sort.by(Sort.Direction.ASC, "code", "id")), pages.getAllValues().get(2));
  }

  @Test
  void rejectsBlankKeyword()
  {
    PropertyRepository properties = mock(PropertyRepository.class);
    PropertyService service = service(properties);

    assertThrows(TanteException.class, () -> service.searchProperties(null, 0, 20, "createdAt", "desc"));
    assertThrows(TanteException.class, () -> service.searchProperties("  ", 0, 20, "createdAt", "desc"));
    verifyNoInteractions(properties);
  }

  private PropertyService service(PropertyRepository properties)
  {
    return new PropertyService(properties, mock(PropertySequenceRepository.class),
      mock(PropertyImageRepository.class), mock(S3StorageService.class));
  }
}
