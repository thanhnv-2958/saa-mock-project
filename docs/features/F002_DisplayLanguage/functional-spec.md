---
status: draft
authored_by: takumi
created: 2026-12-03
lang: vi
---

# Functional Spec — F002_DisplayLanguage

**Priority**: P1
**Type**: ui
**Generated**: 2026-12-03

**See also:** [`technical-spec.md`](./technical-spec.md) — action, nguồn tham chiếu, thành phần và cách lưu cho nhóm Dev/QA/SA.

## 1. Overview

**Problem:** Người dùng cần đọc được app bằng ngôn ngữ họ quen — từ màn Login trước khi đăng nhập, và cả sau khi đã vào Home và Awards, nơi có nhiều chữ hơn (tên, mô tả, đơn vị, giá trị giải), một phần lấy từ máy chủ.
**Solution:** Một dropdown trên header cho chọn Tiếng Việt, Tiếng Anh hoặc Tiếng Nhật, có ở màn Login và ở header đã đăng nhập của Home, Awards và Profile tạm; chọn xong thì toàn bộ chữ trong app (kể cả nội dung giải thưởng và sự kiện lấy từ Supabase, và cách hiển thị số tiền) đổi theo và lựa chọn được giữ lại cho lần mở sau.
**Scope:** Chọn ngôn ngữ hiển thị VN/EN/JA từ Login, Home, Awards và Profile tạm; hiển thị đúng cờ và mã ngôn ngữ; đổi toàn bộ chữ của app (Login, Home, Awards, Profile tạm, hộp thoại, thông báo, nội dung bản địa hoá từ Supabase) mà không tải lại dữ liệu; trên Awards giữ nguyên giải đang chọn và vị trí cuộn khi đổi ngôn ngữ; giữ lựa chọn giữa các lần mở app; mọi chuỗi mới của Home, Awards và Profile có đủ VN/EN/JA.
**Non-Scope:** Đăng nhập, phiên, hộp thoại đăng xuất, màn Profile tạm, tab Awards trên thanh tab, nút Back và việc giữ giải đang chọn theo phiên thuộc F001_SunnerAuthentication; khung màn Home, bộ đếm ngược, thông tin sự kiện, định dạng ngày theo ngôn ngữ, popup lỗi tải của Home và nút ABOUT AWARD thuộc F003_HomeEventOverview; khung màn Awards, danh sách giải, ô chọn giải, số lượng, giá trị, bộ định dạng tiền và số lượng, trạng thái tải/lỗi/rỗng của Awards thuộc F004_AwardCatalog; quy tắc chọn trường theo ngôn ngữ cho nội dung Supabase (kể cả lùi về VN) thuộc F003/F004, F002 không lặp lại; không có thông báo "Invalid language selection" vì danh sách cố định; không tự theo ngôn ngữ của thiết bị; không dịch logo ROOT FURTHER và các nhãn tiếng Anh giữ nguyên ở cả ba ngôn ngữ (xem D005).

**Thay đổi so với bản đã ship (plan Awards):** màn Awards mới có thêm vùng ô chọn ngôn ngữ ở header do F002 sở hữu (dùng đúng dropdown và popup của Login/Home); đổi ngôn ngữ thì mọi chữ và số tiền trên Awards đổi ngay, giải đang chọn và vị trí cuộn giữ nguyên, không tải lại dữ liệu; chuỗi mới của Awards cần đủ VN/EN/JA. Mặc định VN, cách lưu và hành vi trên Login, Home, Profile tạm không đổi.

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Người dùng app | Sunner mở app, có thể chưa đăng nhập | Đọc app bằng ngôn ngữ mình quen và không phải chọn lại mỗi lần mở |
| Sunner đã đăng nhập | Sunner đang ở Home, Awards hoặc Profile tạm | Đổi ngôn ngữ ngay tại header mà không phải đăng xuất và không mất chỗ đang xem |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Chọn ngôn ngữ hiển thị | Mở dropdown trên header Login, Home, Awards hoặc Profile tạm, chọn VN/EN/JA và thấy cờ, mã và toàn bộ chữ (kể cả nội dung và số tiền từ Supabase) đổi ngay | US001, US003, US004 | FR-001, FR-002, FR-003, FR-004, FR-101, FR-102, FR-103, FR-104, FR-201, FR-202, FR-203, FR-204, FR-205, FR-401, FR-403, FR-404, FR-405, FR-406, FR-407, FR-408, FR-601 | BR-002, BR-004, BR-005, BR-006, BR-007, DEC-001 | SCR001/REG001, SCR002/REG001, SCR003/REG001, SCR004/REG001, vùng SCR004/REG001 |
| CAP-02 | Giữ ngôn ngữ giữa các lần mở app | Mở lại app vẫn thấy ngôn ngữ đã chọn (ở Login hoặc Home); lần đầu thì là VN | US002 | FR-402 | BR-001, BR-003 | — |

