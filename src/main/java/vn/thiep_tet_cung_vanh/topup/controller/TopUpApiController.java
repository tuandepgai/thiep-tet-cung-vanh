package vn.thiep_tet_cung_vanh.topup.controller;

import java.security.Principal;

import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpPage;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpRequest;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpView;
import vn.thiep_tet_cung_vanh.topup.service.TopUpException;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardTopUpService;
import vn.thiep_tet_cung_vanh.topup.service.TopUpService;

/** REST API cho màn hình Nạp tiền, số dư và lịch sử nạp của khách hàng. */
@RestController
@Profile("!preview")
@RequestMapping("/api/topups")
class TopUpApiController {
    private final TopUpService topUps;
    private final ScratchCardTopUpService cards;

    TopUpApiController(TopUpService topUps, ScratchCardTopUpService cards) {
        this.topUps = topUps;
        this.cards = cards;
    }

    /** POST /api/topups/scratch-card gửi thẻ từ màn Nạp tiền để đối tác xác thực. */
    @PostMapping("/scratch-card")
    ResponseEntity<TopUpView> scratchCard(Principal principal, @RequestBody ScratchCardRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(cards.submit(principal.getName(), request));
    }

    /** GET /api/topups lấy số dư và lịch sử khi khách mở màn Nạp tiền. */
    @GetMapping
    ResponseEntity<TopUpPage> history(Principal principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(topUps.load(principal.getName()));
    }

    /** POST /api/topups/qr tạo yêu cầu nạp và trả mã QR cho màn hình Nạp tiền. */
    @PostMapping("/qr")
    ResponseEntity<TopUpView> openQr(Principal principal, @RequestBody TopUpRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(topUps.openQrTopUp(principal.getName(), request));
    }

    @ExceptionHandler(TopUpException.class)
    ProblemDetail error(TopUpException failure) {
        var status = switch (failure.kind()) {
            case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case RATE_LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ProblemDetail.forStatusAndDetail(status, failure.getMessage());
    }
}
