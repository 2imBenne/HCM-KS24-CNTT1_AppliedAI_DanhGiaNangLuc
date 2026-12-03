# Kiểm thử API HelpDesk

Collection dùng chung: `HelpDesk.postman_collection.json`.

## Chạy bằng Postman

1. Tại thư mục gốc dự án, chạy `./gradlew.bat bootRun` hoặc chạy `HelpDeskApplication` trong IDE.
2. Trong Postman, chọn **Import**, chọn file `postman/HelpDesk.postman_collection.json`.
3. Kiểm tra biến collection `baseUrl`, mặc định là `http://localhost:8080`, không có dấu `/` ở cuối.
4. Chọn **Run collection**, giữ nguyên thứ tự và chọn toàn bộ request, sau đó xem kết quả các test.

Collection tự tạo hai ticket và lưu ID cho các request tiếp theo. Chạy toàn bộ collection để các bước có đủ dữ liệu. Bước đọc danh sách tự chuyển qua các trang trong Collection Runner. Nếu chỉ bấm Send từng request, cần tự gửi lại bước này với số trang tiếp theo khi có nhiều hơn 50 ticket.

Mỗi lượt chạy tạo thêm hai ticket và đóng cả hai trong luồng kiểm thử. Các ticket vẫn được lưu trong H2 đến khi ứng dụng khởi động lại. Collection chỉ đổi trạng thái và phân công các ticket do chính lượt chạy đó tạo; nên chạy khi không có thao tác sửa ticket đồng thời để đối chiếu thống kê chính xác.

## Phạm vi kiểm tra

- Tạo, lấy ticket, priority mặc định, chuẩn hóa email, lọc và phân trang.
- Danh sách sắp xếp `createdAt` giảm dần, bằng nhau thì `id` giảm dần, kể cả qua nhiều trang.
- Chặn OPEN chuyển thẳng CLOSED; kiểm tra các bước hợp lệ trong vòng đời ticket.
- Ghi `resolvedAt` khi RESOLVED, xóa khi mở lại và giữ nguyên khi CLOSED; đọc lại để kiểm tra dữ liệu đã lưu.
- Phân công OPEN, đổi người phụ trách khi IN_PROGRESS, email không hợp lệ, ticket không tồn tại và trạng thái không được phân công.
- Thống kê đối chiếu với toàn bộ ticket, đủ bốn khóa trong mỗi nhóm, kể cả khi bằng 0.
- SLA đối chiếu với dữ liệu ticket và thời gian máy chủ, kiểm tra số giờ tròn, mức ưu tiên, ngưỡng SLA và thứ tự mức trễ.
- AI triage: subject/body thiếu hoặc không hợp lệ trả `400 VALIDATION_FAILED` trước khi gọi service; request hợp lệ gọi dịch vụ Chat Completions đã cấu hình và đưa bài viết trong CSDL vào system prompt. Kết quả hợp lệ được cache 10 phút theo subject/body; lỗi 429 được thử lại một lần. Cần đặt `LLM_API_KEY` khi chạy ứng dụng; test tự động dùng HTTP server giả, không gọi LLM thật.
- Bài viết hướng dẫn, lọc theo nhóm, cấu trúc lỗi 400/404/409 và kiểm tra không phát sinh 500.

Các ca CSDL rỗng, biên SLA của đủ bốn mức ưu tiên và hai ticket có cùng mức trễ được kiểm tra riêng bằng JUnit trong `src/test/java/vn/rikkei/helpdesk`.

## Chạy bằng dòng lệnh

Khi ứng dụng đang chạy, tại thư mục gốc dự án:

```powershell
npx.cmd --yes newman run postman/HelpDesk.postman_collection.json --env-var baseUrl=http://localhost:8080
```

Newman cần Node.js và cần tải gói trong lần chạy đầu. Collection không cần API key và chưa gọi chức năng AI.

## Cập nhật khi phát triển

Khi bổ sung hoặc thay đổi API, cập nhật request và test trong cùng file `HelpDesk.postman_collection.json`, chạy lại collection và ghi kết quả thực tế vào nhật ký. Giữ các request hiện có để kiểm tra lại chức năng cũ. Không lưu khóa API hoặc dữ liệu bí mật vào collection.
