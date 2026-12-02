---
status: implemented
authored_by: takumi
created: 2026-12-01
---

# Feature List

**Project**: SAA Mock Project — ứng dụng Android (Kotlin + Jetpack Compose, package `com.thanhdnv.saa`) cùng backend Supabase chạy local
**Generated**: 2026-12-02
**Analysis Scope**: Màn Login (MoMorph [iOS] Login 8HGlvYGJWq, 375×812), màn Home SAA 2025 (MoMorph [iOS] Home OuH1BUTYT0, 375×1942) và màn Profile tạm; nguồn là `clarifications.md`, specs MoMorph và `.intent-enum.json` của plan login-screen (2026-12-01) và plan home-screen (2026-12-02). Login đã có code; Home, Profile, F003, F004 chưa có code.

**Code Format**: All codes MUST follow `F###_NameSlug` format (e.g., F001_Auth, F002_UserProfile)
**Screen Code Format**: All screen codes MUST follow `SCR###_NameSlug` format (e.g., SCR001_LoginForm)
**User Story Code Format**: All US codes MUST follow `US###_NameSlug` format (e.g., US001_Login)
**Background Logic Code Format**: All BL codes MUST follow `BL###_NameSlug` format (e.g., BL001_ScheduledReport)
**Permission Code Format**: All PERM codes MUST follow `PERM###_NameSlug` format (e.g., PERM001_ViewReports)

