---
status: implemented
authored_by: takumi
created: 2026-12-01
lang: vi
---

# System Architecture (draft)

Bản nháp kiến trúc dự kiến, viết trước khi có code. Mọi mục ghi `TBD (draft)` là chưa quyết định. Sau khi build xong, bản này được đối chiếu lại theo code thực tế (reconcile). Lý do chọn kiến trúc thuộc về ADR, không ghi ở đây.

## 1. Tổng quan

Hệ thống gồm một app Android và một backend Supabase chạy local. Phạm vi hiện tại chỉ có hai feature: F001_SunnerAuthentication và F002_DisplayLanguage.

```
[Người dùng] -> [android/ app]
                   |  1. Credential Manager (Sign in with Google)
                   v
              [Google Identity] --ID token--> [android/ app]
                   |  2. Supabase Auth signInWithIdToken
                   v
              [backend/ Supabase Auth (Google provider)]
                   |  3. Supabase xác minh ID token (audience + nonce), tạo user lần đầu
                   v
              session (do Supabase client SDK giữ)
```

## 2. Thành phần

| Thành phần | Thư mục | Công nghệ | Vai trò |
|---|---|---|---|
| Android app | `android/` | Kotlin, Jetpack Compose, package `com.thanhdnv.saa` | UI Login, Home tạm, chọn ngôn ngữ, gọi đăng nhập |
| Backend | `backend/` | Supabase local (supabase CLI, Docker qua OrbStack) | Auth với Google provider (provider email tắt); không có hook chặn domain |
| Google Identity | ngoài hệ thống | OAuth clients tạo trong Google Cloud Console (do người dùng tạo) | Cấp Google ID token |

## 3. Android app (`android/`)

- UI: Jetpack Compose, vẽ edge-to-edge dưới thanh trạng thái hệ thống. App luôn tối nên `MainActivity` đặt `SystemBarStyle.dark(Color.TRANSPARENT)` cho cả thanh trạng thái và thanh điều hướng (biểu tượng sáng, nền trong suốt). Nav route: `login`, Home (tên route Home là `TBD (draft)`).
- Đăng nhập: Android Credential Manager (`GetSignInWithGoogleOption`) lấy Google ID token từ mọi tài khoản Google trên máy, không lọc domain, rồi đổi lấy phiên qua Supabase client SDK (`signInWith(IDToken)`, kèm nonce).
- Cấu hình: Google Web client ID, `SUPABASE_URL` và `SUPABASE_PUBLISHABLE_KEY` đọc từ `android/local.properties` (gitignored, không commit); `-P<KEY>` hoặc biến môi trường `ORG_GRADLE_PROJECT_<KEY>` ghi đè. Không nhúng secret hay ID thật vào mã nguồn hay tài liệu.
- Build release: task Gradle `verifyReleaseSupabaseUrl` chạy trước mọi task release và dừng build nếu `SUPABASE_URL` không bắt đầu bằng `https://`. Đặt bằng `local.properties`, `-PSUPABASE_URL=https://<project-ref>.supabase.co` hoặc `ORG_GRADLE_PROJECT_SUPABASE_URL`. Build debug mặc định `http://10.0.2.2:54321` và chỉ debug mới cho phép cleartext tới `10.0.2.2` và `127.0.0.1`.
- Phiên: Supabase client SDK lưu và khôi phục phiên. Khi mở app, nếu có phiên đã lưu thì vào thẳng Home (kể cả khi không có mạng); nếu không thì vào Login. Máy chủ từ chối phiên khi đang dùng (hết hạn, bị thu hồi) thì hiện hộp thoại thông báo, bấm OK mới xoá phiên và về Login. Login và Home thay nhau trong back stack. Phiên được mã hoá AES-256-GCM bằng khoá trong Android Keystore trước khi ghi xuống máy; chi tiết mất khoá và lỗi Keystore tạm thời xem `features/F001_SunnerAuthentication/technical-spec.md` § 5.3, mục 5.
- Ngôn ngữ: lựa chọn VN/EN/JA lưu cục bộ bằng DataStore (chỉ trên thiết bị, không đồng bộ lên backend). Mặc định VN. Chuỗi hiển thị nằm trong tài nguyên string theo locale (`values`, `values-ja`...).
- Trạng thái đăng nhập: idle → loading → success | error(network, generic) | cancelled. Cancelled quay về idle, không báo lỗi.
- Cấu trúc package/module bên trong app: `TBD (draft)`.

## 4. Backend (`backend/`)

- Supabase chạy local bằng supabase CLI (`supabase init`, `supabase start`); cần Docker (OrbStack) chạy trước.
- Supabase Auth bật Google provider, nhận ID token từ app qua `signInWithIdToken`.
- Provider email tắt (chỉ đăng nhập Google); `auth.enable_signup` giữ bật vì lần đăng nhập Google đầu tiên tạo user. Không có hook chặn domain: hook `before-user-created` và hàm `enforce_sunner_email_domain` bị gỡ ngày 2026-12-01 (clarifications.md, "requirement change by user"), nên mọi tài khoản Google đều đăng nhập được.
- Chưa có bảng tuỳ chỉnh nào. Thông tin người dùng do Supabase Auth quản lý.
- Môi trường khác ngoài local (staging, production): `TBD (draft)`.

## 5. Tích hợp ngoài

| Dịch vụ | Dùng cho | Ghi chú |
|---|---|---|
| Google Identity | Lấy ID token qua Credential Manager | Cần Web client ID (cho Supabase) và Android client (debug SHA-1), do người dùng tạo |
| Supabase Auth (local) | Xác thực, phát phiên | Nhận ID token và nonce; không kiểm domain |

## 6. Luồng dữ liệu chính

1. Bấm "LOGIN With Google" → app chuyển trạng thái loading, khoá nút.
2. Credential Manager hiện bộ chọn tài khoản → trả Google ID token.
3. App gọi `signInWithIdToken` tới Supabase Auth.
4. Supabase xác minh ID token rồi tạo người dùng (nếu lần đầu) và phiên; không kiểm domain email.
5. App chuyển sang Home tạm (email + nút Logout). Logout hiện hộp thoại xác nhận, xác nhận xong thì xoá phiên rồi về Login. Nếu máy chủ từ chối phiên khi đang ở Home thì hiện hộp thoại thông báo (một nút OK); bấm OK thì xoá phiên rồi về Login.

## 7. Phạm vi đã quyết và chưa quyết

- Đã quyết: stack Android + Supabase local; chỉ đăng nhập Google, mọi tài khoản Google đều được (không giới hạn domain, thay quyết định cũ ngày 2026-12-01); ngôn ngữ lưu cục bộ.
- Chưa quyết (`TBD (draft)`): cấu trúc module Android, thư viện DI/điều hướng, lớp phân quyền khi app giữ dữ liệu thật (xem `permissions.md`), mã ROUTE###/MODEL###/BL### (cấp khi reconcile), hạ tầng ngoài môi trường local.
