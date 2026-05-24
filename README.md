# Moni - Ứng dụng quản lý chi tiêu Android

Moni là ứng dụng Android quản lý chi tiêu/thu nhập, dùng Firebase Auth để đăng nhập Google, backend REST API riêng (Node.js + Express + MongoDB), có phân quyền theo user, hỗ trợ offline-first với Room và push notification qua FCM.

## Tính năng hiện có

- Đăng nhập/đăng ký với Firebase Auth
  - Email + password
  - Google Sign-In qua Credential Manager
  - Tự vào app nếu còn session
- CRUD giao dịch (chi/thu)
  - Danh sách giao dịch (RecyclerView)
  - Thêm mới (form đầy đủ + thêm nhanh)
  - Xem chi tiết
  - Sửa
  - Xóa có hộp thoại xác nhận
- Bộ lọc và tìm kiếm
  - Theo kỳ thời gian, mức tiền, danh mục
  - Tìm theo danh mục/ghi chú
  - Pull-to-refresh
- Thống kê
  - Tổng quan tháng
  - Theo danh mục
  - Biểu đồ xu hướng
- Push Notification (FCM)
  - Xin quyền thông báo Android 13+
  - Tạo notification channel
  - Lưu token thiết bị lên server
  - Deep link từ notification vào màn chi tiết giao dịch
- Offline-first
  - Lưu dữ liệu cục bộ bằng Room
  - Mất mạng vẫn xem được dữ liệu cũ
  - Sync nền khi có mạng
- Cài đặt
  - Dark/Light mode
  - Đổi đơn vị hiển thị (VND/USD)
  - Ngân sách tháng
  - Đổi mật khẩu
  - Đăng xuất
- Xuất dữ liệu
  - CSV
  - Báo cáo


## Kiến trúc tổng quan

- Android app: `d:\androidstudiosave\Moni`
  - Java/Kotlin + Retrofit + Room + MVVM
  - Firebase Auth + Firebase Messaging
- Backend: `C:\Moni`
  - Node.js + Express + MongoDB
  - Firebase Admin SDK để verify ID token

## API backend chính

- `GET /api/transactions`
- `GET /api/transactions/:id`
- `POST /api/transactions`
- `PUT /api/transactions/:id`
- `DELETE /api/transactions/:id`
- `POST /api/users/login`
- `POST /api/users/me/fcm-token`

Tất cả endpoint dữ liệu người dùng dùng `Authorization: Bearer <idToken>` và được verify bằng Firebase Admin.

## Yêu cầu môi trường

- Android Studio (AGP 9.x)
- JDK 11
- Android SDK (minSdk 24, targetSdk 36)
- Node.js 18+
- MongoDB (local hoặc cloud)
- Firebase project đã cấu hình:
  - `google-services.json` cho Android app
  - `serviceAccountKey.json` cho backend

## Chạy backend 

1. Cài dependencies:
   - `npm install`
2. Tạo `.env` (tham khảo `.env.example` nếu có):
   - `PORT=9999`
   - `MONGODB_URI=...`
3. Đặt file Firebase Admin key:
   - `C:\Moni\config\serviceAccountKey.json`
4. Chạy server:
   - `npm start`

## Chạy Android app 

1. Mở project bằng Android Studio
2. Kiểm tra API URL trong `app/build.gradle.kts`:
   - Emulator: `10.0.2.2:9999`
   - Thiết bị thật: IP LAN máy chạy backend
3. Build/cài:
   - `.\gradlew.bat assembleDebug`
   - `.\gradlew.bat installDebug`

## Kiểm thử nhanh luồng chính

1. Đăng nhập (Google hoặc email)
2. Tạo giao dịch mới
3. Mở chi tiết -> sửa -> xóa
4. Kéo refresh danh sách
5. Tắt mạng để kiểm tra offline data
6. Bật mạng lại để kiểm tra sync
7. Gửi notification test và bấm vào notification để mở detail

## Ghi chú bảo mật

- Không commit:
  - `google-services.json`
  - `serviceAccountKey.json`
  - `.env`
- ID token chỉ lấy từ Firebase Auth và verify ở backend.
