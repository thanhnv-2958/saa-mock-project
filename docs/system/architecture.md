---
status: implemented
authored_by: takumi
created: 2026-12-02
lang: vi
---

# System Architecture

Kiến trúc đã đối chiếu với mã trên nhánh `feat/home-saa` (2026-12-02). Mục còn ghi `TBD (draft)` là chưa quyết định. Lý do chọn kiến trúc thuộc về ADR, không ghi ở đây.

## 1. Tổng quan

Hệ thống gồm một app Android và một backend Supabase chạy local. Phạm vi hiện tại có bốn feature: F001_SunnerAuthentication, F002_DisplayLanguage, F003_HomeEventOverview và F004_AwardCatalog. Backend lần đầu có dữ liệu tuỳ chỉnh: bảng `event` và `awards`, app đọc qua PostgREST bằng phiên của người dùng.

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
                   |
                   |  4. Home: đọc event, awards bằng token của phiên
                   v
              [backend/ PostgREST] --RLS (chỉ authenticated, chỉ SELECT)--> [Postgres: event, awards]
```

## 2. Thành phần

| Thành phần | Thư mục | Công nghệ | Vai trò |
|---|---|---|---|
| Android app | `android/` | Kotlin, Jetpack Compose, package `com.thanhdnv.saa` | UI Login, vỏ đã đăng nhập (Home, Profile tạm), chọn ngôn ngữ, gọi đăng nhập, đọc dữ liệu event và giải thưởng |
| Backend | `backend/` | Supabase local (supabase CLI, Docker qua OrbStack) | Auth với Google provider (provider email tắt); Postgres với bảng `event`, `awards` và RLS chỉ đọc; không có hook chặn domain |
| Google Identity | ngoài hệ thống | OAuth clients tạo trong Google Cloud Console (do người dùng tạo) | Cấp Google ID token |

## 3. Android app (`android/`)

- UI: Jetpack Compose, vẽ edge-to-edge dưới thanh trạng thái hệ thống. App luôn tối nên `MainActivity` đặt `SystemBarStyle.dark(Color.TRANSPARENT)` cho cả thanh trạng thái và thanh điều hướng (biểu tượng sáng, nền trong suốt).
- Điều hướng gốc (vẫn không dùng thư viện điều hướng, không có nav route): `AppRoot` chọn đúng một trong Loading, Login, vỏ đã đăng nhập (signed-in shell) theo trạng thái phiên. Login và vỏ không bao giờ xếp chồng nhau, nên Back ở Login và ở Home đều thoát app (Back ở Profile về Home); đăng nhập, đăng xuất, bấm OK ở hộp thoại phiên hết hạn đều chỉ đổi phiên, root tự chuyển. Các trạng thái root là `RootUiState.Loading`, `Login` và `SignedIn(email, showSessionExpired)` (`ui/navigation/AppRootViewModel.kt`); `AppRoot` nhận hai slot `loginContent` và `signedInContent`, `MainActivity` gắn `LoginRoute` và `SignedInShellRoute` vào đó.
- Vỏ đã đăng nhập (F001 sở hữu vỏ, tab đang chọn và màn Profile tạm; F003 sở hữu khung màn Home, kéo để làm mới và popup lỗi tải chung): `SignedInShellRoute` (`ui/shell/`) giữ chung header (logo SAA, chọn ngôn ngữ, tìm kiếm, chuông), thanh tab dưới (SAA 2025, Awards, Kudos, Profile) và vùng hiện snackbar "Sắp ra mắt". Tab đang chọn (Home hoặc Profile) do vỏ của F001 sở hữu, là trạng thái UI cục bộ, không phải route và không lưu bền: bấm tab Profile hiện thân Profile (email + Đăng xuất), bấm tab SAA 2025 hiện lại thân Home; đăng nhập xong hoặc mở app luôn bắt đầu ở Home. Chuyển tab giữ nguyên dữ liệu đã tải và vị trí cuộn của Home. Nút Back hệ thống ở Profile quay về Home; ở Home thì thoát app. Tab đang chọn nằm trong `SignedInShellViewModel` (`SelectedTab { Home, Profile }`, scope Activity, nên sống qua xoay màn hình và qua một phiên đăng nhập; ViewModel tự đưa về Home mỗi lần vào hoặc rời vỏ). `ui/home/HomeRoute.kt` là tab Home bên trong vỏ. Tab Awards và Kudos không chuyển màn, chỉ hiện snackbar; bấm tab SAA 2025 đang chọn thì không làm gì.
- Kiểm tra phiên khi app quay lại foreground chạy ở vỏ (`SignedInShellViewModel#onStarted`, gọi từ `LifecycleStartEffect` trong `SignedInShellRoute`; trước đây ở `HomeViewModel`), áp dụng cho cả Home và Profile tạm; hộp thoại xác nhận đăng xuất và hộp thoại phiên hết hạn dùng lại nguyên.
- Đăng nhập: Android Credential Manager (`GetSignInWithGoogleOption`) lấy Google ID token từ mọi tài khoản Google trên máy, không lọc domain, rồi đổi lấy phiên qua Supabase client SDK (`signInWith(IDToken)`, kèm nonce).
- Cấu hình: Google Web client ID, `SUPABASE_URL` và `SUPABASE_PUBLISHABLE_KEY` đọc từ `android/local.properties` (gitignored, không commit); `-P<KEY>` hoặc biến môi trường `ORG_GRADLE_PROJECT_<KEY>` ghi đè. Không nhúng secret hay ID thật vào mã nguồn hay tài liệu.
- Build release: task Gradle `verifyReleaseSupabaseUrl` chạy trước mọi task release và dừng build nếu `SUPABASE_URL` không bắt đầu bằng `https://`. Đặt bằng `local.properties`, `-PSUPABASE_URL=https://<project-ref>.supabase.co` hoặc `ORG_GRADLE_PROJECT_SUPABASE_URL`. Build debug mặc định `http://10.0.2.2:54321` và chỉ debug mới cho phép cleartext tới `10.0.2.2` và `127.0.0.1`.
- Phiên: Supabase client SDK lưu và khôi phục phiên. Khi mở app, nếu có phiên đã lưu thì vào thẳng vỏ đã đăng nhập (kể cả khi không có mạng); nếu không thì vào Login. Máy chủ từ chối phiên khi đang dùng (hết hạn, bị thu hồi) thì hiện hộp thoại thông báo, bấm OK mới xoá phiên và về Login. Phiên được mã hoá AES-256-GCM bằng khoá trong Android Keystore trước khi ghi xuống máy; chi tiết mất khoá và lỗi Keystore tạm thời xem `features/F001_SunnerAuthentication/technical-spec.md` § 5.3, mục 5.
- Ngôn ngữ: lựa chọn VN/EN/JA lưu cục bộ bằng DataStore (chỉ trên thiết bị, không đồng bộ lên backend). Mặc định VN. Chuỗi hiển thị nằm trong tài nguyên string theo locale (`values`, `values-ja`...). Ô chọn ngôn ngữ ở header vỏ dùng lại popup selector của Login, cùng DataStore và `ProvideAppLocale`.
- Trạng thái đăng nhập: idle → loading → success | error(network, generic) | cancelled. Cancelled quay về idle, không báo lỗi.
- Cấu trúc: một module Gradle `:app`, package gốc `com.thanhdnv.saa` chia theo `auth`, `language`, `content` (kiểu `LocalizedText`, `LoadResult` dùng chung), `event`, `awards`, `home` (trạng thái và logic Home), `ui/{login,home,shell,navigation,theme}` và `di` (`AppContainer`).

