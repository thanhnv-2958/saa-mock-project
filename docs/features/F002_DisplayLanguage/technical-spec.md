---
status: implemented
fcode: F002
authored_by: takumi
created: 2026-12-09
lang: vi
---

# F002_DisplayLanguage — Technical Spec

**Priority**: P1
**Type**: ui
**Generated**: 2026-12-09

**See also:** [`functional-spec.md`](./functional-spec.md) — mô tả bằng ngôn ngữ thường: tổng quan, quyết định còn mở, yêu cầu, quy tắc nghiệp vụ, màn hình, user story, kịch bản, trường hợp biên.

**How to read this file:** § 2 là bảng chỉ mục — chọn action cần xem rồi đọc khối của nó ở § 3 từ trên xuống. § 4 là phần phụ dùng chung — chỉ nhảy vào khi một khối § 3 trỏ tới.

**Bản sửa trước (plan `261202-1026-home-screen`):** giữ nguyên cơ chế đã ship (một nguồn lưu duy nhất + `ProvideAppLocale`), thêm ô chọn ngôn ngữ vào header dùng chung của Home và Profile tạm, và yêu cầu chữ bản địa hoá lấy từ Supabase (event, giải thưởng) cùng chuỗi mới đều đổi theo ngôn ngữ.

**Bản sửa trước (plan `261203-0945-awards-screen`):** cùng `LanguageSelector` xuất hiện thêm ở header của màn Awards (vùng do F002 sở hữu, `SCR004/REG001`); đổi ngôn ngữ thì toàn bộ chữ động của Awards (tên, mô tả, đơn vị số lượng, ghi chú giá trị, định dạng tiền) và chuỗi UI mới vẽ lại ngay, giải đang chọn và vị trí cuộn giữ nguyên, không tải lại dữ liệu. Phần này đã có code (đối chiếu 2026-12-04).

**Bản sửa này (plan `261209-1000-kudos-screen`):** cùng `LanguageSelector` xuất hiện thêm ở header màn Kudos mới (vùng `SCR005/REG001` do F002 sở hữu); đổi ngôn ngữ thì toàn bộ chữ của Kudos (tiêu đề, nhãn bộ lọc, dòng chỉ số, toast, chữ rỗng, gợi ý kéo để tải lại) và tên quà từ Supabase vẽ lại ngay, không tải lại dữ liệu; thêm `strings_kudos.xml` ở ba thư mục `values`, lần đầu dùng `<plurals>`. Nội dung người dùng tạo (lời nhắn Kudos, tên, hashtag) không dịch. Cơ chế lưu và áp dụng ngôn ngữ không đổi. Phần thuộc Kudos chưa có code.

## 1. Technical Overview

Feature chỉ chạy trên app Android (Kotlin + Jetpack Compose), bản thân F002 không gọi backend và không dùng mạng. Một `LanguageSelector` (cờ + mã + mũi tên, popup menu neo dưới dropdown) cho chọn VN, EN hoặc JA; `LanguageViewModel` giữ ngôn ngữ hiện tại, ghi cục bộ qua `LanguageRepository` (DataStore), và `MainActivity` bọc toàn bộ `AppRoot` trong `ProvideAppLocale` nên mọi màn bên trong (Login, Home, Awards, Profile tạm, hộp thoại) vẽ lại theo ngôn ngữ mới không cần tạo lại Activity.

Delta của các plan trước: cùng `LanguageSelector` có ở header đã đăng nhập dùng chung của Home, Awards và Profile tạm (khung header thuộc F003/F004, màn Profile tạm thuộc F001; F002 chỉ sở hữu vùng ô chọn). Chữ bản địa hoá lấy từ Supabase (bảng `event`, `awards`, `award_prizes`) do F003/F004 chọn trường theo `AppLanguage` hiện tại và lùi về VN từng trường khi thiếu — F002 chỉ phát ngôn ngữ hiện tại, không lặp logic chọn đó. Header của Home và Awards ghim ở trên cùng nên vùng của F002 luôn thấy được khi cuộn (`FR-104`).

Delta của plan này: màn Kudos (khung màn thuộc F005, tab thuộc vỏ F001) nhúng đúng `LanguageSelector` ở header qua `ShellHeader` dùng chung. Không có cơ chế mới: Kudos đọc `AppLanguage` hiện tại như Home và Awards, nên đổi ngôn ngữ thì chuỗi tài nguyên (`strings_kudos.xml` × 3, gồm `<plurals>` cho số đếm), tên quà `secret_boxes.gift_name_vn/en/ja` do F005 chọn trường và định dạng thời gian/số do F005 làm lại ngay từ dữ liệu đã tải; bộ lọc, trang carousel và vị trí cuộn không đổi. Nội dung người dùng tạo (lời nhắn, tên Sunner, hashtag, phòng ban) giữ nguyên văn nên kết quả lọc và thứ tự không phụ thuộc ngôn ngữ (`BR-008`). F002 không giữ mẫu định dạng nào, không thêm lệnh tải và không thêm thành phần mới; việc F002 làm thêm chỉ là bảo đảm ba bộ chuỗi Kudos đủ khoá và đúng quy ước đánh dấu bản nháp.

## 2. Action Index

| # | Action (handler) | Method · Path | Codes | Writes | Detail |
|---|---|---|---|---|---|
| **A0** | *cross-cutting — belongs to no single action* | — | FR-601 | — | § 4.4 |
| **A1** | `LanguageSelector#onClick` | — | FR-001, FR-101, FR-102, FR-103, FR-104, FR-105, FR-201, FR-202, FR-204, FR-205, FR-206, BR-002, DEC-001, US001, US003, US004, US005 | — *(read-only)* | § 3.1 |
| **A2** | `LanguageViewModel#onLanguageSelected` | — | FR-002, FR-003, FR-004, FR-005, FR-006, FR-203, FR-401, FR-402, FR-403, FR-404, FR-405, FR-406, FR-407, FR-408, FR-409, FR-410, FR-411, BR-003, BR-004, BR-005, BR-006, BR-007, BR-008, US001, US002, US003, US004, US005 | — *(lưu cục bộ trên thiết bị, không phải bảng DB)* | § 3.1 |
| **A3** | `LanguageViewModel#init` | — | FR-001, FR-402, BR-001, US002 | — *(read-only)* | § 3.2 |

## 3. Actions

### 3.1 CAP-01 — Chọn ngôn ngữ hiển thị

#### A1 · Mở danh sách ngôn ngữ
`—` → `LanguageSelector#onClick`
`FR-001` `FR-101` `FR-102` `FR-103` `FR-104` `FR-105` `FR-201` `FR-202` `FR-204` `FR-205` `FR-206` `BR-002` `DEC-001` `US001` `US003` `US004` `US005` · `SCR001/REG001` `SCR002/REG001` `SCR003/REG001` `SCR004/REG001` · `SCR005_Kudos` (vùng ô chọn: `REG###` TBD (draft))