**Feature Types**:
- `ui` - Feature has UI screens (SCR###)
- `background` - Feature only has background logic (BL###, no SCR###)
- `mixed` - Feature has both UI screens and background logic

**Related Screens column format**: Accepts `SCR###`, `SCR###/REG###`, or mixed comma-separated (e.g., `SCR001, SCR002/REG003`). Tokenizer splits on `,` then on `/`. No intra-screen shorthand (`SCR###/REG001+REG002` invalid) — enumerate each ref explicitly.

**Partial-screen ownership note**: A feature with only a `SCR###/REG###` ref owns the region, NOT the parent SCR. The screen shell (`SCR###`) must be owned by a separate F### with a bare `SCR###` ref (typically a layout/dashboard feature).

**Cross-reference**: See ScreenList Regions subsection for region definitions and the `REG###_NameSlug` registry.

## Feature Hierarchy

**Note**: Features are sorted by priority from highest to lowest (P0 → P1 → P2 → P3). Priority levels:
- **P0**: Core functionality, blocking issues, or essential features
- **P1**: High priority, significant features
- **P2**: Medium priority, standard features
- **P3**: Low priority, nice-to-have features

| Code | Name | Type | Language | Workspace | Priority |
|------|------|------|----------|-----------|----------|
| F001_SunnerAuthentication | Sunner Authentication | mixed | Kotlin | android/, backend/ | P0 |
| F003_HomeEventOverview | Home Event Overview | mixed | Kotlin, SQL | android/, backend/ | P0 |
| F002_DisplayLanguage | Display Language Selection | ui | Kotlin | android/ | P1 |
| F004_AwardCatalog | Award Catalog | mixed | Kotlin, SQL | android/, backend/ | P1 |

## Feature Details

### F001_SunnerAuthentication: Sunner Authentication

**Type**: mixed
**Description**: Một Sunner đăng nhập bằng tài khoản Google bất kỳ (không giới hạn domain), giữ phiên đăng nhập qua các lần mở app, rồi vào Home; đăng xuất từ màn Profile tạm. Luồng đăng nhập: bấm "LOGIN With Google" → Credential Manager chọn tài khoản → Supabase `signInWithIdToken` → phiên hợp lệ → Home. Một mục đích nghiệp vụ duy nhất (có phiên đăng nhập hợp lệ), gồm các khả năng: đăng nhập, khôi phục phiên khi mở app, lớp vỏ đã đăng nhập (chuyển tab Home/Profile, Back, kiểm phiên mỗi lần app quay lại foreground, hộp thoại phiên hết hạn đè lên Home hoặc Profile), Profile tạm và đăng xuất. Trạng thái đăng nhập: idle → loading → success | error(network, generic) | cancelled (huỷ chọn tài khoản thì không báo lỗi, về idle). Lỗi hiện dưới nút bằng chữ màu cam; spinner trong nút và chặn bấm đúp khi đang đăng nhập. Khung màn Login tĩnh (logo, "ROOT FURTHER", mô tả, bản quyền) thuộc feature này. Từ plan home-screen (2026-12-02): Logout rời Home sang màn Profile tạm (SCR003_Profile: email đang đăng nhập + nút Logout, dùng chung header và thanh tab dưới với Home, tab Profile đang chọn; bấm tab "SAA 2025" hoặc Back thì về Home); hộp thoại xác nhận đăng xuất và hộp thoại phiên hết hạn dùng lại nguyên như cũ; khung màn SCR002_Home chuyển sang F003_HomeEventOverview, F001 chỉ còn điều hướng tới Home.

**Workspace**: android/ (UI Compose, Credential Manager, Supabase client, điều hướng gốc theo trạng thái phiên), backend/ (Supabase local: cấu hình Auth, provider Google bật, provider email tắt)
**Languages**: Kotlin
**Components**: TBD (draft)

**Related Screens**:
- SCR001_Login: Login (MoMorph [iOS] Login 8HGlvYGJWq). F001 sở hữu khung màn (bare SCR001); F002_DisplayLanguage chỉ sở hữu vùng dropdown ngôn ngữ (SCR001/REG001).
- SCR003_Profile: Profile tạm (email + nút Logout; dùng chung header và thanh tab dưới với Home). F001 sở hữu khung màn; F002_DisplayLanguage chỉ sở hữu vùng ô chọn ngôn ngữ (SCR003/REG001).
- Home (SCR002_Home) chỉ là đích điều hướng của F001 (sau đăng nhập, khi mở app có phiên, tab "SAA 2025" từ Profile); khung màn thuộc F003_HomeEventOverview.

**Related User Stories**:
- TBD (draft) — ý định: đăng nhập bằng tài khoản Google bất kỳ; thấy lỗi rõ ràng khi mạng lỗi hoặc lỗi chung; tự vào Home khi mở app với phiên còn hợp lệ; mở Profile tạm từ tab Profile; đăng xuất từ Profile (xác nhận → về Login); phiên hết hạn được báo bằng hộp thoại

**Related APIs/Routes**:
- TBD (draft) — Supabase Auth `signInWithIdToken` (gọi qua SDK, chưa gán mã ROUTE###); không có nav route: `AppRoot` đổi giữa Login và vỏ đã đăng nhập (tab Home, Profile) theo phiên

**Related Data Models**:
- TBD (draft) — người dùng do Supabase Auth quản lý; chưa có bảng riêng nào được quyết định

**Related Background Logic**:
- Không có (hook chặn domain đã gỡ 2026-12-01 — clarifications.md, "requirement change by user")

**Related Permissions**:
- Không có (luật theo domain email đã gỡ 2026-12-01); chỉ còn route guard theo phiên — xem `docs/system/permissions.md`

---

### F002_DisplayLanguage: Display Language Selection

**Type**: ui
**Description**: Người dùng app chọn ngôn ngữ hiển thị VN/EN/JA từ dropdown trên header (cờ + mã ngôn ngữ + mũi tên) ở màn Login, Home và Profile tạm; mặc định VN. Luồng: bấm dropdown → popup menu VN/EN/JA bật ngay dưới dropdown → chọn ngôn ngữ → nhãn/cờ cập nhật → toàn bộ chữ hiển thị render lại theo ngôn ngữ mới (kể cả nội dung bản địa hoá lấy từ Supabase: event và giải thưởng, thiếu bản dịch thì lùi về VN) → lựa chọn lưu cục bộ bằng DataStore và giữ lại ở lần mở app sau. Home và Profile tạm dùng lại đúng `LanguageSelector` của Login, cùng DataStore và cùng `ProvideAppLocale`. Bản dịch EN/JA do agent soạn (gồm chuỗi mới của Home/Profile: snackbar, thông báo lỗi, "Chưa có giải thưởng", nội dung event/awards), đánh dấu chờ người bản ngữ duyệt, chưa phải bản cuối. Không cần xác thực nên chạy độc lập với F001 (F001 chỉ dùng chuỗi đã bản địa hoá, gồm cả thông báo lỗi).

**Workspace**: android/
**Languages**: Kotlin
**Components**: TBD (draft)

**Related Screens**:
- SCR001/REG001: vùng dropdown ngôn ngữ ở header màn Login (MoMorph [iOS] Login 8HGlvYGJWq). Khung màn SCR001_Login thuộc F001_SunnerAuthentication.
- SCR002/REG001: vùng ô chọn ngôn ngữ ở header Home (MoMorph [iOS] Home OuH1BUTYT0). Khung màn SCR002_Home thuộc F003_HomeEventOverview.
- SCR003/REG001: vùng ô chọn ngôn ngữ ở header dùng chung trên Profile tạm. Khung màn SCR003_Profile thuộc F001_SunnerAuthentication.

**Related User Stories**:
- TBD (draft) — ý định: chọn ngôn ngữ VN/EN/JA (từ Login, Home hoặc Profile tạm); Home hiển thị lại theo ngôn ngữ đã chọn; ngôn ngữ đã chọn được giữ sau khi mở lại app

**Related APIs/Routes**:
- TBD (draft) — không có API; chỉ lưu cục bộ

**Related Data Models**:
- TBD (draft) — tuỳ chọn ngôn ngữ lưu trong DataStore (chưa gán mã MODEL###)

**Related Background Logic**:
- TBD (draft) — không có

**Related Permissions**:
- TBD (draft) — không có (không cần đăng nhập)

---

### F003_HomeEventOverview: Home Event Overview

**Type**: mixed
**Description**: Sunner đã đăng nhập xem tổng quan sự kiện SAA 2025 ngay khi vào app và dùng Home làm điểm xuất phát. Luồng: vào Home → tải bản ghi `event` từ Supabase (spinner khi tải; lỗi thì thông báo bản địa hoá + nút Thử lại; chỉ khối event bị ảnh hưởng, chữ tĩnh luôn hiển thị) → hiển thị hero ROOT FURTHER, bộ đếm ngược DAYS/HOURS/MINUTES tới 2026-12-26 00:00 +07 (về 0 thì hiện 00/00/00 và ẩn "Coming soon"), Thời gian (giờ UTC+7 bất kể múi giờ máy), Địa điểm, ghi chú tường thuật (3 trường cuối lấy từ `event`, VN/EN/JA, thiếu bản dịch thì lùi về VN). Ngoài ra Home chứa nội dung tĩnh từ string resources: đoạn Root Further, khối giới thiệu Sun* Kudos (banner, "ĐIỂM MỚI CỦA SAA 2025", đoạn mô tả, nút Chi tiết, luôn hiện), header (logo SAA, tìm kiếm, chuông — chấm đỏ ẩn, giữ cờ `hasUnread`), nút nổi (FAB), thanh tab dưới (SAA 2025 đang chọn, Awards, Kudos, Profile). Mọi đích chưa có (ABOUT AWARD, ABOUT KUDOS, "Chi tiết" của giải và Kudos, FAB, Tìm kiếm, Chuông, tab Awards, tab Kudos) hiện snackbar bản địa hoá "Sắp ra mắt" và ở lại Home; bấm lặp không xếp chồng; bấm tab SAA 2025 đang chọn thì không làm gì. Tab Profile chuyển sang màn Profile tạm của F001. Một mục đích nghiệp vụ duy nhất: nắm tình hình sự kiện và điều hướng từ Home; các khả năng (đếm ngược, thông tin event, vỏ điều hướng, nội dung tĩnh) cùng phục vụ mục đích đó. Khối Awards trên Home thuộc F004, khung màn thuộc feature này. Hiển thị đếm ngược là logic có unit test RED-first.

**Workspace**: android/ (Compose, đếm ngược, đọc bảng `event` qua supabase-kt), backend/ (migration bảng `event` + RLS chỉ đọc cho người đã đăng nhập, dữ liệu seed, test pgTAP)
**Languages**: Kotlin, SQL
**Components**: TBD (draft)

**Related Screens**:
- SCR002_Home: Home (MoMorph [iOS] Home OuH1BUTYT0). F003 sở hữu khung màn (bare SCR002_Home), thay cho Home tạm trước đây của F001; F004 chỉ sở hữu vùng Awards, F002 chỉ sở hữu vùng chọn ngôn ngữ ở header.

**Related User Stories**:
- TBD (draft) — ý định: xem hero + đếm ngược + thời gian/địa điểm/tường thuật; xem trạng thái tải/lỗi/thử lại của khối event; đếm ngược về 0 thì hiện 00 và ẩn "Coming soon"; đọc đoạn Root Further và giới thiệu Kudos; bấm đích chưa có thì thấy snackbar "Sắp ra mắt" (ý định mở Profile từ tab thuộc F001)

**Related APIs/Routes**:
- TBD (draft) — Supabase PostgREST đọc bảng `event` qua SDK (chưa gán mã ROUTE###); không có nav route: Home là tab của vỏ đã đăng nhập (`SignedInShellRoute`)

**Related Data Models**:
- TBD (draft) — bảng `event` (thời điểm bắt đầu, địa điểm và ghi chú tường thuật theo VN/EN/JA); chưa gán mã MODEL###

**Related Background Logic**:
- Không có (đếm ngược chạy trong UI, không phải tác vụ nền)

**Related Permissions**:
- TBD (draft) — chính sách RLS: người đã đăng nhập được đọc `event`, không ghi; chưa gán mã PERM###

---

### F004_AwardCatalog: Award Catalog

**Type**: mixed
**Description**: Sunner duyệt hệ thống giải thưởng ngay trên Home ("Sun* Annual Awards 2025" / "Hệ thống giải thưởng"). Luồng: Home mở → tải bảng `awards` từ Supabase → danh sách thẻ cuộn ngang (6 giải seed: Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP; thứ tự theo cột order) → mỗi thẻ gồm ảnh đóng gói trong app (tra theo image key, key lạ thì dùng nền giải thưởng chung), tên, mô tả đầy đủ cắt 3 dòng có dấu "…", và "Chi tiết ↗" (hiện snackbar "Sắp ra mắt", do F003 cung cấp cơ chế). Tên và mô tả lưu VN/EN/JA, chọn theo ngôn ngữ đang dùng, thiếu thì lùi về VN. Trạng thái: spinner khi tải; lỗi thì thông báo bản địa hoá + nút Thử lại; rỗng thì "Chưa có giải thưởng"; không có cache offline. Tên và mô tả giải lấy nguyên văn từ màn Figma "Awards" (không do agent soạn cho VN); số lượng và giá trị giải không lưu (YAGNI, thêm khi có màn Award Detail). Tách khỏi F003 vì là mục đích nghiệp vụ riêng (duyệt giải thưởng), có dữ liệu và quy tắc truy cập riêng (bảng `awards` + RLS), và kiểm thử độc lập được (pgTAP + unit test chọn ngôn ngữ/ánh xạ ảnh + trạng thái UI) mà không cần đếm ngược hay vỏ Home. Khối Awards đồng thời là vùng của màn Home nên chỉ sở hữu vùng, không sở hữu khung.

**Workspace**: android/ (Compose, đọc `awards` qua supabase-kt, drawable ảnh giải), backend/ (migration bảng `awards`, RLS chỉ đọc cho người đã đăng nhập, seed 6 giải, test pgTAP)
**Languages**: Kotlin, SQL
**Components**: TBD (draft)

**Related Screens**:
- SCR002/REG002: vùng Awards trên Home. F004 chỉ sở hữu vùng này; khung màn SCR002_Home thuộc F003_HomeEventOverview.

**Related User Stories**:
- TBD (draft) — ý định: xem danh sách 6 giải thưởng theo ngôn ngữ đang chọn; thấy trạng thái tải/lỗi/thử lại/rỗng; bấm "Chi tiết" thấy snackbar "Sắp ra mắt"

**Related APIs/Routes**:
- TBD (draft) — Supabase PostgREST đọc bảng `awards` qua SDK (chưa gán mã ROUTE###)

**Related Data Models**:
- TBD (draft) — bảng `awards` (tên, mô tả theo VN/EN/JA, image key, order); chưa gán mã MODEL###

**Related Background Logic**:
- Không có

**Related Permissions**:
- TBD (draft) — chính sách RLS: người đã đăng nhập được đọc `awards`, không ghi; chưa gán mã PERM###

---

## Summary

- **Total Features**: 4
- **Total Screens**: 3
- **Total User Stories**: TBD (draft)
- **Total Routes**: TBD (draft)
- **Total Data Models**: TBD (draft)
- **Total Background Logic**: 0
- **Total Permissions**: TBD (draft)
- **Languages Detected**: Kotlin, SQL

## Cross-Reference Validation

- [x] All F### codes are unique
