package com.hotel.shared.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIdentityInfo(
    generator = ObjectIdGenerators.PropertyGenerator.class,
    property = "id"
)
public class Reservation {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotNull(message = "Le client est obligatoire")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id", nullable = false, foreignKey = @ForeignKey(name = "fk_reservation_client"))
    private Client client;
    
    @NotNull(message = "La chambre est obligatoire")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chambre_id", nullable = false, foreignKey = @ForeignKey(name = "fk_reservation_chambre"))
    private Chambre chambre;
    
    @NotNull(message = "La date de début est obligatoire")
    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;
    
    @NotNull(message = "La date de fin est obligatoire")
    @Future(message = "La date de fin doit être dans le futur")
    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;
    
    @Column(name = "preferences", columnDefinition = "TEXT")
    private String preferences;
    
    @Column(name = "statut", nullable = false)
    @Enumerated(EnumType.STRING)
    private StatutReservation statut;
    
    @Column(name = "prix_total", precision = 10, scale = 2)
    private BigDecimal prixTotal;
    
    @Column(name = "nombre_personnes", nullable = false)
    private Integer nombrePersonnes;
    
    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;
    
    @Column(name = "date_modification")
    private LocalDateTime dateModification;
    
    @Column(name = "date_annulation")
    private LocalDateTime dateAnnulation;
    
    @PrePersist
    protected void onCreate() {
        dateCreation = LocalDateTime.now();
        if (statut == null) {
            statut = StatutReservation.CONFIRMEE;
        }
        if (nombrePersonnes == null) {
            nombrePersonnes = 1;
        }
        calculerPrixTotal();
    }
    
    @PreUpdate
    protected void onUpdate() {
        dateModification = LocalDateTime.now();
        calculerPrixTotal();
    }
    
    public void calculerPrixTotal() {
        if (chambre != null && dateDebut != null && dateFin != null) {
            long nombreNuits = java.time.temporal.ChronoUnit.DAYS.between(dateDebut, dateFin);
            if (nombreNuits > 0) {
                prixTotal = chambre.getPrix().multiply(BigDecimal.valueOf(nombreNuits));
            }
        }
    }
    
    public boolean estActive() {
        return statut == StatutReservation.CONFIRMEE || statut == StatutReservation.EN_COURS;
    }
    
    public boolean estAnnulee() {
        return statut == StatutReservation.ANNULEE;
    }
    
    public void annuler() {
        this.statut = StatutReservation.ANNULEE;
        this.dateAnnulation = LocalDateTime.now();
        if (chambre != null) {
            chambre.setDisponible(true);
        }
    }
    
    public enum StatutReservation {
        CONFIRMEE("Confirmée"),
        EN_COURS("En cours"),
        TERMINEE("Terminée"),
        ANNULEE("Annulée");
        
        private final String libelle;
        
        StatutReservation(String libelle) {
            this.libelle = libelle;
        }
        
        public String getLibelle() {
            return libelle;
        }
    }
}
