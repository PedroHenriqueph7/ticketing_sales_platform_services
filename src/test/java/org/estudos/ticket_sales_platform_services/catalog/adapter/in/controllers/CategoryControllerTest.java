package org.estudos.ticket_sales_platform_services.catalog.adapter.in.controllers;

import org.estudos.ticket_sales_platform_services.catalog.adapter.in.controllers.events.CategoryController;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.CategoryDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.ListCategoriesInPort;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CategoryControllerTest {

    private final ListCategoriesInPort listCategoriesInPort = mock(ListCategoriesInPort.class);
    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new CategoryController(listCategoriesInPort)).build();

    @Test
    void returnsCategoriesWithIdAndName() throws Exception {
        when(listCategoriesInPort.execute()).thenReturn(List.of(new CategoryDomain(1L, "Shows"), new CategoryDomain(2L, "Teatro")));

        mockMvc.perform(get("/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Shows"))
                .andExpect(jsonPath("$[1].name").value("Teatro"));
    }

    @Test
    void returnsEmptyListWhenNoCategoriesExist() throws Exception {
        when(listCategoriesInPort.execute()).thenReturn(List.of());

        mockMvc.perform(get("/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