### 3.1 Lớp truy cập dữ liệu

Lần đầu app đọc dữ liệu từ backend ngoài Auth. `build.gradle.kts` khai báo `libs.supabase.postgrest` (`postgrest-kt`, phiên bản theo BOM supabase 3.9.0) và `SupabaseClientFactory` cài `Postgrest` cạnh `Auth` (`install(Postgrest)`), dùng chung một `SupabaseClient`.

- Mỗi bảng một repository: một cho `event` (F003), một cho `awards` (F004). Cùng kiểu với `AuthRepository`: interface + bản cài đặt Supabase, tạo lười (lazy) trong `AppContainer` (DI thủ công, không thêm thư viện DI). Đó là `EventRepository` / `SupabaseEventRepository` (`event/`) và `AwardRepository` / `SupabaseAwardRepository` (`awards/`); cả hai trả `LoadResult` (`Success`, `Unauthorized` khi HTTP 401, `Failure`).
- Repository gọi PostgREST bằng token của phiên người dùng hiện tại (Auth plugin của client gắn token vào request), nên RLS thấy vai trò `authenticated`; app không giữ khoá đặc quyền nào khác ngoài publishable key sẵn có.
- Repository chỉ SELECT. Không có đường ghi từ app tới hai bảng này.
- Thời điểm tải: `HomeViewModel` (`home/`, scope Activity) tự tải một lần khi phiên chuyển sang `SignedIn` (sau đăng nhập hoặc khi mở app; không có hàm kích hoạt công khai), rồi tải lại khi kéo để làm mới trên Home (tải lại cả hai khối) hoặc bấm Thử lại ở popup lỗi. Không tải lại khi app quay lại foreground, không tải lại khi chuyển tab Home ↔ Profile. Không có cache offline (không Room, không lưu bản sao DataStore). Khối event và khối giải thưởng tải độc lập nhau; trong lúc tải, spinner thay cho đồng hồ đếm ngược và 3 dòng thông tin (logo và "Coming soon" vẫn hiện), danh sách giải hiện spinner; chữ tĩnh luôn hiện. Trạng thái mỗi khối là `BlockState` (`Idle`, `Loading`, `Loaded`, `Failed`, `Dismissed`, `SessionRejected`), do một `BlockLoader` cho mỗi khối cập nhật.
- Lỗi tải (mất mạng, lỗi máy chủ, `event` không có dòng nào): F003 sở hữu một popup lỗi chung có hai nút Đóng và Thử lại. Nếu cả hai khối cùng lỗi thì chỉ hiện một popup gộp; Thử lại chỉ tải lại phần bị lỗi (F004 đưa trạng thái tải của khối giải thưởng cho popup này). Sau khi Đóng, khối lỗi giữ trạng thái rỗng (đếm ngược "--", 3 dòng thông tin trống, danh sách giải rỗng) kèm dòng gợi ý nhỏ "Kéo xuống để tải lại" tại khối đó; kéo để làm mới tải lại, lỗi mới thì popup hiện lại. Danh sách giải rỗng (không lỗi) là trường hợp khác: hiện "Chưa có giải thưởng" tại chỗ.
- Máy chủ trả 401 khi đọc dữ liệu: `HomeViewModel` gọi `AuthRepository#validateSession` (cùng bộ lọc `SessionRejectionRules` như kiểm phiên foreground). Chỉ khi phiên thành `Rejected` thì vào hộp thoại phiên hết hạn của F001 (chỉ nút OK, xoá phiên, về Login) và khối dữ liệu không hiện popup lỗi riêng; chưa xác nhận thì là lỗi tải thường (popup Đóng / Thử lại). Không có API 401 riêng ở vỏ.
- Chọn chữ theo ngôn ngữ: mỗi bản ghi tải về mang đủ VN/EN/JA; một hàm thuần chọn giá trị theo `AppLanguage` đang dùng, thiếu giá trị (cột EN/JA null) thì lùi về VN. Vì chọn ở phía máy nên đổi ngôn ngữ trên header render lại ngay, không gọi lại backend.
- Ảnh giải thưởng đóng gói trong app (drawable xuất từ Figma). Cột image key trong DB tra ra tài nguyên qua một bảng ánh xạ trong app; key lạ thì dùng nền giải thưởng chung. Không dùng thư viện tải ảnh.
- Đếm ngược tính trên máy từ thời điểm bắt đầu lấy ở bản ghi `event` (đã có sẵn dữ liệu từ lần tải), so với đồng hồ máy; đơn vị DAYS/HOURS/MINUTES, về 0 thì hiện 00/00/00 và ẩn "Coming soon". Logic tính nhận đồng hồ làm tham số để test được. Đồng hồ máy sai thì đếm ngược sai theo (chấp nhận). UI cập nhật mỗi phút; số ngày lớn hơn 99 hiện đủ các chữ số.
- Ngày của event luôn lấy theo UTC+7 bất kể múi giờ máy (cố định offset +07:00 ở bước hiển thị), hiện không kèm giờ và định dạng theo ngôn ngữ đang chọn: VN `26/12/2026`, EN `Dec 26, 2026`, JA `2026年12月26日`.
- Nhãn thương hiệu bằng tiếng Anh (Coming soon, DAYS/HOURS/MINUTES, ABOUT AWARD, ABOUT KUDOS, tên tab SAA 2025/Awards/Kudos/Profile) giữ nguyên ở cả ba ngôn ngữ; chữ còn lại được bản địa hoá.

