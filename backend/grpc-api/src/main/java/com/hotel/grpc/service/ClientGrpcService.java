package com.hotel.grpc.service;

import com.hotel.grpc.generated.*;
import com.hotel.shared.model.Client;
import com.hotel.shared.repository.ClientRepository;
import io.grpc.stub.StreamObserver;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@GrpcService
@Service
@RequiredArgsConstructor
@Slf4j
public class ClientGrpcService extends ClientServiceGrpc.ClientServiceImplBase {

    private final ClientRepository clientRepository;

    @Override
    @Counted(value = "grpc.clients.created", description = "Nombre de clients créés via gRPC")
    @Timed(value = "grpc.clients.create.time", description = "Temps de création d'un client via gRPC")
    @CacheEvict(value = {"grpc_clients", "grpc_clients_search"}, allEntries = true)
    public void creerClient(CreerClientRequest request, StreamObserver<ClientResponse> responseObserver) {
        log.info("Requête gRPC de création de client reçue: {}", request.getEmail());
        
        try {
            if (clientRepository.existsByEmail(request.getEmail())) {
                ResponseStatus responseStatus = ResponseStatus.newBuilder()
                        .setCode(409)
                        .setMessage("Email déjà existant")
                        .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                                .setSeconds(Instant.now().getEpochSecond())
                                .setNanos(Instant.now().getNano())
                                .build())
                        .build();
                
                ClientResponse response = ClientResponse.newBuilder()
                        .setResponseStatus(responseStatus)
                        .build();
                
                responseObserver.onNext(response);
                responseObserver.onCompleted();
                return;
            }

            Client client = Client.builder()
                    .nom(request.getNom())
                    .prenom(request.getPrenom())
                    .email(request.getEmail())
                    .telephone(request.getTelephone())
                    .build();

            Client clientCree = clientRepository.save(client);
            ClientMessage clientMessage = convertToClientMessage(clientCree);

            ResponseStatus responseStatus = ResponseStatus.newBuilder()
                    .setCode(200)
                    .setMessage("Client créé avec succès")
                    .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .setNanos(Instant.now().getNano())
                            .build())
                    .build();

