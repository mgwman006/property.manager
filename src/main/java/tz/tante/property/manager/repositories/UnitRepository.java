package tz.tante.property.manager.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tz.tante.property.manager.models.entities.Unit;

import java.util.List;

@Repository
public interface UnitRepository extends JpaRepository<Unit, Long>, JpaSpecificationExecutor<Unit>
{
  long countByIsListedTrue();

  @Query("select distinct unit from Unit unit join unit.agents agent where agent = :rentalProfileId")
  List<Unit> findAllByAgentRentalProfileId(@Param("rentalProfileId") Long rentalProfileId);
}
