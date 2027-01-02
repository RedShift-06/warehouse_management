package com.project.warehouse.master.domain.model;

import com.project.warehouse.database.stock.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(name = "clients")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Client extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @Column(nullable = false, unique = true, length = 50)
    private String code;
    @Column(nullable = false, length = 150)
    private String nom;
    @Column(length = 150)
    private String email;
    @Column(length = 30)
    private String telephone;
    @Column(nullable=false)
    @Builder.Default
    private Boolean actif = true;

    public void setTel(String s) {

    }
    public Integer getCapacityPalettes() {
        return 0;
    }
}
