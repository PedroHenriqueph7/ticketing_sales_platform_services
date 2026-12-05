package org.estudos.ticket_sales_platform_services.catalog.adapter.in.controllers.events;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.estudos.ticket_sales_platform_services.catalog.adapter.in.dtos.events.CategoryResponseDTO;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.ListCategoriesInPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Categories", description = "Operações relacionadas às categorias de eventos")
@RestController
@RequestMapping("/v1/categories")
public class CategoryController {

    private static final Logger log = LoggerFactory.getLogger(CategoryController.class);

    private final ListCategoriesInPort listCategoriesInPort;

    public CategoryController(ListCategoriesInPort listCategoriesInPort) {
        this.listCategoriesInPort = listCategoriesInPort;
    }

    @Operation(summary = "Listar categorias", description = "Retorna o id e o nome de todas as categorias cadastradas.")
    @GetMapping
    public ResponseEntity<List<CategoryResponseDTO>> getCategories() {

        List<CategoryResponseDTO> categories = listCategoriesInPort.execute().stream()
                .map(category -> new CategoryResponseDTO(category.getId(), category.getName()))
                .toList();

        log.info("Listagem de categorias concluída: totalCategorias={}", categories.size());
        return ResponseEntity.ok(categories);
    }
}
