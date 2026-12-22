# Thiệp Tết cùng Vanh

Ứng dụng Spring Boot monolith trên Java 21. REST API dùng `@RestController` và trả `ResponseEntity` đồng bộ. Trang HTML, CSS và JavaScript nằm trong cùng ứng dụng và tải dữ liệu qua API. Spring Data JPA truy cập MySQL 8.4 cho cấu hình trang chủ, danh mục thiệp và tài khoản.

`GET /api/home` trả JSON gồm nội dung giới thiệu, banner, popup, thông báo đông khách và danh mục thiệp.

Mã Java chia theo chức năng `home`, `catalog` và `account`. Mỗi chức năng có `controller` cho REST API, `dto` cho dữ liệu gửi nhận, `service` cho interface và `service.impl` cho nghiệp vụ. `repository` truy cập MySQL qua Spring Data JPA, `entity` ánh xạ bảng và `configuration` chứa thiết lập theo chức năng.

Trang [Chọn thiệp](http://localhost:8080/#chon-thiep) dùng `GET /api/catalog` để lấy gói và cảnh. Ứng dụng đọc các gói và cảnh đang bật từ `card_packages` và `card_scenes`. Khi chạy profile `preview`, API dùng cùng dữ liệu khởi tạo để xem giao diện.

## Tài khoản khách hàng

Ở bản chạy với MySQL, bấm **Đăng ký** để tạo tài khoản. Tên đăng nhập dài 4–30 ký tự, gồm chữ không dấu, số, dấu chấm hoặc gạch dưới. Mật khẩu có ít nhất 8 ký tự và tối đa 72 byte.

`GET /api/auth/me` trả trạng thái tài khoản của phiên hiện tại. Đăng ký, đăng nhập và đăng xuất dùng `POST /api/auth/register`, `POST /api/auth/login` và `POST /api/auth/logout`. Trước mỗi thao tác, frontend lấy token từ `GET /api/auth/csrf` và gửi lại trong header do API trả về cùng cookie phiên.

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

Ứng dụng hiện có trang chủ, trang Chọn thiệp, xem ảnh mẫu, tìm kiếm và đăng nhập. Giỏ hàng, thanh toán, sưu tầm cá nhân, quản trị và chat sẽ được triển khai ở các đợt sau.
