# Nhật ký thay đổi

Ghi các thay đổi đáng kể theo ngày, mới nhất ở trên. Tiến độ phase xem `plans/261130-2228-login-screen/plan.md`.

## 2026-12-02 — Android Login (F001, F002): bàn giao đợt giao hàng

- **Thêm**: bộ test E2E trên máy thật (UI Automator, `androidTest/.../e2e/**`), chạy bằng `android/scripts/e2e/run-e2e-on-device.sh` với `ANDROID_SERIAL` ghim sẵn. Lần chạy instrumented thường loại `@E2E` qua `notAnnotation`. Xem [guides/e2e-on-device.md](guides/e2e-on-device.md).
- **Thêm**: ghi chú publish app (*In production*) ở [guides/google-oauth-local-setup.md](guides/google-oauth-local-setup.md) để tài khoản ngoài Test users đăng nhập được.
- **Đổi**: thanh trạng thái và thanh điều hướng dùng `SystemBarStyle.dark` (biểu tượng sáng trên app luôn tối); màu chữ lỗi `DetailsError` `#FF8A3D` là token tạm, không có trong Figma.
- **Sửa tài liệu**: bỏ mô tả giới hạn domain còn sót trong `features/F001_SunnerAuthentication/functional-spec.md` (US001, US002, § 13 Configuration, D001) và `screens/SCR001_Login/spec.md`.

## 2026-12-01 — Yêu cầu đổi: mọi tài khoản Google đều đăng nhập được

- **Bỏ**: bộ lọc hosted-domain ở client, hook `before-user-created` ở Supabase (`backend/supabase/migrations/` trống), lỗi sai domain. Loại lỗi đăng nhập còn `Network` và `Generic`.
- **Mã không dùng lại**: BR-001, DEC-002, FR-601, FR-602, SC-002, A2 (F001).
- Nguồn: `plans/261130-2228-login-screen/clarifications.md`, dòng "requirement change by user".
- Hệ quả bảo mật: ai có tài khoản Google cũng vào được Home; cần lớp phân quyền khi app giữ dữ liệu thật (xem [system/permissions.md](system/permissions.md)).
