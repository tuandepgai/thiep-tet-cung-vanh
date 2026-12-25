# Thiệp Tết cùng Vanh

Ứng dụng Spring Boot monolith trên Java 21. REST API dùng `@RestController` và trả `ResponseEntity` đồng bộ. Trang HTML, CSS và JavaScript nằm trong cùng ứng dụng và tải dữ liệu qua API. Spring Data JPA truy cập MySQL 8.4 cho cấu hình trang chủ, danh mục thiệp và tài khoản.

`GET /api/home` trả JSON gồm nội dung giới thiệu, banner, popup, thông báo đông khách và danh mục thiệp.

Mã Java chia theo chức năng `home`, `catalog` và `account`. Mỗi chức năng có `controller` cho REST API, `dto` cho dữ liệu gửi nhận, `service` cho interface và `service.impl` cho nghiệp vụ. `repository` truy cập MySQL qua Spring Data JPA, `entity` ánh xạ bảng và `configuration` chứa thiết lập theo chức năng.

Trang [Chọn thiệp](http://localhost:8080/#chon-thiep) dùng `GET /api/catalog` để lấy gói và cảnh. Ứng dụng đọc các gói và cảnh đang bật từ `card_packages` và `card_scenes`. Khi chạy profile `preview`, API dùng cùng dữ liệu khởi tạo để xem giao diện.

## Tài khoản khách hàng

Ở bản chạy với MySQL, bấm **Đăng ký** để tạo tài khoản. Tên đăng nhập dài 4–30 ký tự, gồm chữ không dấu, số, dấu chấm hoặc gạch dưới. Mật khẩu có ít nhất 8 ký tự và tối đa 72 byte.

`POST /api/auth/register` và `POST /api/auth/login` cấp access JWT 30 phút cùng refresh token 7 ngày trong hai cookie `HttpOnly`. Bộ lọc JWT xác thực cookie access hoặc header `Authorization: Bearer` cho REST API. `GET /api/auth/me` trả thông tin tài khoản hiện tại.

Khi mở lại trang hoặc quay lại tab sau khi JWT hết hạn, frontend gọi `POST /api/auth/refresh` nếu còn cookie refresh. Mỗi lần làm mới cấp access JWT mới và đổi refresh token, giữ nguyên mốc hết hạn 7 ngày ban đầu. MySQL chỉ lưu SHA-256 của refresh token. `POST /api/auth/logout` xóa hai cookie và thu hồi thông tin xác thực của lần đăng nhập tương ứng trong MySQL.

Trước mỗi yêu cầu POST đến API tài khoản, frontend lấy token từ `GET /api/auth/csrf` và gửi lại trong header do API trả về cùng cookie CSRF. Khóa ký JWT có thể cấu hình qua biến môi trường `JWT_SECRET` dưới dạng Base64 của ít nhất 32 byte ngẫu nhiên. Nếu để trống, ứng dụng tạo khóa mới khi khởi động và trình duyệt có thể lấy JWT mới bằng refresh token còn hạn.

## Giỏ hàng và thanh toán

Màn Chọn thiệp hỗ trợ mua ngay và thêm tối đa 20 thiệp vào giỏ. API `GET /api/checkout/balance` đọc số dư theo tài khoản. API `POST /api/checkout/quote` lấy giá và cảnh đang mở từ MySQL. API `POST /api/checkout/wallet` nhận JSON trong phần `details` và tệp chân dung trong phần `portrait` của yêu cầu multipart. Một giao dịch lưu đơn, trừ ví, ghi biên nhận và cấp cảnh. Gửi lại cùng mã yêu cầu và dữ liệu trả về biên nhận trước đó.

Thu tiền bằng số dư cần có bộ xác minh chân dung `PortraitVerifier` và trạng thái cho phép nhận đơn. QR và thẻ cào cần cấu hình đối tác thanh toán. Bài kiểm thử ví có thể chạy trên một database MySQL riêng bằng `RUN_MYSQL_CHECKOUT_TEST=true` và `DB_URL` trỏ tới database kiểm thử.

Để thử thanh toán ví trên máy phát triển, tạo file `.mysql-local/checkout.properties` với hai dòng dưới đây. OpenCV kiểm tra có đúng một khuôn mặt, kích thước, độ sáng và độ nét. Chế độ này dành cho thử ví cục bộ và chưa thay thế kiểm duyệt nội dung ảnh khi mở bán.

```properties
server.address=127.0.0.1
app.checkout.local-portrait-verification=true
```

## Nạp tiền

Trang [Nạp tiền](http://localhost:8080/#nap-tien) hiển thị số dư và lịch sử của tài khoản đang đăng nhập qua `GET /api/topups`. `POST /api/topups/qr` tạo mã QR. Ví cập nhật khi webhook SePay xác nhận giao dịch.

### Kiểm thử nạp ví bằng QR và webhook SePay trên máy local

Chạy ứng dụng với cấu hình dưới đây trong PowerShell. Cổng 8081 có thể chạy song song với bản debug ở 8080. Chế độ demo chỉ lắng nghe ở loopback. Dùng tài khoản ngân hàng mẫu và không chuyển tiền thật.

```powershell
$env:SEPAY_ENABLED = 'true'
$env:SEPAY_DEMO = 'true'
$env:SEPAY_BANK_BIN = '970436'
$env:SEPAY_ACCOUNT_NUMBER = '0000000000'
$env:SEPAY_ACCOUNT_NAME = 'TAI KHOAN TEST'
$env:SEPAY_WEBHOOK_KEY = 'local-sepay-test-key-2026-only-use-on-loopback'
.\gradlew.bat bootRun --args="--server.address=127.0.0.1 --server.port=8081"
```

Đăng nhập tại [Nạp tiền local](http://127.0.0.1:8081/#nap-tien), nhập 50.000đ rồi bấm **Tạo mã QR**. Sao chép mã giao dịch vào lệnh sau. Nếu dùng số tiền khác, sửa `transferAmount` cho khớp.

```powershell
$napReference = Read-Host 'Nhap ma giao dich TTV tren web'
$napPayload = @{
    id = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
    accountNumber = '0000000000'
    content = $napReference
    transferType = 'in'
    transferAmount = 50000
} | ConvertTo-Json
$napHeaders = @{ Authorization = 'Apikey local-sepay-test-key-2026-only-use-on-loopback' }
$napUrl = 'http://127.0.0.1:8081/api/webhooks/sepay'
Invoke-RestMethod $napUrl -Method Post -Headers $napHeaders -ContentType 'application/json' -Body $napPayload
```

Sau khi nhận `success: true`, trang tự cập nhật số dư và trạng thái trong khoảng 5 giây. Gửi lại lệnh cuối với cùng payload để kiểm tra số dư chỉ tăng một lần. Với một mã nạp mới đang chờ, gửi sai số tiền sẽ trả HTTP 409 và giữ nguyên số dư. Gửi sai khóa sẽ trả HTTP 401.

Khi thử tích hợp thật, dùng thông tin tài khoản đã liên kết trong SePay và khóa webhook riêng qua biến môi trường. Trong SePay, chọn sự kiện **Có tiền vào**, định dạng JSON và xác thực **API Key**. Đặt URL thành địa chỉ HTTPS công khai của endpoint `/api/webhooks/sepay`. [Tài liệu webhook SePay](https://docs.sepay.vn/tich-hop-webhooks.html)

### Nạp thẻ cào

`POST /api/topups/scratch-card` nhận thẻ Viettel, Vinaphone, Mobifone và Garena với mệnh giá 20.000đ, 50.000đ, 100.000đ hoặc 200.000đ. Nút gửi mở khi có bộ tích hợp `ScratchCardGateway`. Bộ tích hợp gửi mã nạp sang đối tác và chuyển kết quả đã xác thực về `ScratchCardTopUpService.settle`. Ví chỉ cộng đủ mệnh giá khi đối tác xác nhận đúng số tiền. Mã thẻ và số sê-ri không lưu trong MySQL. Lịch sử và pop-up hiển thị riêng trạng thái đang xác thực, sai mệnh giá, bị từ chối, đối tác bảo trì hoặc đã cộng tiền.

Cấu hình Partner API của Thẻ Siêu Tốt qua các biến môi trường sau:

| Biến | Giá trị |
| --- | --- |
| `THESIEUTOT_ENABLED` | `true` để bật gửi thẻ, mặc định `false` |
| `THESIEUTOT_API_URL` | `https://thesieutot.com/chargingws/v2` |
| `THESIEUTOT_PARTNER_ID` | Partner ID của kết nối đổi thẻ |
| `THESIEUTOT_PARTNER_KEY` | Partner Key của cùng kết nối, lưu trong môi trường chạy |

Để kiểm thử, bật **Sandbox** cho kết nối tương ứng trong trang quản lý Thẻ Siêu Tốt và dùng mã thẻ mẫu do đối tác cấp. Đặt **Kiểu** là **GET**. Callback URL công khai có đường dẫn `/api/webhooks/thesieutot`.

Callback xác thực chữ ký, đối chiếu sê-ri với yêu cầu đã lưu, rồi gọi lệnh `check` để lấy kết quả từ Thẻ Siêu Tốt trước khi cập nhật ví. Số tiền cộng là mệnh giá thẻ đã xác nhận. Khoản đối tác trả sau phí chỉ dùng để đối soát với đối tác. Giữ inspection tắt khi dùng ngrok vì callback GET chứa thông tin thẻ trong URL.

## Chạy với MySQL

Mở Docker Desktop, chờ Docker Engine chạy, rồi chạy từ thư mục dự án. Terminal cần dùng JDK 21.

```powershell
docker compose up -d --wait mysql
.\gradlew.bat bootRun
```

Mở [trang chủ](http://localhost:8080/). Ứng dụng tạo bảng và nhập nội dung ban đầu khi chạy lần đầu. Các lần khởi động lại giữ nội dung đã lưu. Docker Compose giữ dữ liệu MySQL trong volume `mysql-data`.

Docker Compose và ứng dụng dùng cùng tài khoản phát triển mặc định. Có thể đặt `MYSQL_USER` và `MYSQL_PASSWORD` trước lần khởi tạo volume. Nếu đổi cổng MySQL, đặt `MYSQL_PORT` cho Docker Compose và `DB_URL` cho ứng dụng, ví dụ `jdbc:mysql://127.0.0.1:3307/thiep_tet`.

## MySQL cục bộ trên Windows

Máy phát triển hiện có MySQL riêng trong `.mysql-local/`. Cơ sở dữ liệu `thiep_tet` lưu trong `.mysql-local/data/` và máy chủ lắng nghe tại `127.0.0.1:3306`. Khởi động lại MySQL từ thư mục dự án nếu tiến trình đã dừng.

```powershell
$mysqlLocal = (Resolve-Path .mysql-local).Path
Start-Process -FilePath "$mysqlLocal/mysql-8.4.13.1-winx64/bin/mysqld.exe" `
  -ArgumentList "--defaults-file=`"$mysqlLocal/my.ini`"" -WindowStyle Hidden
.\gradlew.bat bootRun
```

## Xem trước giao diện

Profile `preview` dùng nội dung khởi tạo và chạy độc lập với MySQL.

```powershell
.\gradlew.bat bootRun --args="--spring.profiles.active=preview"
```

Ứng dụng hiện có trang chủ, trang Chọn thiệp, xem ảnh mẫu, tìm kiếm, tài khoản, giỏ hàng và biểu mẫu thanh toán. Xác minh ảnh, kết nối đối tác thanh toán, giao thiệp, sưu tầm cá nhân, quản trị và chat sẽ được triển khai ở các đợt sau.
