package com.hotel.shared.repository;

import com.hotel.shared.model.Chambre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChambreRepository extends JpaRepository<Chambre, Long> {
    
    Optional<Chambre> findByNumero(String numero);
    
    boolean existsByNumero(String numero);
    
    List<Chambre> findByDisponibleTrue();
    
    List<Chambre> findByDisponibleFalse();
    
    List<Chambre> findByType(String type);
    
    List<Chambre> findByTypeAndDisponibleTrue(String type);
    
    @Query("SELECT c FROM Chambre c WHERE c.prix BETWEEN :minPrix AND :maxPrix")
    List<Chambre> findByPrixBetween(@Param("minPrix") BigDecimal minPrix, @Param("maxPrix") BigDecimal maxPrix);
    
    @Query("SELECT c FROM Chambre c WHERE c.prix <= :maxPrix AND c.disponible = true")
    List<Chambre> findByPrixMaxAndDisponible(@Param("maxPrix") BigDecimal maxPrix);
    
    @Query("SELECT c FROM Chambre c WHERE c.capacite >= :minCapacite AND c.disponible = true")
    List<Chambre> findByCapaciteMinAndDisponible(@Param("minCapacite") int minCapacite);
    
    @Query("SELECT COUNT(c) FROM Chambre c WHERE c.disponible = true")
    long countChambresDisponibles();
    
    @Query("SELECT c.type, COUNT(c) FROM Chambre c GROUP BY c.type")
    List<Object[]> countChambresByType();
    
    @Query("SELECT c FROM Chambre c WHERE c.etage = :etage ORDER BY c.numero")
    List<Chambre> findByEtageOrderByNumero(@Param("etage") Integer etage);
}