## 4. Backend (`backend/`)

- Supabase chạy local bằng supabase CLI (`supabase init`, `supabase start`); cần Docker (OrbStack) chạy trước.
- Supabase Auth bật Google provider, nhận ID token từ app qua `signInWithIdToken`.
- Provider email tắt (chỉ đăng nhập Google); `auth.enable_signup` giữ bật vì lần đăng nhập Google đầu tiên tạo user. Không có hook chặn domain: hook `before-user-created` và hàm `enforce_sunner_email_domain` bị gỡ ngày 2026-12-01, nên mọi tài khoản Google đều đăng nhập được.
- Hai bảng tuỳ chỉnh đầu tiên, schema `public` (đã nằm trong `api.schemas` của `config.jsonc`), mỗi bảng bật RLS:

| Bảng | Feature | Nội dung | Ghi chú |
|---|---|---|---|
| `event` | F003 | Thời điểm bắt đầu sự kiện (kiểu thời gian có múi giờ), địa điểm và ghi chú tường thuật, mỗi trường chữ có bản VN/EN/JA | Đúng một bản ghi (SAA 2025), thời điểm bắt đầu 2026-12-26 00:00 +07, nạp bằng seed. Không có dòng nào thì app coi là lỗi tải |
| `awards` | F004 | Tên và mô tả theo VN/EN/JA, image key, thứ tự hiển thị | Seed 6 giải: Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP; chữ VN lấy nguyên văn từ màn Figma "Awards", EN/JA do agent soạn chờ người bản ngữ duyệt. Không lưu số lượng và giá trị giải |

