# Screen List

**Project**: SAA Mock Project — ứng dụng Android (Kotlin + Jetpack Compose) cùng backend Supabase chạy local
**Generated**: 2026-12-02
**Analysis Scope**: Màn Login (MoMorph [iOS] Login 8HGlvYGJWq), màn Home SAA 2025 (MoMorph [iOS] Home OuH1BUTYT0, thay Home tạm) màn Profile tạm màn Awards (MoMorph [iOS] Award_MVP b2BuS8HYIt) và màn Kudos (MoMorph [iOS] Sun*Kudos fO0Kt19sZZ, đăng ký lúc promote plan 261209-1000-kudos-screen); đăng ký lúc promote từ bản nháp spec (cả bốn màn đã có code trên nhánh `feat/home-awards`).

**Code Format**: All codes MUST follow `SCR###_NameSlug` format (e.g., SCR001_LoginForm, SCR002_Dashboard) | `SCR###/REG###` for region-scoped references within a composite screen

**Note**: Feature mapping is managed in FeatureList.md only. UserStory mapping is done in UserStories.md (not in this document).

**Region Cross-ref**: Region codes are per-screen; REG001 under SCR001 is distinct from REG001 under SCR002.

## Screen Index

| Code | Name | Type | Components | Data Displayed |
|------|------|------|------------|----------------|
| SCR001_Login | Login | composite | TBD (draft) | TBD (draft) |
| SCR002_Home | Home | composite | TBD (draft) | TBD (draft) |
| SCR003_Profile | Profile | composite | TBD (draft) | TBD (draft) |
| SCR004_Awards | Awards | composite | TBD (draft) | TBD (draft) |
| SCR005_Kudos | Kudos | composite | TBD (draft) | TBD (draft) |
| SCR006_AllKudos | All Kudos | composite | TBD (draft) | TBD (draft) |
| SCR007_KudoDetail | Kudo detail | composite | TBD (draft) | TBD (draft) |
| SCR008_WriteKudo | Write Kudo | composite | TBD (draft) | TBD (draft) |
| SCR009_CommunityStandards | Community Standards | atomic | TBD (draft) | TBD (draft) |

---

## SCR001_Login

**Feature:** F001 — Sunner Authentication (khung màn); F002 — Display Language Selection (vùng REG001)
**Route:** login (nav route trong app Android)
**Description:** Màn đăng nhập bằng tài khoản Google (mọi tài khoản): ảnh nền, logo, ô chọn ngôn ngữ, "ROOT FURTHER", mô tả, nút "LOGIN With Google", dòng lỗi và bản quyền.
**States:** idle, loading, error (network, generic), cancelled, success
**Type**: composite

### Related Screens

- SCR002_Home: Home (navigation, sau khi đăng nhập thành công)
- SCR003_Profile: Profile tạm (navigation, đăng xuất hoặc phiên hết hạn ở Profile thì về Login)

### Regions

| Code | Label | Owner | Independence Signals |
|------|-------|-------|---------------------|
| REG001 | Ô chọn ngôn ngữ ở header (cờ + mã + mũi tên) | F002_DisplayLanguage | distinct business workflow (chọn và lưu ngôn ngữ hiển thị, DataStore); không cần xác thực |

---

## SCR002_Home

**Feature:** F003 — Home Event Overview (khung màn); F002 — Display Language Selection (vùng REG001); F004 — Award Catalog (vùng REG002)
**Route:** home (nav route trong app Android)
**Description:** Home SAA 2025 cho Sunner đã đăng nhập (MoMorph [iOS] Home OuH1BUTYT0, cuộn dọc, kéo để làm mới): header (logo SAA, ô chọn ngôn ngữ, tìm kiếm, chuông), hero ROOT FURTHER với đếm ngược DAYS/HOURS/MINUTES, thời gian, địa điểm, ghi chú tường thuật lấy từ bảng `event`, đoạn chủ đề Root Further, khối Awards, khối Sun* Kudos, nút nổi, thanh tab dưới (SAA 2025, Awards, Kudos, Profile). Header ghim ở trên cùng, trang cuộn dưới header. ABOUT AWARD, "Chi tiết" của thẻ giải và tab Awards mở màn Awards; đích chưa có (ABOUT KUDOS, tìm kiếm, chuông, tab Kudos, Kudos "Chi tiết", nút nổi) hiện snackbar "Sắp ra mắt"; lỗi tải dùng một popup chung có Đóng và Thử lại. Thay cho Home tạm (email + Logout đã chuyển sang SCR003_Profile).
**States:** loading, refreshing, error-popup, error-dismissed, refresh-error-popup, empty, success (loaded), countdown-zero, session-rejected, coming-soon, awards-region (theo F004: loading, empty, error)
**Type**: composite

