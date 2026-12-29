package tz.tante.property.manager.models.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import tz.tante.property.manager.enums.DevelopmentStatus;
import tz.tante.property.manager.enums.PropertyRegister;
import tz.tante.property.manager.enums.PropertyType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "properties")
public class Property extends BaseEntity
{
  @Column(columnDefinition = "TEXT")
  private String description;

  private String name;

  @Column(nullable = false, unique = true)
  private String code;

  private Double landSize;

  private String landSizeUnit;

  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  private PropertyRegister registeredBy;

  @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "property")
  private Location location;

  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  private PropertyType type;

  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  private DevelopmentStatus developmentStatus;

  @ElementCollection(fetch = FetchType.EAGER)
  private Set<Long> agents = new HashSet<>();

  @ElementCollection(fetch = FetchType.LAZY)
  private Set<Long> owners = new HashSet<>();

  @OneToMany(
    mappedBy = "property",
    cascade = CascadeType.ALL,
    fetch = FetchType.LAZY
  )
  private List<Building> buildings = new ArrayList<>();

  @OneToMany(
    mappedBy = "property",
    cascade = CascadeType.ALL,
    orphanRemoval = true,
    fetch = FetchType.LAZY
  )
  private List<PropertyImage> images = new ArrayList<>();

  public void addBuilding(Building building) {
    buildings.add(building);
    building.setProperty(this);
  }

  public void addImage(PropertyImage image) {
    images.add(image);
    image.setProperty(this);
  }

}