**Single-capability rationale:** CAP-01 giữ cả bốn user story vì chúng cùng một kết quả nghiệp vụ là Sunner đổi ngôn ngữ ngay tại header của màn đang xem và thấy chữ đổi theo; chỉ khác màn đặt dropdown (US001 Login, US003 Home và Profile tạm, US004 Awards).

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Cờ và nhãn của EN và JA trông thế nào (thiết kế chỉ có cờ VN) | **Đã chốt** (clarifications.md, Session 2026-12-01): cờ tạm chuẩn dạng vector — United Kingdom cho EN, Japan cho JA, cùng kích thước cờ VN; kèm nhãn mã "EN"/"JA". TODO: thay bằng tài sản chính thức khi designer giao. | Thiết kế chưa có cờ EN/JA; cờ tạm giữ bố cục đồng nhất cho tới khi có tài sản chính thức | no |
| D002 | Bản dịch EN/JA do agent soạn có được dùng khi phát hành không | **Đã chốt** cho Login, nay áp dụng cả cho chuỗi mới (snackbar "Sắp ra mắt", thông báo lỗi tải cùng nút "Đóng" và "Thử lại", gợi ý "Kéo xuống để tải lại", "Chưa có giải thưởng", chữ tĩnh Home, chữ Profile, chuỗi UI mới của Awards) và nội dung Supabase (kể cả đơn vị số lượng, ghi chú giá trị của giải): dùng bản nháp, JA đánh dấu cần người bản ngữ duyệt theo quy ước hiện có | Đã chốt trong clarifications (Session 2026-12-02, xác nhận lại Session 2026-12-03); chưa phải bản cuối | no |
| D003 | Danh sách mở ra trông thế nào (thiết kế chưa vẽ trạng thái mở) | **Đã chốt** (clarifications.md, Session 2026-12-01): popup menu neo ngay dưới dropdown, mỗi mục gồm cờ và mã | Gần nhất với dropdown trong thiết kế | no |
| D004 | Ô chọn ngôn ngữ ở Home và Profile tạm mở bằng popup menu như Login hay bằng modal (đặc tả MoMorph Home ghi "mở modal chọn ngôn ngữ") | **Đã chốt** (clarifications.md, Session 2026-12-02): dùng đúng popup menu của Login; Awards dùng lại đúng như vậy | Một cách chọn duy nhất cho mọi màn, khỏi dựng thêm thành phần | no |
| D005 | Chữ nào giữ nguyên, không dịch | **Đã chốt** (clarifications.md, Session 2026-12-02 và 2026-12-03): giữ tiếng Anh ở cả ba ngôn ngữ cho logo ROOT FURTHER và các nhãn "Coming soon", "DAYS", "HOURS", "MINUTES", "ABOUT AWARD", "ABOUT KUDOS", tên tab "SAA 2025", "Awards", "Kudos", "Profile", và tiêu đề "Sun* Annual Awards 2025" trên Awards (nhãn thương hiệu, như "LOGIN With Google" trên Login); mọi chữ khác được dịch | Theo FR-002/FR-003/FR-004 và BR-004; F003 giữ danh sách chữ tĩnh của Home, F004 giữ danh sách chữ của Awards | no |
| D006 | Chú thích đánh dấu bản nháp EN/JA của Awards theo dạng nào | **Đã chốt** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3)): giữ quy ước hiện có — `<!-- JA draft: pending native review -->` trong strings.xml và chú thích SQL "pending native review"; dòng `<!-- TODO: native review -->` ở feature-list.md của plan Awards không còn dùng (feature-list.md nằm ngoài phạm vi sửa lần này, đồng bộ khi reconcile) | Một dạng duy nhất để việc tìm bản nháp chờ duyệt không bỏ sót | no |
| D007 | Ô chọn ngôn ngữ có còn dùng được khi đang cuộn trên Home và Awards không | **Đã chốt** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3), quyết định của người dùng): có — header của Home và Awards ghim ở trên cùng nên dropdown luôn thấy và bấm được (FR-104); Profile không đổi | Giữ nguyên khả năng đổi ngôn ngữ ngay tại header mà không phải cuộn lên đầu trang | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** App hỗ trợ ba ngôn ngữ hiển thị là VN, EN và JA; ngôn ngữ mặc định là VN.
- **FR-002** Mọi chữ hiển thị trong app đều có đủ bản VN, EN và JA, trừ các nhãn thương hiệu tiếng Anh giữ nguyên ở cả ba ngôn ngữ (BR-004).
- **FR-003** Chuỗi mới của Home và Profile tạm (snackbar "Sắp ra mắt", thông báo lỗi tải cùng nút "Đóng" và "Thử lại", gợi ý "Kéo xuống để tải lại", "Chưa có giải thưởng", chữ tĩnh của Home, chữ của Profile) đều có đủ VN, EN và JA; EN/JA do agent soạn, JA chờ người bản ngữ duyệt.
- **FR-004** Chuỗi UI mới của màn Awards (tiêu đề, nhãn ô chọn giải, nhãn "Số lượng giải thưởng" và "Giá trị giải thưởng", thông báo, gợi ý) đều có đủ VN, EN và JA; EN/JA do agent soạn, chờ người bản ngữ duyệt; nhãn thương hiệu tiếng Anh giữ nguyên (BR-004).

