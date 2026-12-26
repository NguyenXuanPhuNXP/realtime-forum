# Realtime Forum

Diễn đàn mini viết bằng Java 17, MySQL và Swing. Đây là **một project NetBeans duy nhất** (Maven); server và client là hai chức năng chạy riêng trong cùng project. Hai cửa sổ `ClientFrame` và `ServerFrame` có cặp `.java`/`.form` để NetBeans GUI Builder nhận diện. Các form theo mẫu dự án NetBeans đã tham khảo: JFrame Form, `initComponents`, tên lớp `frm...`/`Server`, tách gói Client/Server, lớp truy cập DB riêng.

## Mẫu tham khảo và lựa chọn

Đã đọc `TestSocket` (TCP, gói `Client`/`Server`, xử lý từng socket bằng thread), `BaiTap` (JFrame Form server/client), và `1708_NguyenXuanPhu` (lớp truy cập CSDL riêng). Mẫu chủ yếu dùng Ant nhưng project mới dùng Maven để NetBeans tự tải các thư viện MySQL, Gson và Tyrus; vẫn là một artifact duy nhất, không chia module. Tyrus được chọn vì hỗ trợ Jakarta WebSocket server/client trong Java, không đòi hỏi xây REST API. Swing là framework giao diện theo các form mẫu.

## Kiến trúc và giao thức

- `forum.gui`: cửa sổ client/server và launcher.
- `forum.server`: TCP server, xác thực, phân quyền, kiểm tra nội dung, ghi DB và broadcast.
- `forum.client`: kết nối WebSocket client nằm cùng lớp giao diện.
- `forum.network`: TCP client.
- `forum.database`: kết nối MySQL; `forum.model`: request/response.
- TCP dùng khung nhị phân `int32 length` big-endian rồi JSON UTF-8 (`type`, `token`, `data`); tối đa 8 MiB/request (đủ cho ảnh 5 MiB đã mã hóa Base64). Response có `ok`, `message`, `data`; kết nối nhiều client được phục vụ qua thread pool. Lệnh gồm REGISTER, LOGIN, LIST, COMMENTS, POST, COMMENT, RATE, DELETE_POST, DELETE_COMMENT, CHANGE_PASSWORD, ADMIN_DISABLE.
- WebSocket dùng handshake HTTP Upgrade chuẩn tại `/events` trên cổng TCP+1 và chỉ đẩy sự kiện JSON; không có trang HTTP/REST. Cổng WS mặc định 5051. Câu lệnh văn bản được kiểm tra riêng theo giới hạn trường; ảnh được chọn từ client, mã hóa Base64, giới hạn 5 MiB và kiểm tra ở server.
- Không dùng UDP hay API bên ngoài. Client LAN/Internet kết nối trực tiếp tới server.

## Ma trận quyền

| Thao tác | Khách | User | Admin |
|---|---:|---:|---:|
| Xem bài/bình luận/điểm | Có | Có | Có |
| Đăng bài, bình luận, trả lời, đánh giá | Không | Có | Có |
| Xóa bài/bình luận của mình | Không | Có | Có |
| Quản lý tài khoản, xóa nội dung người khác | Không | Không | Có |
| Sửa bài/duyệt bài | Không | Không | Không |

Server lấy danh tính từ token phiên ngẫu nhiên lưu phía server; role được đọc từ MySQL khi kiểm tra lệnh admin. Không tin role từ client. Bài xóa chuyển trạng thái, bình luận có cờ xóa.

## CSDL 3NF

Chạy `src/main/resources/schema.sql` bằng MySQL 8+. Các bảng độc lập theo thực thể: `roles` (vai trò), `users` (tài khoản, hash, vai trò), `post_status` (trạng thái), `posts` (tác giả/nội dung/trạng thái), `comments` (bài, tác giả, parent để tạo luồng), `ratings` (điểm hiện tại; unique post/user), `rating_history` (các lần chấm), `attachments` (tham chiếu file server, một chủ thể bài hoặc bình luận) và `audit_logs` (thao tác). Khóa ngoại bảo đảm quan hệ; CHECK giới hạn điểm 1–5 và ảnh tối đa 5 MiB.

## Cài đặt, chạy NetBeans