- Quy ước cột theo ngôn ngữ: hậu tố `_vn`, `_en`, `_ja`, khớp `AppLanguage.code` viết thường. Cột VN là NOT NULL, cột EN/JA cho phép null (null thì app lùi về VN). Dòng seed EN/JA mang chú thích SQL "pending native review". Cột đã chốt trong migration: `event(id uuid, start_time timestamptz, venue_*, livestream_note_*)` và `awards(id uuid, sort_order integer unique, image_key text, name_*, description_*)`, khoá chính `id` (`gen_random_uuid()`); `event` có thêm chỉ mục duy nhất `event_single_row` trên `((true))` để chỉ có một dòng. Mã MODEL###: `TBD (draft)`, cấp khi reconcile.
- Migration nằm ở `backend/supabase/migrations/` (`20261202061510_create_event_table.sql`, `20261202061513_create_awards_table.sql`): tạo bảng, bật RLS kèm một policy SELECT cho `authenticated`, rồi `revoke all` và `grant select` cho `anon`, `authenticated` (anon vẫn đọc ra 0 dòng vì không có policy). Dữ liệu seed nằm ở `backend/supabase/seed.sql` (`config.jsonc` trỏ `sql_paths` tới `./seed.sql`); chỉ `supabase db reset` nạp seed, `db push` thì không.
- Quyền đọc/ghi của hai bảng: xem `permissions.md` § 4.
- Test pgTAP nằm ở `backend/supabase/tests/database/` (`event_rls.test.sql` 23 test, `awards_rls.test.sql` 25 test; `supabase test db` chạy 48 test). Phạm vi: schema, anon đọc ra 0 dòng, authenticated đọc được, authenticated và anon không INSERT/UPDATE/DELETE/TRUNCATE được (RLS và REVOKE), `event` chỉ một dòng, nội dung seed.
- Môi trường khác ngoài local (staging, production) và cách nạp dữ liệu event/awards ở đó: `TBD (draft)`.

## 5. Tích hợp ngoài

| Dịch vụ | Dùng cho | Ghi chú |
|---|---|---|
| Google Identity | Lấy ID token qua Credential Manager | Cần Web client ID (cho Supabase) và Android client (debug SHA-1), do người dùng tạo |
| Supabase Auth (local) | Xác thực, phát phiên | Nhận ID token và nonce; không kiểm domain |
| Supabase PostgREST (local) | Đọc `event`, `awards` | Qua supabase-kt; token phiên của người dùng; RLS chỉ cho authenticated SELECT |

