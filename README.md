# DIEMDANHBANGKHUONMAT

# ỨNG DỤNG ĐIỂM DANH BẰNG KHUÔN MẶT

## 1. Giới thiệu

**Ứng dụng điểm danh bằng khuôn mặt** là hệ thống hỗ trợ tự động hóa quá trình điểm danh sinh viên trong môi trường học tập bằng công nghệ nhận diện khuôn mặt.

Thay vì sử dụng phương pháp điểm danh thủ công, sinh viên có thể sử dụng camera để hệ thống nhận diện khuôn mặt và tự động ghi nhận thông tin điểm danh.

Hệ thống giúp:

* Giảm thời gian điểm danh.
* Hạn chế điểm danh hộ.
* Quản lý thông tin điểm danh tập trung.
* Theo dõi lịch sử điểm danh của sinh viên.
* Hỗ trợ giảng viên quản lý tình trạng chuyên cần.


# 2. Mục tiêu của dự án

Dự án được xây dựng nhằm:

* Xây dựng hệ thống điểm danh tự động bằng khuôn mặt.
* Nhận diện chính xác sinh viên thông qua camera.
* Tự động lưu thời gian điểm danh.
* Quản lý lớp học và danh sách sinh viên.
* Hỗ trợ giảng viên theo dõi tình trạng điểm danh.
* Cho phép sinh viên xem lịch sử điểm danh.
* Giảm thao tác thủ công trong quá trình quản lý điểm danh.


# 3. Đối tượng sử dụng

Hệ thống gồm 3 nhóm người dùng chính:

### 👨‍🎓 Sinh viên

Sinh viên sử dụng hệ thống để:

* Đăng nhập.
* Đăng ký thông tin cá nhân.
* Đăng ký khuôn mặt.
* Điểm danh bằng khuôn mặt.
* Xem trạng thái điểm danh.
* Xem lịch sử điểm danh.

### 👨‍🏫 Giảng viên

Giảng viên sử dụng hệ thống để:

* Quản lý lớp học.
* Quản lý danh sách sinh viên.
* Tạo buổi học.
* Mở phiên điểm danh.
* Theo dõi sinh viên đã điểm danh.
* Kiểm tra sinh viên chưa điểm danh.
* Xem thống kê điểm danh.
* Chỉnh sửa kết quả điểm danh khi cần thiết.

### 👨‍💻 Quản trị viên

Quản trị viên có quyền:

* Quản lý tài khoản người dùng.
* Quản lý sinh viên.
* Quản lý giảng viên.
* Quản lý lớp học.
* Quản lý dữ liệu hệ thống.
* Phân quyền người dùng.


# 4. Các tính năng chính

## 4.1. Đăng nhập và đăng xuất

Người dùng đăng nhập bằng tài khoản được cấp.

Hệ thống xác thực tài khoản và phân quyền dựa trên vai trò:

* Sinh viên.
* Giảng viên.
* Quản trị viên.


## 4.2. Đăng ký thông tin sinh viên

Hệ thống lưu thông tin sinh viên như:

* Mã sinh viên.
* Họ và tên.
* Ngày sinh.
* Lớp.
* Email.
* Số điện thoại.
* Tài khoản đăng nhập.


## 4.3. Đăng ký khuôn mặt

Sinh viên thực hiện đăng ký dữ liệu khuôn mặt trước khi sử dụng chức năng điểm danh.

Quy trình:

```text
Đăng nhập
   ↓
Đăng ký khuôn mặt
   ↓
Camera thu hình ảnh
   ↓
Phát hiện khuôn mặt
   ↓
Xử lý dữ liệu khuôn mặt
   ↓
Liên kết với tài khoản sinh viên
   ↓
Hoàn tất
```


## 4.4. Điểm danh bằng khuôn mặt

Đây là chức năng chính của hệ thống.

Quy trình điểm danh:

```text
Sinh viên đứng trước camera
          ↓
   Phát hiện khuôn mặt
          ↓
   Nhận diện khuôn mặt
          ↓
   Đối chiếu dữ liệu
          ↓
 Kiểm tra lớp học và thời gian
          ↓
    Xác định kết quả
          ↓
   Lưu điểm danh
```


## 4.5. Quản lý lớp học

Giảng viên có thể:

* Tạo lớp học.
* Cập nhật lớp học.
* Xem danh sách sinh viên.
* Thêm sinh viên.
* Xóa sinh viên.
* Xem tình trạng điểm danh của lớp.

---