### Related Screens

- SCR001_Login: Login (navigation, đăng nhập thành công thì vào Home; phiên bị từ chối thì về Login sau khi bấm OK)
- SCR003_Profile: Profile tạm (navigation, tab Profile mở Profile; tab SAA 2025 hoặc Back ở Profile thì về Home)
- SCR004_Awards: Awards (navigation, tab Awards, ABOUT AWARD hoặc "Chi tiết" của thẻ giải mở Awards; tab SAA 2025 hoặc Back ở Awards thì về Home)

### Regions

| Code | Label | Owner | Independence Signals |
|------|-------|-------|---------------------|
| REG001 | Ô chọn ngôn ngữ ở header (cờ + mã + mũi tên) | F002_DisplayLanguage | distinct business workflow (chọn và lưu ngôn ngữ hiển thị, DataStore); dùng lại đúng `LanguageSelector` của Login |
| REG002 | Khối Awards (header "Hệ thống giải thưởng" + danh sách thẻ giải cuộn ngang) | F004_AwardCatalog | distinct data source (bảng `awards` + RLS chỉ đọc); trạng thái tải/rỗng riêng; kiểm thử độc lập với đếm ngược và khung Home |

---

## SCR003_Profile

**Feature:** F001 — Sunner Authentication (khung màn); F002 — Display Language Selection (vùng REG001)
**Route:** profile (nav route trong app Android)
**Description:** Profile tạm mở bằng tab Profile: email của tài khoản đang đăng nhập và nút Logout (hộp thoại xác nhận đăng xuất, hộp thoại phiên hết hạn); dùng chung header (logo SAA, ô chọn ngôn ngữ, tìm kiếm, chuông) và thanh tab dưới với Home, tab Profile đang chọn; không có nút nổi. Sẽ được thay khi có thiết kế Profile.
**States:** default, confirm-logout, logging-out, session-rejected, coming-soon, error (mất mạng khi đăng xuất, không báo lỗi), success
**Type**: composite

### Related Screens

- SCR002_Home: Home (navigation, tab SAA 2025 hoặc Back hệ thống thì về Home)
- SCR004_Awards: Awards (navigation, tab Awards mở Awards; giữ giải và vị trí cuộn đang có)
- SCR001_Login: Login (navigation, sau khi xác nhận đăng xuất hoặc phiên hết hạn)

### Regions

| Code | Label | Owner | Independence Signals |
|------|-------|-------|---------------------|
| REG001 | Ô chọn ngôn ngữ ở header dùng chung với Home (cờ + mã + mũi tên) | F002_DisplayLanguage | distinct business workflow (chọn và lưu ngôn ngữ hiển thị, DataStore); không cần xác thực |

---

## SCR004_Awards

**Feature:** F004 — Award Catalog (khung màn); F002 — Display Language Selection (vùng REG001)
**Route:** tab Awards của vỏ đã đăng nhập (không có nav route riêng; mở bằng tab Awards, ABOUT AWARD hoặc "Chi tiết" trên thẻ giải ở Home)
**Description:** Hệ thống giải thưởng SAA 2025 (MoMorph [iOS] Award_* b2BuS8HYIt và 4 màn cùng khuôn): header ghim (logo SAA, ô chọn ngôn ngữ, tìm kiếm, chuông), banner KUDOS, tiêu đề "Hệ thống giải thưởng SAA 2025", ô chọn giải (popup menu), ảnh giải, tên, mô tả giữ ngắt đoạn, số lượng + đơn vị, 1..n dòng giá trị giải (định dạng tiền theo ngôn ngữ), khối Sun* Kudos, thanh tab dưới với tab Awards đang chọn. Dữ liệu từ `awards` + `award_prizes` (RLS chỉ đọc), tải riêng lần đầu mở tab trong phiên.
**States:** loading, refreshing, error-popup, error-dismissed, empty, success (loaded), selector-open, stale-selection-fallback, scrolled (nền header), session-rejected, coming-soon
**Type**: composite

### Related Screens

- SCR002_Home: Home (navigation, tab SAA 2025 hoặc Back hệ thống thì về Home; ABOUT AWARD và "Chi tiết" trên thẻ giải mở Awards)
- SCR003_Profile: Profile tạm (navigation, tab Profile)
- SCR001_Login: Login (navigation, phiên hết hạn thì về Login sau khi bấm OK)

### Regions

