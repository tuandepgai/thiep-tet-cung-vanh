package vn.thiep_tet_cung_vanh.catalog.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.thiep_tet_cung_vanh.catalog.dto.CardCatalog;
import vn.thiep_tet_cung_vanh.catalog.service.CatalogService;

/** REST API cho màn hình Chọn thiệp ({@code /#chon-thiep}). */
@RestController
class CatalogApiController {
    private final CatalogService catalog;

    CatalogApiController(CatalogService catalog) {
        this.catalog = catalog;
    }

    /** GET /api/catalog trả các gói, cảnh đang mở và tỉ lệ để dựng màn hình Chọn thiệp. */
    @GetMapping(value = "/api/catalog", produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<CardCatalog> catalog() {
        return ResponseEntity.ok(catalog.getCatalog());
    }
}
