package com.hotel.rest.controller;

import com.hotel.shared.model.Reservation;
import com.hotel.shared.service.ReservationService;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/reservations")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Gestion des Réservations", description = "API pour la gestion des réservations d'hôtel")
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    @Operation(summary = "Créer une réservation", description = "Crée une nouvelle réservation dans le système")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Réservation créée avec succès",
                content = @Content(schema = @Schema(implementation = Reservation.class))),
        @ApiResponse(responseCode = "400", description = "Données invalides"),
        @ApiResponse(responseCode = "409", description = "Conflit de dates ou chambre non disponible")
    })
    @Counted(value = "reservations.created", description = "Nombre de réservations créées")
    @Timed(value = "reservations.create.time", description = "Temps de création d'une réservation")
    @CacheEvict(value = {"reservations", "reservations_by_client", "reservations_by_chambre"}, allEntries = true)
    public ResponseEntity<Reservation> creerReservation(
            @Valid @RequestBody Reservation reservation) {
        
        log.info("Requête de création de réservation reçue");
        Reservation reservationCreee = reservationService.creerReservation(reservation);
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationCreee);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation", description = "Récupère les détails d'une réservation par son ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Réservation trouvée",
                content = @Content(schema = @Schema(implementation = Reservation.class))),
        @ApiResponse(responseCode = "404", description = "Réservation non trouvée")
    })
    @Counted(value = "reservations.retrieved", description = "Nombre de réservations consultées")
    @Timed(value = "reservations.get.time", description = "Temps de récupération d'une réservation")
    @Cacheable(value = "reservations", key = "#id")
    public ResponseEntity<Reservation> consulterReservation(
            @Parameter(description = "ID de la réservation") @PathVariable Long id) {
        
        return reservationService.trouverParId(id)
                .map(reservation -> ResponseEntity.ok().body(reservation))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/client/{clientId}")
    @Operation(summary = "Lister les réservations d'un client", description = "Récupère toutes les réservations d'un client spécifique")
    @Counted(value = "reservations.by_client.retrieved", description = "Nombre de consultations de réservations par client")
    @Timed(value = "reservations.by_client.time", description = "Temps de récupération des réservations par client")
    @Cacheable(value = "reservations_by_client", key = "#clientId")
    public ResponseEntity<List<Reservation>> listerReservationsClient(
            @Parameter(description = "ID du client") @PathVariable Long clientId) {
        
        List<Reservation> reservations = reservationService.trouverParClient(clientId);
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/chambre/{chambreId}")
    @Operation(summary = "Lister les réservations d'une chambre", description = "Récupère toutes les réservations d'une chambre spécifique")
    @Counted(value = "reservations.by_chamber.retrieved", description = "Nombre de consultations de réservations par chambre")
    @Timed(value = "reservations.by_chamber.time", description = "Temps de récupération des réservations par chambre")
    @Cacheable(value = "reservations_by_chambre", key = "#chambreId")
    public ResponseEntity<List<Reservation>> listerReservationsChambre(
            @Parameter(description = "ID de la chambre") @PathVariable Long chambreId) {
        
        List<Reservation> reservations = reservationService.trouverParChambre(chambreId);
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/actives/{date}")
    @Operation(summary = "Lister les réservations actives pour une date", description = "Récupère toutes les réservations actives pour une date donnée")
    @Counted(value = "reservations.actives.retrieved", description = "Nombre de consultations de réservations actives")
    @Timed(value = "reservations.actives.time", description = "Temps de récupération des réservations actives")
    @Cacheable(value = "reservations_actives", key = "#date")
    public ResponseEntity<List<Reservation>> listerReservationsActives(
            @Parameter(description = "Date au format YYYY-MM-DD") @PathVariable String date) {
        
        LocalDate dateLocal = LocalDate.parse(date);
        List<Reservation> reservations = reservationService.trouverReservationsActivesPourDate(dateLocal);
        return ResponseEntity.ok(reservations);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une réservation", description = "Met à jour les informations d'une réservation existante")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Réservation modifiée avec succès"),
        @ApiResponse(responseCode = "400", description = "Données invalides"),
        @ApiResponse(responseCode = "404", description = "Réservation non trouvée"),
        @ApiResponse(responseCode = "409", description = "Conflit de dates")
    })
    @Counted(value = "reservations.updated", description = "Nombre de réservations modifiées")
    @Timed(value = "reservations.update.time", description = "Temps de modification d'une réservation")
    @CacheEvict(value = {"reservations", "reservations_by_client", "reservations_by_chambre"}, allEntries = true)
    public ResponseEntity<Reservation> modifierReservation(
            @Parameter(description = "ID de la réservation") @PathVariable Long id,
            @Valid @RequestBody Reservation reservation) {
        
        try {
            Reservation reservationModifiee = reservationService.modifierReservation(id, reservation);
            return ResponseEntity.ok(reservationModifiee);
        } catch (RuntimeException e) {
            log.error("Erreur lors de la modification de la réservation {}: {}", id, e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une réservation", description = "Annule une réservation existante")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Réservation supprimée avec succès"),
        @ApiResponse(responseCode = "404", description = "Réservation non trouvée")
    })
    @Counted(value = "reservations.deleted", description = "Nombre de réservations supprimées")
    @Timed(value = "reservations.delete.time", description = "Temps de suppression d'une réservation")
    @CacheEvict(value = {"reservations", "reservations_by_client", "reservations_by_chambre"}, allEntries = true)
    public ResponseEntity<Void> supprimerReservation(
            @Parameter(description = "ID de la réservation") @PathVariable Long id) {
        
        try {
            reservationService.supprimerReservation(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            log.error("Erreur lors de la suppression de la réservation {}: {}", id, e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/periode")
    @Operation(summary = "Lister les réservations par période", description = "Récupère les réservations dans une période donnée")
    @Counted(value = "reservations.by_period.retrieved", description = "Nombre de consultations de réservations par période")
    @Timed(value = "reservations.by_period.time", description = "Temps de récupération des réservations par période")
    @Cacheable(value = "reservations_by_period", key = "#debut + '-' + #fin")
    public ResponseEntity<List<Reservation>> listerReservationsParPeriode(
            @Parameter(description = "Date de début") @RequestParam String debut,
            @Parameter(description = "Date de fin") @RequestParam String fin) {
        
        LocalDate dateDebut = LocalDate.parse(debut);
        LocalDate dateFin = LocalDate.parse(fin);
        List<Reservation> reservations = reservationService.trouverParPeriode(dateDebut, dateFin);
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/health")
    @Operation(summary = "Vérifier la santé du service", description = "Endpoint de santé pour le monitoring")
    @Counted(value = "reservations.health.checks", description = "Nombre de vérifications de santé")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Service de réservations REST - OK");
    }
}