| Code | Label | Owner | Independence Signals |
|------|-------|-------|---------------------|
| REG001 | Ô chọn ngôn ngữ ở header (cờ + mã + mũi tên) | F002_DisplayLanguage | distinct business workflow (chọn và lưu ngôn ngữ hiển thị, DataStore); dùng lại đúng `LanguageSelector` của Login |

---

## SCR005_Kudos

**Feature:** F005 — Kudos Board (khung màn); F002 — Display Language Selection (vùng REG001); F006 — Kudos Heart (vùng REG002)
**Route:** tab Kudos của vỏ đã đăng nhập (không có nav route riêng; mở bằng tab Kudos, nút nổi "S", ABOUT KUDOS hoặc "Chi tiết" của khối Kudos ở Home, "Chi tiết" của khối Kudos ở Awards)
**Description:** Sun* Kudos (MoMorph [iOS] Sun*Kudos fO0Kt19sZZ, dropdown lọc V5GRjAdJyb): header ghim (logo SAA, ô chọn ngôn ngữ, tìm kiếm, chuông), banner và ô gửi Kudos (mở màn Viết Kudo, SCR008_WriteKudo), Highlight Kudos top 5 (carousel, nút lọc Hashtag / Phòng ban), Spotlight board (kéo, chụm thu phóng, nhấn đúp đặt lại), chỉ số cá nhân và 10 Sunner nhận quà mới nhất, 3 Kudos mới nhất kèm "View all Kudos", Copy Link kèm toast, nút tim trên thẻ, thanh tab dưới với tab Kudos đang chọn. Năm khối tải riêng từ các khung nhìn Supabase chỉ đọc lần đầu mở tab trong phiên.
**States:** loading, empty, empty-gifts, error, error-dismissed, refreshing, refresh-failed, success (copy link toast), session-rejected, zoomed
**Type**: composite

### Related Screens

- SCR002_Home: Home (navigation, tab SAA 2025 hoặc Back hệ thống thì về Home; nút nổi "S", ABOUT KUDOS và "Chi tiết" khối Kudos mở Kudos)
- SCR004_Awards: Awards (navigation, tab Awards; "Chi tiết" khối Kudos trên Awards mở Kudos)
- SCR003_Profile: Profile tạm (navigation, tab Profile)
- SCR001_Login: Login (navigation, phiên hết hạn thì về Login sau khi bấm OK)

### Regions

| Code | Label | Owner | Independence Signals |
|------|-------|-------|---------------------|
| REG001 | Ô chọn ngôn ngữ ở header (cờ + mã + mũi tên) | F002_DisplayLanguage | distinct business workflow (chọn và lưu ngôn ngữ hiển thị, DataStore); dùng lại đúng `LanguageSelector` của Login |
| REG002 | Nút tim trên thẻ Highlight và All Kudos (huy hiệu "x2" ở khối chỉ số do F005 vẽ theo cờ của F006) | F006_KudosHeart | distinct business workflow (thả/bỏ tim, ghi `kudos_hearts`, luật do DB bảo đảm: một tim mỗi người, không tự thả tim, trọng số x2 ngày đặc biệt) |

## SCR006_AllKudos

**Feature:** F005 — Kudos Board (khung màn); F001 — Sunner Authentication (màn con trong vỏ, back và tab); F006 — Kudos Heart (nút tim trên thẻ)
**Route:** màn con của tab Kudos trong vỏ đã đăng nhập (không có nav route riêng; mở bằng nút "View all Kudos" ở khối ALL KUDOS của SCR005_Kudos)
**Description:** All Kudos (MoMorph [iOS] Sun*Kudos_All Kudos j_a2GQWKDJ): thanh trên ghim (nút back + "All Kudos") và khối tiêu đề "Sun* Annual Awards 2025 / ALL KUDOS" ghim, nền key-visual phía sau; danh sách mọi Kudos (không lọc), mới nhất trước, cuộn vô hạn 10 thẻ mỗi trang theo mốc (created_at, id); thẻ giống Highlight với nút tim dùng chung kho tim của tab Kudos và Copy Link; thanh tab dưới giữ tab Kudos. Mỗi lần mở tải lại từ trang đầu; back, Back hệ thống hoặc bấm lại tab Kudos thì về tab Kudos ở vị trí cuộn cũ.
**States:** loading, empty, error, error-dismissed, refreshing, loading-more, load-more-failed (toast), end-of-list, success

## SCR007_KudoDetail

