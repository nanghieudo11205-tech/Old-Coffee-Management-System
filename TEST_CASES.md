# Bộ Kịch Bản Kiểm Thử Hệ Thống Quản Lý Quán Cà Phê (Coffee Chill)

---

## 1. Phân hệ Xác thực & Phân quyền (`Auth`, `Security`, `Accounts`)

| Mã TC | Tên kịch bản | Bước thực hiện | Kết quả kỳ vọng | Loại kiểm thử |
| :--- | :--- | :--- | :--- | :--- |
| **TC-01** | Tự động băm mật khẩu Admin khi khởi động | Khởi chạy Backend khi bảng `Account` có user `admin` lưu mật khẩu dạng plain-text. | `DataInitializer` phát hiện mật khẩu chưa bắt đầu bằng `$2a$` và băm bằng `BCryptPasswordEncoder` lưu lại DB. | Integration / Manual |
| **TC-02** | Đăng nhập thành công với tài khoản hợp lệ | Nhập đúng `username`/`password` tại `/login` và gửi `POST /api/auth/login`. | Trả về HTTP `200`, kèm JWT token, `username`, `role`. Cookie lưu token; `ADMIN` chuyển về `/dashboard`, `STAFF` chuyển về `/orders`. | System / Unit |
| **TC-03** | Đăng nhập thất bại khi sai mật khẩu | Nhập sai mật khẩu hoặc tài khoản không tồn tại tại `/login`. | Trả về lỗi xác thực (HTTP `401`/`403`), hiển thị thông báo lỗi trên giao diện, không lưu token. | System |
| **TC-04** | Đăng ký tài khoản mới | Chuyển tab "Đăng ký" tại `/login`, nhập `username`, `password`, `confirmPassword` hợp lệ. | Gọi `POST /api/auth/register`, lưu mật khẩu đã băm BCrypt và gán vai trò mặc định `STAFF`. | System / Unit |
| **TC-05** | Đăng ký trùng tên đăng nhập | Đăng ký với `username` đã tồn tại trong CSDL. | Backend ném ngoại lệ `"Username already exists"`, giao diện hiển thị thông báo lỗi. | Unit / API |
| **TC-06** | Bảo vệ route khi chưa đăng nhập | Truy cập trực tiếp `/dashboard` hoặc gọi `GET /api/orders` không đính kèm JWT header. | Backend trả HTTP `401`/`403`; interceptor trong `axios.ts` / `api-client.ts` xóa cookie và điều hướng về `/login`. | System / Security |
| **TC-07** | Phân quyền `STAFF` không truy cập chức năng `ADMIN` | Đăng nhập bằng tài khoản `STAFF`, quan sát Sidebar và thử gọi `GET /api/accounts` hoặc `GET /api/revenue/stats`. | Sidebar ẩn các mục quản trị và Chatbot AI; Backend trả HTTP `403 Forbidden`. | Security / System |
| **TC-08** | Đăng nhập Google với token rỗng | Gửi `POST /api/auth/google` với `idToken` rỗng hoặc toàn khoảng trắng. | `AuthService.loginWithGoogle` ném `IllegalArgumentException`. | Unit |

---

## 2. Phân hệ Quản lý Sản phẩm (`Products`, `Categories`)

