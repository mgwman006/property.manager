package tz.tante.property.manager.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import tz.tante.property.manager.models.entities.Unit;

import java.util.List;
import java.util.Optional;

@Repository
public interface UnitRepository extends JpaRepository<Unit, Long>, JpaSpecificationExecutor<Unit>
{
  long countByIsListedTrue();

  Optional<Unit> findByIdForOwnerUpdate(Long unitId);

  List<Unit> findAllByOwnersContaining(Long ownerId);

  List<Unit> findByAgentsContaining(Long agentId);
}