### Navigation (1xx)

- **FR-101** Người dùng thấy dropdown ngôn ngữ ngay trên header màn Login, không phải đi đâu thêm.
- **FR-102** Người dùng đã đăng nhập thấy cùng dropdown ngôn ngữ ngay trên header của Home và Profile tạm, không phải đăng xuất hay mở màn nào khác.
- **FR-103** Người dùng đã đăng nhập thấy cùng dropdown ngôn ngữ ngay trên header màn Awards, không phải đăng xuất hay mở màn nào khác.
- **FR-104** Dropdown ngôn ngữ vẫn thấy và bấm được ở mọi vị trí cuộn trên Home và Awards, vì header của hai màn ghim ở trên cùng *(đổi so với bản đã ship: trước đây header Home cuộn cùng nội dung; khung header thuộc F003, khung màn Awards thuộc F004; Profile không đổi)*.

### Login — vùng dropdown ngôn ngữ (2xx)

- **FR-201** Dropdown hiển thị cờ, mã và mũi tên của ngôn ngữ đang dùng; mặc định là cờ Việt Nam và "VN"; EN dùng cờ United Kingdom và "EN", JA dùng cờ Japan và "JA" (cờ tạm dạng vector, cùng kích thước cờ VN, TODO thay khi designer giao tài sản).
- **FR-202** Bấm dropdown thì mở danh sách các ngôn ngữ được hỗ trợ dưới dạng popup menu neo ngay dưới dropdown, mỗi mục gồm cờ và mã.
- **FR-203** Chọn một ngôn ngữ thì danh sách đóng và cờ, mã trên dropdown đổi theo ngôn ngữ vừa chọn.
- **FR-204** Dropdown ở header Home và Profile tạm có cờ, mã, popup menu và cách chọn giống hệt dropdown ở Login (FR-201 đến FR-203).
- **FR-205** Dropdown ở header Awards có cờ, mã, popup menu và cách chọn giống hệt dropdown ở Login (FR-201 đến FR-203).

### Interaction (4xx)

- **FR-401** Sau khi chọn, toàn bộ chữ hiển thị (Login, Home, Awards, Profile tạm, hộp thoại và thông báo lỗi) đổi ngay sang ngôn ngữ mới, không cần mở lại app.
- **FR-403** Nhãn trợ năng (mô tả cho TalkBack) của các phần tử cũng đổi theo ngôn ngữ đang chọn.
- **FR-402** Ngôn ngữ đã chọn được lưu trên thiết bị và dùng lại ở những lần mở app sau; đổi ở màn nào cũng áp dụng cho mọi màn.
- **FR-404** Sau khi chọn, nội dung bản địa hoá lấy từ Supabase trên Home (sự kiện và giải thưởng) cũng đổi sang ngôn ngữ mới; trường nào thiếu bản dịch thì hiện bản VN — cách chọn trường do F003/F004 quy định.
- **FR-405** Ngày của sự kiện hiện theo định dạng của ngôn ngữ đang dùng, không kèm giờ (VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日; ngày tính theo UTC+7); F003 sở hữu việc định dạng, F002 chỉ cấp ngôn ngữ hiện tại.
- **FR-406** Sau khi chọn ngôn ngữ, mọi chữ động trên Awards (tên giải, mô tả, đơn vị số lượng, ghi chú giá trị) hiện theo ngôn ngữ mới; trường nào thiếu bản dịch thì hiện bản VN còn các trường khác vẫn theo ngôn ngữ mới — cách chọn trường do F004 quy định.
- **FR-407** Số tiền giải trên Awards hiện theo định dạng của ngôn ngữ đang dùng (VN "15.000.000 VNĐ", EN và JA "15,000,000 VND") và đổi ngay khi đổi ngôn ngữ; F004 sở hữu việc định dạng, F002 chỉ cấp ngôn ngữ hiện tại.
- **FR-408** Đổi ngôn ngữ trên Awards giữ nguyên giải đang chọn và vị trí cuộn, và không làm tải lại dữ liệu.

### Security (6xx)

- **FR-601** Chọn ngôn ngữ không yêu cầu đăng nhập.

## 5. Business Rules

