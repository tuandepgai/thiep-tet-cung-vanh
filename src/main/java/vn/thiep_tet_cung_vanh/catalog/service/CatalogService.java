package vn.thiep_tet_cung_vanh.catalog.service;

import vn.thiep_tet_cung_vanh.catalog.dto.CardCatalog;

@FunctionalInterface
public interface CatalogService {
    CardCatalog getCatalog();
}
