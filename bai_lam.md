# Bài làm CinemaBox – Database + Backend

Họ tên:
Mã sinh viên:
Lớp:

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/showtimes/{id}
- [x] F1  - [x] F2  - [x] F3  - [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Em sử dụng khóa bi quan ở tầng cơ sở dữ liệu (`@Lock(LockModeType.PESSIMISTIC_WRITE)` trên `ShowtimeRepository.findByIdForUpdate`) bên trong `@Transactional` của `BookingService.create`. Khi nhiều request đặt vé vào cùng một suất chiếu, H2 sẽ khóa dòng `showtimes` tương ứng (`SELECT ... FOR UPDATE`), buộc các giao dịch sau phải chờ giao dịch trước commit hoặc rollback rồi mới đọc `available_seats` mới nhất. Đồng thời thêm ràng buộc `CHECK (available_seats >= 0)` trong `schema.sql` làm lớp bảo vệ cuối cùng ở DB. Đã kiểm chứng bằng test đồng thời `datVeDongThoiKhongBanVuotSoGhe` trong `BookingApiTest`.

### Cách bạn hoàn tác khi thanh toán lỗi

Phương thức `BookingService.create` được đánh dấu `@Transactional`. Khi `paymentGateway.charge(...)` ném `PaymentFailedException` (một `RuntimeException`), Spring tự động rollback toàn bộ transaction: số ghế `available_seats` của suất chiếu được giữ nguyên và không có bản ghi `bookings` nào được lưu. `GlobalExceptionHandler` bắt `PaymentFailedException` và trả về HTTP `402` với mã lỗi `PAYMENT_FAILED`.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

Lớp `BookingApiTest`:
- `datVeThanhCongVaGiamGiaGold`: kiểm tra đặt vé hợp lệ cho khách `GOLD` được giảm 10%, trả về `201`, có `paymentRef` và trừ đúng số ghế.
- `thanhToanBiTuChoiHoanTacDuLieu`: kiểm tra khi tổng tiền > 1.000.000 đồng, cổng thanh toán từ chối trả `402 PAYMENT_FAILED`, số ghế giữ nguyên và không tạo thêm vé.
- `khongDuGheTra409`: kiểm tra đặt vé vượt quá số ghế còn trống trả `409 NOT_ENOUGH_SEATS`.
- `huyVeHoanLaiGheVaChanHuyLai`: kiểm tra `POST /api/bookings/{id}/cancel` chuyển trạng thái sang `CANCELLED`, trả lại ghế, và huỷ lần 2 trả `409 INVALID_STATE`.
- `datVeDongThoiKhongBanVuotSoGhe`: chạy nhiều luồng đồng thời đặt vào cùng một suất chiếu, xác nhận không bán vượt số ghế và số ghế còn lại bằng 0.

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Cách chống bán vượt số ghế khi nhiều người đặt cùng lúc trên H2 + JPA | Dùng `@Lock(LockModeType.PESSIMISTIC_WRITE)` kết hợp `@Transactional` và `CHECK (available_seats >= 0)` | Giữ toàn bộ vì đơn giản, dễ hiểu, tận dụng sẵn `LOCK_TIMEOUT=10000` trong `application.properties` và đã kiểm chứng qua `BookingApiTest.datVeDongThoiKhongBanVuotSoGhe`. |
| 2 | Cách hoàn tác dữ liệu khi `FakePaymentGateway` ném `PaymentFailedException` | Đặt toàn bộ logic trong `@Transactional` vì `PaymentFailedException` kế thừa `RuntimeException` nên Spring tự rollback | Giữ, đồng thời viết test `thanhToanBiTuChoiHoanTacDuLieu` để xác nhận số ghế và số lượng vé không thay đổi khi trả `402`. |
| 3 | Viết unit/integration test cho API đặt vé và chạy đồng thời | Dùng `MockMvc` + `ExecutorService` + `CountDownLatch` trong `BookingApiTest` | Giữ cấu trúc test rõ ràng, dùng `showtime` riêng cho từng test để không ảnh hưởng lẫn nhau và chạy `mvn test` xanh toàn bộ. |
