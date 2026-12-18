---
status: implemented
authored_by: takumi
created: 2026-12-01
---

# Feature List

**Project**: SAA Mock Project — ứng dụng Android (Kotlin + Jetpack Compose, package `com.thanhdnv.saa`) cùng backend Supabase chạy local
**Generated**: 2026-12-02
**Analysis Scope**: Màn Login (MoMorph [iOS] Login 8HGlvYGJWq, 375×812), màn Home SAA 2025 (MoMorph [iOS] Home OuH1BUTYT0, 375×1942) và màn Profile tạm; nguồn là `clarifications.md`, specs MoMorph và `.intent-enum.json` của plan login-screen (2026-12-01) và plan home-screen (2026-12-02). Màn Awards (MoMorph [iOS] Award_MVP b2BuS8HYIt) thuộc plan awards-screen (2026-12-03). Cả bốn màn và bốn feature đã có code trên nhánh `feat/home-awards` (đối chiếu 2026-12-04). Màn Kudos (MoMorph [iOS] Sun*Kudos fO0Kt19sZZ, SCR005_Kudos) và hai feature mới F005_KudosBoard, F006_KudosHeart thuộc plan kudos-screen (2026-12-09), đăng ký lúc promote trước khi có code (nhánh `feat/home-kudos`); F001–F004 cập nhật delta cùng plan. Màn Viết Kudo (MoMorph PV7jBVZU1N, SCR008_WriteKudo) và màn Tiêu chuẩn cộng đồng (MoMorph xms7csmDhD, SCR009_CommunityStandards) cùng feature mới F007_KudosCompose thuộc plan write-kudo-screen (2026-12-13), đăng ký lúc promote trước khi có code (nhánh `feat/home-write-kudo`).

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
| F005_KudosBoard | Kudos Board | mixed | Kotlin, SQL | android/, backend/ | P0 |
| F006_KudosHeart | Kudos Heart | mixed | Kotlin, SQL | android/, backend/ | P0 |
| F002_DisplayLanguage | Display Language Selection | ui | Kotlin | android/ | P1 |
| F004_AwardCatalog | Award Catalog | mixed | Kotlin, SQL | android/, backend/ | P1 |
| F007_KudosCompose | Kudos Compose | mixed | Kotlin, SQL | android/, backend/ | P1 |

## Feature Details

### F001_SunnerAuthentication: Sunner Authentication

**Type**: mixed
**Description**: Một Sunner đăng nhập bằng tài khoản Google bất kỳ (không giới hạn domain), giữ phiên đăng nhập qua các lần mở app, rồi vào Home; đăng xuất từ màn Profile tạm. Luồng đăng nhập: bấm "LOGIN With Google" → Credential Manager chọn tài khoản → Supabase `signInWithIdToken` → phiên hợp lệ → Home. Một mục đích nghiệp vụ duy nhất (có phiên đăng nhập hợp lệ), gồm các khả năng: đăng nhập, khôi phục phiên khi mở app, lớp vỏ đã đăng nhập (chuyển tab Home/Profile, Back, kiểm phiên mỗi lần app quay lại foreground, hộp thoại phiên hết hạn đè lên Home hoặc Profile), Profile tạm và đăng xuất. Trạng thái đăng nhập: idle → loading → success | error(network, generic) | cancelled (huỷ chọn tài khoản thì không báo lỗi, về idle). Lỗi hiện dưới nút bằng chữ màu cam; spinner trong nút và chặn bấm đúp khi đang đăng nhập. Khung màn Login tĩnh (logo, "ROOT FURTHER", mô tả, bản quyền) thuộc feature này. Từ plan home-screen (2026-12-02): Logout rời Home sang màn Profile tạm (SCR003_Profile: email đang đăng nhập + nút Logout, dùng chung header và thanh tab dưới với Home, tab Profile đang chọn; bấm tab "SAA 2025" hoặc Back thì về Home); hộp thoại xác nhận đăng xuất và hộp thoại phiên hết hạn dùng lại nguyên như cũ; khung màn SCR002_Home chuyển sang F003_HomeEventOverview, F001 chỉ còn điều hướng tới Home.

**Cập nhật (plan 261203-0945-awards-screen)**: Cập nhật feature đã ship. Mục đích nghiệp vụ không đổi (Sunner có phiên đăng nhập hợp lệ). Delta: vỏ đã đăng nhập (`SignedInShellRoute`) có thêm tab Awards thật, thay cho snackbar "Sắp ra mắt" hiện nay. Luồng: bấm tab Awards trên thanh tab dưới → vỏ chuyển sang màn Awards (tab Awards đang chọn); bấm Back hệ thống trên Awards → về Home (cùng quy tắc với Profile). Giữ trong phiên: giải đang chọn và vị trí cuộn của Awards sống qua các lần chuyển Home ↔ Awards ↔ Profile (như Home đã giữ vị trí cuộn); đăng xuất hoặc khởi động lại app thì về giải đầu tiên. Kiểm tra phiên mỗi lần app quay lại foreground và hộp thoại phiên hết hạn vẫn chạy, nay áp dụng cho cả Awards. Home và Awards tải riêng: Home giữ lần tải event + awards khi vào vỏ như cũ; Awards tải awards (gồm số lượng và giá trị giải) lần đầu mở tab trong phiên (F004 sở hữu lần tải này). Ranh giới với F004: F001 chỉ sở hữu vòng đời của lựa chọn (hoist ở vỏ, reset khi đăng xuất); ý nghĩa của lựa chọn (mặc định giải đầu, đặt giải từ điểm vào, cuộn lên đầu) thuộc F004. Lưu ý kích thước file: `SignedInShellRoute.kt` đã 138 dòng, thêm tab thứ ba không được đẩy vượt 200.

