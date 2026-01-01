package com.hotel.shared.service;

import com.hotel.shared.model.Client;
import com.hotel.shared.model.Chambre;
import com.hotel.shared.model.Reservation;
import com.hotel.shared.model.Reservation.StatutReservation;
import com.hotel.shared.repository.ClientRepository;
import com.hotel.shared.repository.ChambreRepository;
import com.hotel.shared.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ReservationService {
    
    private final ReservationRepository reservationRepository;
    private final ClientRepository clientRepository;
    private final ChambreRepository chambreRepository;
    
    public Reservation creerReservation(Reservation reservation) {
        log.info("Création d'une réservation pour le client {} dans la chambre {}", 
                reservation.getClient().getId(), reservation.getChambre().getId());
        
        // Vérifier que le client existe
        Client client = clientRepository.findById(reservation.getClient().getId())
                .orElseThrow(() -> new RuntimeException("Client non trouvé"));
        
        // Vérifier que la chambre existe et est disponible
        Chambre chambre = chambreRepository.findById(reservation.getChambre().getId())
                .orElseThrow(() -> new RuntimeException("Chambre non trouvée"));
        
        if (!chambre.isDisponible()) {
            throw new RuntimeException("La chambre n'est pas disponible");
        }
        
        // Vérifier qu'il n'y a pas de conflit de dates
        List<Reservation> reservationsConflictuelles = reservationRepository
                .findReservationsConflictuelles(chambre.getId(), 
                        reservation.getDateDebut(), reservation.getDateFin());
        
        if (!reservationsConflictuelles.isEmpty()) {
            throw new RuntimeException("La chambre est déjà réservée pour cette période");
        }
        
        // Valider les dates
        if (reservation.getDateDebut().isAfter(reservation.getDateFin())) {
            throw new RuntimeException("La date de début doit être antérieure à la date de fin");
        }
        
        if (reservation.getDateDebut().isBefore(LocalDate.now())) {
            throw new RuntimeException("La date de début doit être dans le futur");
        }
        
        reservation.setClient(client);
        reservation.setChambre(chambre);
        reservation.setStatut(StatutReservation.CONFIRMEE);
        
        Reservation reservationSauvegardee = reservationRepository.save(reservation);
        log.info("Réservation créée avec succès: {}", reservationSauvegardee.getId());
        
        return reservationSauvegardee;
    }
    
    @Transactional(readOnly = true)
    public Optional<Reservation> trouverParId(Long id) {
        return reservationRepository.findById(id);
    }
    
    @Transactional(readOnly = true)
    public List<Reservation> trouverParClient(Long clientId) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new RuntimeException("Client non trouvé"));
        return reservationRepository.findByClient(client);
    }
    
    @Transactional(readOnly = true)
    public List<Reservation> trouverParChambre(Long chambreId) {
        Chambre chambre = chambreRepository.findById(chambreId)
                .orElseThrow(() -> new RuntimeException("Chambre non trouvée"));
        return reservationRepository.findByChambre(chambre);
    }
    
    public Reservation modifierReservation(Long id, Reservation reservationModifiee) {
        log.info("Modification de la réservation {}", id);
        
        Reservation reservationExistante = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Réservation non trouvée"));
        
        // Vérifier que la réservation n'est pas annulée
        if (reservationExistante.estAnnulee()) {
            throw new RuntimeException("Impossible de modifier une réservation annulée");
        }
        
        // Si changement de chambre, vérifier la disponibilité
        if (!reservationExistante.getChambre().getId().equals(reservationModifiee.getChambre().getId())) {
            Chambre nouvelleChambre = chambreRepository.findById(reservationModifiee.getChambre().getId())
                    .orElseThrow(() -> new RuntimeException("Nouvelle chambre non trouvée"));
            
            if (!nouvelleChambre.isDisponible()) {
                throw new RuntimeException("La nouvelle chambre n'est pas disponible");
            }
            
            // Vérifier les conflits de dates pour la nouvelle chambre
            List<Reservation> reservationsConflictuelles = reservationRepository
                    .findReservationsConflictuelles(nouvelleChambre.getId(), 
                            reservationModifiee.getDateDebut(), reservationModifiee.getDateFin());
            
            if (!reservationsConflictuelles.isEmpty()) {
                throw new RuntimeException("La nouvelle chambre est déjà réservée pour cette période");
            }
            
            reservationExistante.setChambre(nouvelleChambre);
        }
        
        // Mettre à jour les autres champs
        if (reservationModifiee.getDateDebut() != null) {
            reservationExistante.setDateDebut(reservationModifiee.getDateDebut());
        }
        if (reservationModifiee.getDateFin() != null) {
            reservationExistante.setDateFin(reservationModifiee.getDateFin());
        }
        if (reservationModifiee.getPreferences() != null) {
            reservationExistante.setPreferences(reservationModifiee.getPreferences());
        }
        if (reservationModifiee.getNombrePersonnes() != null) {
            reservationExistante.setNombrePersonnes(reservationModifiee.getNombrePersonnes());
        }
        
        return reservationRepository.save(reservationExistante);
    }
    
    public void supprimerReservation(Long id) {
        log.info("Suppression de la réservation {}", id);
        
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Réservation non trouvée"));
        
        reservation.annuler();
        reservationRepository.save(reservation);
        
        log.info("Réservation {} annulée avec succès", id);
    }
    
    @Transactional(readOnly = true)
    public List<Reservation> trouverReservationsActivesPourDate(LocalDate date) {
        return reservationRepository.findReservationsActivesPourDate(date);
    }
    
    @Transactional(readOnly = true)
    public List<Reservation> trouverParStatut(StatutReservation statut) {
        return reservationRepository.findByStatut(statut);
    }
    
    @Transactional(readOnly = true)
    public List<Reservation> trouverParPeriode(LocalDate debut, LocalDate fin) {
        return reservationRepository.findByDateDebutBetween(debut, fin);
    }
}
