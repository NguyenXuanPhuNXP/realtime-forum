# Nhật ký kiểm thử luồng trả lời bình luận

- Thời điểm: 2026-12-26 10:56 UTC
- Môi trường: Windows, Java 17, NetBeans 32, Maven trong NetBeans; MySQL và server local đã chạy. Mở feed với tư cách khách, chỉ đọc dữ liệu đã tồn tại.
- Phạm vi: thứ tự bình luận theo luồng, thụt lề phản hồi, thông tin bình luận cha, biên dịch project.

## Vòng 1 — xác nhận sau sửa

- Quan sát: bài có 3 bình luận hiển thị theo nhánh. Bình luận gốc đầu tiên xuất hiện trước; câu trả lời của nó được đặt ngay phía dưới, thụt vào và có dòng trích dẫn chỉ tác giả/nội dung bình luận cha; bình luận gốc tiếp theo xuất hiện sau nhánh này.
- Kết quả: không tái hiện lỗi thứ tự trả lời; không thấy tràn hoặc cắt nội dung trong vùng bình luận ở kích thước cửa sổ đã mở.
- Mã liên quan: `src/main/java/forum/gui/ClientFrame.java` — dựng cây bình luận theo parent ID bằng duyệt depth-first có thứ tự; orphan do cha đã xóa được hiển thị như mục gốc; dòng phản hồi có excerpt và tooltip đầy đủ.
- Build: NetBeans F11 (`Build (RealtimeForum)`) — `BUILD SUCCESS`; biên dịch 13 tệp Java. Maven báo không có test để chạy.
- Thao tác dữ liệu: chỉ tải feed/comment có sẵn, không đăng/xóa/sửa nội dung, không chạy script hoặc migration DB.

## Lỗi môi trường trong lượt kiểm tra

- Lệnh `mvn -DskipTests package` từ PowerShell không chạy vì `mvn` không có trong PATH và project không kèm Maven Wrapper. Không phải lỗi biên dịch của mã nguồn; đã chạy build bằng NetBeans và nhận `BUILD SUCCESS`.
- Lần chụp đầu tiên nhắm sai cửa sổ Word do cửa sổ chưa được đưa lên trước; sau khi chọn đúng cửa sổ feed, ảnh chụp đã hiển thị feed và phần trả lời để xác nhận trực quan.

## Kết luận

Không còn lỗi tái hiện được trong phạm vi luồng thứ tự, thụt lề và chỉ rõ bình luận cha sau khi sửa. Chưa thực hiện gửi comment mới/realtime giữa nhiều client trong lượt này để tránh thay đổi dữ liệu đang dùng; do đó không xác nhận lại luồng mạng bằng thao tác ghi.
