package com.hotel.rest.controller;

import com.hotel.shared.model.Chambre;
import com.hotel.shared.repository.ChambreRepository;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/chambres")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Gestion des Chambres", description = "API pour la gestion des chambres de l'hôtel")
public class ChambreController {

    private final ChambreRepository chambreRepository;

    @PostMapping
    @Operation(summary = "Créer une chambre", description = "Crée une nouvelle chambre dans le système")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Chambre créée avec succès"),
        @ApiResponse(responseCode = "400", description = "Données invalides"),
        @ApiResponse(responseCode = "409", description = "Numéro de chambre déjà existant")
    })
    @Counted(value = "chambres.created", description = "Nombre de chambres créées")
    @Timed(value = "chambres.create.time", description = "Temps de création d'une chambre")
    @CacheEvict(value = {"chambres", "chambres_disponibles", "chambres_by_type"}, allEntries = true)
    public ResponseEntity<Chambre> creerChambre(@Valid @RequestBody Chambre chambre) {
        log.info("Requête de création de chambre reçue pour: {}", chambre.getNumero());
        
        if (chambreRepository.existsByNumero(chambre.getNumero())) {
            return ResponseEntity.status(409).build();
        }
        
        Chambre chambreCreee = chambreRepository.save(chambre);
        return ResponseEntity.status(201).body(chambreCreee);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une chambre", description = "Récupère les détails d'une chambre par son ID")
    @Counted(value = "chambres.retrieved", description = "Nombre de chambres consultées")
    @Timed(value = "chambres.get.time", description = "Temps de récupération d'une chambre")
    @Cacheable(value = "chambres", key = "#id")
    public ResponseEntity<Chambre> consulterChambre(
            @Parameter(description = "ID de la chambre") @PathVariable Long id) {
        
        return chambreRepository.findById(id)
                .map(chambre -> ResponseEntity.ok().body(chambre))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @Operation(summary = "Lister toutes les chambres", description = "Récupère la liste de toutes les chambres")
    @Counted(value = "chambres.listed", description = "Nombre de listages de chambres")
    @Timed(value = "chambres.list.time", description = "Temps de listage des chambres")
    @Cacheable(value = "chambres_all")
    public ResponseEntity<List<Chambre>> listerChambres() {
        List<Chambre> chambres = chambreRepository.findAll();
        return ResponseEntity.ok(chambres);
    }

    @GetMapping("/disponibles")
    @Operation(summary = "Lister les chambres disponibles", description = "Récupère la liste des chambres actuellement disponibles")
    @Counted(value = "chambres.available.retrieved", description = "Nombre de consultations de chambres disponibles")
    @Timed(value = "chambres.available.time", description = "Temps de récupération des chambres disponibles")
    @Cacheable(value = "chambres_disponibles")
    public ResponseEntity<List<Chambre>> listerChambresDisponibles() {
        List<Chambre> chambres = chambreRepository.findByDisponibleTrue();
        return ResponseEntity.ok(chambres);
    }

    @GetMapping("/type/{type}")
    @Operation(summary = "Lister les chambres par type", description = "Récupère les chambres d'un type spécifique")
    @Counted(value = "chambres.by_type.retrieved", description = "Nombre de consultations de chambres par type")
    @Timed(value = "chambres.by_type.time", description = "Temps de récupération des chambres par type")
    @Cacheable(value = "chambres_by_type", key = "#type")
    public ResponseEntity<List<Chambre>> listerChambresParType(
            @Parameter(description = "Type de chambre") @PathVariable String type) {
        
        List<Chambre> chambres = chambreRepository.findByTypeAndDisponibleTrue(type);
        return ResponseEntity.ok(chambres);
    }

    @GetMapping("/prix/{maxPrix}")
    @Operation(summary = "Lister les chambres par prix maximum", description = "Récupère les chambres avec un prix inférieur ou égal au maximum")
    @Counted(value = "chambres.by_price.retrieved", description = "Nombre de consultations de chambres par prix")
    @Timed(value = "chambres.by_price.time", description = "Temps de récupération des chambres par prix")
    @Cacheable(value = "chambres_by_price", key = "#maxPrix")
    public ResponseEntity<List<Chambre>> listerChambresParPrix(
            @Parameter(description = "Prix maximum") @PathVariable BigDecimal maxPrix) {
        
        List<Chambre> chambres = chambreRepository.findByPrixMaxAndDisponible(maxPrix);
        return ResponseEntity.ok(chambres);
    }

    @GetMapping("/capacite/{minCapacite}")
    @Operation(summary = "Lister les chambres par capacité minimale", description = "Récupère les chambres avec une capacité supérieure ou égale au minimum")
    @Counted(value = "chambres.by_capacity.retrieved", description = "Nombre de consultations de chambres par capacité")
    @Timed(value = "chambres.by_capacity.time", description = "Temps de récupération des chambres par capacité")
    @Cacheable(value = "chambres_by_capacity", key = "#minCapacite")
    public ResponseEntity<List<Chambre>> listerChambresParCapacite(
            @Parameter(description = "Capacité minimale") @PathVariable Integer minCapacite) {
        
        List<Chambre> chambres = chambreRepository.findByCapaciteMinAndDisponible(minCapacite);
        return ResponseEntity.ok(chambres);
    }

    @GetMapping("/numero/{numero}")
    @Operation(summary = "Consulter une chambre par numéro", description = "Récupère une chambre par son numéro")
    @Counted(value = "chambres.by_number.retrieved", description = "Nombre de consultations de chambres par numéro")
    @Timed(value = "chambres.by_number.time", description = "Temps de récupération d'une chambre par numéro")
    @Cacheable(value = "chambres_by_number", key = "#numero")
    public ResponseEntity<Chambre> consulterChambreParNumero(
            @Parameter(description = "Numéro de la chambre") @PathVariable String numero) {
        
        return chambreRepository.findByNumero(numero)
                .map(chambre -> ResponseEntity.ok().body(chambre))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/etage/{etage}")
    @Operation(summary = "Lister les chambres par étage", description = "Récupère les chambres d'un étage spécifique")
    @Counted(value = "chambres.by_floor.retrieved", description = "Nombre de consultations de chambres par étage")
    @Timed(value = "chambres.by_floor.time", description = "Temps de récupération des chambres par étage")
    @Cacheable(value = "chambres_by_floor", key = "#etage")
    public ResponseEntity<List<Chambre>> listerChambresParEtage(
            @Parameter(description = "Numéro de l'étage") @PathVariable Integer etage) {
        
        List<Chambre> chambres = chambreRepository.findByEtageOrderByNumero(etage);
        return ResponseEntity.ok(chambres);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une chambre", description = "Met à jour les informations d'une chambre existante")
    @Counted(value = "chambres.updated", description = "Nombre de chambres modifiées")
    @Timed(value = "chambres.update.time", description = "Temps de modification d'une chambre")
    @CacheEvict(value = {"chambres", "chambres_disponibles", "chambres_by_type"}, allEntries = true)
    public ResponseEntity<Chambre> modifierChambre(
            @Parameter(description = "ID de la chambre") @PathVariable Long id,
            @Valid @RequestBody Chambre chambre) {
        
        return chambreRepository.findById(id)
                .map(chambreExistante -> {
                    chambreExistante.setType(chambre.getType());
                    chambreExistante.setPrix(chambre.getPrix());
                    chambreExistante.setDisponible(chambre.getDisponible());
                    chambreExistante.setCapacite(chambre.getCapacite());
                    chambreExistante.setDescription(chambre.getDescription());
                    chambreExistante.setEtage(chambre.getEtage());
                    Chambre chambreModifiee = chambreRepository.save(chambreExistante);
                    return ResponseEntity.ok(chambreModifiee);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/disponibilite")
    @Operation(summary = "Modifier la disponibilité d'une chambre", description = "Met à jour le statut de disponibilité d'une chambre")
    @Counted(value = "chambres.availability.updated", description = "Nombre de mises à jour de disponibilité")
    @Timed(value = "chambres.availability.time", description = "Temps de mise à jour de disponibilité")
    @CacheEvict(value = {"chambres_disponibles"}, allEntries = true)
    public ResponseEntity<Chambre> modifierDisponibilite(
            @Parameter(description = "ID de la chambre") @PathVariable Long id,
            @Parameter(description = "Statut de disponibilité") @RequestParam boolean disponible) {
        
        return chambreRepository.findById(id)
                .map(chambre -> {
                    chambre.setDisponible(disponible);
                    Chambre chambreModifiee = chambreRepository.save(chambre);
                    return ResponseEntity.ok(chambreModifiee);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une chambre", description = "Supprime une chambre du système")
    @Counted(value = "chambres.deleted", description = "Nombre de chambres supprimées")
    @Timed(value = "chambres.delete.time", description = "Temps de suppression d'une chambre")
    @CacheEvict(value = {"chambres", "chambres_disponibles", "chambres_by_type"}, allEntries = true)
    public ResponseEntity<Void> supprimerChambre(@PathVariable Long id) {
        if (chambreRepository.existsById(id)) {
            chambreRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/statistics")
    @Operation(summary = "Statistiques des chambres", description = "Récupère des statistiques sur les chambres")
    @Counted(value = "chambres.statistics.retrieved", description = "Nombre de consultations de statistiques")
    @Timed(value = "chambres.statistics.time", description = "Temps de récupération des statistiques")
    @Cacheable(value = "chambres_statistics")
    public ResponseEntity<String> getStatistics() {
        long totalChambres = chambreRepository.count();
        long chambresDisponibles = chambreRepository.countChambresDisponibles();
        
        String stats = String.format("Total chambres: %d, Disponibles: %d, Taux disponibilité: %.2f%%",
                totalChambres, chambresDisponibles, 
                totalChambres > 0 ? (double) chambresDisponibles / totalChambres * 100 : 0);
        
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/health")
    @Operation(summary = "Vérifier la santé du service", description = "Endpoint de santé pour le monitoring")
    @Counted(value = "chambres.health.checks", description = "Nombre de vérifications de santé")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Service des chambres REST - OK");
    }
}