**Feature:** F005 — Kudos Board (khung màn); F001 — Sunner Authentication (màn con trong vỏ, back và tab); F006 — Kudos Heart (nút tim trên thẻ)
**Route:** màn con của tab Kudos trong vỏ đã đăng nhập (không có nav route riêng; mở bằng "Xem chi tiết" hoặc bấm thân thẻ ở Highlight, khối ALL KUDOS của SCR005_Kudos và màn SCR006_AllKudos)
**Description:** Chi tiết Kudo (Figma [iOS] Sun*Kudos_View kudo 6885:10128 và biến thể ẩn danh 6885:10194; MoMorph IzYIL5Q1mp): thanh trên (nút back + "Kudo"), một thẻ đầy đủ trên nền key-visual: người gửi (hoặc người gửi ẩn danh với biệt danh) → người nhận, thời gian, tiêu đề, toàn bộ nội dung, dải 0..5 ảnh từ Storage riêng tư (bấm mở trình xem toàn màn hình, vuốt ngang chuyển ảnh), mọi hashtag, tim dùng chung kho tim của tab Kudos, Copy Link; không có nút "Xem chi tiết"; thanh tab dưới giữ tab Kudos. Mỗi lần mở tải lại theo id; back hoặc Back hệ thống về màn đã mở nó ở vị trí cuộn cũ.
**States:** loading, success, refreshing, refresh-failed, error-popup, error-dismissed, not-found, session-rejected, image-viewer

## SCR008_WriteKudo

**Feature:** F007 — Kudos Compose (nội dung màn); F001 — Sunner Authentication (màn con trong vỏ, back, tab, toast chung và hộp thoại phiên hết hạn); F005 — Kudos Board (ô gửi Kudos ở lối vào)
**Route:** màn con của tab Kudos trong vỏ đã đăng nhập (không có nav route riêng; mở bằng ô "Hôm nay, bạn muốn gửi kudos đến ai?" của SCR005_Kudos)
**Description:** Viết Kudo (Figma [iOS] Sun*Kudos_Gửi lời chúc Kudos 6885:9883; MoMorph PV7jBVZU1N): thanh trên (nút back + "New Kudo"), thẻ form gồm Người nhận (bảng chọn từ danh sách Sunner khác, không email), Danh hiệu, thanh công cụ định dạng (sáu nút bật hoặc tắt thật; nút Liên kết mở hộp thoại nhập địa chỉ) và nội dung (trình soạn trực quan: đậm, nghiêng, gạch ngang, danh sách số, trích dẫn, liên kết; gõ "@" mở bảng gợi ý đồng nghiệp để nhắc tên), Hashtag (1 đến 5), Image (0 đến 5 ảnh từ Photo Picker, nén JPEG), hộp ẩn danh kèm Nickname, hai nút Huỷ và Gửi đi (bật khi form hợp lệ); thanh tab dưới giữ tab Kudos. Mỗi lần mở bắt đầu với form trống; gửi xong về tab Kudos kèm toast và tải lại các khối; Huỷ, back hoặc Back hệ thống bỏ form và về tab Kudos; nút "Tiêu chuẩn cộng đồng" mở SCR009_CommunityStandards.
**States:** empty, loading (người nhận), loading (hashtag), error (tải người nhận hoặc hashtag), invalid, saving, error (gửi), success, session-rejected

## SCR009_CommunityStandards

**Feature:** F007 — Kudos Compose (nội dung màn); F001 — Sunner Authentication (màn con trong vỏ, back, tab và hộp thoại phiên hết hạn); F002 — Display Language Selection (chuỗi VN/EN/JA)
**Route:** màn con của tab Kudos trong vỏ đã đăng nhập (không có nav route riêng; mở bằng nút chữ "Tiêu chuẩn cộng đồng" trên thanh công cụ của SCR008_WriteKudo, chồng lên màn đó)
**Description:** Tiêu chuẩn cộng đồng (Figma [iOS] Sun*Kudos_Tiêu chuẩn cộng đồng 6885:10806; MoMorph xms7csmDhD): màn tĩnh chỉ có chữ, không gọi mạng; thanh trên (nút back + "Tiêu chuẩn chung"), logo "ROOT FURTHER", mục Tiêu chuẩn cộng đồng (giới thiệu, cảnh báo Spam, 10 tiêu chí), mục Tiêu chuẩn bảo mật (cam kết, hai ý, dòng liên hệ hỗ trợ); thanh tab dưới giữ tab Kudos. Back hoặc Back hệ thống về SCR008_WriteKudo còn nguyên dữ liệu đã nhập.
**States:** none (màn tĩnh, không có thao tác bất đồng bộ)
