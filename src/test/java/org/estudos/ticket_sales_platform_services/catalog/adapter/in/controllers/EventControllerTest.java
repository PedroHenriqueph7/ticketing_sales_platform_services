package org.estudos.ticket_sales_platform_services.catalog.adapter.in.controllers;
import org.estudos.ticket_sales_platform_services.catalog.EventRegistrationFixtures;
import org.estudos.ticket_sales_platform_services.catalog.adapter.in.controllers.events.EventController;
import org.estudos.ticket_sales_platform_services.catalog.adapter.in.controllers.events.EventsShowcaseController;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.exceptions.StorageIntegrationException;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.loggerSqs.dto.ExecutionLogEvent;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.CategoryDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.EventDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.GetEventDetailsDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.enums.SalesStatus;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.models.EventPolicies;
import org.estudos.ticket_sales_platform_services.catalog.application.core.models.EventCard;
import org.estudos.ticket_sales_platform_services.catalog.adapter.in.dtos.events.CreateTicketBatchRequestDTO;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.EventValidationException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.CategoryNotFoundException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.EventNotFoundException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.ImageExtensionNotAllowedException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.DomainValidationException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.IllegalStateEventException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.InputObjectInvalidException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.PublishedConflictException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.ProducerNotFoundException;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.CreateEventInPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.CreateTicketBatchInPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.EventByIdInPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.ListActiveEventBannersInPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.ListEventsInPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.PublishEventInPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.UploadCoverImageInPort;
import org.estudos.ticket_sales_platform_services.catalog.config.ExceptionHandling.GlobalCatalogExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@ExtendWith(MockitoExtension.class)
class EventControllerTest {

    @Mock
    private CreateEventInPort createEventInPort;
    @Mock
    private UploadCoverImageInPort uploadCoverImageInPort;
    @Mock
    private CreateTicketBatchInPort createTicketBatchInPort;
    @Mock
    private PublishEventInPort publishEventInPort;
    @Mock
    private ListEventsInPort listEventsInPort;
    @Mock
    private EventByIdInPort eventByIdInPort;
    @Mock
    private ListActiveEventBannersInPort listActiveEventBannersInPort;