- Mở app thì dùng ngôn ngữ đã lưu; chưa có hoặc không hợp lệ thì dùng VN (BR-001)
- Danh sách chỉ có VN, EN, JA nên không thể chọn giá trị ngoài danh sách (BR-002)
- Lựa chọn lưu ngay khi chọn, chỉ trên thiết bị, không gắn với tài khoản (BR-003)
- Đổi ngôn ngữ thì mọi chữ đổi theo, riêng logo ROOT FURTHER và các nhãn tiếng Anh thương hiệu (D005, gồm "Sun* Annual Awards 2025" trên Awards) giữ nguyên ở cả ba ngôn ngữ (BR-004)
- Chỉ có một lựa chọn ngôn ngữ cho cả app: đổi ở Login, Home, Awards hay Profile đều áp dụng cho mọi màn, không có tuỳ chọn riêng theo màn (BR-005)
- Giải đang chọn trên Awards nhận biết theo chính giải đó chứ không theo tên hiển thị, nên đổi ngôn ngữ không đổi giải đang chọn và không đưa màn về đầu trang (BR-006)
- Đổi ngôn ngữ không bao giờ làm tải lại dữ liệu ở Home hay Awards; nội dung đã tải đủ ba ngôn ngữ, chỉ hiển thị lại theo ngôn ngữ mới (BR-007)
- Dropdown hiện cờ và mã khớp ngôn ngữ đang dùng, ở mọi màn có dropdown; VN theo thiết kế, EN (United Kingdom) và JA (Japan) dùng cờ tạm theo D001 (DEC-001)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Login — vùng dropdown ngôn ngữ ở header (khung màn thuộc F001_SunnerAuthentication) | SCR001/REG001 | Cờ, mã ngôn ngữ ("VN" mặc định) và mũi tên cạnh logo; khi bấm thì thấy popup menu VN/EN/JA ngay dưới dropdown | Mở danh sách, chọn một ngôn ngữ, chạm ra ngoài để đóng |
| Home — vùng ô chọn ngôn ngữ ở header (khung màn thuộc F003_HomeEventOverview) | SCR002/REG001 | Cờ, mã ngôn ngữ và mũi tên trên header ghim ở trên cùng (luôn thấy khi cuộn), cạnh nút tìm kiếm và chuông; khi bấm thì thấy popup menu VN/EN/JA ngay dưới dropdown | Mở danh sách, chọn một ngôn ngữ, chạm ra ngoài để đóng; thấy cả Home đổi chữ |
| Profile tạm — vùng ô chọn ngôn ngữ ở header dùng chung với Home (khung màn thuộc F001_SunnerAuthentication) | SCR003/REG001 (header dùng chung với Home) | Cùng dropdown như Home trên header của màn Profile | Như trên; thấy email, nút Đăng xuất và hộp thoại xác nhận đổi chữ theo |
| Awards — vùng ô chọn ngôn ngữ ở header (khung màn thuộc F004_AwardCatalog; mã vùng SCR004/REG001) | SCR004/REG001 | Cờ, mã ngôn ngữ và mũi tên trên header, cạnh nút tìm kiếm và chuông (header ghim ở trên cùng, luôn thấy khi cuộn); khi bấm thì thấy popup menu VN/EN/JA ngay dưới dropdown | Mở danh sách, chọn một ngôn ngữ, chạm ra ngoài để đóng; thấy tên, mô tả, đơn vị, số tiền của giải đang xem đổi theo mà giải và vị trí cuộn vẫn giữ nguyên |

### User Journey

1. Người dùng mở app, thấy màn Login với dropdown "VN" kèm cờ Việt Nam ở header.
2. Người dùng bấm dropdown — popup menu VN, EN, JA hiện ra ngay dưới dropdown.
3. Người dùng chọn EN — danh sách đóng, dropdown hiện "EN" và mọi chữ trên màn Login chuyển sang tiếng Anh (trừ logo ROOT FURTHER).
4. Người dùng đăng nhập và vào Home — chữ ở đó, kể cả địa điểm sự kiện và danh sách giải thưởng, cũng là tiếng Anh.
5. Người dùng bấm dropdown trên header Home và chọn JA — cả Home đổi sang tiếng Nhật ngay, không tải lại màn.
6. Người dùng mở tab Awards, chọn một giải, cuộn xuống đọc phần giá trị, rồi chọn EN ở dropdown header Awards (header ghim nên không phải cuộn lên đầu) — tên, mô tả, đơn vị và số tiền ("15,000,000 VND") đổi sang tiếng Anh, vẫn đúng giải đó và đúng chỗ đang cuộn, không có vòng quay tải.
7. Người dùng mở tab Profile — màn Profile tạm hiện bằng tiếng Anh; đăng xuất thì Login cũng hiện bằng tiếng Anh.
8. Lần sau mở app, màn đầu tiên (Login hoặc Home nếu còn phiên) vẫn hiện bằng tiếng Anh.