**Who** · Sunner ở màn Login (chưa đăng nhập) hoặc đã đăng nhập ở Home / Profile tạm / Awards / Kudos *(gate A0 — § 4.4)*
**FE** · Login: vùng dropdown ở header (MoMorph 6885:8976) hiển thị cờ + mã ngôn ngữ + mũi tên theo `DEC-001`; bấm vào thì mở popup menu neo ngay dưới dropdown, mỗi mục gồm cờ và mã, mục đang chọn được tô nền (FR-201, FR-202).
Home và Profile tạm: header đã đăng nhập dùng chung (`ShellHeader`) (MoMorph Home item 1, node 6885:9057) nhúng đúng `LanguageSelector` này nên người dùng thấy dropdown ngay trên header mà không phải đi đâu thêm (FR-101 cho Login, FR-102 cho Home/Profile), cùng cờ/mã/popup như Login (FR-204). Vùng của F002 trên Home là `SCR002/REG001`, trên Profile tạm là `SCR003/REG001` (header dùng chung). Spec MoMorph Home ghi "mở modal chọn ngôn ngữ" nhưng đã chốt dùng lại đúng popup của Login (clarifications.md, Session 2026-12-02; functional-spec.md § 3 D004).
Awards: header của màn Awards (MoMorph [iOS] Award_MVP, node 6885:10732) cùng kiểu header đã đăng nhập — logo, ô chọn ngôn ngữ, tìm kiếm, chuông — nhúng đúng `LanguageSelector`, cùng cờ/mã/popup như Login (FR-103, FR-205). Header này ghim ở trên cùng (không cuộn theo nội dung) nên dropdown vẫn thấy và bấm được ở mọi vị trí cuộn (FR-104); header Home cũng ghim như vậy, Profile tạm không đổi. Vùng của F002 trên Awards là `SCR004/REG001`; khung màn Awards thuộc F004.
Kudos: header của màn Kudos ([iOS] Sun*Kudos, node 6885:9059, khối header node 6885:9065 có ô "VN" cạnh logo) cùng kiểu header đã đăng nhập, do vỏ F001 truyền vào qua tham số `header` như Awards, nên nhúng đúng `LanguageSelector` (FR-105), cùng cờ/mã/popup như Login (FR-206). Header ghim ở trên cùng (màn Kudos dùng khung màn có header ghim như Awards — feature-list.md, mô tả F005) nên dropdown vẫn thấy và bấm được ở mọi vị trí cuộn (FR-104 mở rộng cho Kudos). Vùng của F002 trên Kudos là một vùng riêng ở header (`SCR005/REG001`); khung màn Kudos (`SCR005_Kudos`) thuộc F005, không thuộc F002 (feature-list.md, ranh giới sở hữu). Hai dropdown lọc Hashtag và Phòng ban của F005 dùng kiểu thiết kế iOS V5GRjAdJyb, khác popup ngôn ngữ; F002 không dựng thêm thành phần nào cho Kudos.
**Rule**
- **BR-002 — Danh sách ngôn ngữ cố định gồm VN, EN, JA.** Người dùng chỉ chọn được trong ba mục này nên thông báo "Invalid language selection" trong đặc tả MoMorph không bao giờ xảy ra (trạng thái không đạt được, không là yêu cầu). Danh sách lấy từ `AppLanguage.entries`, dùng chung cho mọi nơi đặt `LanguageSelector` (Login, Home, Profile tạm, Awards, Kudos). *(§ 4.2)*
- `DEC-001` quyết định cờ và nhãn hiển thị trên dropdown theo ngôn ngữ đang dùng (áp dụng như nhau ở Login, Home, Profile tạm, Awards, Kudos):

| DEC | subtype | Condition | What the user sees | Source |
|---|---|---|---|---|
| **DEC-001** | render | ngôn ngữ đang dùng là `VN`, `EN` hoặc `JA` | `VN`: cờ Việt Nam + nhãn "VN" (theo thiết kế). `EN`: cờ United Kingdom + nhãn "EN". `JA`: cờ Japan + nhãn "JA". Cờ EN/JA là cờ vector tiêu chuẩn dùng tạm, cùng kích thước cờ VN; TODO thay khi designer giao tài sản. Đã chốt trong clarifications.md (Session 2026-12-01) | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageOptions.kt:10-15` |

**Result** · read-only — **không ghi dữ liệu**; chỉ đổi trạng thái UI mở/đóng của danh sách (biến cục bộ của composable).
**Source:** `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageSelector.kt:39-86` → `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageOptions.kt:10-25`

<!-- No diagram: below threshold — một sự kiện UI, không ghi bảng nào. -->

---

#### A2 · Chọn ngôn ngữ và lưu lại
`—` → `LanguageViewModel#onLanguageSelected` → `LanguageRepository#setLanguage`
`FR-002` `FR-003` `FR-004` `FR-005` `FR-006` `FR-203` `FR-401` `FR-402` `FR-403` `FR-404` `FR-405` `FR-406` `FR-407` `FR-408` `FR-409` `FR-410` `FR-411` `BR-003` `BR-004` `BR-005` `BR-006` `BR-007` `BR-008` `US001` `US002` `US003` `US004` `US005` · `SCR001/REG001` `SCR002/REG001` `SCR003/REG001` `SCR004/REG001` · `SCR005_Kudos` (vùng ô chọn: `REG###` TBD (draft))

