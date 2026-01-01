package com.hotel.shared.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "chambres")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIdentityInfo(
    generator = ObjectIdGenerators.PropertyGenerator.class,
    property = "id"
)
public class Chambre {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Le type de chambre est obligatoire")
    @Column(name = "type", nullable = false, length = 50)
    private String type;
    
    @NotNull(message = "Le prix est obligatoire")
    @DecimalMin(value = "0.0", message = "Le prix doit être positif")
    @Column(name = "prix", nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;
    
    @NotNull(message = "Le statut de disponibilité est obligatoire")
    @Column(name = "disponible", nullable = false)
    private Boolean disponible;
    
    @Column(name = "capacite", nullable = false)
    private Integer capacite;
    
    @Column(name = "description", length = 500)
    private String description;
    
    @Column(name = "numero", unique = true, nullable = false)
    private String numero;
    
    @Column(name = "etage")
    private Integer etage;
    
    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;
    
    @Column(name = "date_modification")
    private LocalDateTime dateModification;
    
    @OneToMany(mappedBy = "chambre", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Reservation> reservations;
    
    @PrePersist
    protected void onCreate() {
        dateCreation = LocalDateTime.now();
        if (disponible == null) {
            disponible = true;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        dateModification = LocalDateTime.now();
    }
    
    public boolean isDisponible() {
        return Boolean.TRUE.equals(disponible);
    }
    
    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }
}