## 7. User Stories

### US001_SelectDisplayLanguage — Chọn ngôn ngữ hiển thị

**Actor:** Người dùng app
**Goal:** Chọn VN, EN hoặc JA ngay trên màn Login để đọc app bằng ngôn ngữ mình quen.
**Business value:** Người dùng hiểu màn Login và các thông báo lỗi, không bị cản trước khi đăng nhập.

**Acceptance Criteria:**
- [ ] Dropdown ở header Login hiện cờ, mã và mũi tên; mặc định là "VN" với cờ Việt Nam; EN dùng cờ United Kingdom, JA dùng cờ Japan (cờ tạm).
- [ ] Bấm dropdown thì thấy popup menu neo ngay dưới dropdown với đúng ba ngôn ngữ VN, EN, JA.
- [ ] Chọn xong, cờ và mã đổi, mọi chữ (trừ logo ROOT FURTHER) hiện bằng ngôn ngữ mới, kể cả thông báo lỗi; nhãn trợ năng cũng đổi theo.
- [ ] Không cần đăng nhập để chọn.

### US002_PersistLanguageChoice — Giữ ngôn ngữ đã chọn

**Actor:** Người dùng app
**Goal:** Lần sau mở app vẫn thấy ngôn ngữ mình đã chọn.
**Business value:** Người dùng khỏi phải chọn lại mỗi lần mở app.

**Acceptance Criteria:**
- [ ] Đóng hẳn app rồi mở lại thì ngôn ngữ vẫn là ngôn ngữ đã chọn, dù màn đầu là Login hay Home.
- [ ] Lần đầu mở app (chưa chọn gì) thì ngôn ngữ là VN.
- [ ] Ngôn ngữ chọn ở Home, Awards hay Profile tạm cũng là ngôn ngữ dùng lại ở lần mở sau và ở Login sau khi đăng xuất.

### US003_SelectLanguageFromSignedInHeader — Đổi ngôn ngữ ngay trên Home

**Actor:** Sunner đã đăng nhập
**Goal:** Đổi ngôn ngữ ngay trên header của Home hoặc Profile tạm mà không phải đăng xuất.
**Business value:** Sunner đọc được nội dung sự kiện và giải thưởng bằng ngôn ngữ mình quen mà không phải quay lại Login.

**Acceptance Criteria:**
- [ ] Header Home và Profile tạm có dropdown hiện cờ, mã và mũi tên của ngôn ngữ đang dùng; bấm thì mở popup menu VN, EN, JA giống Login. Trên Home header ghim nên dropdown vẫn thấy và bấm được khi đang cuộn.
- [ ] Chọn xong, cờ và mã đổi; chữ tĩnh, snackbar mới hiện, thông báo lỗi tải (cùng nút "Đóng", "Thử lại" và gợi ý "Kéo xuống để tải lại"), "Chưa có giải thưởng", ngày sự kiện và nội dung sự kiện, giải thưởng từ Supabase hiện bằng ngôn ngữ mới.
- [ ] Trường nội dung nào thiếu bản dịch ở ngôn ngữ vừa chọn thì hiện bản VN, các trường khác vẫn theo ngôn ngữ mới.
- [ ] Màn đang xem giữ nguyên trạng thái (đang tải, đang lỗi, đang cuộn) và không phải mở lại app; đổi ngôn ngữ không làm tải lại dữ liệu.

### US004_SelectLanguageFromAwardsHeader — Đổi ngôn ngữ ngay trên màn Awards

**Actor:** Sunner đã đăng nhập
**Goal:** Đổi ngôn ngữ ngay trên header màn Awards để đọc chi tiết giải bằng ngôn ngữ mình quen, mà vẫn ở đúng giải và đúng chỗ đang xem.
**Business value:** Sunner hiểu điều kiện, số lượng và giá trị giải bằng ngôn ngữ quen thuộc mà không phải rời màn hay chọn lại giải.

**Acceptance Criteria:**
- [ ] Header Awards có dropdown hiện cờ, mã và mũi tên của ngôn ngữ đang dùng; bấm thì mở popup menu VN, EN, JA giống Login. Header ghim nên dropdown vẫn thấy và bấm được ở mọi vị trí cuộn.
- [ ] Chọn xong, cờ và mã đổi; tên giải, mô tả, đơn vị số lượng, ghi chú giá trị và mọi chuỗi UI mới của Awards hiện bằng ngôn ngữ mới (trừ nhãn thương hiệu như "Awards", "Sun* Annual Awards 2025").
- [ ] Số tiền giải hiện "15.000.000 VNĐ" ở VN và "15,000,000 VND" ở EN, JA; giải có nhiều dòng giá trị thì đổi cùng lúc.
- [ ] Trường nội dung nào thiếu bản dịch ở ngôn ngữ vừa chọn thì hiện bản VN, các trường khác vẫn theo ngôn ngữ mới.
- [ ] Giải đang chọn và vị trí cuộn giữ nguyên; đổi ngôn ngữ không làm tải lại dữ liệu.