**Who** · Sunner ở màn Login (chưa đăng nhập) hoặc đã đăng nhập ở Home / Profile tạm / Awards / Kudos *(gate A0 — § 4.4)*
**FE** · Chọn một mục trong danh sách thì danh sách đóng; cờ + nhãn cập nhật theo `DEC-001` (§ 3.1, A1). `MainActivity` đã đặt `ProvideAppLocale` ở trên cùng `AppRoot` nên Home, Awards, Profile tạm, hộp thoại xác nhận đăng xuất và thông báo lỗi của F001 đều vẽ lại ngay bằng ngôn ngữ mới (FR-401, nay gồm cả Kudos); header chỉ cần nhận `language` và `onLanguageSelected` giống `LoginRoute` (cách truyền xuống — § 5.3). Màn Kudos nhận `language` và header (có `ShellHeader` mang `onLanguageSelected`) theo cùng đường như Home và Awards. Nhãn trợ năng (TalkBack) đổi theo vì dùng cùng string resources (FR-403), kể cả nhãn nút tim, Copy Link và chỉ báo trang của Kudos (danh sách do F005/F006 chốt).
- Chuỗi mới (FR-003): snackbar "Sắp ra mắt", thông báo lỗi tải (popup) cùng nút "Đóng" và "Thử lại", gợi ý "Kéo xuống để tải lại", "Chưa có giải thưởng", chữ tĩnh của Home và chữ của Profile đều phải có đủ VN (`values/`), EN (`values-en/`), JA (`values-ja/`); chỉ thêm khoá, không đổi tên/xoá khoá cũ. EN/JA do agent soạn; JA kèm chú thích `<!-- JA draft: pending native review -->` theo quy ước hiện có; các dòng mẫu EN/JA trong SQL của event/awards (F003/F004 sở hữu) mang chú thích SQL "pending native review".
- Chuỗi mới của Awards (FR-004): mọi chuỗi UI mới của màn Awards có đủ VN, EN, JA theo cùng quy ước khoá và chú thích như FR-003. Nhãn thương hiệu giữ tiếng Anh ở cả ba ngôn ngữ, gồm "Awards" (tên tab) và "Sun* Annual Awards 2025" (BR-004). Phần này đã có code.
- Chuỗi mới của Kudos (FR-005): tạo `strings_kudos.xml` ở cả `values/` (VN), `values-en/`, `values-ja/` (theo quy ước một file `strings_<màn>.xml` cho mỗi màn, khoá tiền tố theo màn; tên khoá do F005/F006 chốt và đóng băng trong hợp đồng của plan, F002 không đặt trước). Khoảng 40 khoá (số ước lượng của feature-list.md): tiêu đề màn, nhãn bộ lọc Hashtag và Phòng ban, các dòng chỉ số cá nhân và quà, nhãn trên thẻ ("Copy Link", "Xem chi tiết"), toast "Link copied — ready to share!" và toast lỗi tim, văn bản rỗng "Hiện tại chưa có Kudos nào.", "Chưa có dữ liệu", nhãn trợ năng. VN lấy nguyên văn từ Figma; EN/JA do agent soạn, mỗi nhóm khoá có dòng chú thích `<!-- EN draft: pending native review -->` (EN) hoặc `<!-- JA draft: pending native review -->` (JA) như `strings_awards.xml`. Chuỗi đã có khoá ở `strings_home.xml` ("Sắp ra mắt", "Kéo xuống để tải lại", "Không tải được dữ liệu…", "Đóng", "Thử lại", `home_awards_eyebrow`, `tab_kudos`) dùng lại, không chép sang `strings_kudos.xml` *(đã chốt DRY — D011, § 5.3)*. Năm nhãn tiếng Anh của Kudos ("HIGHLIGHT KUDOS", "SPOTLIGHT BOARD", "ALL KUDOS", "View all Kudos", "Hashtag") giữ nguyên ở cả ba ngôn ngữ (D008, đã chốt); toast và chữ chỉ số mà dữ liệu iOS đã lưu không có thì VN lấy từ web spec MaZUn5xHXZ, nếu thiếu nữa thì agent soạn và đánh dấu chờ duyệt (D009, đã chốt). Phần này chưa có code.
- Số đếm (FR-006): chữ có số đếm trên Kudos (số Kudos, số tim, số sao, số hộp quà, dòng "388 KUDOS") dùng `<plurals>` hoặc chuỗi định dạng `%1$d`, lần đầu `<plurals>` xuất hiện trong repo. Theo quy tắc số ít/số nhiều của từng ngôn ngữ: VN và JA chỉ cần dạng `other`, EN cần `one` và `other`; đọc bằng tài nguyên của `ProvideAppLocale` nên đổi theo ngôn ngữ (cần kiểm chứng — § 5.3 mục 9). Chuỗi chứa thời gian và tên Sunner (ví dụ dòng "08:30PM {tên} đã nhận được một Kudos mới" của Spotlight) là chuỗi định dạng có tham số; câu mẫu được dịch, tên giữ nguyên văn.
- Chữ bản địa hoá lấy từ Supabase (FR-404): Home render lại event (địa điểm, ghi chú tường thuật) và danh sách giải (tên, mô tả) theo ngôn ngữ mới. Việc chọn trường theo `AppLanguage` và lùi về VN từng trường khi thiếu là logic của F003/F004 (xem spec của hai feature đó); F002 chỉ bảo đảm ngôn ngữ hiện tại đổi ngay và mọi nơi nhận được giá trị mới. Đổi ngôn ngữ không phải là một lần kích hoạt tải lại (BR-007).
- Chữ động của Awards (FR-406): tên giải, mô tả, đơn vị số lượng (`quantity_unit_vn/en/ja`) và ghi chú giá trị (`note_vn/en/ja` của từng dòng giải thưởng) đổi theo ngôn ngữ mới; trường thiếu EN/JA lùi về VN từng trường. Logic chọn trường thuộc F004 (dùng `LocalizedText#pick`), F002 không lặp lại.
- Tiền trên Awards (FR-407): số tiền giải hiện VN "15.000.000 VNĐ", EN và JA "15,000,000 VND" và đổi ngay khi đổi ngôn ngữ. Bộ định dạng thuộc F004 (clarifications.md, Session 2026-12-03); F002 chỉ cấp `AppLanguage` hiện tại.
- Ngày sự kiện (FR-405): hiển thị theo ngôn ngữ (VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日; ngày UTC+7, không kèm giờ) do F003 định dạng; F002 cấp `AppLanguage` hiện tại và locale của `ProvideAppLocale`, không giữ mẫu định dạng nào.
- Giữ trạng thái Awards (FR-408): đổi ngôn ngữ không đổi giải đang chọn và không đưa màn về đầu trang (BR-006); lựa chọn giải do `AwardsViewModel` (F004) giữ, vị trí cuộn do vỏ F001 giữ (`awardsScroll`); F002 không đọc cũng không ghi chúng.
- Giữ trạng thái và không tải lại Kudos (FR-409): đổi ngôn ngữ trên Kudos chỉ vẽ lại chữ; không gọi lại backend (BR-007), và không đổi bộ lọc Hashtag/Phòng ban đang chọn, trang carousel Highlight, vị trí cuộn, vị trí pan/zoom của Spotlight, nút tim đang chờ server. Trạng thái bộ lọc và trang do `KudosViewModel` (F005) giữ, vị trí cuộn do vỏ F001 giữ; F005 phải gắn việc đặt lại carousel về trang 1 với *thay đổi bộ lọc*, không với thay đổi ngôn ngữ *(hành vi giữ lại là suy luận từ BR-007 và quyết định "đặt lại trang khi đổi bộ lọc" — chưa có câu chốt riêng cho đổi ngôn ngữ, § 5.3 mục 10)*. F002 không đọc cũng không ghi các trạng thái này.
- Tên quà từ Supabase trên Kudos (FR-410): danh sách "10 SUNNER NHẬN QUÀ MỚI NHẤT" hiện `gift_name_vn/en/ja` của `secret_boxes` theo ngôn ngữ mới; trường thiếu EN/JA lùi về VN từng trường (dùng `LocalizedText#pick` do F005 gọi). Cột `_vn` bắt buộc không rỗng, `_en/_ja` cho phép thiếu — cùng quy ước các bảng đã ship. Dòng seed EN/JA mang chú thích SQL `-- … EN/JA draft: pending native review` như seed hiện có. Bảng nào khác của F005/F006 về sau có cột `_vn/_en/_ja` cũng theo đúng quy ước này; `hashtags`, `sunners`, `kudos` là dữ liệu người dùng nên không có cột dịch (BR-008).
- Thời gian và số trên Kudos (FR-411): thời gian đăng thẻ (thiết kế iOS: "10:00 - 10/30/2025"), dòng "08:30PM …" của Spotlight và số có phân cách hàng nghìn (số tim, "388 KUDOS") như sau (D010, đã chốt): thời gian đăng thẻ giữ "HH:mm - MM/DD/YYYY" theo giờ địa phương của máy và không đổi theo ngôn ngữ; dòng "08:30PM …" theo giờ địa phương của máy; số có phân cách hàng nghìn đổi ngay theo ngôn ngữ (VN dấu chấm, EN và JA dấu phẩy, cùng quy tắc Awards). F005 triển khai (cùng cách F003 làm ngày, F004 làm tiền); F002 chỉ cấp `AppLanguage` hiện tại và locale của `ProvideAppLocale`, không giữ mẫu nào.
**Request** · param `language` *(một trong `VN` \| `EN` \| `JA`)*
**BE** · `LanguageViewModel#onLanguageSelected` đặt ngay ngôn ngữ trong bộ nhớ (bỏ qua nếu trùng ngôn ngữ đang dùng) rồi xếp lựa chọn vào hàng đợi ghi; một coroutine ghi tuần tự gọi `LanguageRepository#setLanguage` để lưu vào DataStore. Trạng thái trong bộ nhớ là chuẩn của phiên: ghi lỗi không hoàn lại.
**Rule**
- **BR-003 — Lựa chọn được lưu cục bộ ngay khi chọn.** Chỉ lưu trên thiết bị, không gửi lên server và không gắn với tài khoản.
- **BR-004 — Đổi ngôn ngữ thì mọi chữ hiển thị đổi theo, trừ "ROOT FURTHER".** Dòng ROOT FURTHER trên Login, logo ảnh ROOT FURTHER trên Home và các nhãn tiếng Anh thương hiệu ("Coming soon", "DAYS", "HOURS", "MINUTES", "ABOUT AWARD", "ABOUT KUDOS", tên tab "SAA 2025", "Awards", "Kudos", "Profile", và tiêu đề "Sun* Annual Awards 2025", dùng cả trên Awards và Kudos) giữ nguyên ở cả ba ngôn ngữ (functional-spec.md § 3 D005); mô tả, bản quyền, chữ tĩnh còn lại và chữ bản địa hoá của Home, Awards, Kudos, Profile tạm, hộp thoại và thông báo lỗi đều đổi. Nhãn tiếng Anh riêng của Kudos là đúng năm chữ "HIGHLIGHT KUDOS", "SPOTLIGHT BOARD", "ALL KUDOS", "View all Kudos" và "Hashtag" (D008, đã chốt); mọi chữ Kudos còn lại dịch.
- **BR-005 — Ngôn ngữ chỉ có một nguồn sự thật: một trạng thái trong bộ nhớ và một khoá lưu DataStore cho cả Login, Home, Awards, Kudos và Profile tạm.** Chọn ở màn nào cũng ghi cùng nguồn; không có tuỳ chọn riêng theo màn, nên đổi ở Kudos thì Home, Awards, Profile tạm và Login (sau khi đăng xuất) dùng cùng ngôn ngữ đó.
- **BR-006 — Giải đang chọn trên Awards xác định theo danh tính giải, không theo tên hiển thị.** Vì vậy đổi ngôn ngữ (tên giải đổi chữ) không đổi giải đang chọn, và vị trí cuộn giữ nguyên; chỉ việc chọn giải mới (F004) mới cuộn tới khối ảnh giải. Danh tính giải và việc giữ trạng thái theo phiên do F004/F001 triển khai.
- **BR-007 — Đổi ngôn ngữ không bao giờ kích hoạt tải lại dữ liệu.** Home tải khi vào vỏ đã đăng nhập, Awards tải ở lần mở tab đầu tiên trong phiên, Kudos tải ở lần mở tab Kudos đầu tiên trong phiên (ba lần tải tách biệt, riêng Kudos gồm bốn khối tải độc lập — clarifications.md, Session 2026-12-09); sau đó chỉ kéo để làm mới hoặc Thử lại mới tải lại. Nội dung đã đọc đủ ba ngôn ngữ trong một lần tải nên đổi ngôn ngữ chỉ chọn lại trường ở phía máy. Với Kudos, danh sách Highlight/All Kudos và thứ tự của chúng không phụ thuộc ngôn ngữ nên không có lý do tải lại.
- **BR-008 — Nội dung do người dùng tạo không bao giờ được dịch.** Lời nhắn Kudos (kể cả tiêu đề danh hiệu in hoa trong lời nhắn như "IDOL GIỚI TRẺ"), tên Sunner, hashtag, tên và mã phòng ban và chip danh hiệu của Sunner (cột seed `title_badge` như "Legend Hero", một chuỗi duy nhất không có bản VN/EN/JA — *[INFERRED]*, giống tên Sunner và hashtag) hiện nguyên văn ở cả ba ngôn ngữ; chỉ chữ giao diện và nội dung do hệ thống soạn (như tên quà trong `secret_boxes`) đổi theo ngôn ngữ. Nhờ vậy bộ lọc theo hashtag/phòng ban và thứ tự Kudos không đổi khi đổi ngôn ngữ.
**Result**
- Ghi lựa chọn ngôn ngữ vào kho lưu cục bộ (DataStore, khoá `app_language`, giá trị là locale tag `vi`/`en`/`ja`) — không có bảng DB. Chọn hai lần liên tiếp thì thứ tự ghi theo thứ tự chọn, lần cuối thắng.
- User sees: dropdown và toàn bộ chữ (kể cả nội dung từ Supabase) đổi sang ngôn ngữ mới, không cần khởi động lại app và không mất trạng thái màn đang xem; trên Awards thì giải đang chọn, vị trí cuộn không đổi; trên Kudos thì bộ lọc, trang carousel, vị trí cuộn không đổi và lời nhắn, tên, hashtag giữ nguyên văn.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt:43-60` → `android/app/src/main/java/com/thanhdnv/saa/language/LanguageRepository.kt:32-34` → `android/app/src/main/java/com/thanhdnv/saa/language/ProvideAppLocale.kt:20-37`

<!-- No diagram: below threshold — ghi một kho cục bộ, đồng bộ từ góc nhìn người dùng. -->

### 3.2 CAP-02 — Giữ ngôn ngữ giữa các lần mở app

#### A3 · Khôi phục ngôn ngữ khi mở app
`—` → `LanguageViewModel#init`
`FR-001` `FR-402` `BR-001` `US002` · `SCR001/REG001`

