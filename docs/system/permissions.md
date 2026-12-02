---
status: implemented
authored_by: takumi
created: 2026-12-01
lang: vi
---

# Permissions (draft)

Bản nháp mô hình phân quyền dự kiến, viết trước khi có code. Chỉ ghi những gì thực sự có theo ý định thiết kế. Mã `PERM###` chưa được cấp, mọi chỗ cần mã ghi `TBD (draft)`. Lý do chọn mô hình thuộc về ADR, không ghi ở đây. Không dùng RBAC.

## 1. Mô hình phân quyền

- Loại hệ thống: không có vai trò (không RBAC, không ABAC, không ACL). Chỉ có hai trạng thái truy cập, quyết định bởi phiên đăng nhập. Không có cổng domain email: đã gỡ ngày 2026-12-01 (clarifications.md, "requirement change by user").
- Không có bảng vai trò, không có phân quyền theo tài nguyên.

## 2. Actors

| Actor | Điều kiện | Truy cập |
|---|---|---|
| Unauthenticated visitor | Chưa có phiên hợp lệ | Màn Login, dropdown ngôn ngữ |
| Authenticated Sunner | Có phiên Supabase hợp lệ (tài khoản Google bất kỳ, không kiểm domain) | Home (và các màn sau này) |

## 3. Guard

| Guard | Loại | Nơi chạy | Luật | Code |
|---|---|---|---|---|
| Route guard Login ↔ Home | route-guard | Android app (điều hướng) | Có phiên hợp lệ thì vào Home, không thì ở Login. Kiểm khi mở app và sau khi đăng nhập/đăng xuất. Phiên đã lưu vẫn được tính là có phiên khi không có mạng; máy chủ từ chối phiên khi đang dùng thì hiện hộp thoại thông báo, bấm OK mới xoá phiên và về Login. Login và Home thay nhau trong back stack | TBD (draft) |
| ~~Domain gate (server)~~ | — | — | **Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"): hook before-user-created và kiểm email + `hd` bị xoá; thay thế các quyết định domain trước đó | — |
| ~~Domain hint (client)~~ | — | — | **Đã gỡ** cùng domain gate: Credential Manager không còn gợi ý hosted-domain, bộ chọn liệt kê mọi tài khoản Google | — |

**Hệ quả / Ghi chú bảo mật:** không còn cổng domain nên mọi tài khoản Google đăng nhập được đều vào tới Home. Chấp nhận được lúc này vì Home tạm chỉ hiện email; khi app giữ dữ liệu thật cần thêm một lớp phân quyền (chưa thiết kế). Đăng ký bằng email/mật khẩu vẫn tắt, chỉ đăng nhập Google.

## 4. Ma trận truy cập (theo màn hình)

| Màn hình | Unauthenticated visitor | Authenticated Sunner | Ghi chú |
|---|---|---|---|
| Login | Cho phép | Chuyển sang Home | Có phiên hợp lệ thì không ở lại Login |
| Home tạm | Chặn, về Login | Cho phép | Hiện email + nút Logout |
| Dropdown ngôn ngữ | Cho phép | Cho phép | Không cần đăng nhập; chỉ lưu cục bộ |

Mã màn hình: Login = SCR001_Login, Home tạm = SCR002_Home (dropdown ngôn ngữ là vùng SCR001/REG001).

## 5. Chuyển trạng thái truy cập

| Sự kiện | Từ | Đến |
|---|---|---|
| Đăng nhập thành công (tài khoản Google bất kỳ) | Unauthenticated visitor | Authenticated Sunner |
| Đăng nhập thất bại (mạng lỗi, lỗi chung) | Unauthenticated visitor | Unauthenticated visitor, hiện lỗi |
| Huỷ chọn tài khoản | Unauthenticated visitor | Unauthenticated visitor, không lỗi |
| Mở app với phiên đã lưu (kể cả khi không có mạng) | (khởi động) | Authenticated Sunner |
| Máy chủ từ chối phiên khi đang dùng (hết hạn, bị thu hồi, làm mới thất bại vì phiên không hợp lệ) | Authenticated Sunner | Unauthenticated visitor — sau khi hiện hộp thoại thông báo và người dùng bấm OK: xoá phiên, về Login (trước khi bấm OK vẫn là Authenticated Sunner) |
| Logout (sau khi xác nhận ở hộp thoại) | Authenticated Sunner | Unauthenticated visitor |

## 6. Chưa quyết (`TBD (draft)`)

- Quy tắc dữ liệu (RLS) và lớp phân quyền khi có bảng tuỳ chỉnh về sau; hiện chưa có bảng nào (xem Hệ quả / Ghi chú bảo mật ở mục 3).
- Mã PERM### cho từng guard: cấp khi reconcile theo code thực tế.
