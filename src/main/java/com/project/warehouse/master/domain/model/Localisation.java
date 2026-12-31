package com.project.warehouse.master.domain.model;

import com.project.warehouse.database.stock.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "localisations",
    indexes = {
        @Index(name = "idx_localisations_zone_id", columnList = "zone_id"),
        @Index(name = "idx_localisations_statut", columnList = "statut")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Localisation extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @Column(nullable =false, unique = true, length = 50)
    private String code;
    @Column(length = 20)
    private String allee;
    @Column(length = 20)
    private String niveau;
    @Column(nullable = false, length=30)
    @Builder.Default
    private String statut = "FREE";
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "zone_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_localisations_zone")
    )
    private Zone zone;

}
