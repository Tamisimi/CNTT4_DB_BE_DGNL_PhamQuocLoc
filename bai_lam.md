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

Em sử dụng khóa bi quan (`@Lock(LockModeType.PESSIMISTIC_WRITE)` trên `ShowtimeRepository.findByIdForUpdate`) bên trong `@Transactional` của `BookingService.create`. Khi nhiều request đặt vé vào cùng một suất chiếu, cơ sở dữ liệu khóa dòng `showtimes` tương ứng, buộc các giao dịch sau phải chờ giao dịch trước xong rồi mới đọc `available_seats` mới nhất nên không bị bán vượt.

### Cách bạn hoàn tác khi thanh toán lỗi

Phương thức `BookingService.create` được đánh dấu `@Transactional`. Khi `paymentGateway.charge(...)` ném `PaymentFailedException` (một `RuntimeException`), Spring tự động rollback toàn bộ transaction: `available_seats` giữ nguyên như ban đầu và không có dòng `bookings` nào được lưu. `GlobalExceptionHandler` trả về HTTP `402` với mã lỗi `PAYMENT_FAILED`. Đã kiểm chứng bằng test `thanhToanBiTuChoiHoanTacDuLieu` trong `BookingApiTest`.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

Lớp `BookingApiTest`:
- `datVeThanhCongVaGiamGiaGold`: kiểm tra đặt vé hợp lệ cho khách `GOLD` được giảm 10%, trả về `201`, có `paymentRef` và trừ đúng số ghế.
- `thanhToanBiTuChoiHoanTacDuLieu`: kiểm tra khi tổng tiền > 1.000.000 đồng, cổng thanh toán từ chối trả `402 PAYMENT_FAILED`, số ghế giữ nguyên và không tạo thêm vé.
- `khongDuGheTra409`: kiểm tra đặt vé khi hết ghế trả `409 NOT_ENOUGH_SEATS`.

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Cách chống bán vượt số ghế khi nhiều người đặt cùng lúc trên H2 + JPA | Dùng `@Lock(LockModeType.PESSIMISTIC_WRITE)` kết hợp `@Transactional` | Giữ vì đơn giản, dễ hiểu và tận dụng sẵn `LOCK_TIMEOUT=10000` trong `application.properties`. |
| 2 | Cách hoàn tác dữ liệu khi `FakePaymentGateway` ném `PaymentFailedException` | Đặt logic trong `@Transactional` vì `PaymentFailedException` là `RuntimeException` nên Spring tự rollback | Giữ và đã kiểm chứng bằng test `thanhToanBiTuChoiHoanTacDuLieu` trong `BookingApiTest`. |
| 3 | Viết test tự động cho API đặt vé | Dùng `MockMvc` trong `BookingApiTest` kiểm tra đặt vé, thanh toán lỗi, hết ghế | Giữ các test cơ bản, bỏ phần nâng cao để code gọn, dễ nắm rõ toàn bộ bài làm. |