## 4.6. Quản lý buổi học

Giảng viên có thể tạo buổi học với các thông tin:

* Môn học.
* Lớp học.
* Ngày học.
* Thời gian bắt đầu.
* Thời gian kết thúc.
* Thời gian cho phép điểm danh.


## 4.7. Xem lịch sử điểm danh

Sinh viên có thể xem lịch sử điểm danh của bản thân.

Thông tin gồm:

| Thông tin  | Mô tả                             |
| ---------- | --------------------------------- |
| Ngày học   | Ngày diễn ra buổi học             |
| Môn học    | Tên môn học                       |
| Lớp        | Lớp học                           |
| Thời gian  | Thời điểm điểm danh               |
| Trạng thái | Có mặt / Đi muộn / Chưa điểm danh |


## 4.8. Thống kê điểm danh

Giảng viên có thể xem:

* Tổng số sinh viên.
* Số sinh viên đã điểm danh.
* Số sinh viên chưa điểm danh.
* Số sinh viên đi muộn.
* Tỷ lệ chuyên cần.


# 5. Quy tắc điểm danh

## 5.1. Điều kiện điểm danh

Sinh viên chỉ được điểm danh khi:

* Có tài khoản hợp lệ.
* Đã đăng ký khuôn mặt.
* Thuộc lớp đang được điểm danh.
* Buổi học đang mở điểm danh.
* Khuôn mặt được nhận diện thành công.
* Khuôn mặt khớp với dữ liệu đã đăng ký.


## 5.2. Thời gian điểm danh

Giảng viên có thể thiết lập thời gian điểm danh cho từng buổi học.

Ví dụ:

```text
Thời gian bắt đầu: 06:45
Thời gian kết thúc: 09:15

Thời gian điểm danh đúng giờ:
06:45 → 07:15

Thời gian điểm danh muộn:
07:16 → 07:30
```

Các mốc thời gian trên có thể được thay đổi tùy theo quy định của từng lớp.

---

## 5.3. Trạng thái điểm danh

| Điều kiện                        | Trạng thái             |
| -------------------------------- | ---------------------- |
| Điểm danh đúng thời gian         | ✅ Có mặt               |
| Điểm danh sau thời gian đúng giờ | ⚠️ Đi muộn             |
| Không thực hiện điểm danh        | ❌ Chưa điểm danh       |
| Không nhận diện được khuôn mặt   | ❌ Điểm danh thất bại   |
| Khuôn mặt không khớp             | ❌ Điểm danh thất bại   |
| Không thuộc lớp                  | ❌ Không được điểm danh |
| Đã điểm danh trước đó            | ℹ️ Đã điểm danh        |


## 5.4. Không điểm danh trùng

Mỗi sinh viên chỉ được ghi nhận **một kết quả điểm danh chính thức trong một buổi học**.

Hệ thống xác định bản ghi dựa trên:

```text
Mã sinh viên + Mã buổi học
```

Nếu sinh viên đã điểm danh thành công, hệ thống không tạo thêm bản ghi mới.


## 5.5. Khuôn mặt không khớp

Nếu hệ thống không tìm thấy khuôn mặt phù hợp với dữ liệu đã đăng ký, hệ thống không ghi nhận điểm danh.

Thông báo:

```text
Không nhận diện được sinh viên.
Vui lòng thử lại.
```


## 5.6. Sinh viên không thuộc lớp

Nếu sinh viên được nhận diện thành công nhưng không thuộc lớp đang điểm danh, hệ thống từ chối điểm danh.

```text
Nhận diện khuôn mặt
        ↓
Xác định sinh viên
        ↓
Kiểm tra danh sách lớp
        ↓
Không thuộc lớp
        ↓
Từ chối điểm danh
```


## 5.7. Chỉnh sửa điểm danh

Giảng viên có thể chỉnh sửa trạng thái điểm danh trong trường hợp có lỗi hoặc sinh viên có lý do chính đáng.

Ví dụ:

```text
Chưa điểm danh → Có mặt
Đi muộn        → Có mặt
Có mặt         → Vắng
```

Việc chỉnh sửa nên được lưu lại để có thể kiểm tra lịch sử thay đổi.


# 6. Yêu cầu chức năng

