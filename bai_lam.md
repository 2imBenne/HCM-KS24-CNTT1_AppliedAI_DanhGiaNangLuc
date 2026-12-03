# Bài làm Applied AI

Họ tên:
Mã sinh viên:
Lớp:
Repository:
Công cụ AI đã dùng (ví dụ ChatGPT, Gemini, Claude, Copilot):

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|---|---|---|---|
| 1 | Đọc TicketController.java và TicketService.java rồi giải thích luồng GET /api/tickets và PATCH /api/tickets/{id}/status, chỉ ra nguyên nhân 3 lỗi B1, B2, B3. | Chỉ ra B1 do Sort ascending ở dòng 38, B2 do map CHUYEN cho phép OPEN -> CLOSED ở dòng 22, B3 do gán resolvedAt khi moi là CLOSED thay vì RESOLVED ở dòng 65. | Giữ phân tích vì khớp hoàn toàn với mã nguồn và đặc tả API mục 3.4. | Đối chiếu từng dòng trong TicketService.java và chạy `.\gradlew.bat test`. |
| 2 | Sửa tối thiểu 3 lỗi B1, B2, B3 trong TicketService.java theo đúng đặc tả. | Đổi Sort sang descending cho createdAt và id; bỏ CLOSED khỏi trạng thái kế tiếp của OPEN; đổi điều kiện gán resolvedAt thành RESOLVED. | Giữ toàn bộ bản sửa vì chỉ chạm đúng 3 chỗ lỗi, giữ nguyên logic mở lại về IN_PROGRESS đặt resolvedAt = null. | Chạy `.\gradlew.bat test` và kiểm tra lại API `GET /api/tickets`, `PATCH /api/tickets/{id}/status`. |
| 3 | Dựa theo TicketController và GlobalExceptionHandler có sẵn, viết API POST /api/tickets/{id}/assign theo đặc tả mục 4.2.1. | Tạo `AssignTicketRequest` với `@NotBlank`, `@Email`; thêm `assign` trong `TicketService` và endpoint ở `TicketController` (chuyển OPEN sang IN_PROGRESS, lưu email chữ thường, trả 409 INVALID_STATE nếu RESOLVED/CLOSED). | Giữ thiết kế dùng `@Valid` và `BusinessException` có sẵn để đồng bộ định dạng `ApiError` toàn hệ thống; dùng `Locale.ROOT` khi lowercase. | Chạy `.\gradlew.bat test` và gọi thử `POST /api/tickets/{id}/assign` với email viết hoa, email sai và ticket đã đóng. |
| 4 |  |  |  |  |
| 5 |  |  |  |  |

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
