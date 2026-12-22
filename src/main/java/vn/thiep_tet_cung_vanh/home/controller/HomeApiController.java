package vn.thiep_tet_cung_vanh.home.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.thiep_tet_cung_vanh.home.dto.HomeResponse;
import vn.thiep_tet_cung_vanh.home.service.HomeService;

/** REST API cho màn hình Trang chủ ({@code /}). */
@RestController
class HomeApiController {
    private final HomeService homeService;

    HomeApiController(HomeService homeService) {
        this.homeService = homeService;
    }

    /** GET /api/home trả banner, popup, nội dung giới thiệu và các hàng thiệp của Trang chủ. */
    @GetMapping(value = "/api/home", produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<HomeResponse> home() {
        return ResponseEntity.ok(homeService.getHome());
    }
}