            ClientResponse response = ClientResponse.newBuilder()
                    .setClient(clientMessage)
                    .setResponseStatus(responseStatus)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
            
        } catch (Exception e) {
            log.error("Erreur lors de la création du client: {}", e.getMessage());
            
            ResponseStatus responseStatus = ResponseStatus.newBuilder()
                    .setCode(500)
                    .setMessage("Erreur lors de la création du client")
                    .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .setNanos(Instant.now().getNano())
                            .build())
                    .build();

            ClientResponse response = ClientResponse.newBuilder()
                    .setResponseStatus(responseStatus)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        }
    }

    @Override
    @Counted(value = "grpc.clients.retrieved", description = "Nombre de clients consultés via gRPC")
    @Timed(value = "grpc.clients.get.time", description = "Temps de récupération d'un client via gRPC")
    @Cacheable(value = "grpc_clients", key = "#request.id")
    public void consulterClient(ConsulterClientRequest request, StreamObserver<ClientResponse> responseObserver) {
        Long id = request.getId();
        
        Optional<Client> clientOpt = clientRepository.findById(id);
        
        if (clientOpt.isPresent()) {
            Client client = clientOpt.get();
            ClientMessage clientMessage = convertToClientMessage(client);

            ResponseStatus responseStatus = ResponseStatus.newBuilder()
                    .setCode(200)
                    .setMessage("Client trouvé")
                    .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .setNanos(Instant.now().getNano())
                            .build())
                    .build();

            ClientResponse response = ClientResponse.newBuilder()
                    .setClient(clientMessage)
                    .setResponseStatus(responseStatus)
                    .build();

            responseObserver.onNext(response);
        } else {
            ResponseStatus responseStatus = ResponseStatus.newBuilder()
                    .setCode(404)
                    .setMessage("Client non trouvé")
                    .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .setNanos(Instant.now().getNano())
                            .build())
                    .build();

            ClientResponse response = ClientResponse.newBuilder()
                    .setResponseStatus(responseStatus)
                    .build();

            responseObserver.onNext(response);
        }
        
        responseObserver.onCompleted();
    }

    @Override
    @Counted(value = "grpc.clients.listed", description = "Nombre de listages de clients via gRPC")
    @Timed(value = "grpc.clients.list.time", description = "Temps de listage des clients via gRPC")
    @Cacheable(value = "grpc_clients_all")
    public void listerClients(ListerClientsRequest request, StreamObserver<ListerClientsResponse> responseObserver) {
        int page = request.getPage();
        int size = request.getSize();
        
        Pageable pageable = PageRequest.of(page, size);
        List<Client> clients = clientRepository.findAll(pageable).getContent();
        
        List<ClientMessage> clientMessages = clients.stream()
                .map(this::convertToClientMessage)
                .collect(Collectors.toList());

        ResponseStatus responseStatus = ResponseStatus.newBuilder()
                .setCode(200)
                .setMessage("Liste des clients récupérée")
                .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                        .setSeconds(Instant.now().getEpochSecond())
                        .setNanos(Instant.now().getNano())
                        .build())
                .build();

        ListerClientsResponse response = ListerClientsResponse.newBuilder()
                .addAllClients(clientMessages)
                .setResponseStatus(responseStatus)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    @Override
    @Counted(value = "grpc.clients.updated", description = "Nombre de clients modifiés via gRPC")
    @Timed(value = "grpc.clients.update.time", description = "Temps de modification d'un client via gRPC")
    @CacheEvict(value = {"grpc_clients", "grpc_clients_search"}, allEntries = true)
    public void modifierClient(ModifierClientRequest request, StreamObserver<ClientResponse> responseObserver) {
        Long id = request.getId();
        
        Optional<Client> clientOpt = clientRepository.findById(id);
        
        if (clientOpt.isPresent()) {
            Client client = clientOpt.get();
            
            if (request.hasNom() && !request.getNom().isEmpty()) {
                client.setNom(request.getNom());
            }
            if (request.hasPrenom() && !request.getPrenom().isEmpty()) {
                client.setPrenom(request.getPrenom());
            }
            if (request.hasEmail() && !request.getEmail().isEmpty()) {
                if (!request.getEmail().equals(client.getEmail()) && 
                    clientRepository.existsByEmail(request.getEmail())) {
                    sendErrorResponse(responseObserver, 409, "Email déjà existant");
                    return;
                }
                client.setEmail(request.getEmail());
            }
            if (request.hasTelephone() && !request.getTelephone().isEmpty()) {
                client.setTelephone(request.getTelephone());
            }
            
            Client clientModifie = clientRepository.save(client);
            ClientMessage clientMessage = convertToClientMessage(clientModifie);

            ResponseStatus responseStatus = ResponseStatus.newBuilder()
                    .setCode(200)
                    .setMessage("Client modifié avec succès")
                    .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .setNanos(Instant.now().getNano())
                            .build())
                    .build();

            ClientResponse response = ClientResponse.newBuilder()
                    .setClient(clientMessage)
                    .setResponseStatus(responseStatus)
                    .build();

            responseObserver.onNext(response);
        } else {
            sendErrorResponse(responseObserver, 404, "Client non trouvé");
        }
        
        responseObserver.onCompleted();
    }

    @Override
    @Counted(value = "grpc.clients.deleted", description = "Nombre de clients supprimés via gRPC")
    @Timed(value = "grpc.clients.delete.time", description = "Temps de suppression d'un client via gRPC")
    @CacheEvict(value = {"grpc_clients", "grpc_clients_search"}, allEntries = true)
    public void supprimerClient(SupprimerClientRequest request, StreamObserver<SupprimerResponse> responseObserver) {
        Long id = request.getId();
        
        if (clientRepository.existsById(id)) {
            clientRepository.deleteById(id);
            
            ResponseStatus responseStatus = ResponseStatus.newBuilder()
                    .setCode(200)
                    .setMessage("Client supprimé avec succès")
                    .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .setNanos(Instant.now().getNano())
                            .build())
                    .build();

            SupprimerResponse response = SupprimerResponse.newBuilder()
                    .setResponseStatus(responseStatus)
                    .build();

            responseObserver.onNext(response);
        } else {
            ResponseStatus responseStatus = ResponseStatus.newBuilder()
                    .setCode(404)
                    .setMessage("Client non trouvé")
                    .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .setNanos(Instant.now().getNano())
                            .build())
                    .build();

            SupprimerResponse response = SupprimerResponse.newBuilder()
                    .setResponseStatus(responseStatus)
                    .build();

            responseObserver.onNext(response);
        }
        
        responseObserver.onCompleted();
    }

    @Override
    @Counted(value = "grpc.clients.searched", description = "Nombre de recherches de clients via gRPC")
    @Timed(value = "grpc.clients.search.time", description = "Temps de recherche de clients via gRPC")
    @Cacheable(value = "grpc_clients_search", key = "#request.nom + '-' + #request.prenom")
    public void rechercherClients(RechercherClientsRequest request, StreamObserver<ListerClientsResponse> responseObserver) {
        List<Client> clients;
        
        if (request.hasNom() && request.hasPrenom()) {
            clients = clientRepository.findByNomAndPrenomContaining(request.getNom(), request.getPrenom());
        } else if (request.hasNom()) {
            clients = clientRepository.findByNomContainingIgnoreCase(request.getNom());
        } else if (request.hasPrenom()) {
            clients = clientRepository.findByPrenomContainingIgnoreCase(request.getPrenom());
        } else {
            clients = clientRepository.findAll();
        }
        
        List<ClientMessage> clientMessages = clients.stream()
                .map(this::convertToClientMessage)
                .collect(Collectors.toList());

        ResponseStatus responseStatus = ResponseStatus.newBuilder()
                .setCode(200)
                .setMessage("Recherche de clients effectuée")
                .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                        .setSeconds(Instant.now().getEpochSecond())
                        .setNanos(Instant.now().getNano())
                        .build())
                .build();

        ListerClientsResponse response = ListerClientsResponse.newBuilder()
                .addAllClients(clientMessages)
                .setResponseStatus(responseStatus)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    private ClientMessage convertToClientMessage(Client client) {
        return ClientMessage.newBuilder()
                .setId(client.getId())
                .setNom(client.getNom())
                .setPrenom(client.getPrenom())
                .setEmail(client.getEmail())
                .setTelephone(client.getTelephone())
                .setDateCreation(convertToTimestamp(client.getDateCreation()))
                .setDateModification(client.getDateModification() != null ? 
                        convertToTimestamp(client.getDateModification()) : null)
                .build();
    }

    private com.google.protobuf.Timestamp convertToTimestamp(java.time.LocalDateTime localDateTime) {
        if (localDateTime == null) return null;
        
        Instant instant = localDateTime.atZone(ZoneId.systemDefault()).toInstant();
        return com.google.protobuf.Timestamp.newBuilder()
                .setSeconds(instant.getEpochSecond())
                .setNanos(instant.getNano())
                .build();
    }

    private void sendErrorResponse(StreamObserver<?> responseObserver, int code, String message) {
        ResponseStatus responseStatus = ResponseStatus.newBuilder()
                .setCode(code)
                .setMessage(message)
                .setTimestamp(com.google.protobuf.Timestamp.newBuilder()
                        .setSeconds(Instant.now().getEpochSecond())
                        .setNanos(Instant.now().getNano())
                        .build())
                .build();

        if (responseObserver instanceof StreamObserver<ClientResponse>) {
            ClientResponse response = ClientResponse.newBuilder()
                    .setResponseStatus(responseStatus)
                    .build();
            ((StreamObserver<ClientResponse>) responseObserver).onNext(response);
        } else if (responseObserver instanceof StreamObserver<SupprimerResponse>) {
            SupprimerResponse response = SupprimerResponse.newBuilder()
                    .setResponseStatus(responseStatus)
                    .build();
            ((StreamObserver<SupprimerResponse>) responseObserver).onNext(response);
        }
    }
}