## 8. Scenarios

### US001_SelectDisplayLanguage — Happy Path

**Given** màn Login đang hiện bằng VN, **When** người dùng mở dropdown và chọn EN, **Then** danh sách đóng, dropdown hiện "EN" và chữ mô tả, bản quyền chuyển sang tiếng Anh.

### US001_SelectDisplayLanguage — Error: đang hiện thông báo lỗi đăng nhập

**Given** màn Login đang hiện thông báo lỗi bằng VN, **When** người dùng chọn JA, **Then** thông báo lỗi cùng lúc hiện bằng tiếng Nhật và trạng thái đăng nhập không bị huỷ.

### US002_PersistLanguageChoice — Happy Path

**Given** người dùng đã chọn EN rồi đóng hẳn app, **When** mở lại app, **Then** màn đầu tiên hiện bằng tiếng Anh.

### US002_PersistLanguageChoice — Error: giá trị đã lưu không dùng được

**Given** giá trị ngôn ngữ đã lưu bị hỏng hoặc không nằm trong danh sách, **When** người dùng mở app, **Then** app hiện bằng VN và không báo lỗi gì.

### US003_SelectLanguageFromSignedInHeader — Happy Path

**Given** Home đang hiện bằng VN và đã tải xong sự kiện, giải thưởng, **When** Sunner mở dropdown trên header Home và chọn EN, **Then** danh sách đóng, dropdown hiện "EN" và mọi chữ trên Home, gồm địa điểm, tên và mô tả giải, chuyển sang tiếng Anh.

### US003_SelectLanguageFromSignedInHeader — Error: một trường nội dung thiếu bản dịch

**Given** Home đang hiện bằng VN và mô tả của một giải chưa có bản JA, **When** Sunner chọn JA, **Then** mô tả giải đó vẫn hiện bằng tiếng Việt còn các chữ khác hiện bằng tiếng Nhật, và không có thông báo lỗi nào.

### US003_SelectLanguageFromSignedInHeader — Error: khối giải thưởng đã tải lỗi

**Given** khối giải thưởng tải lỗi, Sunner đã đóng popup lỗi và khối đang trống với gợi ý "Kéo xuống để tải lại" bằng VN, **When** Sunner chọn EN, **Then** gợi ý hiện bằng tiếng Anh, khối vẫn trống, và kéo xuống vẫn tải lại được.

### US004_SelectLanguageFromAwardsHeader — Happy Path

**Given** Awards đang hiện giải MVP bằng VN với giá trị "15.000.000 VNĐ" và Sunner đã cuộn tới phần giá trị rồi cuộn lên đầu trang, **When** Sunner mở dropdown trên header Awards và chọn EN, **Then** danh sách đóng, dropdown hiện "EN", tên, mô tả, đơn vị và ghi chú giá trị chuyển sang tiếng Anh, giá trị hiện "15,000,000 VND", và vẫn là giải MVP, không có vòng quay tải.

### US004_SelectLanguageFromAwardsHeader — Error: một trường nội dung thiếu bản dịch

**Given** Awards đang hiện giải Signature 2025 - Creator bằng VN và ghi chú của một dòng giá trị chưa có bản JA, **When** Sunner chọn JA, **Then** ghi chú đó vẫn hiện bằng tiếng Việt, hai dòng tiền hiện "5,000,000 VND" và "8,000,000 VND", các chữ khác hiện bằng tiếng Nhật, và không có thông báo lỗi nào.

### US004_SelectLanguageFromAwardsHeader — Error: danh sách giải đã tải lỗi

