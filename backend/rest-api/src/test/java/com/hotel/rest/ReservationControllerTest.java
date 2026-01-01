package com.hotel.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hotel.shared.model.*;
import com.hotel.shared.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = com.hotel.rest.controller.ReservationController.class)
@AutoConfigureWebMvc
class ReservationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReservationService reservationService;

    @Autowired
    private ObjectMapper objectMapper;

    private Client client;
    private Chambre chambre;
    private Reservation reservation;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        
        client = Client.builder()
                .id(1L)
                .nom("Dupont")
                .prenom("Jean")
                .email("jean.dupont@email.com")
                .telephone("0123456789")
                .build();

        chambre = Chambre.builder()
                .id(1L)
                .type("Double")
                .prix(new BigDecimal("150.00"))
                .disponible(true)
                .capacite(2)
                .numero("101")
                .build();

        reservation = Reservation.builder()
                .id(1L)
                .client(client)
                .chambre(chambre)
                .dateDebut(LocalDate.now().plusDays(1))
                .dateFin(LocalDate.now().plusDays(3))
                .preferences("Lit king size")
                .statut(Reservation.StatutReservation.CONFIRMEE)
                .nombrePersonnes(2)
                .build();
    }

    @Test
    void creerReservation_ShouldReturnCreated() throws Exception {
        when(reservationService.creerReservation(any(Reservation.class))).thenReturn(reservation);

        mockMvc.perform(post("/api/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reservation)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.client.id").value(1))
                .andExpect(jsonPath("$.chambre.id").value(1));

        verify(reservationService, times(1)).creerReservation(any(Reservation.class));
    }

    @Test
    void consulterReservation_WithValidId_ShouldReturnReservation() throws Exception {
        when(reservationService.trouverParId(1L)).thenReturn(Optional.of(reservation));

        mockMvc.perform(get("/api/reservations/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.client.nom").value("Dupont"));

        verify(reservationService, times(1)).trouverParId(1L);
    }

    @Test
    void consulterReservation_WithInvalidId_ShouldReturnNotFound() throws Exception {
        when(reservationService.trouverParId(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/reservations/999"))
                .andExpect(status().isNotFound());

        verify(reservationService, times(1)).trouverParId(999L);
    }

    @Test
    void listerReservationsClient_ShouldReturnReservations() throws Exception {
        when(reservationService.trouverParClient(1L)).thenReturn(Arrays.asList(reservation));

        mockMvc.perform(get("/api/reservations/client/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(1));

        verify(reservationService, times(1)).trouverParClient(1L);
    }

    @Test
    void modifierReservation_ShouldReturnUpdatedReservation() throws Exception {
        Reservation reservationModifiee = Reservation.builder()
                .client(client)
                .chambre(chambre)
                .dateDebut(LocalDate.now().plusDays(2))
                .dateFin(LocalDate.now().plusDays(4))
                .preferences("Vue sur mer")
                .build();

        when(reservationService.modifierReservation(eq(1L), any(Reservation.class)))
                .thenReturn(reservation);

        mockMvc.perform(put("/api/reservations/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reservationModifiee)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(reservationService, times(1)).modifierReservation(eq(1L), any(Reservation.class));
    }

    @Test
    void supprimerReservation_ShouldReturnNoContent() throws Exception {
        doNothing().when(reservationService).supprimerReservation(1L);

        mockMvc.perform(delete("/api/reservations/1"))
                .andExpect(status().isNoContent());

        verify(reservationService, times(1)).supprimerReservation(1L);
    }

    @Test
    void listerReservationsActives_ShouldReturnReservations() throws Exception {
        when(reservationService.trouverReservationsActivesPourDate(any(LocalDate.class)))
                .thenReturn(Arrays.asList(reservation));

        mockMvc.perform(get("/api/reservations/actives/2023-12-25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(1));

        verify(reservationService, times(1)).trouverReservationsActivesPourDate(any(LocalDate.class));
    }

    @Test
    void health_ShouldReturnOk() throws Exception {
        mockMvc.perform(get("/api/reservations/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("Service de réservations REST - OK"));
    }

    @Test
    void creerReservation_WithInvalidData_ShouldReturnBadRequest() throws Exception {
        Reservation invalidReservation = new Reservation(); // Empty reservation

        mockMvc.perform(post("/api/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidReservation)))
                .andExpect(status().isBadRequest());

        verify(reservationService, never()).creerReservation(any(Reservation.class));
    }
}