**Who** · *không có người thao tác — chạy khi app khởi động*
**BE** · `LanguageViewModel#init` đọc `LanguageRepository#language` (luồng DataStore, đổi locale tag đã lưu thành `AppLanguage`) và đặt ngôn ngữ hiện tại. `MainActivity` giữ splash và không vẽ gì cho tới khi ngôn ngữ đã nạp, nên khung đầu tiên (Login hoặc Home) đã đúng ngôn ngữ.
**Rule**
- **BR-001 — Mở app thì dùng ngôn ngữ đã lưu, chưa có hoặc không hợp lệ thì dùng VN.** Giá trị đã lưu phải khớp một locale tag của ba ngôn ngữ (BR-002) mới được dùng; thiếu, hỏng hoặc đọc kho lỗi (IO) đều ra `VN`.
**Result** · read-only — **không ghi dữ liệu**; màn Login hoặc Home (do F001 chọn theo phiên) hiện bằng ngôn ngữ đã khôi phục. Mở lại app vào thẳng Home thì Home và nội dung bản địa hoá của nó cũng theo ngôn ngữ đã lưu; lần đầu mở tab Awards hoặc Kudos trong phiên cũng hiện theo ngôn ngữ này.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt:31-42` → `android/app/src/main/java/com/thanhdnv/saa/language/LanguageRepository.kt:25-30` → `android/app/src/main/java/com/thanhdnv/saa/language/AppLanguage.kt:13-16`

<!-- No diagram: below threshold — một lần đọc cục bộ, không rẽ nhánh nào ngoài giá trị mặc định. -->

### 3.3 Edge cases

| Action | Scenario | Behavior |
|---|---|---|
| A1 | Chạm ra ngoài danh sách đang mở | Đóng danh sách, giữ nguyên ngôn ngữ |
| A1 | Danh sách đang mở rồi chuyển Home ↔ Awards ↔ Kudos ↔ Profile tạm bằng thanh tab | Danh sách đóng, không mang trạng thái mở sang màn kia `[INFERRED]` |
| A1 | Popup lỗi tải của F003 (Home), F004 (Awards) hoặc F005 (Kudos) đang mở | Popup chặn thao tác nên chưa mở được dropdown; đóng popup rồi mới chọn được |
| A1 | Đang cuộn xuống giữa trang Awards, Kudos hoặc Home | Header ghim ở trên cùng nên dropdown vẫn thấy và bấm được ở mọi vị trí cuộn (FR-104); mở popup rồi chọn ngôn ngữ không làm đổi vị trí cuộn |
| A1 | Dropdown lọc Hashtag hoặc Phòng ban của F005 đang mở rồi bấm dropdown ngôn ngữ | Chạm đầu tiên đóng dropdown lọc, chạm thứ hai mới mở popup ngôn ngữ `[INFERRED]` |
| A2 | Chọn lại đúng ngôn ngữ đang dùng | Đóng danh sách, không đổi gì |
| A2 | Chọn hai ngôn ngữ liên tiếp rất nhanh | Áp dụng lựa chọn sau cùng, ghi theo thứ tự, không lỗi |
| A2 | Ghi DataStore thất bại | Giữ ngôn ngữ mới trong phiên hiện tại; lần mở sau có thể về giá trị cũ hoặc VN `[INFERRED]` |
| A2 | Đổi ngôn ngữ khi F001 đang đăng nhập hoặc đang hiện lỗi | Không huỷ đăng nhập; thông báo lỗi vẽ lại bằng ngôn ngữ mới (F001 giữ loại lỗi, không giữ chuỗi đã dịch) |
| A2 | Đổi ngôn ngữ khi khối event/giải thưởng của Home, danh sách giải của Awards hoặc một khối của Kudos đang tải | Spinner giữ nguyên; khi dữ liệu về thì hiện theo ngôn ngữ mới; đổi ngôn ngữ không kích hoạt tải lại (BR-007) |
| A2 | Đổi ngôn ngữ khi khối đã tải lỗi và popup lỗi đã đóng (Home, Awards hoặc Kudos) | Khối giữ trạng thái trống; gợi ý "Kéo xuống để tải lại" vẽ lại bằng ngôn ngữ mới; không tải lại |
| A2 | Trường bản địa hoá từ Supabase thiếu ở ngôn ngữ vừa chọn (gồm đơn vị số lượng, ghi chú giá trị trên Awards, tên quà trên Kudos) | Trường đó lùi về VN, các trường khác vẫn theo ngôn ngữ mới (logic thuộc F003/F004/F005) |
| A2 | Snackbar "Sắp ra mắt" đang hiện lúc đổi ngôn ngữ | Giữ chuỗi cũ tới khi tắt, lần hiện sau dùng ngôn ngữ mới (đã chốt, clarifications.md) |
| A2 | Toast "Link copied — ready to share!" hoặc toast lỗi tim của Kudos đang hiện lúc đổi ngôn ngữ | Giữ chuỗi cũ tới khi tắt, lần hiện sau dùng ngôn ngữ mới (cùng quy tắc với "Sắp ra mắt"; chỗ hiện toast chung thuộc F001) `[INFERRED]` |
| A2 | Đổi ngôn ngữ trên Awards khi đang xem một giải ở giữa trang | Giữ giải đang chọn và vị trí cuộn; chữ và tiền vẽ lại; không cuộn về đầu (BR-006) |
| A2 | Đổi ngôn ngữ trên Kudos khi đã chọn bộ lọc, đang ở trang 3/5 của carousel và cuộn giữa trang | Bộ lọc, trang carousel và vị trí cuộn giữ nguyên; chữ vẽ lại; nhãn bộ lọc đã chọn (tên hashtag, phòng ban) giữ nguyên văn `[INFERRED]` (FR-409, BR-008) |
| A2 | Đổi ngôn ngữ trên Kudos khi nút tim đang quay chờ server | Spinner giữ nguyên, kết quả về thì cập nhật số và màu như bình thường; không gửi lại, không huỷ (logic thuộc F006) `[INFERRED]` |
| A2 | Đổi ngôn ngữ ở Home, Awards hoặc Profile tạm khi tab Kudos chưa mở lần nào trong phiên | Không tải Kudos; lần mở tab đầu tiên tải và hiện theo ngôn ngữ đang dùng (BR-007) |
| A2 | Đổi ngôn ngữ ở Home hoặc Profile tạm khi tab Awards chưa mở lần nào trong phiên | Không tải Awards; lần mở tab đầu tiên tải và hiện theo ngôn ngữ đang dùng (BR-007) |
| A2 | Lời nhắn, tên, hashtag, phòng ban, chip danh hiệu trên thẻ Kudos | Giữ nguyên văn ở cả ba ngôn ngữ (BR-008); chữ quanh chúng (nhãn "Copy Link", "Xem chi tiết", số tim) đổi |
| A2 | Số đếm bằng 1 hoặc 0 trên Kudos (ví dụ 1 Kudos, 0 tim) | Dùng dạng số ít/số nhiều đúng của ngôn ngữ đang chọn (FR-006); VN và JA chỉ có dạng `other` |
| A2 | Văn bản rỗng "Hiện tại chưa có Kudos nào." đang hiện lúc đổi ngôn ngữ | Vẽ lại bằng ngôn ngữ mới, không tải lại |
| A2 | Giải có nhiều dòng giá trị (Signature 2025 - Creator) | Cả hai dòng đổi dấu phân cách và hậu tố tiền cùng lúc (FR-407) |
| A3 | Giá trị đã lưu hỏng hoặc ngoài danh sách | Dùng VN (BR-001) |
| A1-A3 | Gọi từ trạng thái chưa đăng nhập | Cho phép; không cần phiên (A0 § 4.4) |

## 4. Shared Foundation

### 4.1 Components

| Component | Responsibility | Used in | File |
|---|---|---|---|
| `LanguageSelector` | Vùng dropdown (cờ + mã + mũi tên) và popup menu chọn neo dưới dropdown; dùng ở header Login, header Home/Awards/Kudos/Profile tạm (`ShellHeader`) | A1, A2 | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageSelector.kt` |
| `LanguageOptions` (`flagRes`, `accessibleName`) | Cờ tạm của từng ngôn ngữ và tên đọc cho TalkBack theo ngôn ngữ đang dùng | A1, A2 | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageOptions.kt` |
| `LanguageViewModel` | Giữ ngôn ngữ hiện tại trong bộ nhớ (null tới khi nạp xong), xếp hàng ghi để lựa chọn nhanh không đảo thứ tự | A2, A3 | `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt` |
| `LanguageRepository` / `DataStoreLanguageRepository` | Lưu và đọc ngôn ngữ trong kho cục bộ DataStore; giá trị thiếu/hỏng ra VN | A2, A3 | `android/app/src/main/java/com/thanhdnv/saa/language/LanguageRepository.kt` |
| `ProvideAppLocale` | Đổi locale mà Compose dùng để tra tài nguyên, không tạo lại Activity; hộp thoại và popup kế thừa | A2 | `android/app/src/main/java/com/thanhdnv/saa/language/ProvideAppLocale.kt` |

### 4.2 Data Model

#### Key Entities

| Entity | Table | Key Columns | Purpose |
|--------|-------|-------------|---------|
| `AppLanguage` | — *(enum, không có bảng)* | `VN`/`vi`, `EN`/`en`, `JA`/`ja` (mã nhãn + locale tag) | Tập ngôn ngữ cố định (BR-002); `fromLocaleTag` đưa giá trị lạ về VN (BR-001) |
| `LanguagePreference` | — *(kho cục bộ DataStore, không có bảng)* | khoá `app_language` = locale tag đã chọn | Giữ lựa chọn giữa các lần mở app (BR-001, BR-003, BR-005) |

Cột bản địa hoá `_vn/_en/_ja` của `secret_boxes` (tên quà) thuộc bảng của F005; F002 không sở hữu bảng nào.

#### Polymorphic Behavior

N/A — no discriminator fields in Key Entities.

### 4.3 State Management

None.

### 4.4 Shared Rules

#### Bin 3 — cross-cutting, belongs to no single action

**A0 · FR-601 — Chọn ngôn ngữ không yêu cầu đăng nhập.**
Rule cắt ngang (cross-cutting), áp dụng cho A1, A2 và A3: dropdown luôn bật trên màn Login và không đòi phiên Supabase; trên Home/Profile tạm/Awards/Kudos cũng không bị chặn thêm điều kiện nào. Không phải rule riêng của một action.
**Source:** `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt:23-27`

### 4.5 Algorithms & Integrations

None.

### 4.6 Configuration

```text
DATASTORE_LANGUAGE_KEY = app_language   # khoá DataStore giữ locale tag (vi|en|ja); không đổi tên để khỏi mất lựa chọn đã lưu
```

Ngôn ngữ mặc định và danh sách ngôn ngữ nằm ở functional-spec.md § 13.

Tài nguyên chuỗi của Kudos (kế hoạch, chưa có code): `res/values/strings_kudos.xml`, `res/values-en/strings_kudos.xml`, `res/values-ja/strings_kudos.xml` — cùng một bộ khoá ở cả ba file, VN là bản gốc; `<plurals>` cho số đếm (VN, JA: `other`; EN: `one`, `other`).

**Client behavior:** see [`behavior-logic.md`](../../generated/behavior-logic.md), [`permissions.md`](../../system/permissions.md), [`architecture.md`](../../system/architecture.md)

## 5. Verification & Technical Notes

### 5.1 Technical Verification

- **SC-001** *(A1, A2)* Chọn EN hoặc JA thì cờ/nhãn trên dropdown và mọi chữ trên màn đổi theo, ROOT FURTHER giữ nguyên (covers FR-203, FR-401, FR-403, BR-004)
- **SC-002** *(A2, A3)* Chọn ngôn ngữ, đóng hẳn app rồi mở lại thì vẫn đúng ngôn ngữ đó; xoá lựa chọn thì về VN (covers FR-402, BR-001, BR-003)
- **SC-003** *(A1, A2)* Header Home và Profile tạm có dropdown cùng cờ/mã/popup như Login; đổi ở Home thì Profile tạm và Login (sau đăng xuất) cũng ở ngôn ngữ đó (covers FR-102, FR-204, BR-005)
- **SC-004** *(A2)* Đổi ngôn ngữ trên Home thì chữ tĩnh, snackbar, thông báo lỗi tải, "Chưa có giải thưởng" và nội dung event/giải thưởng từ Supabase đều hiện theo ngôn ngữ mới; không còn khoá chuỗi trống ở cả ba ngôn ngữ; các nhãn thương hiệu tiếng Anh giữ nguyên (covers FR-003, FR-404, BR-004)
- **SC-005** *(A2)* Ngày sự kiện hiện đúng VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日 và đổi ngay khi chọn ngôn ngữ khác (covers FR-405; định dạng do F003 triển khai)
- **SC-006** *(A1, A2)* Header Awards có dropdown cùng cờ/mã/popup như Login; đổi ở Awards thì Home, Profile tạm và Login (sau đăng xuất) cũng ở ngôn ngữ đó (covers FR-103, FR-205, BR-005)
- **SC-007** *(A2)* Đổi ngôn ngữ trên Awards thì tên, mô tả, đơn vị số lượng, ghi chú giá trị và chuỗi UI mới hiện theo ngôn ngữ mới; tiền đổi giữa "15.000.000 VNĐ" (VN) và "15,000,000 VND" (EN/JA); trường thiếu bản dịch lùi về VN (covers FR-004, FR-406, FR-407)
- **SC-008** *(A2)* Trên Awards, chọn giải rồi cuộn giữa trang và đổi ngôn ngữ thì giải đang chọn, vị trí cuộn không đổi và không có lần tải dữ liệu nào (covers FR-408, BR-006, BR-007)
- **SC-009** *(A1)* Trên Home và Awards, cuộn giữa trang rồi mở dropdown ở header ghim: dropdown vẫn thấy và bấm được, chọn ngôn ngữ xong vị trí cuộn không đổi; tester chụp thiết bị (covers FR-104)
- **SC-010** *(A1)* Header Kudos có dropdown cùng cờ/mã/popup như Login; cuộn giữa trang Kudos rồi mở dropdown vẫn thấy và bấm được; đổi ở Kudos thì Home, Awards, Profile tạm và Login (sau đăng xuất) cũng ở ngôn ngữ đó (covers FR-104, FR-105, FR-206, BR-005)
- **SC-011** *(A2)* Mỗi khoá trong ba file `strings_kudos.xml` có đủ VN, EN, JA, không hiện nguyên khoá; toast "Link copied — ready to share!", toast lỗi tim, "Hiện tại chưa có Kudos nào.", "Chưa có dữ liệu", "Kéo xuống để tải lại", "Sắp ra mắt" hiện đúng ở cả ba ngôn ngữ; lint `MissingTranslation` sạch; nhóm khoá EN/JA đều có dòng chú thích bản nháp (covers FR-005, FR-401, FR-403)
- **SC-012** *(A2)* Số đếm trên Kudos hiện dạng số ít/số nhiều đúng ở EN (1 và 2 trở lên) và dạng `other` ở VN, JA, và đổi dạng ngay khi đổi ngôn ngữ (covers FR-006, FR-411); cần kiểm chứng `pluralStringResource` theo locale do `ProvideAppLocale` (§ 5.3 mục 9)
- **SC-013** *(A2)* Trên Kudos, đổi ngôn ngữ thì tên quà đổi giữa VN/EN/JA, quà thiếu bản dịch lùi về VN; lời nhắn, tên Sunner, hashtag, phòng ban, chip danh hiệu giữ nguyên văn; số tim đổi theo quy tắc số của ngôn ngữ, thời gian thẻ vẫn "HH:mm - MM/DD/YYYY" (covers FR-410, FR-411, BR-008)
- **SC-014** *(A2)* Trên Kudos, chọn bộ lọc, sang trang 3 của carousel, cuộn giữa trang rồi đổi ngôn ngữ thì bộ lọc, trang, vị trí cuộn không đổi và không có truy vấn mạng mới (covers FR-409, BR-007); tester chụp thiết bị, đếm truy vấn bằng test VM của F005

Kiểm thử theo `visual-contract` (clarifications.md, Session 2026-12-09): phần giao diện do `tester` so ảnh chụp thiết bị với Figma (dữ liệu thiết kế MoMorph V1 chưa đồng bộ, so khớp yếu hơn Awards); phần Kudos của feature này không thêm logic mới nên không có RED-first riêng, mọi kiểm thử logic (bộ lọc, carousel, thứ hạng, thời gian, số sao, tim) thuộc F005/F006; F002 chỉ kiểm khoá chuỗi đủ ba ngôn ngữ và dạng `<plurals>`.

#### US001 *(A1, A2)*

**Independent Test:** Ở màn Login, mở dropdown, chọn EN rồi JA; quan sát nhãn, cờ và chữ mô tả/bản quyền đổi theo.

**Acceptance Scenarios:**

1. **Given** màn Login đang ở VN, **When** chọn EN, **Then** nhãn hiện "EN" và chữ mô tả, bản quyền chuyển sang tiếng Anh.
2. **Given** thiết bị đã chọn JA, **When** chọn VN, **Then** chữ chuyển lại tiếng Việt.

#### US002 *(A2, A3)*

**Independent Test:** Chọn JA, kill app, mở lại; màn đầu tiên (Login hoặc Home nếu còn phiên) hiện bằng tiếng Nhật.

**Acceptance Scenarios:**

1. **Given** đã chọn EN, **When** mở lại app, **Then** màn đầu hiện bằng EN.
2. **Given** chưa từng chọn ngôn ngữ, **When** mở app lần đầu, **Then** màn hiện bằng VN.

#### US003 *(A1, A2)*

**Independent Test:** Đăng nhập vào Home, mở dropdown ở header, chọn JA; quan sát chữ tĩnh, nội dung event, danh sách giải thưởng đổi; mở tab Profile và đăng xuất để thấy Login cũng ở tiếng Nhật.

**Acceptance Scenarios:**

1. **Given** Home đang ở VN và đã tải xong event + giải thưởng, **When** chọn EN ở header Home, **Then** mọi chữ Home đổi sang tiếng Anh, kể cả địa điểm, ghi chú tường thuật, tên và mô tả giải.
2. **Given** một trường của giải chưa có bản JA, **When** chọn JA, **Then** trường đó hiện bằng VN còn các trường khác hiện bằng JA.
3. **Given** đang ở Profile tạm bằng EN, **When** chọn JA ở header Profile, **Then** chữ Profile (email giữ nguyên, nút Đăng xuất, hộp thoại xác nhận) hiện bằng tiếng Nhật.

#### US004 *(A1, A2)*

**Independent Test:** Đăng nhập, mở tab Awards, chọn một giải rồi cuộn xuống giữa trang; cuộn lên đầu, mở dropdown ở header, chọn EN rồi JA; quan sát chữ, tiền, giải đang chọn và vị trí cuộn.

**Acceptance Scenarios:**

1. **Given** Awards đang ở VN và hiện giải MVP với "15.000.000 VNĐ", **When** chọn EN ở header Awards, **Then** dropdown hiện "EN", tên, mô tả, đơn vị, ghi chú giá trị chuyển sang tiếng Anh, tiền hiện "15,000,000 VND" và vẫn là giải MVP.
2. **Given** ghi chú giá trị của một giải chưa có bản JA, **When** chọn JA, **Then** ghi chú đó hiện bằng VN còn các chữ khác hiện bằng JA.
3. **Given** Awards đang cuộn giữa trang, **When** đổi ngôn ngữ, **Then** vị trí cuộn không đổi và không có lần tải dữ liệu nào.

#### US005 *(A1, A2)*

**Independent Test:** Đăng nhập, mở tab Kudos, chọn một hashtag ở bộ lọc, sang trang 2 của carousel Highlight và cuộn xuống giữa trang; mở dropdown ngôn ngữ ở header, chọn EN rồi JA; quan sát chữ giao diện, tên quà, bộ lọc, trang carousel và vị trí cuộn.

**Acceptance Scenarios:**

1. **Given** Kudos đang ở VN với một hashtag được chọn và đang ở trang 2/5, **When** chọn EN ở header Kudos, **Then** dropdown hiện "EN", chữ giao diện (tiêu đề, nhãn bộ lọc, nhãn thẻ, chỉ số, tên quà) chuyển sang tiếng Anh, hashtag đang chọn vẫn là hashtag đó và vẫn ở trang 2/5, không có vòng quay tải.
2. **Given** tên của một quà chưa có bản JA, **When** chọn JA, **Then** tên quà đó hiện bằng VN còn các chữ khác hiện bằng JA.
3. **Given** một thẻ Kudos có lời nhắn bằng tiếng Việt, **When** đổi ngôn ngữ, **Then** lời nhắn, tên người gửi/nhận và hashtag giữ nguyên văn còn nhãn "Copy Link", "Xem chi tiết" đổi theo ngôn ngữ mới.

### 5.2 Assumptions

- *(A1)* Danh sách mở ra dạng popup menu neo ngay dưới dropdown — đã chốt cho Login (Session 2026-12-01) và xác nhận dùng lại cho Home/Profile (Session 2026-12-02; xem functional-spec.md § 3 D004).
- *(A2)* Ngôn ngữ chỉ áp dụng trong app, không đổi ngôn ngữ của thiết bị.
- *(A1, A2)* Header Home, Profile tạm, Awards dùng chung một composable header (`ShellHeader`, do vỏ truyền vào qua tham số `header`, `SignedInShellRoute.kt:69-77`) nên chỉ có một chỗ đặt `LanguageSelector` cho mọi màn đã đăng nhập; vùng của F002 trên mỗi màn vẫn được ghi riêng.
- *(A2)* Các chuỗi mới được thêm theo quy ước của `strings.xml`: giữ nguyên khoá cũ, thêm khoá mới vào cả ba file ngôn ngữ.
- *(A2)* Tên handler ở § 2 là tên thật trong code. Header dùng chung đã có code (`ShellHeader`), `LanguageSelector` dùng nguyên không sửa.
- *(A2)* Dữ liệu Awards (kể cả `award_prizes`) được đọc đủ cột `_vn/_en/_ja` trong một lần tải như Home, nên BR-007 giữ được cho Awards (F004 đã triển khai: `SupabaseAwardRepository`).
- *(A1, A2)* Header Kudos dùng lại `ShellHeader` qua vỏ F001 và ghim như Awards; F002 không sửa `LanguageSelector` cho Kudos (từ feature-list.md; chưa có code Kudos để đối chiếu).
- *(A2)* Dữ liệu Kudos có cột dịch (tên quà trong `secret_boxes`) sẽ được F005 đọc đủ `_vn/_en/_ja` trong lần tải khối chỉ số + quà, nên BR-007 giữ được cho Kudos (kế hoạch, chưa có code).
- *(A2)* Khoá chuỗi Kudos đã có sẵn ở `strings_home.xml` (xem A2, FR-005) được dùng lại để không có hai nguồn cho cùng một chữ (D011, đã chốt).

### 5.3 Unresolved Questions

1. ~~**Truyền `AppLanguage` xuống Home/Profile** *(A2)*~~ **Đã chốt**: bằng tham số như `LoginRoute`. `MainActivity` truyền `language` và `onLanguageSelected` (= `LanguageViewModel#onLanguageSelected`) vào `SignedInShellRoute`, rồi vào `ShellHeader` và `HomeRoute`; `AppRoot` không nhận ngôn ngữ, chỉ có slot `signedInContent`.
2. ~~**Vị trí của `LanguageSelector`/`LanguageOptions`** *(A1)*~~ **Đã chốt (không đổi)**: vẫn ở package `ui.login`, `internal` (cùng module nên `ShellHeader` trong `ui.home.components` gọi được).
3. **Hộp thoại hệ thống** *(A2)*: hộp chọn tài khoản Google có đi theo ngôn ngữ app hay ngôn ngữ thiết bị — chưa kiểm chứng (nay có thể kiểm bằng thiết bị thật).
4. **Nguồn cờ vector tạm** *(A1)*: cờ United Kingdom và Japan đã có trong tài nguyên (`ic_flag_gb`, `ic_flag_jp`) nhưng nguồn/giấy phép chưa ghi; thay khi designer giao tài sản.
5. ~~**Nội dung Supabase đủ ba ngôn ngữ trong một lần đọc** *(A2)*~~ **Đã chốt**: `SupabaseEventRepository` và `SupabaseAwardRepository` đọc đủ cột `_vn/_en/_ja` của mỗi dòng; `LocalizedText#pick` chọn theo `AppLanguage` ở phía máy và lùi về VN, nên đổi ngôn ngữ không gọi lại backend.
6. ~~**Mã vùng của ô chọn ngôn ngữ trên Awards** *(A1)*~~ **Đã chốt**: `SCR004/REG001`.
7. ~~**Quy ước chú thích bản nháp EN/JA của Awards** *(A2)*~~ **Đã chốt** (clarifications.md, Session 2026-12-03): giữ quy ước hiện có — `<!-- JA draft: pending native review -->` trong strings.xml và chú thích SQL "pending native review" (functional-spec.md § 3 D006); Kudos dùng cùng quy ước (`<!-- EN draft: … -->` ở EN, `<!-- JA draft: … -->` ở JA).
8. **Mã vùng của ô chọn ngôn ngữ trên Kudos** *(A1)*: đã cấp lúc promote (2026-12-09): màn Kudos là `SCR005_Kudos`, vùng ô chọn ngôn ngữ là `SCR005/REG001`.
9. **`pluralStringResource` theo locale của `ProvideAppLocale`** *(A2)*: `ProvideAppLocale` ghi đè `LocalResources` bằng tài nguyên của locale đã chọn nên `stringResource` đang đổi theo; chưa kiểm chứng `pluralStringResource` (lần đầu dùng trong repo) đọc cùng nguồn đó. Đã chốt cách xử lý (orchestrator, clarifications.md): planner thêm một bước kiểm chứng bằng test trên thiết bị trước khi viết chuỗi số đếm của F005/F006; đây là bước kiểm chứng kỹ thuật, không phải quyết định sản phẩm.
10. **Đổi ngôn ngữ trên Kudos có giữ bộ lọc, trang carousel, vị trí cuộn không** *(A2)*: đang giả định có (FR-409), suy từ BR-007 và quyết định đặt lại carousel khi đổi bộ lọc; clarifications.md chưa hỏi riêng cho đổi ngôn ngữ.
11. ~~**Dùng lại hay nhân đôi khoá chuỗi đã có** *(A2)*~~ **Đã chốt** (D011, dùng lại): "Sắp ra mắt", "Kéo xuống để tải lại", popup lỗi tải đã có khoá `home_*` đủ ba ngôn ngữ; dùng lại (DRY); nhân đôi sang `kudos_*` cũng hợp lệ về quy ước nhưng tạo hai nguồn cho một chữ nên không chọn.
12. ~~**Nhãn thương hiệu tiếng Anh của Kudos** *(A2)*~~ **Đã chốt** (D008, functional-spec.md § 3; quyết định của người dùng): "HIGHLIGHT KUDOS", "SPOTLIGHT BOARD", "ALL KUDOS", "View all Kudos" và "Hashtag" giữ tiếng Anh ở cả ba ngôn ngữ; mọi chữ còn lại dịch.
13. ~~**Nguồn VN cho chuỗi dữ liệu iOS đã lưu không có** *(A2)*~~ **Đã chốt** (D009: web spec MaZUn5xHXZ, rồi bản agent soạn đánh dấu chờ duyệt): dữ liệu `ios-sun-kudos-fO0Kt19sZZ` chỉ có chữ của thẻ, tiêu đề khối, bộ lọc ("Hashtag", "Phòng ban"), "View all Kudos", dòng Spotlight; không có nhãn chỉ số cá nhân, "10 SUNNER NHẬN QUÀ MỚI NHẤT", "Mở quà", "Số tim bạn nhận được", toast sao chép và toast lỗi tim (functional-spec.md § 3).
14. ~~**Mẫu thời gian và số theo từng ngôn ngữ trên Kudos** *(A2)*~~ **Đã chốt** (D010, functional-spec.md § 3): thời gian thẻ "HH:mm - MM/DD/YYYY" giờ máy, không đổi theo ngôn ngữ (thiết kế ghi "10:00 - 10/30/2025"); số theo quy tắc Awards (VN dấu chấm, EN/JA dấu phẩy).

