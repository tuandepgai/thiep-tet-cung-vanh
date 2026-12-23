package vn.thiep_tet_cung_vanh.checkout.controller;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutQuote;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutReceipt;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutRequest;
import vn.thiep_tet_cung_vanh.checkout.service.CheckoutException;
import vn.thiep_tet_cung_vanh.checkout.service.CheckoutService;

/** REST API cho số dư trên thanh đầu trang, Giỏ hàng và hộp thoại Thanh toán. */
@RestController
@Profile("!preview")
@RequestMapping("/api/checkout")
class CheckoutApiController {
    private final CheckoutService checkout;

    CheckoutApiController(CheckoutService checkout) {
        this.checkout = checkout;
    }

    /** GET /api/checkout/balance hiển thị số dư MySQL của tài khoản đang đăng nhập. */
    @GetMapping("/balance")
    ResponseEntity<Map<String, Long>> balance(Principal principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("balanceVnd", checkout.balance(principal.getName())));
    }

    /** POST /api/checkout/quote tính tổng tiền trên server cho đơn mua ngay hoặc giỏ hàng. */
    @PostMapping("/quote")
    ResponseEntity<CheckoutQuote> quote(Principal principal, @RequestBody List<CheckoutRequest.Item> items) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(checkout.quote(principal.getName(), items));
    }

    /** POST /api/checkout/wallet nhận ảnh và xác nhận, sau đó thanh toán bằng số dư và trả biên nhận. */
    @PostMapping(value = "/wallet", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<CheckoutReceipt> pay(Principal principal, @RequestPart("details") CheckoutRequest details,
                                         @RequestPart("portrait") MultipartFile portrait) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(checkout.payWithWallet(principal.getName(), details, portrait));
    }

    @ExceptionHandler(CheckoutException.class)
    ProblemDetail checkoutError(CheckoutException error) {
        var status = switch (error.kind()) {
            case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
            case CONFLICT -> HttpStatus.CONFLICT;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ProblemDetail.forStatusAndDetail(status, error.getMessage());
    }
}
