package tz.tante.property.manager.repositories;

import org.junit.jupiter.api.Test;
import org.springframework.data.repository.query.parser.Part;
import org.springframework.data.repository.query.parser.PartTree;
import tz.tante.property.manager.models.entities.Unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnitRepositoryTest
{
  @Test
  void listedCountQueryTargetsIsListedField()
  {
    PartTree query = new PartTree("countByIsListedTrue", Unit.class);
    Part part = query.getParts().iterator().next();

    assertTrue(query.isCountProjection());
    assertEquals("isListed", part.getProperty().toDotPath());
    assertEquals(Part.Type.TRUE, part.getType());
  }
}
