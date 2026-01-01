package com.hotel.soap.endpoint;

import com.hotel.soap.generated.*;
import com.hotel.shared.model.*;
import com.hotel.shared.repository.ClientRepository;
import com.hotel.shared.repository.ChambreRepository;
import com.hotel.shared.service.ReservationService;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import java.util.GregorianCalendar;

@Endpoint
@RequiredArgsConstructor
@Slf4j
public class HotelEndpoint {

    private static final String NAMESPACE_URI = "http://hotel.com/soap";

    private final ClientRepository clientRepository;
    private final ChambreRepository chambreRepository;
    private final ReservationService reservationService;

    // Opérations sur les Clients
    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "CreerClientRequest")
    @ResponsePayload
    @Counted(value = "soap.clients.created", description = "Nombre de clients créés via SOAP")
    @Timed(value = "soap.clients.create.time", description = "Temps de création d'un client via SOAP")
    @CacheEvict(value = {"soap_clients", "soap_clients_search"}, allEntries = true)
    public CreerClientResponse creerClient(@RequestPayload CreerClientRequest request) {
        log.info("Requête SOAP de création de client reçue");
        
        ClientType clientType = request.getClient();
        Client client = convertToClient(clientType);
        
        try {
            if (clientRepository.existsByEmail(client.getEmail())) {
                return createErrorResponse(new CreerClientResponse(), 409, "Email déjà existant");
            }
            
            Client clientCree = clientRepository.save(client);
            ClientType clientResponseType = convertToClientType(clientCree);
            
            CreerClientResponse response = new CreerClientResponse();
            ClientResponseType clientResponse = new ClientResponseType();
            clientResponse.setClient(clientResponseType);
            clientResponse.setResponse(createSuccessResponse());
            response.setClientResponse(clientResponse);
            
            return response;
        } catch (Exception e) {
            log.error("Erreur lors de la création du client: {}", e.getMessage());
            return createErrorResponse(new CreerClientResponse(), 500, "Erreur lors de la création du client");
        }
    }

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "ConsulterClientRequest")
    @ResponsePayload
    @Counted(value = "soap.clients.retrieved", description = "Nombre de clients consultés via SOAP")
    @Timed(value = "soap.clients.get.time", description = "Temps de récupération d'un client via SOAP")
    @Cacheable(value = "soap_clients", key = "#request.id")
    public ConsulterClientResponse consulterClient(@RequestPayload ConsulterClientRequest request) {
        Long id = request.getId();
        
        return clientRepository.findById(id)
                .map(client -> {
                    ClientType clientType = convertToClientType(client);
                    ConsulterClientResponse response = new ConsulterClientResponse();
                    ClientResponseType clientResponse = new ClientResponseType();
                    clientResponse.setClient(clientType);
                    clientResponse.setResponse(createSuccessResponse());
                    response.setClientResponse(clientResponse);
                    return response;
                })
                .orElse(createErrorResponse(new ConsulterClientResponse(), 404, "Client non trouvé"));
    }

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "ListerClientsRequest")
    @ResponsePayload
    @Counted(value = "soap.clients.listed", description = "Nombre de listages de clients via SOAP")
    @Timed(value = "soap.clients.list.time", description = "Temps de listage des clients via SOAP")
    @Cacheable(value = "soap_clients_all")
    public ListerClientsResponse listerClients(@RequestPayload ListerClientsRequest request) {
        List<Client> clients = clientRepository.findAll();
        
        List<ClientType> clientTypes = clients.stream()
                .map(this::convertToClientType)
                .collect(Collectors.toList());
        
        ListerClientsResponse response = new ListerClientsResponse();
        ClientsResponseType clientsResponse = new ClientsResponseType();
        clientsResponse.getClients().addAll(clientTypes);
        clientsResponse.setResponse(createSuccessResponse());
        response.setClientsResponse(clientsResponse);
        
        return response;
    }

    // Opérations sur les Chambres
    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "CreerChambreRequest")
    @ResponsePayload
    @Counted(value = "soap.chambres.created", description = "Nombre de chambres créées via SOAP")
    @Timed(value = "soap.chambres.create.time", description = "Temps de création d'une chambre via SOAP")
    @CacheEvict(value = {"soap_chambres", "soap_chambres_disponibles"}, allEntries = true)
    public CreerChambreResponse creerChambre(@RequestPayload CreerChambreRequest request) {
        log.info("Requête SOAP de création de chambre reçue");
        
        ChambreType chambreType = request.getChambre();
        Chambre chambre = convertToChambre(chambreType);
        
        try {
            if (chambreRepository.existsByNumero(chambre.getNumero())) {
                return createErrorResponse(new CreerChambreResponse(), 409, "Numéro de chambre déjà existant");
            }
            
            Chambre chambreCreee = chambreRepository.save(chambre);
            ChambreType chambreResponseType = convertToChambreType(chambreCreee);
            
            CreerChambreResponse response = new CreerChambreResponse();
            ChambreResponseType chambreResponse = new ChambreResponseType();
            chambreResponse.setChambre(chambreResponseType);
            chambreResponse.setResponse(createSuccessResponse());
            response.setChambreResponse(chambreResponse);
            
            return response;
        } catch (Exception e) {
            log.error("Erreur lors de la création de la chambre: {}", e.getMessage());
            return createErrorResponse(new CreerChambreResponse(), 500, "Erreur lors de la création de la chambre");
        }
    }

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "ConsulterChambreRequest")
    @ResponsePayload
    @Counted(value = "soap.chambres.retrieved", description = "Nombre de chambres consultées via SOAP")
    @Timed(value = "soap.chambres.get.time", description = "Temps de récupération d'une chambre via SOAP")
    @Cacheable(value = "soap_chambres", key = "#request.id")
    public ConsulterChambreResponse consulterChambre(@RequestPayload ConsulterChambreRequest request) {
        Long id = request.getId();
        
        return chambreRepository.findById(id)
                .map(chambre -> {
                    ChambreType chambreType = convertToChambreType(chambre);
                    ConsulterChambreResponse response = new ConsulterChambreResponse();
                    ChambreResponseType chambreResponse = new ChambreResponseType();
                    chambreResponse.setChambre(chambreType);
                    chambreResponse.setResponse(createSuccessResponse());
                    response.setChambreResponse(chambreResponse);
                    return response;
                })
                .orElse(createErrorResponse(new ConsulterChambreResponse(), 404, "Chambre non trouvée"));
    }

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "ListerChambresDisponiblesRequest")
    @ResponsePayload
    @Counted(value = "soap.chambres.available.retrieved", description = "Nombre de consultations de chambres disponibles via SOAP")
    @Timed(value = "soap.chambres.available.time", description = "Temps de récupération des chambres disponibles via SOAP")
    @Cacheable(value = "soap_chambres_disponibles")
    public ListerChambresDisponiblesResponse listerChambresDisponibles(@RequestPayload ListerChambresDisponiblesRequest request) {
        List<Chambre> chambres = chambreRepository.findByDisponibleTrue();
        
        List<ChambreType> chambreTypes = chambres.stream()
                .map(this::convertToChambreType)
                .collect(Collectors.toList());
        
        ListerChambresDisponiblesResponse response = new ListerChambresDisponiblesResponse();
        ChambresResponseType chambresResponse = new ChambresResponseType();
        chambresResponse.getChambres().addAll(chambreTypes);
        chambresResponse.setResponse(createSuccessResponse());
        response.setChambresResponse(chambresResponse);
        
        return response;
    }

    // Opérations sur les Réservations
    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "CreerReservationRequest")
    @ResponsePayload
    @Counted(value = "soap.reservations.created", description = "Nombre de réservations créées via SOAP")
    @Timed(value = "soap.reservations.create.time", description = "Temps de création d'une réservation via SOAP")
    @CacheEvict(value = {"soap_reservations", "soap_reservations_by_client"}, allEntries = true)
    public CreerReservationResponse creerReservation(@RequestPayload CreerReservationRequest request) {
        log.info("Requête SOAP de création de réservation reçue");
        
        ReservationType reservationType = request.getReservation();
        Reservation reservation = convertToReservation(reservationType);
        
        try {
            Reservation reservationCreee = reservationService.creerReservation(reservation);
            ReservationType reservationResponseType = convertToReservationType(reservationCreee);
            
            CreerReservationResponse response = new CreerReservationResponse();
            ReservationResponseType reservationResponse = new ReservationResponseType();
            reservationResponse.setReservation(reservationResponseType);
            reservationResponse.setResponse(createSuccessResponse());
            response.setReservationResponse(reservationResponse);
            
            return response;
        } catch (Exception e) {
            log.error("Erreur lors de la création de la réservation: {}", e.getMessage());
            return createErrorResponse(new CreerReservationResponse(), 500, "Erreur lors de la création de la réservation: " + e.getMessage());
        }
    }

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "ConsulterReservationRequest")
    @ResponsePayload
    @Counted(value = "soap.reservations.retrieved", description = "Nombre de réservations consultées via SOAP")
    @Timed(value = "soap.reservations.get.time", description = "Temps de récupération d'une réservation via SOAP")
    @Cacheable(value = "soap_reservations", key = "#request.id")
    public ConsulterReservationResponse consulterReservation(@RequestPayload ConsulterReservationRequest request) {
        Long id = request.getId();
        
        return reservationService.trouverParId(id)
                .map(reservation -> {
                    ReservationType reservationType = convertToReservationType(reservation);
                    ConsulterReservationResponse response = new ConsulterReservationResponse();
                    ReservationResponseType reservationResponse = new ReservationResponseType();
                    reservationResponse.setReservation(reservationType);
                    reservationResponse.setResponse(createSuccessResponse());
                    response.setReservationResponse(reservationResponse);
                    return response;
                })
                .orElse(createErrorResponse(new ConsulterReservationResponse(), 404, "Réservation non trouvée"));
    }

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "ModifierReservationRequest")
    @ResponsePayload
    @Counted(value = "soap.reservations.updated", description = "Nombre de réservations modifiées via SOAP")
    @Timed(value = "soap.reservations.update.time", description = "Temps de modification d'une réservation via SOAP")
    @CacheEvict(value = {"soap_reservations", "soap_reservations_by_client"}, allEntries = true)
    public ModifierReservationResponse modifierReservation(@RequestPayload ModifierReservationRequest request) {
        Long id = request.getId();
        ReservationType reservationType = request.getReservation();
        Reservation reservation = convertToReservation(reservationType);
        
        try {
            Reservation reservationModifiee = reservationService.modifierReservation(id, reservation);
            ReservationType reservationResponseType = convertToReservationType(reservationModifiee);
            
            ModifierReservationResponse response = new ModifierReservationResponse();
            ReservationResponseType reservationResponse = new ReservationResponseType();
            reservationResponse.setReservation(reservationResponseType);
            reservationResponse.setResponse(createSuccessResponse());
            response.setReservationResponse(reservationResponse);
            
            return response;
        } catch (Exception e) {
            log.error("Erreur lors de la modification de la réservation: {}", e.getMessage());
            return createErrorResponse(new ModifierReservationResponse(), 400, "Erreur lors de la modification de la réservation: " + e.getMessage());
        }
    }

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "SupprimerReservationRequest")
    @ResponsePayload
    @Counted(value = "soap.reservations.deleted", description = "Nombre de réservations supprimées via SOAP")
    @Timed(value = "soap.reservations.delete.time", description = "Temps de suppression d'une réservation via SOAP")
    @CacheEvict(value = {"soap_reservations", "soap_reservations_by_client"}, allEntries = true)
    public SupprimerReservationResponse supprimerReservation(@RequestPayload SupprimerReservationRequest request) {
        Long id = request.getId();
        
        try {
            reservationService.supprimerReservation(id);
            SupprimerReservationResponse response = new SupprimerReservationResponse();
            response.setResponse(createSuccessResponse());
            return response;
        } catch (Exception e) {
            log.error("Erreur lors de la suppression de la réservation: {}", e.getMessage());
            return createErrorResponse(new SupprimerReservationResponse(), 404, "Erreur lors de la suppression de la réservation: " + e.getMessage());
        }
    }

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "ListerReservationsClientRequest")
    @ResponsePayload
    @Counted(value = "soap.reservations.by_client.retrieved", description = "Nombre de consultations de réservations par client via SOAP")
    @Timed(value = "soap.reservations.by_client.time", description = "Temps de récupération des réservations par client via SOAP")
    @Cacheable(value = "soap_reservations_by_client", key = "#request.clientId")
    public ListerReservationsClientResponse listerReservationsClient(@RequestPayload ListerReservationsClientRequest request) {
        Long clientId = request.getClientId();
        
        try {
            List<Reservation> reservations = reservationService.trouverParClient(clientId);
            List<ReservationType> reservationTypes = reservations.stream()
                    .map(this::convertToReservationType)
                    .collect(Collectors.toList());
            
            ListerReservationsClientResponse response = new ListerReservationsClientResponse();
            ReservationsResponseType reservationsResponse = new ReservationsResponseType();
            reservationsResponse.getReservations().addAll(reservationTypes);
            reservationsResponse.setResponse(createSuccessResponse());
            response.setReservationsResponse(reservationsResponse);
            
            return response;
        } catch (Exception e) {
            log.error("Erreur lors de la récupération des réservations du client: {}", e.getMessage());
            return createErrorResponse(new ListerReservationsClientResponse(), 500, "Erreur lors de la récupération des réservations");
        }
    }

    // Méthodes utilitaires de conversion
    private Client convertToClient(ClientType clientType) {
        return Client.builder()
                .id(clientType.getId())
                .nom(clientType.getNom())
                .prenom(clientType.getPrenom())
                .email(clientType.getEmail())
                .telephone(clientType.getTelephone())
                .build();
    }

    private ClientType convertToClientType(Client client) {
        ClientType clientType = new ClientType();
        clientType.setId(client.getId());
        clientType.setNom(client.getNom());
        clientType.setPrenom(client.getPrenom());
        clientType.setEmail(client.getEmail());
        clientType.setTelephone(client.getTelephone());
        if (client.getDateCreation() != null) {
            clientType.setDateCreation(convertToLocalDateTime(client.getDateCreation()));
        }
        if (client.getDateModification() != null) {
            clientType.setDateModification(convertToLocalDateTime(client.getDateModification()));
        }
        return clientType;
    }

    private Chambre convertToChambre(ChambreType chambreType) {
        return Chambre.builder()
                .id(chambreType.getId())
                .type(chambreType.getType())
                .prix(chambreType.getPrix())
                .disponible(chambreType.isDisponible())
                .capacite(chambreType.getCapacite())
                .description(chambreType.getDescription())
                .numero(chambreType.getNumero())
                .etage(chambreType.getEtage())
                .build();
    }

    private ChambreType convertToChambreType(Chambre chambre) {
        ChambreType chambreType = new ChambreType();
        chambreType.setId(chambre.getId());
        chambreType.setType(chambre.getType());
        chambreType.setPrix(chambre.getPrix());
        chambreType.setDisponible(chambre.isDisponible());
        chambreType.setCapacite(chambre.getCapacite());
        chambreType.setDescription(chambre.getDescription());
        chambreType.setNumero(chambre.getNumero());
        chambreType.setEtage(chambre.getEtage());
        if (chambre.getDateCreation() != null) {
            chambreType.setDateCreation(convertToLocalDateTime(chambre.getDateCreation()));
        }
        if (chambre.getDateModification() != null) {
            chambreType.setDateModification(convertToLocalDateTime(chambre.getDateModification()));
        }
        return chambreType;
    }

    private Reservation convertToReservation(ReservationType reservationType) {
        Client client = convertToClient(reservationType.getClient());
        Chambre chambre = convertToChambre(reservationType.getChambre());
        
        return Reservation.builder()
                .id(reservationType.getId())
                .client(client)
                .chambre(chambre)
                .dateDebut(reservationType.getDateDebut().toGregorianCalendar().toZonedDateTime().toLocalDate())
                .dateFin(reservationType.getDateFin().toGregorianCalendar().toZonedDateTime().toLocalDate())
                .preferences(reservationType.getPreferences())
                .statut(Reservation.StatutReservation.valueOf(reservationType.getStatut()))
                .prixTotal(reservationType.getPrixTotal())
                .nombrePersonnes(reservationType.getNombrePersonnes())
                .build();
    }

    private ReservationType convertToReservationType(Reservation reservation) {
        ReservationType reservationType = new ReservationType();
        reservationType.setId(reservation.getId());
        reservationType.setClient(convertToClientType(reservation.getClient()));
        reservationType.setChambre(convertToChambreType(reservation.getChambre()));
        
        if (reservation.getDateDebut() != null) {
            reservationType.setDateDebut(convertToXMLGregorianCalendar(reservation.getDateDebut()));
        }
        if (reservation.getDateFin() != null) {
            reservationType.setDateFin(convertToXMLGregorianCalendar(reservation.getDateFin()));
        }
        
        reservationType.setPreferences(reservation.getPreferences());
        reservationType.setStatut(reservation.getStatut().name());
        reservationType.setPrixTotal(reservation.getPrixTotal());
        reservationType.setNombrePersonnes(reservation.getNombrePersonnes());
        
        if (reservation.getDateCreation() != null) {
            reservationType.setDateCreation(convertToLocalDateTime(reservation.getDateCreation()));
        }
        if (reservation.getDateModification() != null) {
            reservationType.setDateModification(convertToLocalDateTime(reservation.getDateModification()));
        }
        if (reservation.getDateAnnulation() != null) {
            reservationType.setDateAnnulation(convertToLocalDateTime(reservation.getDateAnnulation()));
        }
        
        return reservationType;
    }

    private ResponseType createSuccessResponse() {
        ResponseType response = new ResponseType();
        response.setCode(200);
        response.setMessage("Opération réussie");
        response.setTimestamp(convertToLocalDateTime(LocalDateTime.now()));
        return response;
    }

    private <T> T createErrorResponse(T response, int code, String message) {
        try {
            if (response instanceof CreerClientResponse) {
                CreerClientResponse r = (CreerClientResponse) response;
                ClientResponseType clientResponse = new ClientResponseType();
                clientResponse.setResponse(createErrorResponse(code, message));
                r.setClientResponse(clientResponse);
            } else if (response instanceof ConsulterClientResponse) {
                ConsulterClientResponse r = (ConsulterClientResponse) response;
                ClientResponseType clientResponse = new ClientResponseType();
                clientResponse.setResponse(createErrorResponse(code, message));
                r.setClientResponse(clientResponse);
            }
            // Ajouter d'autres types de réponses...
        } catch (Exception e) {
            log.error("Erreur lors de la création de la réponse d'erreur: {}", e.getMessage());
        }
        return response;
    }

    private ResponseType createErrorResponse(int code, String message) {
        ResponseType response = new ResponseType();
        response.setCode(code);
        response.setMessage(message);
        response.setTimestamp(convertToLocalDateTime(LocalDateTime.now()));
        return response;
    }

    private LocalDateTime convertToLocalDateTime(java.util.Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    private XMLGregorianCalendar convertToXMLGregorianCalendar(LocalDate date) {
        try {
            GregorianCalendar gregorianCalendar = GregorianCalendar.from(date.atStartOfDay(ZoneId.systemDefault()));
            return DatatypeFactory.newInstance().newXMLGregorianCalendar(gregorianCalendar);
        } catch (DatatypeConfigurationException e) {
            throw new RuntimeException("Erreur de conversion de date", e);
        }
    }
}