Đã giải quyết so với bản trước: cơ chế áp dụng ngôn ngữ là `ProvideAppLocale` (ghi đè locale trong Compose, không tạo lại Activity); khoá DataStore là `app_language`; Home/Profile/Awards dùng popup như Login; đổi ngôn ngữ không kích hoạt tải lại. Plan này không thêm câu hỏi kỹ thuật về cơ chế lưu và áp dụng.

### 5.4 Source References

| Action | Order | Symbol | Path | Purpose |
|---|---|---|---|---|
| A1 | 1 | `LanguageSelector` | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageSelector.kt:39-86` | Dropdown + popup menu chọn ngôn ngữ |
| A1, A2 | 2 | `flagRes`, `accessibleName` | `android/app/src/main/java/com/thanhdnv/saa/ui/login/LanguageOptions.kt:10-25` | Cờ tạm và tên đọc cho từng ngôn ngữ |
| A2 | 3 | `LanguageViewModel#onLanguageSelected` | `android/app/src/main/java/com/thanhdnv/saa/language/LanguageViewModel.kt:43-60` | Đặt ngôn ngữ trong bộ nhớ và xếp hàng ghi |
| A2, A3 | 4 | `DataStoreLanguageRepository` | `android/app/src/main/java/com/thanhdnv/saa/language/LanguageRepository.kt:23-39` | Ghi/đọc locale tag, mặc định VN khi hỏng |
| A2 | 5 | `ProvideAppLocale` | `android/app/src/main/java/com/thanhdnv/saa/language/ProvideAppLocale.kt:20-37` | Áp locale cho mọi màn bên trong |
| A3 | 6 | `MainActivity` | `android/app/src/main/java/com/thanhdnv/saa/MainActivity.kt:34-84` | Giữ splash tới khi biết ngôn ngữ; bọc `AppRoot` trong `ProvideAppLocale`; truyền ngôn ngữ vào Login và vỏ đã đăng nhập |
| A1, A2 | 7 | `ShellHeader` | `android/app/src/main/java/com/thanhdnv/saa/ui/home/components/ShellHeader.kt:36-92` | Header dùng chung của Home, Awards và Profile tạm, nhúng `LanguageSelector` (SCR002/REG001, SCR003/REG001, SCR004/REG001); Kudos dùng lại sau khi vỏ nối tab |
| A2 | 8 | `LocalizedText#pick` | `android/app/src/main/java/com/thanhdnv/saa/content/LocalizedText.kt:6-16` | Chọn trường Supabase theo ngôn ngữ, lùi về VN |

