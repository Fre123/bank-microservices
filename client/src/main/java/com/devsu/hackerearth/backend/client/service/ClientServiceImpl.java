package com.devsu.hackerearth.backend.client.service;

import java.util.List;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.stream.Collectors;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import com.devsu.hackerearth.backend.client.model.dto.PartialClientDto;
import com.devsu.hackerearth.backend.client.repository.ClientRepository;

@Service
@Transactional
public class ClientServiceImpl implements ClientService {
    private final ClientRepository clientRepository;

    public ClientServiceImpl(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    private static final SecureRandom RANDOM = new SecureRandom();

    private String encodePassword(String value) {
        if (value == null || value.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contraseña requerida");
        }
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        char[] chars = value.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(chars, salt, 600000, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return "pbkdf2-sha256:600000:" + Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo proteger la contraseña", ex);
        } finally {
            spec.clearPassword();
            Arrays.fill(chars, '\0');
        }
    }

    private Client find(Long id) {
        return clientRepository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
    }

    private ClientDto toDto(Client client) {
        return new ClientDto(client.getId(), client.getDni(), client.getName(), null,
            client.getGender(), client.getAge(), client.getAddress(), client.getPhone(), client.isActive());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientDto> getAll() {
        return clientRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ClientDto getById(Long id) {
        return toDto(find(id));
    }

    @Override
    public ClientDto create(ClientDto dto) {
        Client client = new Client();
        client.setPassword(encodePassword(dto.getPassword()));
        BeanUtils.copyProperties(dto, client, "id", "password");
        return toDto(clientRepository.save(client));
    }

    @Override
    public ClientDto update(ClientDto dto) {
        Client client = find(dto.getId());
        if (dto.getPassword() != null) client.setPassword(encodePassword(dto.getPassword()));
        BeanUtils.copyProperties(dto, client, "id", "password");
        return toDto(clientRepository.save(client));
    }

    @Override
    public ClientDto partialUpdate(Long id, PartialClientDto dto) {
        Client client = find(id);
        client.setActive(dto.isActive());
        return toDto(clientRepository.save(client));
    }

    @Override
    public void deleteById(Long id) {
        clientRepository.delete(find(id));
    }
}
