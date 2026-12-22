package vn.thiep_tet_cung_vanh.home.service;

import vn.thiep_tet_cung_vanh.home.dto.HomeContent;

@FunctionalInterface
public interface HomeContentSource {
    HomeContent loadContent();
}