| Mã   | Yêu cầu                                        |
| ---- | ---------------------------------------------- |
| FR01 | Người dùng có thể đăng nhập và đăng xuất.      |
| FR02 | Hệ thống quản lý thông tin sinh viên.          |
| FR03 | Hệ thống cho phép đăng ký khuôn mặt.           |
| FR04 | Hệ thống phát hiện khuôn mặt thông qua camera. |
| FR05 | Hệ thống nhận diện và đối chiếu khuôn mặt.     |
| FR06 | Hệ thống ghi nhận kết quả điểm danh.           |
| FR07 | Hệ thống lưu thời gian điểm danh.              |
| FR08 | Sinh viên xem được trạng thái điểm danh.       |
| FR09 | Sinh viên xem được lịch sử điểm danh.          |
| FR10 | Giảng viên quản lý lớp học.                    |
| FR11 | Giảng viên quản lý danh sách sinh viên.        |
| FR12 | Giảng viên tạo và quản lý buổi học.            |
| FR13 | Giảng viên mở và đóng phiên điểm danh.         |
| FR14 | Giảng viên xem danh sách điểm danh.            |
| FR15 | Hệ thống thống kê tình trạng điểm danh.        |
| FR16 | Quản trị viên quản lý tài khoản.               |
| FR17 | Hệ thống phân quyền người dùng.                |


# 7. Yêu cầu phi chức năng

## 7.1. Hiệu năng

* Hệ thống cần xử lý nhận diện trong thời gian ngắn.
* Kết quả điểm danh được cập nhật nhanh.
* Có khả năng phục vụ nhiều sinh viên trong cùng một lớp.

## 7.2. Độ chính xác

* Nhận diện đúng sinh viên.
* Hạn chế nhận diện nhầm.
* Dữ liệu khuôn mặt phải được đăng ký hợp lệ.

## 7.3. Bảo mật

* Người dùng phải đăng nhập để sử dụng hệ thống.
* Phân quyền theo vai trò.
* Bảo vệ thông tin tài khoản.
* Bảo vệ dữ liệu khuôn mặt.
* Không cho phép người dùng truy cập dữ liệu trái quyền.

## 7.4. Tính dễ sử dụng

* Giao diện đơn giản.
* Các thao tác điểm danh dễ thực hiện.
* Kết quả điểm danh hiển thị rõ ràng.
* Có thông báo khi xảy ra lỗi.

## 7.5. Tính ổn định

* Hệ thống hoạt động ổn định trong buổi học.
* Hạn chế mất dữ liệu điểm danh.
* Có thông báo khi camera hoặc hệ thống nhận diện gặp lỗi.


# 8. Công nghệ sử dụng

> **Phần này được bổ sung sau khi nhóm thống nhất công nghệ.**

### Frontend

* Đang cập nhật.

### Backend

* Đang cập nhật.

### Face Recognition

* Đang cập nhật.

### Database

* Đang cập nhật.

### API

* Đang cập nhật.


# 9. Luồng hoạt động tổng quát

```text
                ┌─────────────────┐
                │     Sinh viên   │
                └────────┬────────┘
                         │
                         ▼
                ┌─────────────────┐
                │      Camera     │
                └────────┬────────┘
                         │
                         ▼
                ┌─────────────────┐
                │ Phát hiện mặt   │
                └────────┬────────┘
                         │
                         ▼
                ┌─────────────────┐
                │ Nhận diện mặt   │
                └────────┬────────┘
                         │
                         ▼
                ┌─────────────────┐
                │ Kiểm tra dữ liệu│
                └────────┬────────┘
                         │
                ┌────────┴────────┐
                ▼                 ▼
          Hợp lệ              Không hợp lệ
                │                 │
                ▼                 ▼
       Kiểm tra thời gian    Từ chối điểm danh
                │
                ▼
       Kiểm tra lớp học
                │
                ▼
       Kiểm tra điểm danh
                │
                ▼
        Lưu kết quả
                │
                ▼
       Hiển thị trạng thái
```


# 10. Kết luận

Ứng dụng điểm danh bằng khuôn mặt giúp tự động hóa quá trình quản lý điểm danh trong môi trường học tập. Hệ thống sử dụng nhận diện khuôn mặt để xác định sinh viên và ghi nhận kết quả điểm danh theo các quy tắc được thiết lập.

Các chức năng chính bao gồm quản lý người dùng, đăng ký khuôn mặt, điểm danh tự động, quản lý lớp học, quản lý buổi học, xem lịch sử và thống kê điểm danh.

Việc xác định rõ yêu cầu chức năng, yêu cầu phi chức năng và quy tắc điểm danh là cơ sở để nhóm lựa chọn công nghệ và triển khai hệ thống trong các giai đoạn tiếp theo.


