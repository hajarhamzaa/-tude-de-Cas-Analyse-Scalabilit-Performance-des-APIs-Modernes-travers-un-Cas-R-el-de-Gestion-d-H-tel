package com.hotel.shared.repository;

import com.hotel.shared.model.Client;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {
    
    Optional<Client> findByEmail(String email);
    
    boolean existsByEmail(String email);
    
    List<Client> findByNomContainingIgnoreCase(String nom);
    
    List<Client> findByPrenomContainingIgnoreCase(String prenom);
    
    @Query("SELECT c FROM Client c WHERE c.nom LIKE %:nom% AND c.prenom LIKE %:prenom%")
    List<Client> findByNomAndPrenomContaining(@Param("nom") String nom, @Param("prenom") String prenom);
    
    @Query("SELECT COUNT(r) FROM Client c JOIN c.reservations r WHERE c.id = :clientId")
    long countReservationsByClientId(@Param("clientId") Long clientId);
    
    @Query("SELECT c FROM Client c WHERE SIZE(c.reservations) > :minReservations")
    List<Client> findClientsWithMinimumReservations(@Param("minReservations") int minReservations);
    
    Page<Client> findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCase(String nom, String prenom, Pageable pageable);
}