**Cập nhật (plan 261209-1000-kudos-screen)**: Cập nhật feature đã ship. Mục đích nghiệp vụ không đổi (Sunner có phiên đăng nhập hợp lệ). Delta: vỏ đã đăng nhập (`SignedInShellRoute`) có thêm tab Kudos thật (`SelectedTab.Kudos`), thay cho snackbar "Sắp ra mắt" hiện nay; ánh xạ tab ở `ShellTabMapping` cập nhật theo. Bấm Back hệ thống trên Kudos → về Home (cùng quy tắc với Awards/Profile; dropdown lọc đang mở tự nhận Back trước). Vỏ hoist vị trí cuộn của Kudos như Home/Awards và `KudosViewModel` đặt lại khi đăng xuất, kiểm phiên mỗi lần app quay lại foreground và hộp thoại phiên hết hạn nay áp dụng cho cả Kudos; thứ tự ưu tiên hộp thoại giữ nguyên (phiên hết hạn > xác nhận đăng xuất > popup lỗi của tab). Lần tải Kudos chạy lần đầu mở tab trong phiên (F005 sở hữu lần tải này; F001 chỉ sở hữu vòng đời). Vỏ nhận thêm một lambda mở Kudos (cùng kiểu `openAwards`) để F003 và F004 gọi, cuộn lên đầu. Thay chỗ hiện "Sắp ra mắt" chỉ phục vụ một loại thông báo bằng một chỗ hiện toast chung của vỏ, dùng cho "Sắp ra mắt", Copy Link và lỗi thả tim (không để thông báo mới bị bỏ rơi khi một toast khác đang hiện — quy tắc hiện tại "bấm khi đang hiện thì bỏ qua" phải được định lại trong spec). Lưu ý kích thước file: `SignedInShellTabBody` đã 13 tham số, thêm Kudos nên gom ba trạng thái cuộn thành một đối tượng; `SignedInShellRoute.kt` đã 137 dòng, không để vượt 200.

**Workspace**: android/ (UI Compose, Credential Manager, Supabase client, điều hướng gốc theo trạng thái phiên), backend/ (Supabase local: cấu hình Auth, provider Google bật, provider email tắt)
**Languages**: Kotlin
**Components**: TBD (draft)

**Related Screens**:
- SCR001_Login: Login (MoMorph [iOS] Login 8HGlvYGJWq). F001 sở hữu khung màn (bare SCR001); F002_DisplayLanguage chỉ sở hữu vùng dropdown ngôn ngữ (SCR001/REG001).
- SCR003_Profile: Profile tạm (email + nút Logout; dùng chung header và thanh tab dưới với Home). F001 sở hữu khung màn; F002_DisplayLanguage chỉ sở hữu vùng ô chọn ngôn ngữ (SCR003/REG001).
- Home (SCR002_Home) chỉ là đích điều hướng của F001 (sau đăng nhập, khi mở app có phiên, tab "SAA 2025" từ Profile); khung màn thuộc F003_HomeEventOverview.
- Awards (SCR004_Awards) chỉ là đích điều hướng của F001 (tab Awards, Back về Home); khung màn thuộc F004_AwardCatalog.
- Kudos (SCR005_Kudos) chỉ là đích điều hướng của F001 (tab Kudos, Back về Home); khung màn thuộc F005_KudosBoard.

**Related User Stories**:
- TBD (draft) — ý định: đăng nhập bằng tài khoản Google bất kỳ; thấy lỗi rõ ràng khi mạng lỗi hoặc lỗi chung; tự vào Home khi mở app với phiên còn hợp lệ; mở Profile tạm từ tab Profile; đăng xuất từ Profile (xác nhận → về Login); phiên hết hạn được báo bằng hộp thoại