| Mã TC | Tên kịch bản | Bước thực hiện | Kết quả kỳ vọng | Loại kiểm thử |
| :--- | :--- | :--- | :--- | :--- |
| **TC-09** | Lấy danh sách sản phẩm đang kinh doanh | Truy cập `/products` hoặc gọi `GET /api/products?page=0&size=10`. | Chỉ trả về các sản phẩm có `isAvailable = true` (ẩn các sản phẩm đã xóa mềm). | Unit / System |
| **TC-10** | Tìm kiếm sản phẩm theo tên | Nhập từ khóa (ví dụ `"cà phê"`) vào ô tìm kiếm tại `/products`. | Gọi `GET /api/products?search=...`, trả về các sản phẩm còn kinh doanh khớp tên (không phân biệt hoa thường). | Unit / System |
| **TC-11** | Thêm mới sản phẩm có ảnh | Bấm "+ Thêm Sản Phẩm", nhập tên, giá, danh mục, chọn file ảnh và lưu. | Ảnh được upload lên Cloudinary trả về `secure_url`, lưu bản ghi `Product` mới vào DB và cập nhật bảng. | Unit / System |
| **TC-12** | Cập nhật thông tin & giá sản phẩm | Chọn icon sửa trên một sản phẩm, đổi giá bán và lưu. | Bản ghi `Product` cập nhật giá mới; giá trên các `OrderDetail` cũ không bị thay đổi theo. | System |
| **TC-13** | Xóa mềm sản phẩm (Soft Delete) | Bấm icon xóa trên sản phẩm đã từng nằm trong hóa đơn cũ. | `ProductService.deleteProduct` đặt `isAvailable = false` (không xóa vật lý khỏi DB); hóa đơn cũ vẫn hiển thị bình thường. | Unit / System |

---

## 3. Phân hệ Quản lý Sơ đồ Bàn (`CafeTable`)

| Mã TC | Tên kịch bản | Bước thực hiện | Kết quả kỳ vọng | Loại kiểm thử |
| :--- | :--- | :--- | :--- | :--- |
| **TC-14** | Hiển thị sơ đồ bàn loại trừ bàn đã xóa | Truy cập `/tables` hoặc gọi `GET /api/tables`. | `CafeTableService.getAllTables` chỉ trả về các bàn có `status != "DELETED"`. | Unit / System |
| **TC-15** | Thêm bàn mới | Bấm "+ Thêm Bàn Mới" tại `/tables`, nhập tên bàn và lưu. | Gọi `POST /api/tables`, bàn mới xuất hiện trên sơ đồ với trạng thái `AVAILABLE` ("BÀN TRỐNG"). | System |
| **TC-16** | Đổi tên bàn đang trống | Mở menu 3 chấm trên bàn `AVAILABLE`, chọn Sửa và nhập tên mới chưa trùng. | Tên bàn được cập nhật thành công và hiển thị lại trên sơ đồ. | Unit / System |
| **TC-17** | Chặn sửa tên bàn bị trùng | Sửa tên bàn thành tên đang tồn tại ở bàn khác chưa bị xóa. | Backend ném ngoại lệ `"Tên bàn đã tồn tại"`, không cho phép cập nhật. | Unit / System |
| **TC-18** | Chặn sửa/xóa bàn đang có khách | Thực hiện sửa hoặc xóa trên bàn có trạng thái `OCCUPIED`. | Backend ném `"Bàn đang có khách. Không thể sửa hoặc xóa"`, giao diện báo lỗi và giữ nguyên bàn. | Unit / System |
| **TC-19** | Xóa mềm bàn đang trống | Mở menu 3 chấm trên bàn `AVAILABLE`, chọn Xóa và xác nhận. | Bàn chuyển `status = "DELETED"`, ẩn khỏi `/tables` và `/orders`, hóa đơn cũ giữ nguyên liên kết. | Unit / System |

---

## 4. Phân hệ Đặt hàng POS & Quản lý Đơn hàng (`Orders`)