Phần Kudos (header, `strings_kudos.xml`, `<plurals>`, tên quà, định dạng thời gian/số) chưa có code nên chưa có dòng nào ở bảng này.

#### Data Flow

```text
Chọn ở Login/Home/Awards/Kudos/Profile -> LanguageViewModel#onLanguageSelected -> trạng thái trong bộ nhớ (đổi ngay) + hàng đợi -> LanguageRepository#setLanguage -> DataStore app_language (derived from § 3, A2)
Trạng thái ngôn ngữ -> MainActivity -> ProvideAppLocale -> Login/Home/Awards/Kudos/Profile vẽ lại chuỗi (kể cả strings_kudos.xml, plurals) + F003/F004/F005 chọn trường Supabase và định dạng tiền/ngày/thời gian/số theo ngôn ngữ, không tải lại (derived from § 3, A2)
App khởi động -> LanguageViewModel#init -> LanguageRepository#language (đọc) -> ngôn ngữ hiện tại, mặc định VN -> splash tắt, vẽ màn đầu (derived from § 3, A3)
```

### 5.5 Artifact References

| Artifact | File | Codes Used | Reviewed |
|----------|------|------------|----------|
| System Overview | TBD (draft) | TBD (draft) | [ ] |
| Architecture | [architecture.md](../../system/architecture.md) | — | [ ] |
| Feature List | [feature-list.md](../../generated/feature-list.md) | F002 | [x] |
| Screens | [functional-spec.md § 6](./functional-spec.md#6-screens) | SCR001/REG001, SCR002/REG001, SCR003/REG001, SCR004/REG001, SCR005/REG001 | [ ] |
| User Stories | [functional-spec.md § 7](./functional-spec.md#7-user-stories) | US001, US002, US003, US004, US005 | [x] |
