package vn.thiep_tet_cung_vanh.home.controller;

import java.security.Principal;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.thiep_tet_cung_vanh.home.dto.HomeResponse;
import vn.thiep_tet_cung_vanh.home.dto.HomeActivity;
import vn.thiep_tet_cung_vanh.home.service.HomeActivityService;
import vn.thiep_tet_cung_vanh.home.service.HomeService;

/** REST API cho màn hình Trang chủ ({@code /}). */
@RestController
class HomeApiController {
    private final HomeService homeService;
    private final ObjectProvider<HomeActivityService> activity;

    HomeApiController(HomeService homeService, ObjectProvider<HomeActivityService> activity) {
        this.homeService = homeService;
        this.activity = activity;
    }

    /** GET /api/home trả banner, popup, nội dung giới thiệu và các hàng thiệp của Trang chủ. */
    @GetMapping(value = "/api/home", produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<HomeResponse> home() {
        return ResponseEntity.ok(homeService.getHome());
    }

    /** GET /api/home/activity cấp dữ liệu vừa mua, xếp hạng và tiến độ của tài khoản hiện tại. */
    @GetMapping("/api/home/activity")
    ResponseEntity<HomeActivity> activity(Principal principal) {
        var service = activity.getIfAvailable();
        var data = service == null ? HomeActivity.empty() : service.load(principal == null ? null : principal.getName());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(data);
    }
}
