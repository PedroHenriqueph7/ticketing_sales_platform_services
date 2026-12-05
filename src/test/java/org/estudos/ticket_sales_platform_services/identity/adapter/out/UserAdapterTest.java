package org.estudos.ticket_sales_platform_services.identity.adapter.out;

import org.estudos.ticket_sales_platform_services.identity.adapter.out.persistence.entities.UserEntity;
import org.estudos.ticket_sales_platform_services.identity.adapter.out.persistence.repository.UserRepository;
import org.estudos.ticket_sales_platform_services.identity.application.core.domain.UserDomain;
import org.estudos.ticket_sales_platform_services.identity.application.core.exceptions.UserNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserAdapterTest {

    private final UserRepository repository = mock(UserRepository.class);
    private final UserAdapter adapter = new UserAdapter(repository);

    @Test
    void findByIdMapsAllFields() {
        UUID id = UUID.randomUUID();
        UserEntity entity = mock(UserEntity.class);
        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(entity.getId()).thenReturn(id);
        when(entity.getName()).thenReturn("Name");
        when(entity.getEmail()).thenReturn("user@example.com");
        when(entity.getRole()).thenReturn("PRODUCER");
        when(entity.getDocumentCpf()).thenReturn("123");
        when(entity.getDocumentCnpj()).thenReturn("456");
        when(entity.getAge()).thenReturn(30);

        UserDomain user = adapter.findByID(id);

        assertEquals(id, user.getId());
        assertEquals("Name", user.getName());
        assertEquals("user@example.com", user.getEmail());
        assertEquals("PRODUCER", user.getRole());
        assertEquals("123", user.getDocumentCpf());
        assertEquals("456", user.getDocumentCnpj());
        assertEquals(30, user.getAge());
    }

    @Test
    void findByIdThrowsWhenUserDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> adapter.findByID(id));
    }
}
