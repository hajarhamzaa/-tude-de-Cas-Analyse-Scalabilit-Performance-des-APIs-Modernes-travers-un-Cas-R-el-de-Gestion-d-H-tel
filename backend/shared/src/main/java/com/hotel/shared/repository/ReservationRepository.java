package com.hotel.shared.repository;

import com.hotel.shared.model.Client;
import com.hotel.shared.model.Reservation;
import com.hotel.shared.model.Chambre;
import com.hotel.shared.model.Reservation.StatutReservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    
    List<Reservation> findByClient(Client client);
    
    List<Reservation> findByChambre(Chambre chambre);
    
    List<Reservation> findByStatut(StatutReservation statut);
    
    List<Reservation> findByDateDebutBetween(LocalDate debut, LocalDate fin);
    
    List<Reservation> findByDateFinBetween(LocalDate debut, LocalDate fin);
    
    @Query("SELECT r FROM Reservation r WHERE r.dateDebut <= :date AND r.dateFin >= :date AND r.statut != 'ANNULEE'")
    List<Reservation> findReservationsActivesPourDate(@Param("date") LocalDate date);
    
    @Query("SELECT r FROM Reservation r WHERE r.chambre.id = :chambreId AND r.dateDebut <= :dateFin AND r.dateFin >= :dateDebut AND r.statut != 'ANNULEE'")
    List<Reservation> findReservationsConflictuelles(@Param("chambreId") Long chambreId, 
                                                     @Param("dateDebut") LocalDate dateDebut, 
                                                     @Param("dateFin") LocalDate dateFin);
    
    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.client.id = :clientId AND r.statut != 'ANNULEE'")
    long countReservationsActivesByClient(@Param("clientId") Long clientId);
    
    @Query("SELECT r FROM Reservation r WHERE r.client.id = :clientId ORDER BY r.dateCreation DESC")
    List<Reservation> findReservationsByClientOrderByDateCreation(@Param("clientId") Long clientId);
    
    @Query("SELECT r FROM Reservation r WHERE r.statut = :statut AND r.dateDebut >= :dateDebut")
    List<Reservation> findReservationsByStatutAndDateDebut(@Param("statut") StatutReservation statut, 
                                                           @Param("dateDebut") LocalDate dateDebut);
    
    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.statut = :statut")
    long countByStatut(@Param("statut") StatutReservation statut);
    
    @Query("SELECT r FROM Reservation r WHERE r.dateCreation BETWEEN :debut AND :fin")
    List<Reservation> findReservationsByPeriodeCreation(@Param("debut") LocalDate debut, 
                                                         @Param("fin") LocalDate fin);
    
    Page<Reservation> findByClientOrderByDateCreationDesc(Client client, Pageable pageable);
    
    boolean existsByChambreAndDateDebutLessThanEqualAndDateFinGreaterThanEqualAndStatutNot(
            Chambre chambre, LocalDate dateFin, LocalDate dateDebut, StatutReservation statut);
}