**Related APIs/Routes**:
- TBD (draft) — Supabase Auth `signInWithIdToken` (gọi qua SDK, chưa gán mã ROUTE###); không có nav route: `AppRoot` đổi giữa Login và vỏ đã đăng nhập (tab Home, Awards, Profile) theo phiên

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

**Cập nhật (plan 261203-0945-awards-screen)**: Cập nhật feature đã ship. Mục đích không đổi (chọn ngôn ngữ VN/EN/JA, lưu cục bộ bằng DataStore). Delta: header dùng chung (đã có trên Login, Home, Profile) xuất hiện thêm trên màn Awards với cùng `LanguageSelector` (popup menu bật ngay dưới ô chọn), cùng DataStore, cùng `ProvideAppLocale`. Đổi ngôn ngữ ở Awards thì toàn bộ chữ trên màn render lại: nhãn ô chọn giải, tên, mô tả, đơn vị số lượng, ghi chú giá trị, định dạng tiền (VN "15.000.000 VNĐ", EN/JA "15,000,000 VND") và chuỗi tĩnh; thiếu bản dịch thì lùi về VN; giải đang chọn giữ nguyên (chọn theo id, không theo tên). Chuỗi EN/JA mới của Awards (nhãn, thông báo, gợi ý "Kéo xuống để tải lại", đơn vị, ghi chú) do agent soạn, đánh dấu `<!-- JA draft: pending native review -->`, chờ người bản ngữ duyệt. Quy tắc định dạng tiền và số lượng thuộc F004; F002 chỉ sở hữu vùng ô chọn và việc lưu/áp dụng ngôn ngữ.

**Cập nhật (plan 261209-1000-kudos-screen)**: Cập nhật feature đã ship. Mục đích không đổi (chọn ngôn ngữ VN/EN/JA, lưu cục bộ bằng DataStore). Delta: header dùng chung (đã có trên Login, Home, Profile, Awards) hiện thêm trên màn Kudos với cùng `LanguageSelector`, cùng DataStore, cùng `ProvideAppLocale`. Đổi ngôn ngữ ở Kudos thì toàn bộ chữ trên màn render lại không cần tải lại dữ liệu: tiêu đề, nhãn bộ lọc, các dòng chỉ số, định dạng số/thời gian, toast "Link copied — ready to share!", "Hiện tại chưa có Kudos nào.", gợi ý "Kéo xuống để tải lại" và chuỗi "Sắp ra mắt"; thiếu bản dịch thì lùi về VN. Dữ liệu từ Supabase có cột `_vn/_en/_ja` (tên quà trong `secret_boxes`) cũng đổi theo. Chuỗi Kudos mới (khoảng 40 khoá × 3 ngôn ngữ, `strings_kudos.xml` ở cả ba thư mục `values`) VN lấy nguyên văn từ Figma; EN/JA do agent soạn và đánh dấu `<!-- EN draft: pending native review -->` / `<!-- JA draft: pending native review -->`; lần đầu dùng `<plurals>` cho số đếm. Quy tắc dữ liệu và định dạng của từng khối thuộc F005/F006; F002 chỉ sở hữu vùng ô chọn và việc lưu/áp dụng ngôn ngữ.

**Workspace**: android/
**Languages**: Kotlin
**Components**: TBD (draft)

**Related Screens**:
- SCR001/REG001: vùng dropdown ngôn ngữ ở header màn Login (MoMorph [iOS] Login 8HGlvYGJWq). Khung màn SCR001_Login thuộc F001_SunnerAuthentication.
- SCR002/REG001: vùng ô chọn ngôn ngữ ở header Home (MoMorph [iOS] Home OuH1BUTYT0). Khung màn SCR002_Home thuộc F003_HomeEventOverview.
- SCR003/REG001: vùng ô chọn ngôn ngữ ở header dùng chung trên Profile tạm. Khung màn SCR003_Profile thuộc F001_SunnerAuthentication.
- SCR004/REG001: vùng ô chọn ngôn ngữ ở header trên Awards (MoMorph [iOS] Award_MVP b2BuS8HYIt). Khung màn SCR004_Awards thuộc F004_AwardCatalog.
- SCR005/REG001: vùng ô chọn ngôn ngữ ở header trên Kudos (MoMorph [iOS] Sun*Kudos fO0Kt19sZZ). Khung màn SCR005_Kudos thuộc F005_KudosBoard.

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

**Cập nhật (plan 261203-0945-awards-screen)**: Cập nhật feature đã ship. Mục đích không đổi (nắm tình hình sự kiện và điều hướng từ Home). Delta: nút ABOUT AWARD trên Home không còn hiện snackbar "Sắp ra mắt" mà mở màn Awards ở tab Awards với giải đầu tiên được chọn, cuộn lên đầu. Tab Awards trên thanh tab dưới của Home cũng thôi báo "Sắp ra mắt" (hành vi tab thuộc F001). Các đích khác (ABOUT KUDOS, "Chi tiết" của Kudos, FAB, Tìm kiếm, Chuông, tab Kudos) giữ snackbar "Sắp ra mắt". Header, thanh tab dưới và khối Kudos của F003 được dùng lại nguyên trên Awards (không sao chép). Cần định rõ trong spec: lỗi tải `event` không được bật popup lỗi trên tab Awards (event không liên quan màn đó); xem câu hỏi mở bên dưới. Thẻ giải trên Home (vùng F004) đổi chữ mô tả: thay `\n` bằng khoảng trắng để giữ nguyên giao diện Home đã duyệt — phần này do F004 sở hữu.

**Cập nhật (plan 261209-1000-kudos-screen)**: Cập nhật feature đã ship. Mục đích không đổi (nắm tình hình sự kiện và điều hướng từ Home). Delta: ba lối vào từ Home không còn hiện "Sắp ra mắt" mà mở tab Kudos, cuộn lên đầu — nút nổi "S" (chỉ vẽ khi đang ở Home), nút "Chi tiết" của khối Kudos trên Home (`HomeTapTarget.KudosDetail`) và nút ABOUT KUDOS ở hero. Tab Kudos trên thanh tab dưới của Home cũng thôi báo "Sắp ra mắt" (hành vi tab thuộc F001). Các đích còn lại (Tìm kiếm, Chuông) giữ "Sắp ra mắt". Các giá trị enum `FabPen`/`FabKudos` không dùng ở đâu, bỏ qua. Header, thanh tab dưới và khối Kudos của F003 vẫn được dùng nguyên, không sao chép.

**Workspace**: android/ (Compose, đếm ngược, đọc bảng `event` qua supabase-kt), backend/ (migration bảng `event` + RLS chỉ đọc cho người đã đăng nhập, dữ liệu seed, test pgTAP)
**Languages**: Kotlin, SQL
**Components**: TBD (draft)

**Related Screens**:
- SCR002_Home: Home (MoMorph [iOS] Home OuH1BUTYT0). F003 sở hữu khung màn (bare SCR002_Home), thay cho Home tạm trước đây của F001; F004 chỉ sở hữu vùng Awards, F002 chỉ sở hữu vùng chọn ngôn ngữ ở header.
- Kudos (SCR005_Kudos) chỉ là đích điều hướng của nút nổi "S", ABOUT KUDOS và "Chi tiết" của khối Kudos trên Home; khung màn thuộc F005_KudosBoard.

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

**Cập nhật (plan 261203-0945-awards-screen)**: Cập nhật feature đã ship; đây là feature mang phần thay đổi chính của plan. Mục đích không đổi (Sunner tìm hiểu hệ thống giải thưởng); mở rộng từ danh sách thẻ trên Home sang màn chi tiết Awards. Luồng: vào Awards → thấy tiêu đề "Sun* Annual Awards 2025 / Hệ thống giải thưởng SAA 2025" + ô chọn giải (hiện tên giải đang chọn) → bấm ô thì popup menu bật ngay dưới, cùng kiểu `LanguageSelector` (nền tối, viền vàng nhạt, mục đang chọn được tô sáng) → chọn 1 trong 6 giải (Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP) thì menu đóng, nội dung đổi và cuộn tới khối ảnh giải → xem ảnh giải, tên, mô tả (giữ ngắt đoạn), "Số lượng giải thưởng" (luôn 2 chữ số: 01, 02, 10) + đơn vị (Cá nhân / Tập thể / Cá nhân hoặc tập thể), "Giá trị giải thưởng" gồm 1..n dòng giá trị + ghi chú (Signature 2025 - Creator có 2 dòng: cá nhân 5.000.000, tập thể 8.000.000), cuối màn là khối Sun* Kudos tĩnh luôn hiện. Dữ liệu từ Supabase: thêm cột vào `awards` (`quantity`, `quantity_unit_vn/en/ja`) và bảng con `award_prizes(award_id, sort_order, amount_vnd bigint, note_vn/en/ja)` RLS chỉ đọc; migration viết lại mô tả VN có `\n` theo ngắt đoạn trên bản Figma render (EN/JA theo cùng cấu trúc đoạn). Định dạng: tiền VN "15.000.000 VNĐ", EN/JA "15,000,000 VND" (DB lưu số nguyên VND). Điểm vào: tab Awards và ABOUT AWARD (F003) mở giải đầu tiên; "Chi tiết" trên thẻ giải ở Home (vùng REG002) mở đúng giải đó; cả hai đặt giải đang chọn và cuộn lên đầu. Trạng thái: spinner khi tải; lỗi thì hiện popup Đóng/Thử lại cùng kiểu với Home nhưng chỉ cho lần tải của Awards, sau Đóng hiện gợi ý "Kéo xuống để tải lại"; kéo để làm mới tải lại awards; rỗng thì "Chưa có giải thưởng". Lần tải riêng của Awards (gồm số lượng và giá trị giải), chạy lần đầu mở tab Awards trong phiên; chuyển tab giữ dữ liệu; đăng xuất thì xoá (2026-12-03, thay quyết định tải chung). Thẻ giải trên Home: thay `\n` trong mô tả bằng khoảng trắng để không đổi giao diện đã duyệt. Quy tắc kiểm thử: UI theo `visual-contract` (so ảnh chụp thiết bị với Figma); logic chọn giải, ánh xạ dữ liệu, định dạng tiền/số lượng làm RED-first bằng unit test; SQL/RLS bằng pgTAP; mở rộng E2E A22 thêm đường Home → Awards → đổi giải. Top Talent chưa có màn iOS: nội dung lấy từ màn web "Hệ thống giải" (zFYDgyj_pD), cùng template.

**Cập nhật (plan 261209-1000-kudos-screen)**: Cập nhật feature đã ship. Mục đích không đổi (Sunner tìm hiểu hệ thống giải thưởng). Delta rất nhỏ: nút "Chi tiết" của khối Sun* Kudos tĩnh ở cuối màn Awards (đang `onKudosDetailClick = onComingSoon`) không còn hiện "Sắp ra mắt" mà mở tab Kudos, cuộn lên đầu; khối vẫn dùng lại `KudosSection` của F003, không có logic riêng. Không đổi dữ liệu, lần tải, trạng thái hay chọn giải của Awards.

**Workspace**: android/ (Compose, đọc `awards` qua supabase-kt, drawable ảnh giải), backend/ (migration bảng `awards` và `award_prizes`, RLS chỉ đọc cho người đã đăng nhập, seed 6 giải và 7 dòng giá trị, test pgTAP)
**Languages**: Kotlin, SQL
**Components**: TBD (draft)

**Related Screens**:
- SCR002/REG002: vùng Awards trên Home. F004 chỉ sở hữu vùng này; khung màn SCR002_Home thuộc F003_HomeEventOverview.
- SCR004_Awards: Awards (MoMorph [iOS] Award_MVP b2BuS8HYIt). F004 sở hữu khung màn (bare SCR004_Awards); F002_DisplayLanguage chỉ sở hữu vùng ô chọn ngôn ngữ ở header (SCR004/REG001); header chung, khối Kudos và thanh tab dưới do F003 cung cấp, tab Awards và Back do F001.
- Kudos (SCR005_Kudos) chỉ là đích điều hướng của "Chi tiết" khối Kudos trên Awards; khung màn thuộc F005_KudosBoard.

**Related User Stories**:
- TBD (draft) — ý định: xem danh sách 6 giải thưởng theo ngôn ngữ đang chọn; thấy trạng thái tải/lỗi/thử lại/rỗng; bấm "Chi tiết" mở màn Awards ở đúng giải; chọn giải ở ô chọn và xem ảnh, mô tả, số lượng, giá trị theo ngôn ngữ

**Related APIs/Routes**:
- TBD (draft) — Supabase PostgREST đọc bảng `awards` kèm `award_prizes` (select lồng) qua SDK (chưa gán mã ROUTE###); Awards là tab của vỏ, không có nav route

**Related Data Models**:
- TBD (draft) — bảng `awards` (tên, mô tả theo VN/EN/JA, image key, order, số lượng và đơn vị) và bảng `award_prizes` (dòng giá trị: số tiền VND + ghi chú VN/EN/JA); chưa gán mã MODEL###

**Related Background Logic**:
- Không có

**Related Permissions**:
- TBD (draft) — chính sách RLS: người đã đăng nhập được đọc `awards` và `award_prizes`, không ghi; chưa gán mã PERM###

---

### F005_KudosBoard: Kudos Board

**Type**: mixed
**Description**: Feature mới, mang phần lớn công việc của plan. Mục đích nghiệp vụ duy nhất: Sunner đã đăng nhập nắm tình hình ghi nhận đồng nghiệp ("Sun* Kudos") ở một màn, thu hẹp theo hashtag hoặc phòng ban người nhận, và chép link một Kudos để chia sẻ. Thiết kế dùng iOS Sun*Kudos fO0Kt19sZZ; hành vi lấy từ spec web MaZUn5xHXZ ở chỗ spec iOS trống. Dữ liệu thật từ Supabase cho mọi khối. Các khả năng (CAP) dự kiến:
- **Khung màn và tải dữ liệu**: tiêu đề "Sun* Annual Awards 2025 / Sun* Kudos" dùng lại `HomeSectionHeader`, header ghim (`PinnedHeaderScreen`) và thanh tab dưới của vỏ; không có nút nổi trên màn này (ô "Hôm nay, bạn muốn gửi kudos đến ai?" thay vai trò cây bút, bấm thì mở màn Viết Kudo của F007_KudosCompose). Tải lần đầu khi mở tab trong phiên, spinner khi tải; lỗi thì popup Đóng/Thử lại dùng chung kiểu Home/Awards, sau Đóng hiện gợi ý "Kéo xuống để tải lại"; kéo để làm mới; rỗng thì "Hiện tại chưa có Kudos nào."; đăng xuất thì xoá. Bốn khối (Highlight, Spotlight, chỉ số cá nhân + quà, All Kudos) tải độc lập, khối lỗi báo lỗi trong vùng của mình và cùng góp vào một popup chung. Các lối vào từ Home/Awards chỉ cần mở tab, cuộn lên đầu.
- **Highlight Kudos (top 5)**: carousel ngang, thẻ giữa nổi bật, chỉ báo trang "n/5", nút trước/sau (vô hiệu ở hai đầu). Xếp hạng theo số người đã thả tim (số hiện trên thẻ, không tính trọng số); hoà thì Kudos mới hơn trước, rồi theo id. Thẻ hiện người gửi, người nhận (kèm số sao theo số Kudos nhận được: từ 10/20/50 là 1/2/3 sao), thời gian, nội dung, hashtag, số tim, nút Copy Link; bấm người gửi/người nhận/thẻ → "Sắp ra mắt".
- **Spotlight board**: tổng số Kudos và tên người nhận lấy từ DB, bày trong khung theo bố cục cố định (tính từ id để ổn định giữa các lần tải); kéo để pan, chụm để thu phóng, nhấn đúp để đặt lại; dòng "08:30PM X đã nhận được một Kudos mới" lấy từ Kudos mới nhất; ô tìm kiếm Sunner → "Sắp ra mắt". Không bị bộ lọc tác động.
- **Chỉ số cá nhân và danh sách quà**: số Kudos nhận, số Kudos gửi, số tim nhận được (tổng trọng số trên các Kudos mình gửi, lấy từ bảng của F006), số Secret Box đã mở/chưa mở; danh sách "10 SUNNER NHẬN QUÀ MỚI NHẤT" lấy từ khung nhìn `kudos_recent_gifts` (dữ liệu `secret_boxes` seed, chỉ đọc; chưa có hộp nào mở thì hiện "Chưa có dữ liệu"); huy hiệu "x2" ở khối thống kê theo cờ `is_special_day` do máy chủ tính. Tài khoản đăng nhập khớp một `sunners` theo email phía server; không khớp thì các chỉ số cá nhân bằng 0. "Mở quà" → "Sắp ra mắt".
- **All Kudos (3 Kudos mới nhất)**: 3 Kudos mới nhất, tuân theo bộ lọc đang chọn, kèm nút "View all Kudos" mở màn All Kudos (SCR006_AllKudos).
- **Màn All Kudos (cập nhật, plan 261210-2113-view-all-kudos-screen)**: màn con của tab Kudos; mọi Kudos không lọc, mới nhất trước, cuộn vô hạn 10 thẻ/trang theo mốc (created_at, id) với chỉ mục mới `kudos(created_at desc, id)`; thanh trên và tiêu đề ghim; tim dùng chung kho tim của tab; lỗi trang đầu → popup Close/Retry, lỗi trang sau → toast; mỗi lần mở tải lại từ đầu.
- **Màn chi tiết Kudo (cập nhật, plan 261211-1648-kudo-detail-screen)**: "Xem chi tiết" hoặc bấm thân thẻ ở Highlight, khối ALL KUDOS và màn All Kudos mở màn con SCR007_KudoDetail; tải lại theo id mỗi lần mở (kéo để làm mới, lỗi → popup Close/Retry, mất Kudos → "Kudos này không còn tồn tại."); hiện đủ nội dung và hashtag, 0..5 ảnh từ bucket Storage riêng tư `kudos-images` (Coil, header Bearer, xoá cache khi đăng xuất), trình xem ảnh toàn màn hình vuốt ngang; Kudos ẩn danh (`kudos.is_anonymous`, `anonymous_name` ≤ 50 ký tự) được `kudos_feed` che người gửi ở mọi nơi, luật tim và thống kê giữ nguyên.
- **Bộ lọc Hashtag / Phòng ban**: hai dropdown dùng thiết kế iOS V5GRjAdJyb; bấm lại mục đang chọn thì bỏ chọn; các bộ lọc kết hợp bằng AND; Phòng ban = phòng ban người nhận; đổi bộ lọc thì carousel về trang 1; áp dụng cho Highlight và All Kudos (không áp cho Spotlight). Bấm một hashtag trên thẻ cũng đặt bộ lọc hashtag. Dropdown đang mở phải tự nhận Back.
- **Copy Link**: chép `<tiền tố URL trong BuildConfig>/kudos/<id>` vào clipboard và luôn hiện toast "Link copied — ready to share!" (VN/EN/JA), kể cả khi Android 13+ đã hiện khung xác nhận của hệ thống. Phần mở link ngoài phạm vi.
Dữ liệu (migration `20261209093416_*` và `20261209201000_*`): bảng mới `sunners` (tên, mã phòng ban, danh hiệu seed như "Legend Hero", avatar, email; email không bao giờ trả cho app), `kudos`, `hashtags` + bảng nối, `secret_boxes` (đọc-chỉ, seed), các khung nhìn đọc chạy bằng quyền chủ sở hữu (không `security_invoker`, không cột `email`): `kudos_feed` gộp số tim (chỉ số đếm), "đã tim bởi mình", "Kudos do mình gửi", hashtag, mã phòng ban và danh hiệu hai bên, số Kudos đã nhận của người gửi/nhận, cùng `kudos_spotlight_receivers`, `kudos_my_stats`, `kudos_recent_gifts`, `kudos_filter_departments`; app không đọc trực tiếp `sunners` hay `kudos_hearts` của người khác; seed từ tên trong Figma; avatar là chữ cái đầu (chưa thêm thư viện ảnh). Danh sách Highlight chọn tối đa 5, All Kudos tối đa 3 (LIMIT trong truy vấn, không kéo hết rồi cắt ở app). Quy tắc kiểm thử: UI theo `visual-contract` (so ảnh chụp thiết bị với Figma; dữ liệu thiết kế MoMorph V1 chưa đồng bộ, không có PNG nên so khớp yếu hơn Awards); logic bộ lọc, carousel, thứ tự xếp hạng, định dạng thời gian, số sao, bố cục tên Spotlight làm RED-first bằng unit test; SQL/RLS/khung nhìn bằng pgTAP; mở rộng E2E A22: Home → Kudos → lọc → thả tim.

**Workspace**: android/ (Compose màn Kudos trong `ui/kudos/components/`, `KudosViewModel` + năm `BlockLoader` (Highlight, Spotlight, chỉ số kèm quà, 3 Kudos mới nhất, danh sách lọc), `SupabaseKudosRepository`, bộ lọc, bố cục Spotlight, tiền tố URL trong BuildConfig), backend/ (migration các bảng nền + khung nhìn + RLS/grants chỉ đọc + seed, test pgTAP)
**Languages**: Kotlin, SQL
**Components**: TBD (draft)

**Related Screens**:
- SCR005_Kudos: Kudos (MoMorph [iOS] Sun*Kudos fO0Kt19sZZ). F005 sở hữu khung màn (bare ref); tab thuộc vỏ F001; vùng ô chọn ngôn ngữ ở header thuộc F002 (SCR005/REG001); nút tim trên thẻ thuộc F006 (SCR005/REG002)
- SCR006_AllKudos: All Kudos (MoMorph [iOS] Sun*Kudos_All Kudos j_a2GQWKDJ). F005 sở hữu khung màn; màn con, back và tab thuộc vỏ F001; nút tim trên thẻ thuộc F006
- SCR007_KudoDetail: Kudo detail (Figma [iOS] Sun*Kudos_View kudo 6885:10128 / ẩn danh 6885:10194; MoMorph IzYIL5Q1mp). F005 sở hữu khung màn; màn con, back và tab thuộc vỏ F001; nút tim trên thẻ thuộc F006
- SCR002_Home / SCR004_Awards: chỉ là nơi bắt đầu điều hướng tới Kudos; khung màn thuộc F003 / F004

**Related User Stories**:
- TBD (draft) — ý định: xem bảng Kudos (Highlight top 5, Spotlight, chỉ số cá nhân + 10 người nhận quà mới nhất, 3 Kudos mới nhất); thu phóng/kéo Spotlight; lọc theo hashtag và phòng ban (kể cả bấm hashtag trên thẻ, bấm lại để bỏ lọc); chép link Kudos kèm toast; thấy trạng thái tải/lỗi/thử lại/rỗng và kéo để làm mới; thao tác tới màn chưa có thì thấy "Sắp ra mắt"

**Related APIs/Routes**:
- TBD (draft) — Supabase PostgREST đọc khung nhìn `kudos_feed` (lọc `cs`/`eq`, sắp xếp, LIMIT), đọc thống kê cá nhân và `secret_boxes` qua SDK (chưa gán mã ROUTE###)

**Related Data Models**:
- TBD (draft) — `sunners`, `kudos`, `hashtags`, bảng nối `kudos_hashtags`, `secret_boxes`, khung nhìn `kudos_feed`; chưa gán mã MODEL###

**Related Background Logic**:
- Không có

**Related Permissions**:
- TBD (draft) — chính sách RLS chỉ đọc cho `authenticated` trên các bảng/khung nhìn mới (như `awards`); anon không đọc được; chưa gán mã PERM###

---

### F006_KudosHeart: Kudos Heart

**Type**: mixed
**Description**: Feature mới. Mục đích nghiệp vụ duy nhất: Sunner đã đăng nhập bày tỏ sự ủng hộ một Kudos bằng cách thả tim và bỏ tim, với luật do DB bảo đảm. Luồng: bấm nút tim trên thẻ Kudos (Highlight hoặc All Kudos) → nút hiện spinner nhỏ, chờ kết quả từ server → cập nhật số tim và màu; lỗi thì giữ nguyên trạng thái cũ và hiện toast lỗi (qua chỗ hiện toast chung của F001). Cùng một Kudos xuất hiện ở Highlight và All Kudos thì hai nơi luôn đồng bộ (một nguồn trạng thái theo `kudosId`, không sao chép từng danh sách); bấm nhanh liên tiếp không gửi trùng khi đang chờ. Luật trong DB: `kudos_hearts(kudos_id, user_id, weight, created_at)`, khoá chính `(kudos_id, user_id)` nên mỗi người một tim cho mỗi Kudos (trùng → 23505 được hiểu là đã tim, không phải lỗi); người gửi không tự thả tim Kudos của mình (người gửi nhận ra qua `email` ở cấp ngoài của JWT, không dùng `user_metadata`); được bỏ tim; `special_days` (ngày đặc biệt, seed do admin; ngày tính theo Asia/Ho_Chi_Minh) và trigger trước khi chèn đặt `weight` = 1 hoặc 2 theo ngày thả, client không gửi được trọng số; RLS: chọn, chèn, xoá chỉ dòng của chính mình (`user_id` mặc định `auth.uid()`, client không gửi; số tim của mọi người chỉ ra ngoài dưới dạng số đếm qua khung nhìn của F005); thả lại sau khi bỏ lấy trọng số theo ngày thả lại; ghi tim gặp 401 chỉ hiện toast lỗi. Huy hiệu "x2" hiện ở khối thống kê cá nhân khi hôm nay là ngày đặc biệt (cờ `is_special_day` do máy chủ tính; F005 vẽ). Số tim trên thẻ là số người đã tim; trọng số chỉ dùng cho "Số tim bạn nhận được" (hiển thị ở chỉ số cá nhân của F005) và không ảnh hưởng thứ hạng Highlight. Đây là bảng ghi đầu tiên và chính sách theo từng người dùng đầu tiên của app: cần cập nhật `docs/system/permissions.md` (mục F-13 không còn "mở") và `architecture.md` (đường ghi), chạy đầy đủ pgTAP và các bộ test theo danh sách an toàn trọng yếu, và cần người duyệt như các thay đổi auth/migration ở plan trước. Quy tắc kiểm thử: UI nút tim theo `visual-contract`; trạng thái từng tim (đang chờ, đồng bộ hai danh sách, lỗi) RED-first bằng unit test; SQL/RLS/trigger bằng pgTAP (anon bị từ chối, trọng số 1/2, trọng số do client gửi bị bỏ qua, tự thả tim bị chặn, trùng 23505, giả `user_id` bị 42501, xoá tim người khác = 0 dòng, ranh giới nửa đêm Asia/Ho_Chi_Minh, khung nhìn không có cột `email` và không `security_invoker`, `select` trực tiếp `sunners` bị từ chối); thêm bước thả tim vào E2E A22.

**Workspace**: android/ (nút tim + trạng thái từng tim trong `KudosViewModel`/repository ghi, toast lỗi qua vỏ), backend/ (migration `kudos_hearts`, `special_days`, hàm trigger `search_path=''`, RLS/grants thêm-xoá-của-mình, seed `special_days`, test pgTAP)
**Languages**: Kotlin, SQL
**Components**: TBD (draft)

**Related Screens**:
- SCR005/REG002: nút tim trên thẻ Highlight và All Kudos (huy hiệu "x2" nằm ở khối thống kê cá nhân do F005 vẽ theo cờ của F006); F006 chỉ sở hữu vùng nút tim, khung màn thuộc F005_KudosBoard

**Related User Stories**:
- TBD (draft) — ý định: thả tim một Kudos và thấy số/màu cập nhật sau khi server xác nhận; bỏ tim; thấy lỗi và trạng thái không đổi khi server lỗi; thấy cùng một Kudos đồng bộ ở Highlight và All Kudos; không tự thả tim Kudos của mình; thấy huy hiệu x2 vào ngày đặc biệt

**Related APIs/Routes**:
- TBD (draft) — Supabase PostgREST `insert` / `delete` trên `kudos_hearts` qua SDK, sau đó đọc lại dòng từ khung nhìn `kudos_feed` (chưa gán mã ROUTE###)

**Related Data Models**:
- TBD (draft) — `kudos_hearts` (`kudos_id`, `user_id`, `weight`, `created_at`, PK `(kudos_id, user_id)`), `special_days`; chưa gán mã MODEL###

**Related Background Logic**:
- TBD (draft) — trigger DB trước khi chèn: chặn tự thả tim, đặt `weight` theo ngày đặc biệt (chưa gán mã BL###; chưa chắc là "background logic" theo định nghĩa, quyết định lúc spec)

**Related Permissions**:
- TBD (draft) — RLS: `authenticated` được chọn mọi dòng, chỉ chèn/xoá dòng có `user_id = auth.uid()`; anon bị từ chối; không có UPDATE; chưa gán mã PERM###

---

### F007_KudosCompose: Kudos Compose

**Type**: mixed
**Description**: Feature (plan 261213-1058-write-kudo-screen, nhánh `feat/home-write-kudo`; đã có mã, đối chiếu 2026-12-14; đăng ký lúc promote trước khi có code). Mục đích nghiệp vụ duy nhất: Sunner đã đăng nhập soạn và gửi một Kudos cho đồng nghiệp, với luật gửi do máy chủ bảo đảm. Luồng: bấm ô "Hôm nay, bạn muốn gửi kudos đến ai?" của tab Kudos (thay "Sắp ra mắt") → màn Viết Kudo mở với form trống → chọn người nhận (danh sách Sunner khác, không email), nhập danh hiệu (thành tiêu đề Kudos) và nội dung có định dạng (trình soạn trực quan, lưu dưới dạng Markdown; gõ "@" để nhắc tên đồng nghiệp), chọn 1 đến 5 hashtag có sẵn, đính 0 đến 5 ảnh, tuỳ chọn gửi ẩn danh kèm nickname → "Gửi đi" chỉ bật khi form hợp lệ → app gọi hàm SQL `send_kudos` (SECURITY DEFINER; người gửi suy ra từ JWT, app không gửi; mã Kudos do app sinh một lần cho mỗi form nên gửi lại không tạo trùng; tạo Kudos và liên kết hashtag trong một giao dịch) → nén từng ảnh thành JPEG, tải lên bucket riêng tư `kudos-images` rồi gọi hàm ghi `kudos_images` → về tab Kudos, toast, tải lại các khối. Lỗi thì giữ form để gửi lại; lúc đang gửi, "Huỷ" vô hiệu và Back hệ thống không làm gì; Huỷ hoặc back bỏ form ngay, không hộp thoại xác nhận. Nút "Tiêu chuẩn cộng đồng" trên thanh công cụ mở một màn tĩnh chỉ có chữ (VN/EN/JA, không gọi mạng); back về form còn nguyên. Bản cập nhật 2026-12-17 (plan 261215-1500-kudo-rich-text-mention, nhánh `feat/home-kudo-rich-text-mention`; đã có mã; instrumented và E2E trên thiết bị xanh, chưa nghiệm thu thị giác với Figma): sáu nút định dạng và gợi ý "@ + tên" nay là thật; `kudos.content` là tập con Markdown, DB giới hạn chuỗi thô 4000 ký tự (migration `20261216064225_*`), app giới hạn 1000 ký tự nhìn thấy; thẻ và chi tiết ở F005 dựng lại định dạng. Ngoài phạm vi: sửa hoặc xoá Kudos, tạo hashtag mới, lưu nháp, áp quy tắc spam khi gửi; thẻ, All Kudos và chi tiết Kudos vẫn thuộc F005. Đây là đường ghi nội dung Kudos đầu tiên và đường ghi Storage đầu tiên của app: cần cập nhật `docs/system/permissions.md` và `architecture.md` (đã promote cùng plan), chạy đầy đủ pgTAP và các bộ test theo danh sách an toàn trọng yếu, và cần người duyệt như các thay đổi auth/migration ở plan trước. Quy tắc kiểm thử: UI hai màn theo `visual-contract`; trạng thái form, kiểm tra, gửi (SM-005) RED-first bằng unit test; SQL, RLS và chính sách Storage bằng pgTAP.

**Workspace**: android/ (hai màn Compose, trạng thái form và kiểm tra, repository ghi Kudos và ảnh, nén JPEG, mô-đun Storage của supabase-kt, cờ màn con ở vỏ, trình soạn trực quan với thư viện compose-rich-editor 1.3.0 và bộ mã hoá Markdown), backend/ (migration: hàm `send_kudos`, hàm ghi `kudos_images`, khung nhìn người nhận, chính sách INSERT của bucket `kudos-images`, ràng buộc độ dài `title` và `content`, nâng ngưỡng thô của `content` lên 4000, test pgTAP)
**Languages**: Kotlin, SQL
**Components**: TBD (draft)

**Related Screens**:
- SCR008_WriteKudo: Write Kudo (Figma [iOS] Sun*Kudos_Gửi lời chúc Kudos 6885:9883; MoMorph PV7jBVZU1N). F007 sở hữu nội dung màn; cờ màn con, back, tab dưới, toast chung và hộp thoại phiên hết hạn thuộc vỏ F001; ô gửi Kudos ở lối vào thuộc F005
- SCR009_CommunityStandards: Community Standards (Figma [iOS] Sun*Kudos_Tiêu chuẩn cộng đồng 6885:10806; MoMorph xms7csmDhD). Màn tĩnh, F007 sở hữu nội dung; màn con, back và tab thuộc vỏ F001

**Related User Stories**:
- TBD (draft) — ý định: mở màn Viết Kudo từ tab Kudos; chọn người nhận và hashtag; nhập form (kể cả định dạng, liên kết và nhắc tên) và thấy lỗi kiểm tra; gửi Kudos công khai hoặc ẩn danh; đính tối đa 5 ảnh; huỷ để bỏ form; xem Tiêu chuẩn cộng đồng rồi quay lại form còn nguyên

**Related APIs/Routes**:
- TBD (draft) — Supabase PostgREST đọc khung nhìn người nhận và bảng `hashtags`; RPC `send_kudos` và hàm ghi `kudos_images`; Storage `POST` ảnh vào `kudos-images/<kudos_id>/<position>.jpg` (tên hàm và khung nhìn đã chốt theo migration `20261214015313_*`: `send_kudos`, `record_kudos_images`, `kudos_recipient_options`; chưa gán mã ROUTE###)

**Related Data Models**:
- TBD (draft) — ghi vào `kudos`, `kudos_hashtags`, `kudos_images` (bảng của F005, không thêm bảng mới); khung nhìn người nhận mới; ràng buộc độ dài mới ở `kudos` (ngưỡng thô của `content` nâng từ 1000 lên 4000); chưa gán mã MODEL###

**Related Background Logic**:
- Không có

**Related Permissions**:
- TBD (draft) — hàm ghi chỉ cho `authenticated` (anon không có EXECUTE), người gửi do máy chủ suy ra, khung nhìn người nhận không có `email`, chính sách INSERT của bucket `kudos-images` chỉ vào thư mục của Kudos do mình gửi; chưa gán mã PERM###

---

## Summary

- **Total Features**: 7
- **Total Screens**: 9
- **Total User Stories**: TBD (draft)
- **Total Routes**: TBD (draft)
- **Total Data Models**: TBD (draft)
- **Total Background Logic**: TBD (draft) — trigger DB trước khi chèn của F006 chưa xếp loại
- **Total Permissions**: TBD (draft)
- **Languages Detected**: Kotlin, SQL

## Cross-Reference Validation

- [x] All F### codes are unique
