package com.hotel.rest.controller;

import com.hotel.shared.model.Client;
import com.hotel.shared.repository.ClientRepository;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/clients")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Gestion des Clients", description = "API pour la gestion des clients de l'hôtel")
public class ClientController {

    private final ClientRepository clientRepository;

    @PostMapping
    @Operation(summary = "Créer un client", description = "Crée un nouveau client dans le système")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Client créé avec succès"),
        @ApiResponse(responseCode = "400", description = "Données invalides"),
        @ApiResponse(responseCode = "409", description = "Email déjà existant")
    })
    @Counted(value = "clients.created", description = "Nombre de clients créés")
    @Timed(value = "clients.create.time", description = "Temps de création d'un client")
    @CacheEvict(value = {"clients", "clients_search"}, allEntries = true)
    public ResponseEntity<Client> creerClient(@Valid @RequestBody Client client) {
        log.info("Requête de création de client reçue pour: {}", client.getEmail());
        
        if (clientRepository.existsByEmail(client.getEmail())) {
            return ResponseEntity.status(409).build();
        }
        
        Client clientCree = clientRepository.save(client);
        return ResponseEntity.status(201).body(clientCree);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un client", description = "Récupère les détails d'un client par son ID")
    @Counted(value = "clients.retrieved", description = "Nombre de clients consultés")
    @Timed(value = "clients.get.time", description = "Temps de récupération d'un client")
    @Cacheable(value = "clients", key = "#id")
    public ResponseEntity<Client> consulterClient(
            @Parameter(description = "ID du client") @PathVariable Long id) {
        
        return clientRepository.findById(id)
                .map(client -> ResponseEntity.ok().body(client))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @Operation(summary = "Lister tous les clients", description = "Récupère la liste de tous les clients avec pagination")
    @Counted(value = "clients.listed", description = "Nombre de listages de clients")
    @Timed(value = "clients.list.time", description = "Temps de listage des clients")
    @Cacheable(value = "clients_page", key = "#page + '-' + #size + '-' + #sort")
    public ResponseEntity<Page<Client>> listerClients(
            @Parameter(description = "Numéro de page") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Taille de la page") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Tri") @RequestParam(defaultValue = "nom") String sort) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(sort));
        Page<Client> clients = clientRepository.findAll(pageable);
        return ResponseEntity.ok(clients);
    }

    @GetMapping("/search")
    @Operation(summary = "Rechercher des clients", description = "Recherche des clients par nom ou prénom")
    @Counted(value = "clients.searched", description = "Nombre de recherches de clients")
    @Timed(value = "clients.search.time", description = "Temps de recherche de clients")
    @Cacheable(value = "clients_search", key = "#nom + '-' + #prenom")
    public ResponseEntity<List<Client>> rechercherClients(
            @Parameter(description = "Nom à rechercher") @RequestParam(required = false) String nom,
            @Parameter(description = "Prénom à rechercher") @RequestParam(required = false) String prenom) {
        
        List<Client> clients;
        if (nom != null && prenom != null) {
            clients = clientRepository.findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCase(nom, prenom);
        } else if (nom != null) {
            clients = clientRepository.findByNomContainingIgnoreCase(nom);
        } else if (prenom != null) {
            clients = clientRepository.findByPrenomContainingIgnoreCase(prenom);
        } else {
            clients = clientRepository.findAll();
        }
        
        return ResponseEntity.ok(clients);
    }

    @GetMapping("/email/{email}")
    @Operation(summary = "Consulter un client par email", description = "Récupère un client par son adresse email")
    @Counted(value = "clients.by_email.retrieved", description = "Nombre de consultations de clients par email")
    @Timed(value = "clients.by_email.time", description = "Temps de récupération d'un client par email")
    @Cacheable(value = "clients_by_email", key = "#email")
    public ResponseEntity<Client> consulterClientParEmail(
            @Parameter(description = "Email du client") @PathVariable String email) {
        
        return clientRepository.findByEmail(email)
                .map(client -> ResponseEntity.ok().body(client))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un client", description = "Met à jour les informations d'un client existant")
    @Counted(value = "clients.updated", description = "Nombre de clients modifiés")
    @Timed(value = "clients.update.time", description = "Temps de modification d'un client")
    @CacheEvict(value = {"clients", "clients_search", "clients_by_email"}, allEntries = true)
    public ResponseEntity<Client> modifierClient(
            @Parameter(description = "ID du client") @PathVariable Long id,
            @Valid @RequestBody Client client) {
        
        return clientRepository.findById(id)
                .map(clientExistante -> {
                    clientExistante.setNom(client.getNom());
                    clientExistante.setPrenom(client.getPrenom());
                    clientExistante.setEmail(client.getEmail());
                    clientExistante.setTelephone(client.getTelephone());
                    Client clientModifie = clientRepository.save(clientExistante);
                    return ResponseEntity.ok(clientModifie);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un client", description = "Supprime un client du système")
    @Counted(value = "clients.deleted", description = "Nombre de clients supprimés")
    @Timed(value = "clients.delete.time", description = "Temps de suppression d'un client")
    @CacheEvict(value = {"clients", "clients_search", "clients_by_email"}, allEntries = true)
    public ResponseEntity<Void> supprimerClient(@PathVariable Long id) {
        if (clientRepository.existsById(id)) {
            clientRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/health")
    @Operation(summary = "Vérifier la santé du service", description = "Endpoint de santé pour le monitoring")
    @Counted(value = "clients.health.checks", description = "Nombre de vérifications de santé")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Service de clients REST - OK");
    }
}