**Given** Awards tải lỗi, Sunner đã đóng popup lỗi và màn đang trống với gợi ý "Kéo xuống để tải lại" bằng VN, **When** Sunner chọn EN, **Then** gợi ý hiện bằng tiếng Anh, màn vẫn trống và không tự tải lại; kéo xuống vẫn tải lại được.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Chạm ra ngoài popup menu đang mở | Popup menu đóng, ngôn ngữ giữ nguyên | "None — silent handling" |
| Chọn lại đúng ngôn ngữ đang dùng | Danh sách đóng, không đổi gì | "None — silent handling" |
| Chọn giá trị ngoài danh sách (thiết kế ghi "Invalid language selection") | Không thể xảy ra vì danh sách cố định ba mục; không cần làm thông báo này | "None — trạng thái không đạt được" |
| Lưu lựa chọn thất bại | Phiên hiện tại vẫn dùng ngôn ngữ mới; lần mở sau có thể về ngôn ngữ cũ hoặc VN `[INFERRED]` | "None — silent handling" |
| Giá trị đã lưu bị hỏng khi mở app | Dùng VN | "None — silent handling" |
| Đổi ngôn ngữ khi đang đăng nhập hoặc đang hiện lỗi | Trạng thái đăng nhập giữ nguyên, thông báo lỗi hiện lại bằng ngôn ngữ mới | Thông báo lỗi hiện bằng ngôn ngữ vừa chọn |
| Đổi ngôn ngữ khi sự kiện, giải thưởng của Home hoặc danh sách giải của Awards đang tải | Vòng quay tải giữ nguyên; khi dữ liệu về thì hiện theo ngôn ngữ mới; đổi ngôn ngữ không kích hoạt tải lại (Home tải khi vào màn đã đăng nhập, Awards tải ở lần mở tab đầu tiên; sau đó chỉ kéo để làm mới hoặc bấm Thử lại) | "None — silent handling" |
| Đổi ngôn ngữ khi khối đã tải lỗi và popup lỗi đã đóng (Home hoặc Awards) | Khối giữ trạng thái trống; gợi ý "Kéo xuống để tải lại" hiện lại bằng ngôn ngữ mới; popup lỗi đang mở thì chặn dropdown nên không đổi được lúc đó | Gợi ý hiện bằng ngôn ngữ vừa chọn |
| Nội dung từ Supabase thiếu bản dịch ở ngôn ngữ vừa chọn (gồm đơn vị số lượng và ghi chú giá trị trên Awards) | Trường thiếu hiện bản VN, các trường khác theo ngôn ngữ mới (quy tắc thuộc F003/F004) | "None — silent handling" |
| Đổi ngôn ngữ khi snackbar "Sắp ra mắt" đang hiện | Snackbar giữ chữ cũ cho tới khi tắt; lần hiện sau dùng ngôn ngữ mới (đã chốt) | "None — silent handling" |
| Mở popup rồi chuyển giữa Home, Awards và Profile tạm | Popup đóng, ngôn ngữ giữ nguyên `[INFERRED]` | "None — silent handling" |
| Đổi ngôn ngữ trên Awards khi đang xem một giải ở giữa trang | Giải đang chọn và vị trí cuộn giữ nguyên; chữ và tiền vẽ lại; không cuộn về đầu trang | "None — silent handling" |
| Đổi ngôn ngữ ở Home hoặc Profile khi tab Awards chưa mở lần nào trong phiên | Không tải Awards; lần mở tab đầu tiên tải và hiện theo ngôn ngữ đang dùng | "None — silent handling" |
| Đang cuộn xuống giữa trang Awards hoặc Home | Header ghim ở trên cùng nên dropdown vẫn thấy và bấm được ở mọi vị trí cuộn; đổi ngôn ngữ không làm đổi vị trí cuộn | "None — silent handling" |

## 10. Edge Behaviours to Verify

