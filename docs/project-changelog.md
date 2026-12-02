# Nhật ký thay đổi

Ghi các thay đổi đáng kể theo ngày, mới nhất ở trên. Tiến độ phase xem `plans/261130-2228-login-screen/plan.md` và `plans/261202-1026-home-screen/plan.md`.

## 2026-12-02 — Android Home SAA 2025 (F003, F004; cập nhật F001, F002)

- **Thêm (F003_HomeEventOverview)**: màn Home thay Home tạm (SCR002_Home dùng lại mã cũ): hero ROOT FURTHER với đếm ngược DAYS/HOURS/MINUTES tới 2026-12-26 00:00 +07 (cập nhật mỗi phút, về 00 thì ẩn "Coming soon"), ngày/địa điểm/ghi chú tường thuật từ bảng `event` (ngày theo UTC+7, định dạng theo ngôn ngữ), khối Kudos, nút nổi, thanh tab dưới, kéo để làm mới, popup lỗi tải chung (Đóng / Thử lại). Mọi đích chưa có hiện snackbar "Sắp ra mắt".
- **Thêm (F004_AwardCatalog)**: vùng Awards trên Home đọc bảng `awards`, 6 thẻ cuộn ngang, tên và mô tả theo ngôn ngữ (thiếu thì lùi về VN), ảnh đóng gói trong app theo `image_key`, trạng thái tải/rỗng/lỗi.
- **Đổi (F001)**: Logout rời Home, sang màn Profile tạm (SCR003_Profile, tab Profile: email + Đăng xuất). Có lớp vỏ đã đăng nhập `SignedInShellRoute` / `SignedInShellViewModel` (`ui/shell/`) giữ tab đang chọn (Home | Profile, luôn bắt đầu ở Home), kiểm phiên mỗi lần quay lại foreground cho cả hai tab, và Back (Profile về Home, Home thoát app). Hộp thoại phiên hết hạn và xác nhận đăng xuất đè lên tab đang mở. Khi Home tải dữ liệu mà nhận 401, `HomeViewModel` gọi `AuthRepository#validateSession`; chỉ khi phiên bị xác nhận từ chối mới hiện hộp thoại phiên hết hạn, không thì là popup lỗi tải thường.
- **Đổi (F002)**: ô chọn ngôn ngữ (cùng popup của Login) nằm trên header dùng chung của Home và Profile; đổi ngôn ngữ vẽ lại chữ và chọn lại cột `_vn/_en/_ja` của dữ liệu đã tải, không gọi lại backend.
- **Thêm (backend)**: bảng `event` (đúng một dòng) và `awards` (6 giải) trong `backend/supabase/migrations/`, RLS bật với một policy SELECT cho `authenticated`, `revoke all` rồi `grant select`; anon đọc 0 dòng, mọi ghi qua API bị chặn. Dữ liệu ở `backend/supabase/seed.sql`, chỉ `supabase db reset` mới nạp. `supabase test db` chạy 48 test pgTAP (`event_rls` 23, `awards_rls` 25). Xem [backend/README.md](../backend/README.md).
- **Đổi (E2E trên máy thật)**: Logout, hộp thoại hết hạn và email nay ở tab Profile nên các test đi qua `openProfile`; thêm `HomeContentE2ETest` (dữ liệu từ Supabase, đổi EN, kéo để làm mới, giữ dữ liệu và vị trí cuộn qua Profile). Script ghim số test: 8 test một tiến trình và 7 bước hành trình. Xem [guides/e2e-on-device.md](guides/e2e-on-device.md).
- **Sửa tài liệu**: SCR001_Login trỏ Logout và hộp thoại hết hạn về SCR003_Profile; tên trong spec F001–F004 khớp mã (không có `ProfileViewModel`, `onDataSessionRejected`, `AwardListViewModel`; Back là `onBackFromProfile`); seed của F003/F004 nằm ở `seed.sql`, không phải migration; `architecture.md` và `permissions.md` đối chiếu lại theo mã; thêm trích dẫn `path:N-M` cho F001, F003, F004.
- **Còn mở**: seed không đi theo `supabase db push` (môi trường ngoài local cần cách nạp riêng); bản EN/JA của dữ liệu và chuỗi mới chờ người bản ngữ duyệt; chưa có test tự động cho việc nối kéo để làm mới với `HomeViewModel#onPullToRefresh` (đã có test JVM cho `HomeViewModel`). Nguồn: `plans/261202-1026-home-screen/reports/reviewer-261202-home-inspection.md`.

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