1. Cài JDK 17+, NetBeans có Maven, MySQL 8+.
2. NetBeans: **File > Open Project**, chọn thư mục chứa README này. Mở tab Projects, chọn project `RealtimeForum`; Maven tải các thư viện phụ thuộc.
3. Chạy `schema.sql` trong MySQL Workbench hoặc `mysql -u root -p < src/main/resources/schema.sql`.
4. Tạo user DB giới hạn quyền cho ứng dụng, ví dụ trong MySQL:

   ```sql
   CREATE USER 'forum_app'@'%' IDENTIFIED BY 'change_this_password';
   GRANT SELECT, INSERT, UPDATE, DELETE ON realtime_forum.* TO 'forum_app'@'%';
   ```

   Trước khi chia sẻ môi trường, dùng mật khẩu riêng mạnh.
5. Cấu hình biến môi trường server: `FORUM_DB_URL=jdbc:mysql://localhost:3306/realtime_forum?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC`, `FORUM_DB_USER`, `FORUM_DB_PASSWORD`; tùy chọn `FORUM_UPLOAD_DIR` (mặc định `uploads`).
6. Chạy project bằng **Run Project (F6)**. Nếu không truyền tham số, `Launcher` hiện hộp chọn **Khởi chạy Server**, **Mở đăng nhập Client** hoặc **Hủy**; server và form đăng nhập không tự mở chung.
   - Chọn **Khởi chạy Server** trên máy chủ. Màn hình Server khởi động TCP 5050 và WebSocket 5051.
   - Chọn **Mở đăng nhập Client** trên máy người dùng. Chỉ hiện form đăng nhập; người dùng nhập IP LAN của máy chủ và cổng TCP 5050.
   - Có thể cấu hình chạy thẳng trong NetBeans bằng tham số chương trình `server` hoặc `client`. `server` chỉ mở ServerFrame; `client` chỉ mở LoginFrame. Khi muốn nhiều client, chạy thêm các cấu hình `client` riêng.
7. Trang đăng nhập mặc định dùng `127.0.0.1`, TCP 5050. Từ đây mở trang đăng ký riêng; người đăng ký luôn nhận vai trò USER. Quản trị viên được cấp role bằng thao tác quản trị DB có chủ đích, không có lựa chọn admin ở biểu mẫu. Đăng nhập USER mở bảng tin; đăng nhập ADMIN mở Trung tâm quản trị.

## Demo LAN / Internet

LAN (tách máy server và client):

1. Cài Java 17+ trên các máy. Cài MySQL và cấu hình `FORUM_DB_URL`, `FORUM_DB_USER`, `FORUM_DB_PASSWORD` **chỉ trên máy server**; máy client không cần MySQL.
2. Mở project trong NetBeans trên máy server, chọn **Run Project (F6) > Khởi chạy Server**. Server bind vào `0.0.0.0`, tức tất cả giao diện mạng của máy chủ; cổng mặc định TCP 5050 và WebSocket 5051.
3. Xác định IPv4 LAN của máy chủ (Windows: `ipconfig`). Trong Windows Defender Firewall, cho phép kết nối vào TCP 5050 và 5051 trên mạng LAN/private. Không cần mở cổng MySQL cho các máy client.
4. Mở cùng project trên máy client trong NetBeans, chạy **Run Project (F6) > Mở đăng nhập Client**. Nhập IP LAN máy chủ (ví dụ `192.168.1.20`) và TCP `5050`, sau đó đăng nhập hoặc chọn chế độ khách. Client tự kết nối WebSocket cùng host tại cổng TCP + 1 (`5051`).
5. Lặp bước 4 trên các máy client khác để demo nhiều client và cập nhật realtime.

Nếu không kết nối được, kiểm tra hai máy cùng LAN, IP chưa đổi, server vẫn đang chạy, và firewall cho phép cả TCP 5050 lẫn 5051. Không dùng `127.0.0.1` trên máy client vì địa chỉ đó trỏ về chính máy client. Không mở MySQL ra LAN nếu không cần.

Internet: đặt server trên máy có IP công cộng hoặc VPS; mở/chuyển tiếp TCP 5050 và 5051, cấu hình DNS/IP công cộng trong client. Không công khai MySQL. Dùng VPN hoặc tunnel bảo mật; trước triển khai thật cần TLS cho cả TCP và WSS, quản lý secrets, giới hạn firewall và kiểm tra tải. Mẫu hiện tại dùng `ws://` và TCP thuần cho mục đích demo, không mã hóa lưu lượng.

## Ảnh, chống spam và giới hạn hiện tại

