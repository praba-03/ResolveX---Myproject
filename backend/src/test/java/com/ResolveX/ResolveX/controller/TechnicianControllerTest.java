package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.entity.Technician;
import com.ResolveX.ResolveX.repository.TechnicianRepository;
import com.ResolveX.ResolveX.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TechnicianControllerTest {

    private TechnicianRepository technicianRepository;
    private TechnicianController technicianController;

    @BeforeEach
    void setUp() {
        technicianRepository = mock(TechnicianRepository.class);
        technicianController = new TechnicianController(
                technicianRepository,
                mock(UserRepository.class),
                mock(PasswordEncoder.class)
        );
    }

    @Test
    void getTeamTechniciansReturnsTheFullRoster() {
        List<Technician> technicians = List.of(
                new Technician("Alex", "alex@example.com", "Network")
        );
        when(technicianRepository.findAll()).thenReturn(technicians);

        assertSame(technicians, technicianController.getTeamTechnicians());
    }

    @Test
    void updateAvailabilityPersistsTheRequestedState() {
        Technician technician = new Technician("Alex", "alex@example.com", "Network");
        when(technicianRepository.findById(1L)).thenReturn(Optional.of(technician));
        when(technicianRepository.save(any(Technician.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<?> response = technicianController.updateAvailability(
                1L,
                new TechnicianController.AvailabilityRequest(false)
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals(false, technician.isAvailable());
        verify(technicianRepository).save(technician);
    }

    @Test
    void updateAvailabilityRejectsMissingStateWithoutAccessingRepository() {
        ResponseEntity<?> response = technicianController.updateAvailability(
                1L,
                new TechnicianController.AvailabilityRequest(null)
        );

        assertEquals(400, response.getStatusCode().value());
        verifyNoInteractions(technicianRepository);
    }
}
