# Realtime Forum

Diễn đàn mini viết bằng Java 17, MySQL và Swing. Đây là **một project NetBeans duy nhất** (Maven); server và client là hai chức năng chạy riêng trong cùng project. Các form `frmLogin`, `frmRegister`, `frmClient`, `frmAdmin` và `frmServer` có cặp `.java`/`.form` để NetBeans GUI Builder nhận diện. Các form theo mẫu dự án NetBeans đã tham khảo: JFrame Form, `initComponents`, tên lớp theo quy ước `frm...`, tách gói Client/Server, lớp truy cập DB riêng.

## Mẫu tham khảo và lựa chọn

Đã đọc `TestSocket` (TCP, gói `Client`/`Server`, xử lý từng socket bằng thread), `BaiTap` (JFrame Form server/client), và `1708_NguyenXuanPhu` (lớp truy cập CSDL riêng). Mẫu chủ yếu dùng Ant nhưng project mới dùng Maven để NetBeans tự tải các thư viện MySQL, Gson và Tyrus; vẫn là một artifact duy nhất, không chia module. Tyrus được chọn vì hỗ trợ Jakarta WebSocket server/client trong Java, không đòi hỏi xây REST API. Swing là framework giao diện theo các form mẫu.

## Kiến trúc và giao thức

- `forum.gui`: cửa sổ client/server và launcher.
- `forum.server`: TCP server, xác thực, phân quyền, kiểm tra nội dung, ghi DB và broadcast.
- `forum.client`: kết nối WebSocket client nằm cùng lớp giao diện.
- `forum.network`: TCP client.
- `forum.database`: kết nối MySQL; `forum.model`: request/response.
- TCP dùng khung nhị phân `int32 length` big-endian rồi JSON UTF-8 (`type`, `token`, `data`), tối đa 8 MiB/request. Tệp đính kèm được mã hóa Base64 và giới hạn 5 MiB trước khi mã hóa. Response có `ok`, `message`, `data`. Thread pool phục vụ nhiều kết nối. Lệnh gồm REGISTER, LOGIN, LIST, COMMENTS, POST, COMMENT, RATE, DELETE_POST, DELETE_COMMENT, CHANGE_PASSWORD, ADMIN_DISABLE.
- WebSocket dùng handshake HTTP Upgrade chuẩn tại `/events` trên cổng TCP+1 để đẩy sự kiện JSON. Cổng WS mặc định 5051. Server kiểm tra giới hạn của từng trường văn bản và nội dung tệp đính kèm.
- Không dùng UDP hay API bên ngoài. Client LAN/Internet kết nối trực tiếp tới server.

## Ma trận quyền

| Thao tác | Khách | User | Admin |
|---|---:|---:|---:|
| Xem bài/bình luận/điểm | Có | Có | Có |
| Đăng bài, bình luận, trả lời, đánh giá | Không | Có | Có |
| Xóa bài/bình luận của mình | Không | Có | Có |
| Quản lý tài khoản, xóa nội dung người khác | Không | Không | Có |
| Sửa nội dung bài viết của mình | Không | Có | Có |
| Báo cáo và lưu bài viết | Không | Có | Có |
| Xem thông báo của mình | Không | Có | Có |
| Ghim, bỏ ghim và xử lý báo cáo | Không | Không | Có |

Server lấy danh tính từ token phiên ngẫu nhiên lưu phía server; role được đọc từ MySQL khi kiểm tra lệnh admin. Không tin role từ client. Bài xóa chuyển trạng thái, bình luận có cờ xóa.

## CSDL 3NF

Chạy `src/main/resources/schema.sql` bằng MySQL 8+. Các bảng độc lập theo thực thể: `roles` (vai trò), `users` (tài khoản, hash, vai trò), `post_status` (trạng thái), `posts` (tác giả/nội dung/trạng thái), `comments` (bài, tác giả, parent để tạo luồng), `ratings` (điểm hiện tại; unique post/user), `rating_history` (các lần chấm), `attachments` (tham chiếu file server, một chủ thể bài hoặc bình luận) và `audit_logs` (thao tác). Khóa ngoại bảo đảm quan hệ; CHECK giới hạn điểm 1–5 và ảnh tối đa 5 MiB.

## Cài đặt, chạy NetBeans