- **FR-001** → Lần đầu mở app thấy VN; dropdown chỉ cho chọn VN, EN, JA.
- **FR-002** → Với từng ngôn ngữ, không còn chữ nào thiếu bản dịch hay hiện nguyên khoá.
- **FR-003** → Snackbar "Sắp ra mắt", popup lỗi tải với "Đóng" và "Thử lại", gợi ý "Kéo xuống để tải lại", "Chưa có giải thưởng", chữ tĩnh Home và chữ Profile hiện đúng ở cả VN, EN, JA.
- **FR-004** → Mọi chuỗi UI mới của Awards (tiêu đề, nhãn ô chọn giải, "Số lượng giải thưởng", "Giá trị giải thưởng") hiện đúng ở cả VN, EN, JA, không hiện nguyên khoá.
- **FR-102** → Header Home và Profile tạm đều có dropdown ngôn ngữ, không phải đi đâu thêm.
- **FR-103** → Header Awards có dropdown ngôn ngữ, không phải đi đâu thêm.
- **FR-104** → Cuộn xuống giữa trang Home hoặc Awards: dropdown ngôn ngữ vẫn thấy và bấm được, chọn xong vị trí cuộn không đổi.
- **FR-201** → Mặc định dropdown hiện cờ Việt Nam và "VN".
- **FR-202** → Bấm dropdown thì popup menu hiện ngay dưới dropdown.
- **FR-203** → Chọn EN/JA thì cờ (United Kingdom / Japan) và mã trên dropdown đổi đúng.
- **FR-204** → Dropdown ở Home và Profile tạm trông và chọn giống hệt dropdown ở Login.
- **FR-205** → Dropdown ở Awards trông và chọn giống hệt dropdown ở Login.
- **FR-401** → Sau khi chọn, Login, Home, Awards, Profile tạm, hộp thoại và thông báo lỗi đều hiện bằng ngôn ngữ mới; logo ROOT FURTHER và các nhãn tiếng Anh thương hiệu (Coming soon, DAYS/HOURS/MINUTES, ABOUT AWARD, ABOUT KUDOS, tên tab, "Sun* Annual Awards 2025") không đổi.
- **FR-403** → Đổi ngôn ngữ thì nhãn trợ năng (TalkBack) đổi theo.
- **FR-402** → Đóng hẳn rồi mở lại app, ngôn ngữ vẫn giữ; đổi ở Home hoặc Awards thì Login sau đăng xuất cũng theo ngôn ngữ đó.
- **FR-404** → Đổi ngôn ngữ trên Home thì địa điểm, ghi chú tường thuật, tên và mô tả giải đổi theo; trường thiếu bản dịch hiện bản VN.
- **FR-405** → Ngày sự kiện hiện đúng định dạng: VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日; đổi ngôn ngữ thì ngày đổi theo ngay.
- **FR-406** → Đổi ngôn ngữ trên Awards thì tên, mô tả, đơn vị số lượng, ghi chú giá trị đổi theo; trường thiếu bản dịch hiện bản VN, các trường khác vẫn theo ngôn ngữ mới.
- **FR-407** → Đổi ngôn ngữ trên Awards thì tiền đổi giữa "15.000.000 VNĐ" (VN) và "15,000,000 VND" (EN, JA); giải có hai dòng giá trị đổi cùng lúc.
- **FR-408** → Đổi ngôn ngữ trên Awards thì giải đang chọn và vị trí cuộn không đổi, và không có lần tải dữ liệu nào.
- **FR-601** → Chọn ngôn ngữ được khi chưa đăng nhập.

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Bản dịch JA do agent soạn (chuỗi trong app và nội dung Supabase), chưa có người bản ngữ duyệt | Người dùng Nhật có thể thấy câu chữ chưa tự nhiên (xem D002) | [UNVERIFIED] |
| RISK-02 | risk | Chữ EN/JA dài hơn hoặc ngắn hơn VN có thể làm tràn hay lệch bố cục thiết kế (Login, thẻ giải thưởng cắt 3 dòng, ô đếm ngược, header Home, tiêu đề và ô chọn giải trên Awards, dòng đơn vị và ghi chú giá trị) | Màn lệch so với thiết kế khi đổi ngôn ngữ | [UNVERIFIED] |
| RISK-03 | risk | Cờ EN/JA là cờ vector tiêu chuẩn dùng tạm, chưa phải tài sản của designer | Cờ có thể lệch phong cách thiết kế cho tới khi thay bằng tài sản chính thức (xem D001) | [INFERRED] |
| RISK-04 | risk | Nội dung EN/JA của sự kiện và giải thưởng (kể cả đơn vị số lượng, ghi chú giá trị của Awards) lưu ở dữ liệu mẫu do agent soạn, chưa có người bản ngữ duyệt; các dòng mẫu EN/JA mang chú thích SQL "pending native review" để không bị bỏ sót | Dữ liệu mẫu có thể lên môi trường dùng thật mà chưa được duyệt | [UNVERIFIED] |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F001_SunnerAuthentication | feature | Giữ khung màn Login, màn Profile tạm, tab Awards và Back trong vỏ đã đăng nhập, việc giữ giải đang chọn và vị trí cuộn theo phiên, hộp thoại đăng xuất/phiên hết hạn và các chuỗi cần dịch | SCR001, FR-102, FR-103, FR-401, FR-408 |
| F003_HomeEventOverview | feature | Giữ khung màn Home và header dùng chung nơi đặt vùng ô chọn ngôn ngữ; chọn trường event theo ngôn ngữ, lùi về VN | FR-102, FR-404 |
| F004_AwardCatalog | feature | Giữ khung màn Awards (nơi đặt vùng ô chọn ngôn ngữ); chọn trường tên, mô tả, đơn vị, ghi chú giá trị theo ngôn ngữ và lùi về VN; định dạng tiền và số lượng | FR-103, FR-404, FR-406, FR-407 |
| Thiết kế MoMorph [iOS] Login | data | Nguồn của cờ VN, nhãn mã và bố cục dropdown; cờ EN/JA dùng tạm cho tới khi designer giao tài sản | FR-201, D001 |
| Thiết kế MoMorph [iOS] Home | data | Nguồn của vị trí dropdown trên header Home (mục Header, ô Language Switcher) | FR-102, D004 |
| Thiết kế MoMorph [iOS] Award_MVP | data | Nguồn của header màn Awards (cùng kiểu header Home, có ô chọn ngôn ngữ) và các chữ cần dịch | FR-103, FR-004 |

## 13. Configuration

```text
DEFAULT_LANGUAGE = VN               # ngôn ngữ khi chưa có lựa chọn đã lưu
SUPPORTED_LANGUAGES = VN, EN, JA    # danh sách cố định hiển thị trong dropdown
```
