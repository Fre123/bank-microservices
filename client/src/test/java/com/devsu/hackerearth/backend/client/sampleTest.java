package com.devsu.hackerearth.backend.client;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.devsu.hackerearth.backend.client.controller.ClientController;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import com.devsu.hackerearth.backend.client.service.ClientService;

@SpringBootTest
public class sampleTest {
    private ClientService clientService = mock(ClientService.class);
    private ClientController clientController = new ClientController(clientService);

    @Test
    void createClientTest() {
        ClientDto newClient = new ClientDto(1L, "Dni", "Name", "Password", "Gender", 1, "Address", "9999999999", true);
        ClientDto createdClient = new ClientDto(1L, "Dni", "Name", "Password", "Gender", 1, "Address", "9999999999", true);
        when(clientService.create(newClient)).thenReturn(createdClient);
        ResponseEntity<ClientDto> response = clientController.create(newClient);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(createdClient, response.getBody());
    }

    @Test
    void clientRetainsIdentityAndStatus() {
        com.devsu.hackerearth.backend.client.model.Client client = new com.devsu.hackerearth.backend.client.model.Client();
        client.setId(3L);
        client.setDni("1234567890");
        client.setActive(true);
        assertEquals(Long.valueOf(3), client.getId());
        assertEquals("1234567890", client.getDni());
        assertTrue(client.isActive());
    }

    @Test
    void missingResourceReturnsNotFound() {
        Long id = 404L;
        when(clientService.getById(id)).thenReturn(null);
        assertEquals(HttpStatus.NOT_FOUND, clientController.get(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, clientController.update(id, new ClientDto()).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, clientController.partialUpdate(id, new com.devsu.hackerearth.backend.client.model.dto.PartialClientDto(true)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, clientController.delete(id).getStatusCode());
        verify(clientService, never()).deleteById(id);
    }

    @Test
    void updateUsesPathIdAndReturnsSavedResource() {
        Long id = 7L;
        ClientDto request = new ClientDto();
        request.setName("Nuevo");
        ClientDto existing = new ClientDto();
        existing.setId(id);
        existing.setName("Anterior");
        ClientDto saved = new ClientDto();
        saved.setId(id);
        saved.setName("Nuevo");
        when(clientService.getById(id)).thenReturn(existing);
        when(clientService.update(existing)).thenReturn(saved);
        ResponseEntity<ClientDto> result = clientController.update(id, request);
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(saved, result.getBody());
        assertEquals("Nuevo", result.getBody().getName());
        assertNull(request.getId());
        verify(clientService).update(argThat(value -> id.equals(value.getId()) && "Nuevo".equals(value.getName())));
    }
     @Test
    void updateReadsPersistedResourceWhenWriteReturnsNoBody() {
        Long id = 8L;
        ClientDto request = new ClientDto();
        ClientDto stored = new ClientDto();
        stored.setId(id);
        when(clientService.getById(id)).thenReturn(stored);
        when(clientService.update(stored)).thenReturn(null);
        ResponseEntity<ClientDto> response = clientController.update(id, request);
        org.mockito.InOrder order = inOrder(clientService);
        order.verify(clientService).getById(id);
        order.verify(clientService).update(stored);
        order.verify(clientService).getById(id);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(stored, response.getBody());
    }
}