1. Cài JDK 17+, NetBeans có Maven, MySQL 8+.
2. NetBeans: **File > Open Project**, chọn thư mục chứa README này. Mở tab Projects, chọn project `RealtimeForum`; Maven tải các thư viện phụ thuộc.
3. Chạy `schema.sql` trong MySQL Workbench hoặc `mysql -u root -p < src/main/resources/schema.sql`.
   Với cơ sở dữ liệu đã có, chạy `migration_v3_post_features.sql` bằng tài khoản MySQL có quyền tạo bảng. Nếu cơ sở dữ liệu chưa có bảng `post_likes`, chạy `migration_v2_post_likes.sql` trước. Hai migration có thể chạy lại an toàn.
4. Tạo user DB giới hạn quyền cho ứng dụng, ví dụ trong MySQL:

   ```sql
   CREATE USER 'forum_app'@'%' IDENTIFIED BY 'change_this_password';
   GRANT SELECT, INSERT, UPDATE, DELETE ON realtime_forum.* TO 'forum_app'@'%';
   ```

   Trước khi chia sẻ môi trường, dùng mật khẩu riêng mạnh.
5. Cấu hình biến môi trường server: `FORUM_DB_URL=jdbc:mysql://localhost:3306/realtime_forum?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC`, `FORUM_DB_USER`, `FORUM_DB_PASSWORD`; tùy chọn `FORUM_UPLOAD_DIR` (mặc định `uploads`).
6. Chạy **Run Project (F6)** để mở riêng form đăng nhập Client. F6 không khởi động server. Để chạy Server riêng trong NetBeans, mở `ServerLauncher.java` trong `forum.gui`, nhấn chuột phải và chọn **Run File** (Shift+F6). Server mở TCP 5050 và WebSocket 5051. Có thể dùng `Launcher` với tham số `server` để mở server-only hoặc `client` để mở login-only.
7. Trang đăng nhập mặc định dùng `127.0.0.1`, TCP 5050. Từ đây mở trang đăng ký riêng; người đăng ký luôn nhận vai trò USER. Quản trị viên được cấp role bằng thao tác quản trị DB có chủ đích, không có lựa chọn admin ở biểu mẫu. Đăng nhập USER mở bảng tin; đăng nhập ADMIN mở Trung tâm quản trị.

## Demo LAN / Internet

LAN (tách máy server và client):

1. Cài Java 17+ trên các máy. Cài MySQL và cấu hình `FORUM_DB_URL`, `FORUM_DB_USER`, `FORUM_DB_PASSWORD` **chỉ trên máy server**; máy client không cần MySQL.
2. Mở project trong NetBeans trên máy server, mở `ServerLauncher.java` rồi chọn **Run File (Shift+F6)**. Server bind vào `0.0.0.0` (mọi giao diện mạng), TCP 5050 và WebSocket 5051.
3. Xác định IPv4 LAN máy chủ bằng `ipconfig`. Trong Windows Defender Firewall, cho phép inbound TCP 5050 và 5051 trên mạng Private. Không cần mở MySQL ra LAN.
4. Trên máy client, mở cùng project và nhấn **Run Project (F6)** để chỉ mở form đăng nhập. Nhập IP LAN máy chủ (ví dụ `192.168.1.20`) và cổng TCP `5050`; WebSocket dùng cùng host ở cổng `5051`.
5. Lặp lại bước 4 trên các máy client khác để demo realtime.

Nếu không kết nối được, kiểm tra hai máy cùng LAN, IP chưa đổi, server còn chạy và firewall cho phép cả hai cổng. Không nhập `127.0.0.1` trên máy client vì địa chỉ đó trỏ về chính máy client.

Internet: đặt server trên máy có IP công cộng hoặc VPS; mở/chuyển tiếp TCP 5050 và 5051, cấu hình DNS/IP công cộng trong client. Không công khai MySQL. Dùng VPN hoặc tunnel bảo mật; trước triển khai thật cần TLS cho cả TCP và WSS, quản lý secrets, giới hạn firewall và kiểm tra tải. Mẫu hiện tại dùng `ws://` và TCP thuần cho mục đích demo, không mã hóa lưu lượng.

## Tệp đính kèm, chống spam và giới hạn hiện tại

Bài viết có thể đính kèm một ảnh JPEG, PNG, GIF hoặc video MP4, tối đa 5 MiB mỗi tệp. Bình luận hỗ trợ đính kèm ảnh. Server kiểm tra nội dung tệp rồi lưu bằng tên UUID trong `uploads`. MySQL lưu thông tin tham chiếu. Nút **Phát video** mở trình phát trong ứng dụng. Dùng MP4 mã hóa H.264 và âm thanh AAC nếu có. Khi build lần đầu Maven tải các thư viện JavaFX cần cho trình phát. Nút chia sẻ sao chép mã tham chiếu bài viết vào clipboard.

