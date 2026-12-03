# Bài làm Applied AI

Họ tên: Lâm Gia Huy
Mã sinh viên: PTIT-HCM-015
Lớp:HCM-K24-CNTT1
Repository:https://github.com/2imBenne/HCM-KS24-CNTT1_AppliedAI_DanhGiaNangLuc
Công cụ AI đã dùng (ví dụ ChatGPT, Gemini, Claude, Copilot): Antigravity, Codex, Gemini

## 1. Nhật ký dùng AI

| # | Yêu cầu tôi trao đổi với AI (diễn đạt lại) | AI trả lời / sinh ra gì (tóm tắt) | Tôi giữ, sửa hay bỏ – vì sao | Cách tôi kiểm chứng (lệnh, test, kết quả) |
|---|---|---|---|---|
| 1 | Bạn đọc `TicketController.java` và `TicketService.java` giúp tôi, giải thích vì sao ticket cũ lên trước, ticket đang OPEN đóng được ngay và `resolvedAt` vẫn null khi đã RESOLVED. | Phát hiện danh sách đang sắp xếp tăng dần, bảng chuyển trạng thái cho phép OPEN -> CLOSED và `resolvedAt` được gán khi CLOSED thay vì RESOLVED. | Giữ phân tích vì đối chiếu mã nguồn thấy đúng nguyên nhân của ba hiện tượng đã nêu. | Đối chiếu từng dòng trong TicketService.java và chạy `.\gradlew.bat test`. |
| 2 | Bạn sửa giúp tôi ba lỗi trên trong `TicketService.java`, chỉ thay đổi những chỗ cần thiết và giữ luồng mở lại ticket về IN_PROGRESS. | Đổi Sort sang descending cho createdAt và id; bỏ CLOSED khỏi trạng thái kế tiếp của OPEN; đổi điều kiện gán resolvedAt thành RESOLVED. | Giữ toàn bộ bản sửa vì chỉ chạm đúng 3 chỗ lỗi, giữ nguyên logic mở lại về IN_PROGRESS đặt resolvedAt = null. | Chạy `.\gradlew.bat test` và kiểm tra lại API `GET /api/tickets`, `PATCH /api/tickets/{id}/status`. |
| 3 | Tôi cần API `POST /api/tickets/{id}/assign` để phân công nhân viên bằng email. Bạn thêm giúp tôi phần kiểm tra email, lưu chữ thường, chuyển OPEN sang IN_PROGRESS và chặn phân công khi ticket đã RESOLVED hoặc CLOSED. | Tạo `AssignTicketRequest` với `@NotBlank`, `@Email`; thêm `assign` trong `TicketService` và endpoint ở `TicketController` (chuyển OPEN sang IN_PROGRESS, lưu email chữ thường, trả 409 INVALID_STATE nếu RESOLVED/CLOSED). | Giữ thiết kế dùng `@Valid` và `BusinessException` có sẵn để đồng bộ định dạng `ApiError` toàn hệ thống; dùng `Locale.ROOT` khi lowercase. | Chạy `.\gradlew.bat test` và gọi thử `POST /api/tickets/{id}/assign` với email viết hoa, email sai và ticket đã đóng. |
| 4 | Bạn thêm giúp tôi API `GET /api/tickets/sla-breaches` để xem các ticket trễ SLA. Chỉ xét OPEN và IN_PROGRESS, tính số giờ tròn và sắp xếp ticket trễ nhiều nhất lên đầu. | Tạo `SlaBreachResponse`, định nghĩa `SLA_HOURS` (4/24/72/168) và `getSlaBreaches()` dùng `Duration.between(...).toHours()`, lọc `hoursOpen > slaHours`, sort theo `(hoursOpen - slaHours)` giảm dần rồi `id` tăng dần. | Giữ logic, bổ sung `Math.max(0L, ...)` đề phòng `createdAt` lệch tương lai và đặt `@GetMapping("/sla-breaches")` trước `/{id}` trong `TicketController`. | Chạy `.\gradlew.bat test` và gọi `GET /api/tickets/sla-breaches` kiểm tra thứ tự và giá trị `hoursOpen`, `slaHours`. |
| 5 | Bạn thêm giúp tôi API `GET /api/tickets/stats` để đếm tổng ticket và thống kê theo trạng thái, mức ưu tiên. Nhóm không có ticket vẫn trả 0; viết test để kiểm tra kết quả. | Tạo `TicketStatsResponse`, thêm `getStats()` trong `TicketService` và endpoint trong `TicketController`; bổ sung 3 test MockMvc cho dữ liệu mẫu, bảng rỗng và dữ liệu sau khi tạo/phân công ticket. | Giữ cách đếm trực tiếp từ CSDL và khởi tạo đủ 4 trạng thái, 4 mức ưu tiên bằng 0 vì không phụ thuộc số lượng hay id dữ liệu mẫu; dùng `@Transactional` để các test tự rollback. | Chạy `.\gradlew.bat test bootJar --rerun-tasks --console=plain`: `BUILD SUCCESSFUL`, cả 3 test mới và 2 test có sẵn đều xanh; kiểm tra JSON trả đúng `total`, `byStatus`, `byPriority` và đủ khóa bằng 0. |

## 2. Lỗi đã sửa (Mục 4.1)

| Lỗi | Nguyên nhân (tệp, dòng) | Cách sửa | Test chứng minh |
|---|---|---|---|
| B1 | `TicketService.java`, dòng 38: `Sort.by("createdAt").ascending().and(Sort.by("id").ascending())` sắp xếp cũ nhất lên đầu. | Đổi `.ascending()` thành `.descending()` cho cả `createdAt` và `id`. | `.\gradlew.bat test` / `GET /api/tickets` trả mới nhất trước. |
| B2 | `TicketService.java`, dòng 22: map `CHUYEN` cho phép `"OPEN"` chuyển thẳng sang `"CLOSED"`. | Bỏ `"CLOSED"` khỏi danh sách trạng thái kế tiếp của `"OPEN"`, chỉ giữ `"IN_PROGRESS"`. | `.\gradlew.bat test` / `PATCH /api/tickets/{id}/status` `OPEN` → `CLOSED` trả `409 INVALID_TRANSITION`. |
| B3 | `TicketService.java`, dòng 65: kiểm tra `moi.equals("CLOSED")` nên khi chuyển sang `RESOLVED` thì `resolvedAt` vẫn là `null`. | Đổi điều kiện thành `moi.equals("RESOLVED")` để ghi `resolvedAt` khi chuyển sang `RESOLVED`. | `.\gradlew.bat test` / `PATCH /api/tickets/{id}/status` sang `RESOLVED` có `resolvedAt` khác `null`, mở lại `IN_PROGRESS` về `null`. |

## 3. Tính năng AI POST /api/ai/triage (Mục 4.3)

### Prompt hệ thống bạn dùng (dán nguyên văn)

### Bạn xử lý thế nào khi mô hình trả sai định dạng, bịa dữ liệu, hoặc dịch vụ lỗi

### Một lần AI (trợ lý lập trình) gợi ý sai và bạn phát hiện ra
