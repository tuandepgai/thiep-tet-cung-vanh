package vn.thiep_tet_cung_vanh.checkout.service;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutQuote;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutReceipt;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutRequest;

public interface CheckoutService {
    long balance(String username);
    CheckoutQuote quote(String username, List<CheckoutRequest.Item> items);
    CheckoutReceipt payWithWallet(String username, CheckoutRequest request, MultipartFile portrait);
}