Server có giới hạn tần suất theo token/IP, chặn nội dung trùng gần nhau, từ khóa mẫu `spamword1`, `spamword2`, `scam`; danh sách từ khóa là ví dụ cần cấu hình phù hợp tiếng Việt. Các bộ đếm in-memory mất khi restart và lọc từ khóa có thể bỏ sót/đánh nhầm. Chúng không thay thế kiểm duyệt. Đã có đăng nhập PBKDF2-HMAC-SHA256 với salt ngẫu nhiên, prepared statements, giới hạn thông điệp và xử lý ngắt kết nối.

## Trạng thái chức năng

Ứng dụng có đăng ký/đăng nhập, đổi mật khẩu, feed, đăng bài, bình luận/trả lời, đánh giá sao, thích/bỏ thích, xóa mềm nội dung, xem ảnh, realtime push và khu vực quản trị tài khoản/bài/bình luận. Server xác thực quyền cho mọi lệnh quản trị. WebSocket đang là kênh broadcast không gắn token riêng; TCP và WS demo chưa mã hóa TLS. Bộ lọc spam/từ khóa là biện pháp cơ bản, không thay thế kiểm duyệt.





## Giao diện phiên bản hiện tại

- `frmLogin` và `frmRegister` là các form Swing riêng có cặp `.java`/`.form`; đăng ký kiểm tra đầu vào và không cho chọn role.
- Tài khoản USER sau đăng nhập vào bảng tin dạng thẻ. Mỗi thẻ có tác giả, thời gian, nội dung, lượt thích, điểm trung bình, các bình luận/trả lời, phản hồi realtime và tùy chọn xem ảnh lưu trên server. Nút xóa bài/bình luận chỉ hiện với nội dung của chính tài khoản; server vẫn kiểm quyền.
- Tài khoản ADMIN được điều hướng sang `frmAdmin`, gồm các mục tài khoản, bài viết và bình luận. Lệnh `ADMIN_LIST_*` và `ADMIN_TOGGLE_USER` luôn được xác thực lại role ở server.
- Admin mở bảng tin bằng nút **Mở bảng tin** và quay lại bằng nút **Về quản trị**. **Khóa tài khoản** chặn đăng nhập và các thao tác yêu cầu xác thực. **Mở khóa tài khoản** khôi phục quyền truy cập với tài khoản và dữ liệu cũ. Quản lý bài và bình luận dùng xóa mềm.
- Menu **Tùy chọn** của bài viết có các thao tác chỉnh sửa, báo cáo, lưu hoặc ghim theo quyền của tài khoản. Trong màn hình chỉnh sửa, tác giả có thể xem ảnh hoặc mở video của tệp hiện tại và tệp mới trước khi lưu. Có thể đăng bài chỉ gồm ảnh hoặc video. Bài ghim nằm đầu bảng tin và admin xử lý báo cáo trong tab **Báo cáo**.
- Mục **Đã lưu** hiển thị bài đã lưu riêng của tài khoản. Mục **Thông báo** hiển thị lượt thích, bình luận trên bài của bạn và câu trả lời cho bình luận của bạn. Bạn có thể mở bài hoặc đánh dấu đã đọc ngay từ danh sách.
- Mỗi bài có tối đa một lượt thích cho một người dùng; nhấn lại để bỏ thích. Chạy migration `src/main/resources/migration_v2_post_likes.sql` một lần để thêm bảng `post_likes`. Migration dùng `CREATE TABLE IF NOT EXISTS`, không xóa hay sửa dữ liệu cũ. Dự án đã được cập nhật `schema.sql` cho cài đặt mới.
- Ảnh JPEG/PNG/GIF tối đa 5 MiB và 40 megapixel; server kiểm tra nội dung ảnh, không dựa vào phần mở rộng do client gửi. Tên ảnh chỉ là metadata, đường dẫn lưu dùng UUID. Lệnh tải ảnh cũng tra ID trong DB và kiểm tra đường dẫn nằm dưới thư mục upload.

## Lưu ý vận hành

- Nếu server cũ đang chạy, bấm **Dừng** trước khi khởi chạy server lần nữa để tránh chiếm cổng. Mỗi máy client chạy F6; máy chủ chạy riêng `ServerLauncher.java` bằng Shift+F6.
- Với cơ sở dữ liệu hiện hữu, dùng tệp migration tương ứng để thêm các bảng còn thiếu. `schema.sql` dành cho cài đặt mới.
- README mô tả cấu hình mẫu. Biến môi trường hiện tại và thông tin kết nối của bạn không bị thay đổi bởi các thay đổi giao diện.