Ảnh nhận qua Base64 trong lệnh, tối đa 5 MiB; server giải mã và thử đọc ảnh bằng ImageIO trước khi ghi tên UUID vào `uploads`, MySQL chỉ lưu tham chiếu. Chỉ ảnh được giải mã hợp lệ mới nhận; triển khai thực tế cần whitelist định dạng/magic bytes, giới hạn số chiều, quét file và phục vụ file an toàn. Client có nút chọn ảnh để đính kèm bài viết hoặc bình luận; ảnh trong bài viết được tải và hiển thị trực tiếp dưới nội dung, giữ tỷ lệ và giới hạn kích thước hiển thị. Bản giao diện hiện dùng avatar chữ cái, menu bài viết theo quyền, nút thích/bình luận/chia sẻ tham chiếu, chọn sao và vùng trả lời; nút chia sẻ sao chép mã tham chiếu bài viết vào clipboard, không phát hành nội dung ra dịch vụ bên ngoài.

Server có giới hạn tần suất theo token/IP, chặn nội dung trùng gần nhau, từ khóa mẫu `spamword1`, `spamword2`, `scam`; danh sách từ khóa là ví dụ cần cấu hình phù hợp tiếng Việt. Các bộ đếm in-memory mất khi restart và lọc từ khóa có thể bỏ sót/đánh nhầm. Chúng không thay thế kiểm duyệt. Đã có đăng nhập PBKDF2-HMAC-SHA256 với salt ngẫu nhiên, prepared statements, giới hạn thông điệp và xử lý ngắt kết nối.

## Trạng thái chức năng

Ứng dụng có đăng ký/đăng nhập, đổi mật khẩu, feed, đăng bài, bình luận/trả lời, đánh giá sao, thích/bỏ thích, xóa mềm nội dung, xem ảnh, realtime push và khu vực quản trị tài khoản/bài/bình luận. Server xác thực quyền cho mọi lệnh quản trị. WebSocket đang là kênh broadcast không gắn token riêng; TCP và WS demo chưa mã hóa TLS. Bộ lọc spam/từ khóa là biện pháp cơ bản, không thay thế kiểm duyệt.





## Giao diện phiên bản hiện tại

- `LoginFrame` và `RegisterFrame` là các form Swing riêng có cặp `.java`/`.form`; đăng ký kiểm tra đầu vào và không cho chọn role.
- Tài khoản USER sau đăng nhập vào bảng tin dạng thẻ. Mỗi thẻ có tác giả, thời gian, nội dung, lượt thích, điểm trung bình, các bình luận/trả lời, phản hồi realtime và tùy chọn xem ảnh lưu trên server. Nút xóa bài/bình luận chỉ hiện với nội dung của chính tài khoản; server vẫn kiểm quyền.
- Tài khoản ADMIN được điều hướng sang `AdminFrame`, gồm các mục tài khoản, bài viết và bình luận. Lệnh `ADMIN_LIST_*` và `ADMIN_TOGGLE_USER` luôn được xác thực lại role ở server.
- Admin mở bảng tin bằng nút **Mở bảng tin**. Quản lý tài khoản đổi trạng thái khóa/mở; quản lý bài và bình luận dùng xóa mềm.
- Mỗi bài có tối đa một lượt thích cho một người dùng; nhấn lại để bỏ thích. Chạy migration `src/main/resources/migration_v2_post_likes.sql` một lần để thêm bảng `post_likes`. Migration dùng `CREATE TABLE IF NOT EXISTS`, không xóa hay sửa dữ liệu cũ. Dự án đã được cập nhật `schema.sql` cho cài đặt mới.
- Ảnh JPEG/PNG/GIF tối đa 5 MiB và 40 megapixel; server kiểm tra nội dung ảnh, không dựa vào phần mở rộng do client gửi. Tên ảnh chỉ là metadata, đường dẫn lưu dùng UUID. Lệnh tải ảnh cũng tra ID trong DB và kiểm tra đường dẫn nằm dưới thư mục upload.

## Lưu ý vận hành

- Nếu server cũ đang chạy, bấm **Dừng** trên cửa sổ server trước khi Run Project lại để tránh chiếm cổng. Mỗi máy client mở cùng project trong NetBeans, đặt tham số Run là `client`, rồi đăng nhập bằng IP LAN của máy server; cùng project Maven có thể chạy ở nhiều máy.
- Không chạy lại toàn bộ `schema.sql` trên cơ sở dữ liệu đang có chỉ để cập nhật giao diện. Với CSDL hiện hữu chỉ chạy migration v2 ở trên; sao lưu định kỳ vẫn cần thiết.
- README mô tả cấu hình mẫu. Biến môi trường hiện tại và thông tin kết nối của bạn không bị thay đổi bởi các thay đổi giao diện.