| Mã TC | Tên kịch bản | Bước thực hiện | Kết quả kỳ vọng | Loại kiểm thử |
| :--- | :--- | :--- | :--- | :--- |
| **TC-20** | Validation khi chưa chọn bàn hoặc giỏ hàng rỗng | Tại `/orders`, bấm nút xác nhận khi chưa chọn bàn hoặc chưa có món. | Không gửi API tạo đơn; hệ thống cảnh báo người dùng chọn đủ bàn và món. | System |
| **TC-21** | Đặt món thành công (Tạo đơn `PENDING`) | Chọn bàn trống, thêm các món vào giỏ hàng, chỉnh số lượng, bấm **"Xác nhận đặt hàng"**. | Gọi `POST /api/orders`, tạo `Orders` với `status = "PENDING"`, tính đúng `totalAmount`, lưu `OrderDetail`, chuyển bàn thành `OCCUPIED`. | Unit / System |
| **TC-22** | Thanh toán đơn hàng tại Sơ đồ bàn | Tại `/tables`, bấm vào bàn đang `OCCUPIED` và xác nhận thanh toán. | Gọi `PUT /api/orders/{id}/checkout`, đơn chuyển `PAID`, bàn trở về `AVAILABLE`. | Unit / System |
| **TC-23** | Đổi bàn cho đơn hàng đang phục vụ | `ADMIN` vào `/order-history`, sửa đơn `PENDING` từ bàn A sang bàn B. | `OrderService.updateOrder` trả bàn A về `AVAILABLE` và chuyển bàn B sang `OCCUPIED`. | Unit / System |
| **TC-24** | Hủy hoặc xóa đơn hàng đang phục vụ | `ADMIN` chuyển trạng thái đơn `PENDING` sang `CANCELLED` hoặc xóa đơn `PENDING`. | Bàn gắn với đơn được giải phóng về `AVAILABLE`. | Unit / System |
| **TC-25** | Nhân viên xem lịch sử đơn hàng | Đăng nhập `STAFF`, truy cập `/staff-orders`, lọc theo trạng thái / tìm kiếm. | Hiển thị danh sách đơn hàng và modal xem chi tiết món, không có quyền sửa/xóa đơn. | System |

---

## 5. Phân hệ Thống kê Doanh thu & Trợ lý AI (`Dashboard`, `AI Assistant`)

| Mã TC | Tên kịch bản | Bước thực hiện | Kết quả kỳ vọng | Loại kiểm thử |
| :--- | :--- | :--- | :--- | :--- |
| **TC-26** | Thống kê doanh thu trên Dashboard | Đăng nhập `ADMIN`, truy cập `/dashboard`. | Hiển thị tổng doanh thu, tổng đơn, tổng sản phẩm và biểu đồ kết hợp Doanh thu + Số đơn hàng chỉ tính trên các đơn `PAID`. | System / API |
| **TC-27** | Trợ lý AI phân tích dựa trên dữ liệu thực | `ADMIN` vào `/ai-assistant`, hỏi: *"Món nào bán chạy nhất và doanh thu hiện tại là bao nhiêu?"*. | Client tải dữ liệu từ `/orders`, `/products`, `/orders/top-products`, gửi kèm `contextData` tới `/api/chat` gọi `gemini-2.5-flash` và trả về phân tích đúng số liệu. | System |
| **TC-28** | Xử lý lỗi khi thiếu hoặc sai `GEMINI_API_KEY` | Gửi request tới `POST /api/chat` khi chưa cấu hình key hợp lệ. | Route `/api/chat` bắt lỗi và trả HTTP `500` với thông báo thân thiện, giao diện chatbot không bị sập trang. | System |

---

## 6. Bộ Kiểm thử Tự động (Unit Tests - JUnit 5 + Mockito)

Các file kiểm thử đơn vị đã được cài đặt trong `backend/src/test/java/com/qlcafe/backend/service/`:
- `OrderServiceTest.java`: Kiểm thử luồng tạo đơn `PENDING`, gán tài khoản đăng nhập, thanh toán `PAID`, đổi bàn, hủy đơn, tính lại tổng tiền khi cập nhật món, xóa đơn và xử lý không tìm thấy đơn.
- `CafeTableServiceTest.java`: Kiểm thử lọc bàn `DELETED`, đổi tên bàn trống, chặn sửa/xóa bàn `OCCUPIED`, chặn trùng tên bàn, xóa mềm bàn.
- `ProductServiceTest.java`: Kiểm thử phân trang/tìm kiếm sản phẩm còn bán, tạo sản phẩm có/không có ảnh Cloudinary, xóa mềm `isAvailable = false`.
- `AuthServiceTest.java`: Kiểm thử đăng ký (mã hóa BCrypt, gán role `STAFF`, chặn trùng username), đăng nhập sinh JWT, và kiểm tra đầu vào đăng nhập Google.

Lệnh chạy kiểm thử đơn vị Backend:
```bash
cd backend
./mvnw test -Dtest="*ServiceTest"
```

or 
.\backend\mvnw.cmd -f backend\pom.xml test "-Dtest=*ServiceTest"