## 6. Luồng dữ liệu chính

1. Bấm "LOGIN With Google" → app chuyển trạng thái loading, khoá nút.
2. Credential Manager hiện bộ chọn tài khoản → trả Google ID token.
3. App gọi `signInWithIdToken` tới Supabase Auth.
4. Supabase xác minh ID token rồi tạo người dùng (nếu lần đầu) và phiên; không kiểm domain email.
5. App chuyển sang vỏ đã đăng nhập, mở ở tab Home.
6. Vào vỏ đã đăng nhập (một lần, sau đăng nhập hoặc khi mở app) → repository `event` và repository `awards` gọi PostgREST song song bằng token phiên; mỗi khối hiện spinner trong lúc tải.
7. Thành công: hàm chọn chữ lấy VN/EN/JA theo ngôn ngữ đang dùng (thiếu thì VN); `event` cấp thời điểm bắt đầu cho bộ đếm ngược và chữ Thời gian/Địa điểm/tường thuật (giờ UTC+7); `awards` cho danh sách thẻ, ảnh tra theo image key. Lỗi (kể cả `event` không có dòng): một popup chung Đóng/Thử lại, gộp nếu cả hai khối lỗi; Thử lại chỉ tải lại phần lỗi; Đóng thì khối lỗi giữ trạng thái rỗng kèm gợi ý "Kéo xuống để tải lại". Máy chủ trả 401: `HomeViewModel` hỏi `validateSession`; phiên bị từ chối thì chuyển sang hộp thoại phiên hết hạn của F001 (không popup lỗi dữ liệu), chưa xác nhận thì popup lỗi thường. Danh sách giải rỗng (không lỗi): "Chưa có giải thưởng".
8. Đổi ngôn ngữ ở header: dữ liệu đã tải được chọn lại theo ngôn ngữ mới, không gọi backend. Kéo để làm mới trên Home tải lại cả hai khối; chuyển tab và quay lại foreground không tải lại.
9. Bấm tab Profile → thân Profile tạm (email + Đăng xuất); Đăng xuất hiện hộp thoại xác nhận, xác nhận xong thì xoá phiên rồi về Login. Nếu máy chủ từ chối phiên khi đang ở vỏ thì hiện hộp thoại thông báo (một nút OK); bấm OK thì xoá phiên rồi về Login.
10. Bấm đích chưa có (ABOUT AWARD, ABOUT KUDOS, "Chi tiết", FAB, tìm kiếm, chuông, tab Awards, tab Kudos) → snackbar "Sắp ra mắt", ở lại Home.

## 7. Phạm vi đã quyết và chưa quyết

- Đã quyết: stack Android + Supabase local; chỉ đăng nhập Google, mọi tài khoản Google đều được (không giới hạn domain); ngôn ngữ lưu cục bộ; Home/Profile là một vỏ đã đăng nhập, chuyển tab bằng trạng thái UI, không thư viện điều hướng; dữ liệu event và giải thưởng nằm ở bảng `event`, `awards` đọc qua supabase-kt PostgREST, một repository mỗi bảng, không cache offline; ảnh giải đóng gói trong app theo image key; đếm ngược tính trên máy theo UTC+7, cập nhật mỗi phút; tab đang chọn do vỏ của F001 giữ, không lưu bền, luôn bắt đầu ở Home; tải một lần khi vào vỏ rồi kéo để làm mới/Thử lại, popup lỗi gộp Đóng/Thử lại, 401 đi vào hộp thoại phiên hết hạn; `event` đúng một dòng; cột chữ theo hậu tố `_vn/_en/_ja` (VN NOT NULL, EN/JA nullable); anon đọc 0 dòng, ghi qua API bị chặn bởi RLS và REVOKE.
- Chưa quyết (`TBD (draft)`): thư viện DI/điều hướng ngoài cách hiện tại, lớp phân quyền theo từng người dùng khi app giữ dữ liệu cá nhân (xem `permissions.md`), mã ROUTE###/MODEL###/BL### (cấp khi reconcile), hạ tầng ngoài môi trường local, cách nạp `event`/`awards` ngoài `supabase db reset` (seed không đi theo `db push`).