    @Mock
    private ApplicationEventPublisher eventPublisher;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new EventController(createEventInPort, uploadCoverImageInPort, createTicketBatchInPort, publishEventInPort),
                        new EventsShowcaseController(listActiveEventBannersInPort, listEventsInPort, eventByIdInPort))
                .setControllerAdvice(new GlobalCatalogExceptionHandler(eventPublisher))
                .setValidator(validator)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    void listEventsAcceptsOptionalAndValidFilters() throws Exception {
        Long categoryId = 42L;
        when(listEventsInPort.execute(nullable(String.class), nullable(Long.class), nullable(String.class), any(Pageable.class))).thenReturn(Page.empty(PageRequest.of(0, 12)));

        mockMvc.perform(get("/v1/events"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/v1/events")
                        .param("city", "São João d'Oeste")
                        .param("categoryId", categoryId.toString())
                        .param("q", "festival"))
                .andExpect(status().isOk());

        verify(listEventsInPort).execute(eq(null), eq(null), eq(null), any(Pageable.class));
        verify(listEventsInPort).execute(eq("São João d'Oeste"), eq(categoryId), eq("festival"), any(Pageable.class));
    }

    @Test
    void listEventsUsesDefaultPaginationAndSort() throws Exception {
        when(listEventsInPort.execute(nullable(String.class), nullable(Long.class), nullable(String.class), any(Pageable.class)))
                .thenReturn(Page.empty(PageRequest.of(0, 12)));

        mockMvc.perform(get("/v1/events")).andExpect(status().isOk());

        verify(listEventsInPort).execute(null, null, null, PageRequest.of(0, 12, Sort.by("startsAt").ascending()));
    }

    @Test
    void listEventsMapsCardsAndPreservesPagination() throws Exception {
        UUID id = UUID.randomUUID();
        Long categoryId = 42L;
        OffsetDateTime startsAt = OffsetDateTime.parse("2099-01-10T20:00:00Z");
        OffsetDateTime endsAt = OffsetDateTime.parse("2099-01-11T02:00:00Z");
        EventCard card = new EventCard(id, "Festival", "https://example.com/cover.jpg",
                startsAt, endsAt, "São Paulo", "Parque");
        Pageable pageable = PageRequest.of(1, 2, Sort.by(Sort.Direction.DESC, "startsAt"));
        when(listEventsInPort.execute("São Paulo", categoryId, "festival", pageable))
                .thenReturn(new PageImpl<>(List.of(card), pageable, 5));

        mockMvc.perform(get("/v1/events")
                        .param("city", "São Paulo")
                        .param("categoryId", categoryId.toString())
                        .param("q", "festival")
                        .param("page", "1")
                        .param("size", "2")
                        .param("sort", "startsAt,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.content[0].title").value("Festival"))
                .andExpect(jsonPath("$.content[0].coverImageUrl").value("https://example.com/cover.jpg"))
                .andExpect(jsonPath("$.content[0].startsAt").value("2099-01-10T20:00:00Z"))
                .andExpect(jsonPath("$.content[0].endsAt").value("2099-01-11T02:00:00Z"))
                .andExpect(jsonPath("$.content[0].addressCity").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].venueName").value("Parque"))
                .andExpect(jsonPath("$", aMapWithSize(2)))
                .andExpect(jsonPath("$.page", aMapWithSize(4)))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.page.totalPages").value(3))
                .andExpect(jsonPath("$.number").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.pageable").doesNotHaveJsonPath());

        verify(listEventsInPort).execute("São Paulo", categoryId, "festival", pageable);
    }

    @Test
    void listEventsReturnsPaginationMetadataForEmptyAndFinalPages() throws Exception {
        EventCard card = new EventCard(UUID.randomUUID(), "Festival", null,
                OffsetDateTime.parse("2099-01-10T20:00:00Z"),
                OffsetDateTime.parse("2099-01-11T02:00:00Z"), "São Paulo", "Parque");
        when(listEventsInPort.execute(nullable(String.class), nullable(Long.class), nullable(String.class), any(Pageable.class)))
                .thenReturn(Page.empty(PageRequest.of(0, 2)))
                .thenReturn(new PageImpl<>(List.of(card, card), PageRequest.of(0, 2), 5))
                .thenReturn(new PageImpl<>(List.of(card), PageRequest.of(2, 2), 5))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(3, 2), 5));

        mockMvc.perform(get("/v1/events").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(0))
                .andExpect(jsonPath("$.page.totalPages").value(0));
        mockMvc.perform(get("/v1/events").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.page.totalPages").value(3));
        mockMvc.perform(get("/v1/events").param("page", "2").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page.number").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.page.totalPages").value(3));
        mockMvc.perform(get("/v1/events").param("page", "3").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page.number").value(3))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.page.totalPages").value(3));
    }

    @Test
    void listEventsRejectsInvalidCity() throws Exception {
        for (String city : new String[]{"", "   ", "São Paulo 123", "Rio@Janeiro"}) {
            mockMvc.perform(get("/v1/events").param("city", city))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Campo 'city' deve conter um nome de cidade válido."));
        }
        verifyNoInteractions(listEventsInPort);
    }

    @Test
    void listEventsRejectsInvalidCategoryId() throws Exception {
        for (String categoryId : new String[]{"invalid", "1.5", "9223372036854775808", "12345678-1234-1234-1234-123456789012"}) {
            mockMvc.perform(get("/v1/events").param("categoryId", categoryId))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Valor inválido para o parâmetro 'categoryId'."))
                    .andExpect(result -> assertInstanceOf(MethodArgumentTypeMismatchException.class, result.getResolvedException()));
        }
        verifyNoInteractions(listEventsInPort);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void listEventsTreatsEmptyCategoryIdAsAbsent() throws Exception {
        when(listEventsInPort.execute(nullable(String.class), nullable(Long.class), nullable(String.class), any(Pageable.class))).thenReturn(Page.empty(PageRequest.of(0, 12)));

        mockMvc.perform(get("/v1/events").param("categoryId", ""))
                .andExpect(status().isOk());

        verify(listEventsInPort).execute(eq(null), eq(null), eq(null), any(Pageable.class));
    }

    @Test
    void listEventsAcceptsMaximumLongCategoryId() throws Exception {
        when(listEventsInPort.execute(nullable(String.class), nullable(Long.class), nullable(String.class), any(Pageable.class))).thenReturn(Page.empty(PageRequest.of(0, 12)));

        mockMvc.perform(get("/v1/events").param("categoryId", Long.toString(Long.MAX_VALUE)))
                .andExpect(status().isOk());

        verify(listEventsInPort).execute(eq(null), eq(Long.MAX_VALUE), eq(null), any(Pageable.class));
    }

    @Test
    void createEventReturnsCreatedWithLocation() throws Exception {
        UUID eventId = UUID.randomUUID();
        when(createEventInPort.execute(any(EventDomain.class))).thenReturn(eventId);
        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(true)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/v1/events/" + eventId)))
                .andExpect(jsonPath("$.id").value(eventId.toString()));
    }
    @Test
    void createEventAcceptsMissingNeighborhood() throws Exception {
        UUID eventId = UUID.randomUUID();
        when(createEventInPort.execute(any(EventDomain.class))).thenReturn(eventId);
        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(false)))
                .andExpect(status().isCreated());
        ArgumentCaptor<EventDomain> captor = ArgumentCaptor.forClass(EventDomain.class);
        verify(createEventInPort).execute(captor.capture());
        assertNull(captor.getValue().getAddress().neighborhood());
    }

    @Test
    void createEventMapsPoliciesAndAcceptsMissingOptionalRules() throws Exception {
        when(createEventInPort.execute(any(EventDomain.class))).thenReturn(UUID.randomUUID());
        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(true).replace(",\"halfPriceRules\":\"Meia-entrada\",\"validationRules\":\"Documento\"", "")))
                .andExpect(status().isCreated());

        ArgumentCaptor<EventDomain> captor = ArgumentCaptor.forClass(EventDomain.class);
        verify(createEventInPort).execute(captor.capture());
        assertEquals("16 anos", captor.getValue().getEventPolicies().ageRating());
        assertEquals("Com responsavel", captor.getValue().getEventPolicies().ageRatingDetails());
        assertNull(captor.getValue().getEventPolicies().halfPriceRules());
        assertNull(captor.getValue().getEventPolicies().validationRules());
    }

    @Test
    void createEventRejectsInvalidPolicies() throws Exception {
        for (String invalidPayload : List.of(
                payload(true).replace(",\"policies\":{\"ageRating\":\"16 anos\",\"ageRatingDetails\":\"Com responsavel\","
                        + "\"halfPriceRules\":\"Meia-entrada\",\"validationRules\":\"Documento\"}", ""),
                payload(true).replace("\"ageRating\":\"16 anos\"", "\"ageRating\":\" \""),
                payload(true).replace("\"ageRatingDetails\":\"Com responsavel\"", "\"ageRatingDetails\":\" \""),
                payload(true).replace("\"ageRating\":\"16 anos\"", "\"ageRating\":\"" + "a".repeat(31) + "\""))) {
            mockMvc.perform(post("/v1/events").contentType(MediaType.APPLICATION_JSON).content(invalidPayload))
                    .andExpect(status().isBadRequest());
        }
        verify(createEventInPort, never()).execute(any());
    }

    @Test
    void createEventValidatesNestedAddressFields() throws Exception {
        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(true).replace("\"zipcode\":\"20000-000\"", "\"zipcode\":\" \"")))
                .andExpect(status().isBadRequest());

        verify(createEventInPort, never()).execute(any());
    }

    @Test
    void createEventReturnsBadRequestWhenTitleIsBlank() throws Exception {
        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(true).replace("Rock in Rio", "   ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.invalid_params.title").exists());
        verify(createEventInPort, never()).execute(any());
    }
    @Test
    void createEventReturnsBadRequestWhenStartsAtIsInThePast() throws Exception {
        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(true).replace("2099-01-10T20:00:00-03:00", "2000-01-01T00:00:00Z")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Violação de Regra de Negócio - Data inválida"));
        verify(createEventInPort, never()).execute(any());
        verify(eventPublisher, never()).publishEvent(any());
    }
    @Test
    void createEventReturnsNotFoundWhenCategoryDoesNotExist() throws Exception {
        when(createEventInPort.execute(any(EventDomain.class))).thenThrow(new CategoryNotFoundException());
        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(true)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Categoria não encontrada"));
    }
    @Test
    void createEventReturnsNotFoundWhenProducerDoesNotExist() throws Exception {
        when(createEventInPort.execute(any(EventDomain.class))).thenThrow(new ProducerNotFoundException());
        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(true)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Produtora não encontrada"));
    }
    @Test
    void createEventHidesUnexpectedErrorDetails() throws Exception {
        when(createEventInPort.execute(any(EventDomain.class))).thenThrow(new IllegalStateException("segredo-interno"));
        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(true)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Ocorreu um erro interno inesperado. Tente novamente mais tarde."))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.not(containsString("segredo-interno"))));
        verify(eventPublisher).publishEvent(any(ExecutionLogEvent.class));
    }

    @Test
    void uploadCoverImageReturnsNoContentWhenFileIsValid() throws Exception {
        // Arrange
        UUID eventId = UUID.randomUUID();
        byte[] fileContent = "valid-cover-image-content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cover.png",
                MediaType.IMAGE_PNG_VALUE,
                fileContent
        );

        // Act
        var result = mockMvc.perform(multipart(HttpMethod.PATCH, "/v1/events/{eventId}/cover-image", eventId)
                .file(file));

        // Assert
        result.andExpect(status().isNoContent());
        verify(uploadCoverImageInPort).uploadFile(
                eq(eventId),
                eq("cover.png"),
                any(InputStream.class),
                eq(MediaType.IMAGE_PNG_VALUE),
                eq((long) fileContent.length)
        );
    }

    @Test
    void uploadCoverImageReturnsBadRequestWhenFileIsEmpty() throws Exception {
        // Arrange
        UUID eventId = UUID.randomUUID();
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.png",
                MediaType.IMAGE_PNG_VALUE,
                new byte[0]
        );

        // Act
        var result = mockMvc.perform(multipart(HttpMethod.PATCH, "/v1/events/{eventId}/cover-image", eventId)
                .file(emptyFile));

        // Assert
        result.andExpect(status().isBadRequest());
        verify(uploadCoverImageInPort, never()).uploadFile(any(), any(), any(), any(), anyLong());
    }

    @Test
    void uploadCoverImageReturnsNotFoundWhenEventDoesNotExist() throws Exception {
        // Arrange
        UUID eventId = UUID.randomUUID();
        byte[] fileContent = "valid-cover-image-content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cover.png",
                MediaType.IMAGE_PNG_VALUE,
                fileContent
        );
        doThrow(new EventNotFoundException())
                .when(uploadCoverImageInPort)
                .uploadFile(any(UUID.class), any(), any(InputStream.class), any(), anyLong());

        // Act
        var result = mockMvc.perform(multipart(HttpMethod.PATCH, "/v1/events/{eventId}/cover-image", eventId)
                .file(file));

        // Assert
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Evento não encontrado"))
                .andExpect(jsonPath("$.detail").value("Evento não encontrado no banco de dados"));
        verify(uploadCoverImageInPort).uploadFile(
                eq(eventId),
                eq("cover.png"),
                any(InputStream.class),
                eq(MediaType.IMAGE_PNG_VALUE),
                eq((long) fileContent.length)
        );
    }

    @Test
    void uploadCoverImageReturnsBadRequestWhenImageExtensionNotAllowed() throws Exception {
        // Arrange
        UUID eventId = UUID.randomUUID();
        byte[] fileContent = "pdf-content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "document.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                fileContent
        );
        doThrow(new ImageExtensionNotAllowedException())
                .when(uploadCoverImageInPort)
                .uploadFile(any(UUID.class), any(), any(InputStream.class), any(), anyLong());

        // Act
        var result = mockMvc.perform(multipart(HttpMethod.PATCH, "/v1/events/{eventId}/cover-image", eventId)
                .file(file));

        // Assert
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Formato de imagem inválido"))
                .andExpect(jsonPath("$.detail").value("Formato de imagem inválido. Formatos permitidos: JPG, PNG, WEBP."));
        verify(uploadCoverImageInPort).uploadFile(
                eq(eventId),
                eq("document.pdf"),
                any(InputStream.class),
                eq(MediaType.APPLICATION_PDF_VALUE),
                eq((long) fileContent.length)
        );
    }

    @Test
    void uploadCoverImageReturnsBadRequestWhenInputObjectIsInvalid() throws Exception {
        // Arrange
        UUID eventId = UUID.randomUUID();
        byte[] fileContent = "large-image-content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cover.png",
                MediaType.IMAGE_PNG_VALUE,
                fileContent
        );
        doThrow(new InputObjectInvalidException("O tamanho da imagem excede o limite máximo permitido (5MB)."))
                .when(uploadCoverImageInPort)
                .uploadFile(any(UUID.class), any(), any(InputStream.class), any(), anyLong());

        // Act
        var result = mockMvc.perform(multipart(HttpMethod.PATCH, "/v1/events/{eventId}/cover-image", eventId)
                .file(file));

        // Assert
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Violação de Regra de Negócio"))
                .andExpect(jsonPath("$.detail").value("O tamanho da imagem excede o limite máximo permitido (5MB)."));
        verify(uploadCoverImageInPort).uploadFile(
                eq(eventId),
                eq("cover.png"),
                any(InputStream.class),
                eq(MediaType.IMAGE_PNG_VALUE),
                eq((long) fileContent.length)
        );
    }

    @Test
    void uploadCoverImageReturnsInternalServerErrorWhenStorageIntegrationFails() throws Exception {
        // Arrange
        UUID eventId = UUID.randomUUID();
        byte[] fileContent = "valid-cover-image-content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cover.png",
                MediaType.IMAGE_PNG_VALUE,
                fileContent
        );
        doThrow(new StorageIntegrationException("Falha ao realizar upload para o S3", new RuntimeException("S3 network error")))
                .when(uploadCoverImageInPort)
                .uploadFile(any(UUID.class), any(), any(InputStream.class), any(), anyLong());

        // Act
        var result = mockMvc.perform(multipart(HttpMethod.PATCH, "/v1/events/{eventId}/cover-image", eventId)
                .file(file));

        // Assert
        result.andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Integração com S3 falhou"))
                .andExpect(jsonPath("$.detail").value("Falha ao realizar upload para o S3"));
        verify(uploadCoverImageInPort).uploadFile(
                eq(eventId),
                eq("cover.png"),
                any(InputStream.class),
                eq(MediaType.IMAGE_PNG_VALUE),
                eq((long) fileContent.length)
        );
    }

    @Test
    void uploadCoverImageReturnsBadRequestWhenFileParamIsMissing() throws Exception {
        // Arrange
        UUID eventId = UUID.randomUUID();

        // Act
        var result = mockMvc.perform(multipart(HttpMethod.PATCH, "/v1/events/{eventId}/cover-image", eventId));

        // Assert
        result.andExpect(status().isBadRequest());
        verify(uploadCoverImageInPort, never()).uploadFile(any(), any(), any(), any(), anyLong());
    }

    @Test
    void createBatchReturnsNoContentWhenRequestIsValid() throws Exception {
        UUID eventId = UUID.randomUUID();
        mockMvc.perform(post("/v1/events/{eventId}/batches", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchPayload(true)))
                .andExpect(status().isNoContent());

        verify(createTicketBatchInPort).execute(eq(eventId), any(CreateTicketBatchRequestDTO.class));
    }

    @Test
    void createBatchReturnsBadRequestWhenNameIsBlank() throws Exception {
        UUID eventId = UUID.randomUUID();
        String invalidPayload = "{"
                + "\"name\":\"\","
                + "\"price\":100.00,"
                + "\"totalQuantity\":50,"
                + "\"startsAt\":\"2099-01-01T08:00:00-03:00\","
                + "\"endsAt\":\"2099-01-05T23:59:59-03:00\""
                + "}";

        mockMvc.perform(post("/v1/events/{eventId}/batches", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest());

        verify(createTicketBatchInPort, never()).execute(any(), any());
    }

    @Test
    void createBatchReturnsNotFoundWhenEventDoesNotExist() throws Exception {
        UUID eventId = UUID.randomUUID();
        doThrow(new EventNotFoundException()).when(createTicketBatchInPort).execute(eq(eventId), any());

        mockMvc.perform(post("/v1/events/{eventId}/batches", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchPayload(false)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createBatchReturnsBadRequestWhenBusinessRuleFails() throws Exception {
        UUID eventId = UUID.randomUUID();
        doThrow(new EventValidationException("Lote inválido"))
                .when(createTicketBatchInPort).execute(eq(eventId), any());

        mockMvc.perform(post("/v1/events/{eventId}/batches", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchPayload(false)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void publishEventReturnsOkWithLocationWhenSuccessful() throws Exception {
        UUID eventId = UUID.randomUUID();

        mockMvc.perform(patch("/v1/events/{eventId}/publish", eventId))
                .andExpect(status().isOk())
                .andExpect(header().string("Location", containsString("/v1/events/" + eventId)));

        verify(publishEventInPort).execute(eventId);
    }

    @Test
    void publishEventReturnsNotFoundWhenEventDoesNotExist() throws Exception {
        UUID eventId = UUID.randomUUID();
        doThrow(new EventNotFoundException()).when(publishEventInPort).execute(eventId);

        mockMvc.perform(patch("/v1/events/{eventId}/publish", eventId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Evento não encontrado"))
                .andExpect(jsonPath("$.detail").value("Evento não encontrado no banco de dados"));

        verify(publishEventInPort).execute(eventId);
    }

    @Test
    void publishEventReturnsBadRequestWhenDomainValidationFails() throws Exception {
        UUID eventId = UUID.randomUUID();
        doThrow(new DomainValidationException("O evento precisa de uma imagem de capa antes de ser publicado."))
                .when(publishEventInPort).execute(eventId);

        mockMvc.perform(patch("/v1/events/{eventId}/publish", eventId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dominio invalido"))
                .andExpect(jsonPath("$.detail").value("O evento precisa de uma imagem de capa antes de ser publicado."));

        verify(publishEventInPort).execute(eventId);
    }

    @Test
    void publishEventReturnsBadRequestWhenIllegalStateOccurs() throws Exception {
        UUID eventId = UUID.randomUUID();
        doThrow(new IllegalStateEventException("A publicação não pode ser feita após a data de inicio do evento!"))
                .when(publishEventInPort).execute(eventId);

        mockMvc.perform(patch("/v1/events/{eventId}/publish", eventId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Estado interno do Evento invalido"))
                .andExpect(jsonPath("$.detail").value("A publicação não pode ser feita após a data de inicio do evento!"));

        verify(publishEventInPort).execute(eventId);
    }

    @Test
    void publishEventReturnsConflictWhenEventIsAlreadyPublished() throws Exception {
        UUID eventId = UUID.randomUUID();
        doThrow(new PublishedConflictException("Publicação conflitante, evento já foi publicado!"))
                .when(publishEventInPort).execute(eventId);

        mockMvc.perform(patch("/v1/events/{eventId}/publish", eventId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflito interno na publicação"))
                .andExpect(jsonPath("$.detail").value("Publicação conflitante, evento já foi publicado!"));

        verify(publishEventInPort).execute(eventId);
    }

    @Test
    void getEventByIdReturnsFullDetails() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID batchId = UUID.randomUUID();
        var details = new GetEventDetailsDomain(
                eventId, "Show", "Descrição", "PUBLISHED", SalesStatus.ON_SALE,
                Instant.parse("2099-01-10T20:00:00Z"), Instant.parse("2099-01-10T23:00:00Z"),
                "https://example.com/cover.jpg",
                new CategoryDomain(10L, "Música"),
                new GetEventDetailsDomain.Organizer("Org", "12345678000199", "org@example.com"),
                new GetEventDetailsDomain.Location("Arena", "Rua A", "100", "Centro", "São Paulo", "01000-000"),
                new EventPolicies("16", "Menores acompanhados", "50% estudantes", "Documento"),
                new GetEventDetailsDomain.CurrentBatch(batchId, "1º Lote", new BigDecimal("100.00"),
                        new BigDecimal("50.00"), 20,
                        Instant.parse("2099-01-01T10:00:00Z"), Instant.parse("2099-01-09T10:00:00Z")));
        when(eventByIdInPort.execute(eventId)).thenReturn(details);

        mockMvc.perform(get("/v1/events/{eventID}", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(eventId.toString()))
                .andExpect(jsonPath("$.title").value("Show"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.salesStatus").value("ON_SALE"))
                .andExpect(jsonPath("$.category.id").value(10))
                .andExpect(jsonPath("$.category.name").value("Música"))
                .andExpect(jsonPath("$.organizer.name").value("Org"))
                .andExpect(jsonPath("$.organizer.supportEmail").value("org@example.com"))
                .andExpect(jsonPath("$.location.venueName").value("Arena"))
                .andExpect(jsonPath("$.location.zipcode").value("01000-000"))
                .andExpect(jsonPath("$.policies.ageRating").value("16"))
                .andExpect(jsonPath("$.policies.halfPriceRules").value("50% estudantes"))
                .andExpect(jsonPath("$.currentBatch.id").value(batchId.toString()))
                .andExpect(jsonPath("$.currentBatch.fullPrice").value(100.00))
                .andExpect(jsonPath("$.currentBatch.halfPrice").value(50.00))
                .andExpect(jsonPath("$.currentBatch.availableQuantity").value(20));
    }

    @Test
    void getEventByIdReturnsNullBatchWhenUnavailable() throws Exception {
        UUID eventId = UUID.randomUUID();
        var details = new GetEventDetailsDomain(
                eventId, "Show", "Descrição", "PUBLISHED", SalesStatus.UNAVAILABLE,
                Instant.parse("2099-01-10T20:00:00Z"), Instant.parse("2099-01-10T23:00:00Z"),
                null, new CategoryDomain(10L, "Música"),
                new GetEventDetailsDomain.Organizer("Org", "123", "org@example.com"),
                new GetEventDetailsDomain.Location("Arena", "Rua A", "100", null, "São Paulo", "01000-000"),
                new EventPolicies("16", "Detalhes", null, null), null);
        when(eventByIdInPort.execute(eventId)).thenReturn(details);

        mockMvc.perform(get("/v1/events/{eventID}", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salesStatus").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.currentBatch").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void getEventByIdReturnsNotFoundWhenEventDoesNotExist() throws Exception {
        UUID eventId = UUID.randomUUID();
        when(eventByIdInPort.execute(eventId)).thenThrow(new EventNotFoundException());

        mockMvc.perform(get("/v1/events/{eventID}", eventId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Evento não encontrado"));
    }

    @Test
    void getEventByIdReturnsBadRequestWhenIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/v1/events/{eventID}", "invalido"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados Inválidos"));

        verifyNoInteractions(eventByIdInPort);
    }

    private static String batchPayload(boolean withSeats) {
        String seats = withSeats ? ",\"seats\":[{\"code\":\"A-01\"},{\"code\":\"A-02\"}]" : "";
        int quantity = withSeats ? 2 : 100;
        return "{"
                + "\"name\":\"1° Lote - Pista\","
                + "\"price\":150.00,"
                + "\"totalQuantity\":" + quantity + ","
                + "\"startsAt\":\"2099-01-01T08:00:00-03:00\","
                + "\"endsAt\":\"2099-01-09T23:59:59-03:00\""
                + seats
                + "}";
    }

    private static String payload(boolean includeNeighborhood) {
        String neighborhood = includeNeighborhood ? ",\"neighborhood\":\"Centro\"" : "";
        return "{"
                + "\"categoryId\":" + EventRegistrationFixtures.CATEGORY_ID + ","
                + "\"producerId\":\"" + EventRegistrationFixtures.PRODUCER_ID + "\","
                + "\"title\":\"Rock in Rio\","
                + "\"description\":\"Festival\","
                + "\"startsAt\":\"2099-01-10T20:00:00-03:00\","
                + "\"endsAt\":\"2099-01-11T02:00:00-03:00\","
                + "\"address\":{"
                + "\"zipcode\":\"20000-000\","
                + "\"street\":\"Av. das Nacoes\","
                + "\"number\":\"1\","
                + "\"city\":\"Rio de Janeiro\""
                + neighborhood
                + "},"
                + "\"venueName\":\"Parque Olimpico\","
                + "\"policies\":{\"ageRating\":\"16 anos\",\"ageRatingDetails\":\"Com responsavel\","
                + "\"halfPriceRules\":\"Meia-entrada\",\"validationRules\":\"Documento\"}"
                + "}";
    }
}