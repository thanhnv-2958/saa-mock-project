---
status: draft
authored_by: takumi
created: 2026-12-09
lang: vi
---

# Functional Spec — F002_DisplayLanguage

**Priority**: P1
**Type**: ui
**Generated**: 2026-12-09

**See also:** [`technical-spec.md`](./technical-spec.md) — action, nguồn tham chiếu, thành phần và cách lưu cho nhóm Dev/QA/SA.

## 1. Overview

**Problem:** Người dùng cần đọc được app bằng ngôn ngữ họ quen — từ màn Login trước khi đăng nhập, và cả sau khi đã vào Home, Awards và Kudos, nơi có nhiều chữ hơn (tên, mô tả, đơn vị, giá trị giải, nhãn bộ lọc, chỉ số, tên quà), một phần lấy từ máy chủ.
**Solution:** Một dropdown trên header cho chọn Tiếng Việt, Tiếng Anh hoặc Tiếng Nhật, có ở màn Login và ở header đã đăng nhập của Home, Awards, Kudos và Profile tạm; chọn xong thì toàn bộ chữ giao diện trong app (kể cả nội dung giải thưởng, sự kiện, tên quà lấy từ Supabase, và cách hiển thị số tiền, thời gian, số đếm) đổi theo và lựa chọn được giữ lại cho lần mở sau. Nội dung do người dùng viết (lời nhắn Kudos, tên, hashtag) giữ nguyên văn.
**Scope:** Chọn ngôn ngữ hiển thị VN/EN/JA từ Login, Home, Awards, Kudos và Profile tạm; hiển thị đúng cờ và mã ngôn ngữ; đổi toàn bộ chữ giao diện của app (Login, Home, Awards, Kudos, Profile tạm, hộp thoại, thông báo, toast, nội dung bản địa hoá từ Supabase) mà không tải lại dữ liệu; trên Awards giữ nguyên giải đang chọn và vị trí cuộn, trên Kudos giữ nguyên bộ lọc, trang carousel và vị trí cuộn khi đổi ngôn ngữ; giữ lựa chọn giữa các lần mở app; mọi chuỗi mới của Home, Awards, Kudos và Profile có đủ VN/EN/JA, riêng Kudos có số đếm theo dạng số ít/số nhiều của từng ngôn ngữ.
**Non-Scope:** Đăng nhập, phiên, hộp thoại đăng xuất, màn Profile tạm, tab Awards và Kudos trên thanh tab, nút Back, chỗ hiện toast chung và việc giữ trạng thái theo phiên thuộc F001_SunnerAuthentication; khung màn Home, bộ đếm ngược, thông tin sự kiện, định dạng ngày theo ngôn ngữ, popup lỗi tải của Home, nút ABOUT AWARD, ABOUT KUDOS và nút nổi "S" thuộc F003_HomeEventOverview; khung màn Awards, danh sách giải, ô chọn giải, số lượng, giá trị, bộ định dạng tiền và số lượng, trạng thái tải/lỗi/rỗng của Awards thuộc F004_AwardCatalog; khung màn Kudos, bộ lọc Hashtag và Phòng ban, carousel Highlight, Spotlight, chỉ số cá nhân, danh sách quà, định dạng thời gian và số của Kudos, sao chép link, trạng thái tải/lỗi/rỗng của Kudos thuộc F005_KudosBoard; nút tim và luật tim thuộc F006_KudosHeart; quy tắc chọn trường theo ngôn ngữ cho nội dung Supabase (kể cả lùi về VN) thuộc F003/F004/F005, F002 không lặp lại; không dịch nội dung do người dùng tạo (lời nhắn Kudos, tên Sunner, hashtag, phòng ban); không có thông báo "Invalid language selection" vì danh sách cố định; không tự theo ngôn ngữ của thiết bị; không dịch logo ROOT FURTHER và các nhãn tiếng Anh giữ nguyên ở cả ba ngôn ngữ (xem D005, D008).

**Thay đổi so với bản đã ship (plan Kudos):** màn Kudos mới có thêm vùng ô chọn ngôn ngữ ở header do F002 sở hữu (dùng đúng dropdown và popup của Login/Home/Awards, header ghim nên luôn thấy khi cuộn); đổi ngôn ngữ thì mọi chữ giao diện của Kudos (tiêu đề, nhãn bộ lọc, chỉ số, toast, chữ rỗng, gợi ý kéo để tải lại) và tên quà từ máy chủ đổi ngay, bộ lọc, trang carousel và vị trí cuộn giữ nguyên, không tải lại dữ liệu; lời nhắn, tên và hashtag giữ nguyên văn; chuỗi Kudos mới cần đủ VN/EN/JA, lần đầu có số đếm theo số ít/số nhiều. Mặc định VN, cách lưu và hành vi trên Login, Home, Awards, Profile tạm không đổi.

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Người dùng app | Sunner mở app, có thể chưa đăng nhập | Đọc app bằng ngôn ngữ mình quen và không phải chọn lại mỗi lần mở |
| Sunner đã đăng nhập | Sunner đang ở Home, Awards, Kudos hoặc Profile tạm | Đổi ngôn ngữ ngay tại header mà không phải đăng xuất và không mất chỗ đang xem |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Chọn ngôn ngữ hiển thị | Mở dropdown trên header Login, Home, Awards, Kudos hoặc Profile tạm, chọn VN/EN/JA và thấy cờ, mã và toàn bộ chữ giao diện (kể cả nội dung và số tiền từ Supabase) đổi ngay | US001, US003, US004, US005 | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-101, FR-102, FR-103, FR-104, FR-105, FR-201, FR-202, FR-203, FR-204, FR-205, FR-206, FR-401, FR-403, FR-404, FR-405, FR-406, FR-407, FR-408, FR-409, FR-410, FR-411, FR-601 | BR-002, BR-004, BR-005, BR-006, BR-007, BR-008, DEC-001 | SCR001/REG001, SCR002/REG001, SCR003/REG001, SCR004/REG001, SCR005/REG001 |
| CAP-02 | Giữ ngôn ngữ giữa các lần mở app | Mở lại app vẫn thấy ngôn ngữ đã chọn (ở Login hoặc Home); lần đầu thì là VN | US002 | FR-402 | BR-001, BR-003 | — |

**Single-capability rationale:** CAP-01 giữ cả năm user story vì chúng cùng một kết quả nghiệp vụ là Sunner đổi ngôn ngữ ngay tại header của màn đang xem và thấy chữ đổi theo; chỉ khác màn đặt dropdown (US001 Login, US003 Home và Profile tạm, US004 Awards, US005 Kudos).

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Cờ và nhãn của EN và JA trông thế nào (thiết kế chỉ có cờ VN) | **Đã chốt** (clarifications.md, Session 2026-12-01): cờ tạm chuẩn dạng vector — United Kingdom cho EN, Japan cho JA, cùng kích thước cờ VN; kèm nhãn mã "EN"/"JA". TODO: thay bằng tài sản chính thức khi designer giao. | Thiết kế chưa có cờ EN/JA; cờ tạm giữ bố cục đồng nhất cho tới khi có tài sản chính thức | no |
| D002 | Bản dịch EN/JA do agent soạn có được dùng khi phát hành không | **Đã chốt** cho Login, nay áp dụng cả cho chuỗi mới (snackbar "Sắp ra mắt", thông báo lỗi tải cùng nút "Đóng" và "Thử lại", gợi ý "Kéo xuống để tải lại", "Chưa có giải thưởng", chữ tĩnh Home, chữ Profile, chuỗi UI mới của Awards và của Kudos) và nội dung Supabase (kể cả đơn vị số lượng, ghi chú giá trị của giải, tên quà của Kudos): dùng bản nháp, EN và JA đều đánh dấu cần người bản ngữ duyệt (`<!-- EN draft: pending native review -->`, `<!-- JA draft: pending native review -->`) theo quy ước hiện có | Đã chốt trong clarifications (Session 2026-12-02, xác nhận lại Session 2026-12-03; phạm vi Kudos theo feature-list.md, plan 261209); chưa phải bản cuối | no |
| D003 | Danh sách mở ra trông thế nào (thiết kế chưa vẽ trạng thái mở) | **Đã chốt** (clarifications.md, Session 2026-12-01): popup menu neo ngay dưới dropdown, mỗi mục gồm cờ và mã | Gần nhất với dropdown trong thiết kế | no |
| D004 | Ô chọn ngôn ngữ ở Home và Profile tạm mở bằng popup menu như Login hay bằng modal (đặc tả MoMorph Home ghi "mở modal chọn ngôn ngữ") | **Đã chốt** (clarifications.md, Session 2026-12-02): dùng đúng popup menu của Login; Awards và Kudos dùng lại đúng như vậy | Một cách chọn duy nhất cho mọi màn, khỏi dựng thêm thành phần | no |
| D005 | Chữ nào giữ nguyên, không dịch | **Đã chốt** (clarifications.md, Session 2026-12-02 và 2026-12-03): giữ tiếng Anh ở cả ba ngôn ngữ cho logo ROOT FURTHER và các nhãn "Coming soon", "DAYS", "HOURS", "MINUTES", "ABOUT AWARD", "ABOUT KUDOS", tên tab "SAA 2025", "Awards", "Kudos", "Profile", và tiêu đề "Sun* Annual Awards 2025" trên Awards (nhãn thương hiệu, như "LOGIN With Google" trên Login); mọi chữ khác được dịch. Phần nhãn riêng của Kudos xem D008 | Theo FR-002/FR-003/FR-004/FR-005 và BR-004; F003 giữ danh sách chữ tĩnh của Home, F004 giữ danh sách chữ của Awards, F005 giữ danh sách chữ của Kudos | no |
| D006 | Chú thích đánh dấu bản nháp EN/JA của Awards theo dạng nào | **Đã chốt** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3)): giữ quy ước hiện có — `<!-- JA draft: pending native review -->` trong strings.xml và chú thích SQL "pending native review"; Kudos dùng cùng quy ước | Một dạng duy nhất để việc tìm bản nháp chờ duyệt không bỏ sót | no |
| D007 | Ô chọn ngôn ngữ có còn dùng được khi đang cuộn trên Home và Awards không | **Đã chốt** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3), quyết định của người dùng): có — header của Home và Awards ghim ở trên cùng nên dropdown luôn thấy và bấm được (FR-104); Profile không đổi. Kudos cũng dùng khung màn có header ghim (feature-list.md, plan 261209) nên áp dụng như nhau | Giữ nguyên khả năng đổi ngôn ngữ ngay tại header mà không phải cuộn lên đầu trang | no |
| D008 | Nhãn nào riêng của Kudos giữ tiếng Anh ở cả ba ngôn ngữ ("HIGHLIGHT KUDOS", "SPOTLIGHT BOARD", "ALL KUDOS", "View all Kudos", "Hashtag") | **Đã chốt** (clarifications.md của plan kudos-screen, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3), quyết định của người dùng): đúng năm chữ này giữ tiếng Anh ở cả ba ngôn ngữ (như nhãn thương hiệu D005); mọi chữ còn lại của Kudos (toast sao chép, toast lỗi tim, nhãn chỉ số, tiêu đề danh sách quà, chữ rỗng, nhãn "Phòng ban") dịch VN/EN/JA | Thiết kế bản VN viết các nhãn này bằng tiếng Anh; F005 chốt đúng danh sách khoá dịch | no |
| D009 | Nguồn chữ VN cho các chuỗi Kudos mà dữ liệu thiết kế iOS đã lưu không có (nhãn các dòng chỉ số cá nhân, "10 SUNNER NHẬN QUÀ MỚI NHẤT", "Số tim bạn nhận được", "Mở quà", toast sao chép "Link copied — ready to share!", toast lỗi tim, "Chưa có dữ liệu") | **Đã chốt** (clarifications.md, cùng phiên): lấy nguyên văn từ đặc tả web "Sun* Kudos - Live board" (MaZUn5xHXZ); chữ nào web spec cũng thiếu thì agent soạn VN và đánh dấu chờ duyệt; toast sao chép có bản dịch riêng cho cả ba ngôn ngữ | Yêu cầu là VN lấy nguyên văn từ Figma; bản lưu của iOS thiếu các chuỗi này | partial — chỉ các khoá chuỗi này |
| D010 | Thời gian đăng thẻ ("10:00 - 10/30/2025" trong thiết kế), dòng "08:30PM …" của Spotlight và số có dấu phân cách hàng nghìn trên Kudos hiển thị thế nào theo từng ngôn ngữ | **Đã chốt** (clarifications.md, cùng phiên, mục "Remaining defaults" (4)): thời gian thẻ "HH:mm - MM/DD/YYYY" theo giờ địa phương của máy, không đổi theo ngôn ngữ; dòng "08:30PM …" của Spotlight theo giờ địa phương của máy (F005 D015); số theo quy tắc Awards — VN dấu chấm, EN/JA dấu phẩy phân cách hàng nghìn | F002 chỉ cấp ngôn ngữ hiện tại (FR-411); F005 triển khai định dạng | no |
| D011 | Chuỗi đã có sẵn (snackbar "Sắp ra mắt", "Kéo xuống để tải lại", popup lỗi tải cùng "Đóng", "Thử lại") dùng lại khoá cũ hay chép sang bộ chuỗi Kudos | **Đã chốt** (orchestrator, clarifications.md): dùng lại khoá `home_*` cũ (không có hai nguồn cho một chữ) | Tránh trùng lặp; đổi bản dịch ở một chỗ là mọi màn đổi theo | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** App hỗ trợ ba ngôn ngữ hiển thị là VN, EN và JA; ngôn ngữ mặc định là VN.
- **FR-002** Mọi chữ hiển thị trong app đều có đủ bản VN, EN và JA, trừ các nhãn thương hiệu tiếng Anh giữ nguyên ở cả ba ngôn ngữ (BR-004) và nội dung do người dùng tạo (BR-008).
- **FR-003** Chuỗi mới của Home và Profile tạm (snackbar "Sắp ra mắt", thông báo lỗi tải cùng nút "Đóng" và "Thử lại", gợi ý "Kéo xuống để tải lại", "Chưa có giải thưởng", chữ tĩnh của Home, chữ của Profile) đều có đủ VN, EN và JA; EN/JA do agent soạn, JA chờ người bản ngữ duyệt.
- **FR-004** Chuỗi UI mới của màn Awards (tiêu đề, nhãn ô chọn giải, nhãn "Số lượng giải thưởng" và "Giá trị giải thưởng", thông báo, gợi ý) đều có đủ VN, EN và JA; EN/JA do agent soạn, chờ người bản ngữ duyệt; nhãn thương hiệu tiếng Anh giữ nguyên (BR-004).
- **FR-005** Chuỗi UI mới của màn Kudos (tiêu đề, nhãn bộ lọc Hashtag và Phòng ban, các dòng chỉ số cá nhân và quà, nhãn trên thẻ như "Copy Link" và "Xem chi tiết", toast "Link copied — ready to share!" và toast lỗi tim, "Hiện tại chưa có Kudos nào.", "Chưa có dữ liệu", nhãn trợ năng) đều có đủ VN, EN và JA; VN lấy nguyên văn từ Figma (iOS; chỗ thiếu thì web spec MaZUn5xHXZ; nếu vẫn thiếu thì bản agent soạn, đánh dấu chờ duyệt — D009), EN/JA do agent soạn và chờ người bản ngữ duyệt; nhãn thương hiệu tiếng Anh giữ nguyên, riêng Kudos gồm "HIGHLIGHT KUDOS", "SPOTLIGHT BOARD", "ALL KUDOS", "View all Kudos" và "Hashtag" (BR-004, D008).
- **FR-006** Chữ có số đếm trên Kudos (số Kudos, số tim, số sao, số hộp quà) hiện đúng dạng số ít/số nhiều của ngôn ngữ đang dùng (EN phân biệt 1 và nhiều, VN và JA dùng một dạng).

### Navigation (1xx)

- **FR-101** Người dùng thấy dropdown ngôn ngữ ngay trên header màn Login, không phải đi đâu thêm.
- **FR-102** Người dùng đã đăng nhập thấy cùng dropdown ngôn ngữ ngay trên header của Home và Profile tạm, không phải đăng xuất hay mở màn nào khác.
- **FR-103** Người dùng đã đăng nhập thấy cùng dropdown ngôn ngữ ngay trên header màn Awards, không phải đăng xuất hay mở màn nào khác.
- **FR-104** Dropdown ngôn ngữ vẫn thấy và bấm được ở mọi vị trí cuộn trên Home, Awards và Kudos, vì header của các màn này ghim ở trên cùng *(đổi so với bản đã ship: header Home trước đây cuộn cùng nội dung, nay ghim; Kudos mới áp dụng như Awards; khung header thuộc F003/F004/F005, vỏ thuộc F001; Profile không đổi)*.
- **FR-105** Người dùng đã đăng nhập thấy cùng dropdown ngôn ngữ ngay trên header màn Kudos, không phải đăng xuất hay mở màn nào khác.

### Login — vùng dropdown ngôn ngữ (2xx)

- **FR-201** Dropdown hiển thị cờ, mã và mũi tên của ngôn ngữ đang dùng; mặc định là cờ Việt Nam và "VN"; EN dùng cờ United Kingdom và "EN", JA dùng cờ Japan và "JA" (cờ tạm dạng vector, cùng kích thước cờ VN, TODO thay khi designer giao tài sản).
- **FR-202** Bấm dropdown thì mở danh sách các ngôn ngữ được hỗ trợ dưới dạng popup menu neo ngay dưới dropdown, mỗi mục gồm cờ và mã.
- **FR-203** Chọn một ngôn ngữ thì danh sách đóng và cờ, mã trên dropdown đổi theo ngôn ngữ vừa chọn.
- **FR-204** Dropdown ở header Home và Profile tạm có cờ, mã, popup menu và cách chọn giống hệt dropdown ở Login (FR-201 đến FR-203).
- **FR-205** Dropdown ở header Awards có cờ, mã, popup menu và cách chọn giống hệt dropdown ở Login (FR-201 đến FR-203).
- **FR-206** Dropdown ở header Kudos có cờ, mã, popup menu và cách chọn giống hệt dropdown ở Login (FR-201 đến FR-203).

### Interaction (4xx)

- **FR-401** Sau khi chọn, toàn bộ chữ giao diện (Login, Home, Awards, Kudos, Profile tạm, hộp thoại, toast và thông báo lỗi) đổi ngay sang ngôn ngữ mới, không cần mở lại app.
- **FR-403** Nhãn trợ năng (mô tả cho TalkBack) của các phần tử cũng đổi theo ngôn ngữ đang chọn.
- **FR-402** Ngôn ngữ đã chọn được lưu trên thiết bị và dùng lại ở những lần mở app sau; đổi ở màn nào cũng áp dụng cho mọi màn.
- **FR-404** Sau khi chọn, nội dung bản địa hoá lấy từ Supabase trên Home (sự kiện và giải thưởng) cũng đổi sang ngôn ngữ mới; trường nào thiếu bản dịch thì hiện bản VN — cách chọn trường do F003/F004 quy định.
- **FR-405** Ngày của sự kiện hiện theo định dạng của ngôn ngữ đang dùng, không kèm giờ (VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日; ngày tính theo UTC+7); F003 sở hữu việc định dạng, F002 chỉ cấp ngôn ngữ hiện tại.
- **FR-406** Sau khi chọn ngôn ngữ, mọi chữ động trên Awards (tên giải, mô tả, đơn vị số lượng, ghi chú giá trị) hiện theo ngôn ngữ mới; trường nào thiếu bản dịch thì hiện bản VN còn các trường khác vẫn theo ngôn ngữ mới — cách chọn trường do F004 quy định.
- **FR-407** Số tiền giải trên Awards hiện theo định dạng của ngôn ngữ đang dùng (VN "15.000.000 VNĐ", EN và JA "15,000,000 VND") và đổi ngay khi đổi ngôn ngữ; F004 sở hữu việc định dạng, F002 chỉ cấp ngôn ngữ hiện tại.
- **FR-408** Đổi ngôn ngữ trên Awards giữ nguyên giải đang chọn và vị trí cuộn, và không làm tải lại dữ liệu.
- **FR-409** Đổi ngôn ngữ trên Kudos chỉ vẽ lại chữ: không tải lại dữ liệu, giữ nguyên bộ lọc Hashtag và Phòng ban đang chọn, trang carousel Highlight, vị trí cuộn và nút tim đang chờ kết quả.
- **FR-410** Sau khi chọn ngôn ngữ, tên quà trong danh sách "10 SUNNER NHẬN QUÀ MỚI NHẤT" trên Kudos hiện theo ngôn ngữ mới; tên quà thiếu bản dịch thì hiện bản VN — cách chọn trường do F005 quy định.
- **FR-411** Trên Kudos, thời gian đăng thẻ giữ "HH:mm - MM/DD/YYYY" theo giờ địa phương của máy và không đổi theo ngôn ngữ; dòng thông báo Kudos mới ở Spotlight theo giờ địa phương của máy; số có dấu phân cách hàng nghìn đổi ngay theo ngôn ngữ (VN dấu chấm, EN và JA dấu phẩy, cùng quy tắc Awards); F005 sở hữu việc định dạng (D010), F002 chỉ cấp ngôn ngữ hiện tại.

### Security (6xx)

- **FR-601** Chọn ngôn ngữ không yêu cầu đăng nhập.

## 5. Business Rules

- Mở app thì dùng ngôn ngữ đã lưu; chưa có hoặc không hợp lệ thì dùng VN (BR-001)
- Danh sách chỉ có VN, EN, JA nên không thể chọn giá trị ngoài danh sách (BR-002)
- Lựa chọn lưu ngay khi chọn, chỉ trên thiết bị, không gắn với tài khoản (BR-003)
- Đổi ngôn ngữ thì mọi chữ giao diện đổi theo, riêng logo ROOT FURTHER và các nhãn tiếng Anh thương hiệu (D005, gồm "Sun* Annual Awards 2025" trên Awards và Kudos; và năm nhãn riêng của Kudos "HIGHLIGHT KUDOS", "SPOTLIGHT BOARD", "ALL KUDOS", "View all Kudos", "Hashtag" theo D008) giữ nguyên ở cả ba ngôn ngữ (BR-004)
- Chỉ có một lựa chọn ngôn ngữ cho cả app: đổi ở Login, Home, Awards, Kudos hay Profile đều áp dụng cho mọi màn, không có tuỳ chọn riêng theo màn (BR-005)
- Giải đang chọn trên Awards nhận biết theo chính giải đó chứ không theo tên hiển thị, nên đổi ngôn ngữ không đổi giải đang chọn và không đưa màn về đầu trang (BR-006)
- Đổi ngôn ngữ không bao giờ làm tải lại dữ liệu ở Home, Awards hay Kudos; nội dung đã tải đủ ba ngôn ngữ, chỉ hiển thị lại theo ngôn ngữ mới (BR-007)
- Nội dung do người dùng tạo (lời nhắn Kudos, tên Sunner, hashtag, tên phòng ban, mã phòng ban và chip danh hiệu như "Legend Hero") không bao giờ được dịch, nên kết quả lọc và thứ tự Kudos không đổi khi đổi ngôn ngữ (BR-008)
- Dropdown hiện cờ và mã khớp ngôn ngữ đang dùng, ở mọi màn có dropdown; VN theo thiết kế, EN (United Kingdom) và JA (Japan) dùng cờ tạm theo D001 (DEC-001)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Login — vùng dropdown ngôn ngữ ở header (khung màn thuộc F001_SunnerAuthentication) | SCR001/REG001 | Cờ, mã ngôn ngữ ("VN" mặc định) và mũi tên cạnh logo; khi bấm thì thấy popup menu VN/EN/JA ngay dưới dropdown | Mở danh sách, chọn một ngôn ngữ, chạm ra ngoài để đóng |
| Home — vùng ô chọn ngôn ngữ ở header (khung màn thuộc F003_HomeEventOverview) | SCR002/REG001 | Cờ, mã ngôn ngữ và mũi tên trên header ghim ở trên cùng (luôn thấy khi cuộn), cạnh nút tìm kiếm và chuông; khi bấm thì thấy popup menu VN/EN/JA ngay dưới dropdown | Mở danh sách, chọn một ngôn ngữ, chạm ra ngoài để đóng; thấy cả Home đổi chữ |
| Profile tạm — vùng ô chọn ngôn ngữ ở header dùng chung với Home (khung màn thuộc F001_SunnerAuthentication) | SCR003/REG001 (header dùng chung với Home) | Cùng dropdown như Home trên header của màn Profile | Như trên; thấy email, nút Đăng xuất và hộp thoại xác nhận đổi chữ theo |
| Awards — vùng ô chọn ngôn ngữ ở header (khung màn thuộc F004_AwardCatalog) | SCR004/REG001 | Cờ, mã ngôn ngữ và mũi tên trên header, cạnh nút tìm kiếm và chuông (header ghim ở trên cùng, luôn thấy khi cuộn); khi bấm thì thấy popup menu VN/EN/JA ngay dưới dropdown | Mở danh sách, chọn một ngôn ngữ, chạm ra ngoài để đóng; thấy tên, mô tả, đơn vị, số tiền của giải đang xem đổi theo mà giải và vị trí cuộn vẫn giữ nguyên |
| Kudos — vùng ô chọn ngôn ngữ ở header (khung màn thuộc F005_KudosBoard) | SCR005/REG001 | Cờ, mã ngôn ngữ và mũi tên trên header ghim ở trên cùng (luôn thấy khi cuộn), cạnh logo; khi bấm thì thấy popup menu VN/EN/JA ngay dưới dropdown | Mở danh sách, chọn một ngôn ngữ, chạm ra ngoài để đóng; thấy chữ giao diện, tên quà, thời gian và số đổi theo mà bộ lọc, trang carousel, vị trí cuộn vẫn giữ nguyên, còn lời nhắn, tên và hashtag giữ nguyên văn |

### User Journey

1. Người dùng mở app, thấy màn Login với dropdown "VN" kèm cờ Việt Nam ở header.
2. Người dùng bấm dropdown — popup menu VN, EN, JA hiện ra ngay dưới dropdown.
3. Người dùng chọn EN — danh sách đóng, dropdown hiện "EN" và mọi chữ trên màn Login chuyển sang tiếng Anh (trừ logo ROOT FURTHER).
4. Người dùng đăng nhập và vào Home — chữ ở đó, kể cả địa điểm sự kiện và danh sách giải thưởng, cũng là tiếng Anh.
5. Người dùng bấm dropdown trên header Home và chọn JA — cả Home đổi sang tiếng Nhật ngay, không tải lại màn.
6. Người dùng mở tab Awards, chọn một giải, cuộn xuống đọc phần giá trị, rồi chọn EN ở dropdown header Awards (header ghim nên không phải cuộn lên đầu) — tên, mô tả, đơn vị và số tiền ("15,000,000 VND") đổi sang tiếng Anh, vẫn đúng giải đó và đúng chỗ đang cuộn, không có vòng quay tải.
7. Người dùng mở tab Kudos, chọn một hashtag, lướt tới trang 2 của carousel Highlight, cuộn xuống phần chỉ số, rồi chọn VN ở dropdown header Kudos — nhãn bộ lọc, tiêu đề, chỉ số, tên quà và thời gian đổi sang tiếng Việt, hashtag vẫn đang chọn, carousel vẫn ở trang 2, lời nhắn của các thẻ vẫn nguyên văn, không có vòng quay tải.
8. Người dùng mở tab Profile — màn Profile tạm hiện bằng ngôn ngữ vừa chọn; đăng xuất thì Login cũng hiện bằng ngôn ngữ đó.
9. Lần sau mở app, màn đầu tiên (Login hoặc Home nếu còn phiên) vẫn hiện bằng ngôn ngữ đã chọn.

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
- [ ] Ngôn ngữ chọn ở Home, Awards, Kudos hay Profile tạm cũng là ngôn ngữ dùng lại ở lần mở sau và ở Login sau khi đăng xuất.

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

### US005_SelectLanguageFromKudosHeader — Đổi ngôn ngữ ngay trên màn Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Đổi ngôn ngữ ngay trên header màn Kudos để đọc giao diện bằng ngôn ngữ mình quen, mà vẫn giữ bộ lọc, trang carousel và chỗ đang xem.
**Business value:** Sunner hiểu các nhãn, chỉ số và quà trên màn Kudos mà không phải rời màn, chọn lại bộ lọc hay chờ tải lại, còn lời ghi nhận của đồng nghiệp vẫn đúng nguyên văn người viết.

**Acceptance Criteria:**
- [ ] Header Kudos có dropdown hiện cờ, mã và mũi tên của ngôn ngữ đang dùng; bấm thì mở popup menu VN, EN, JA giống Login. Header ghim nên dropdown vẫn thấy và bấm được ở mọi vị trí cuộn.
- [ ] Chọn xong, cờ và mã đổi; tiêu đề, nhãn bộ lọc, nhãn thẻ, chỉ số, toast, chữ rỗng, gợi ý kéo để tải lại và tên quà hiện bằng ngôn ngữ mới (trừ nhãn thương hiệu); số đếm hiện đúng dạng số ít/số nhiều; số đổi theo định dạng của ngôn ngữ, thời gian trên thẻ giữ "HH:mm - MM/DD/YYYY".
- [ ] Tên quà thiếu bản dịch ở ngôn ngữ vừa chọn thì hiện bản VN, các chữ khác vẫn theo ngôn ngữ mới.
- [ ] Lời nhắn Kudos, tên người gửi/nhận, hashtag, mã phòng ban và chip danh hiệu giữ nguyên văn, không bị dịch.
- [ ] Bộ lọc đang chọn, trang carousel, vị trí cuộn và nút tim đang chờ giữ nguyên; đổi ngôn ngữ không làm tải lại dữ liệu.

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

### US005_SelectLanguageFromKudosHeader — Happy Path

**Given** Kudos đang hiện bằng VN, Sunner đã chọn một hashtag ở bộ lọc, đang ở trang 2 của carousel Highlight và đã cuộn giữa trang, **When** Sunner mở dropdown trên header Kudos và chọn EN, **Then** danh sách đóng, dropdown hiện "EN", tiêu đề, nhãn bộ lọc, nhãn thẻ, chỉ số và tên quà chuyển sang tiếng Anh, hashtag vẫn đang chọn, carousel vẫn ở trang 2, vị trí cuộn không đổi, lời nhắn của các thẻ vẫn nguyên văn và không có vòng quay tải.

### US005_SelectLanguageFromKudosHeader — Error: tên quà thiếu bản dịch

**Given** Kudos đang hiện danh sách quà bằng VN và tên của một quà chưa có bản JA, **When** Sunner chọn JA, **Then** tên quà đó vẫn hiện bằng tiếng Việt, các tên quà khác và mọi chữ giao diện hiện bằng tiếng Nhật, và không có thông báo lỗi nào.

### US005_SelectLanguageFromKudosHeader — Error: một khối của Kudos đã tải lỗi

**Given** một khối của Kudos tải lỗi, Sunner đã đóng popup lỗi và khối đang trống với gợi ý "Kéo xuống để tải lại" bằng VN, **When** Sunner chọn EN, **Then** gợi ý hiện bằng tiếng Anh, khối vẫn trống và không tự tải lại; kéo xuống vẫn tải lại được.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Chạm ra ngoài popup menu đang mở | Popup menu đóng, ngôn ngữ giữ nguyên | "None — silent handling" |
| Chọn lại đúng ngôn ngữ đang dùng | Danh sách đóng, không đổi gì | "None — silent handling" |
| Chọn giá trị ngoài danh sách (thiết kế ghi "Invalid language selection") | Không thể xảy ra vì danh sách cố định ba mục; không cần làm thông báo này | "None — trạng thái không đạt được" |
| Lưu lựa chọn thất bại | Phiên hiện tại vẫn dùng ngôn ngữ mới; lần mở sau có thể về ngôn ngữ cũ hoặc VN `[INFERRED]` | "None — silent handling" |
| Giá trị đã lưu bị hỏng khi mở app | Dùng VN | "None — silent handling" |
| Đổi ngôn ngữ khi đang đăng nhập hoặc đang hiện lỗi | Trạng thái đăng nhập giữ nguyên, thông báo lỗi hiện lại bằng ngôn ngữ mới | Thông báo lỗi hiện bằng ngôn ngữ vừa chọn |
| Đổi ngôn ngữ khi sự kiện, giải thưởng của Home, danh sách giải của Awards hoặc một khối của Kudos đang tải | Vòng quay tải giữ nguyên; khi dữ liệu về thì hiện theo ngôn ngữ mới; đổi ngôn ngữ không kích hoạt tải lại (Home tải khi vào màn đã đăng nhập, Awards và Kudos tải ở lần mở tab đầu tiên; sau đó chỉ kéo để làm mới hoặc bấm Thử lại) | "None — silent handling" |
| Đổi ngôn ngữ khi khối đã tải lỗi và popup lỗi đã đóng (Home, Awards hoặc Kudos) | Khối giữ trạng thái trống; gợi ý "Kéo xuống để tải lại" hiện lại bằng ngôn ngữ mới; popup lỗi đang mở thì chặn dropdown nên không đổi được lúc đó | Gợi ý hiện bằng ngôn ngữ vừa chọn |
| Nội dung từ Supabase thiếu bản dịch ở ngôn ngữ vừa chọn (gồm đơn vị số lượng và ghi chú giá trị trên Awards, tên quà trên Kudos) | Trường thiếu hiện bản VN, các trường khác theo ngôn ngữ mới (quy tắc thuộc F003/F004/F005) | "None — silent handling" |
| Đổi ngôn ngữ khi snackbar "Sắp ra mắt" đang hiện | Snackbar giữ chữ cũ cho tới khi tắt; lần hiện sau dùng ngôn ngữ mới (đã chốt) | "None — silent handling" |
| Đổi ngôn ngữ khi toast "Link copied — ready to share!" hoặc toast lỗi tim của Kudos đang hiện | Toast giữ chữ cũ cho tới khi tắt; lần hiện sau dùng ngôn ngữ mới (cùng quy tắc với "Sắp ra mắt") `[INFERRED]` | "None — silent handling" |
| Mở popup rồi chuyển giữa Home, Awards, Kudos và Profile tạm | Popup đóng, ngôn ngữ giữ nguyên `[INFERRED]` | "None — silent handling" |
| Dropdown lọc Hashtag hoặc Phòng ban của Kudos đang mở rồi bấm dropdown ngôn ngữ | Chạm đầu tiên đóng dropdown lọc, chạm thứ hai mới mở popup ngôn ngữ `[INFERRED]` | "None — silent handling" |
| Đổi ngôn ngữ trên Awards khi đang xem một giải ở giữa trang | Giải đang chọn và vị trí cuộn giữ nguyên; chữ và tiền vẽ lại; không cuộn về đầu trang | "None — silent handling" |
| Đổi ngôn ngữ trên Kudos khi đã chọn bộ lọc, đang ở trang giữa của carousel và đã cuộn giữa trang | Bộ lọc, trang carousel và vị trí cuộn giữ nguyên; chữ vẽ lại; tên hashtag, phòng ban đang chọn giữ nguyên văn `[INFERRED]` | "None — silent handling" |
| Đổi ngôn ngữ trên Kudos khi nút tim đang quay chờ server | Vòng quay giữ nguyên; kết quả về thì cập nhật số và màu như bình thường (luật thuộc F006) `[INFERRED]` | "None — silent handling" |
| Đổi ngôn ngữ ở Home, Awards hoặc Profile khi tab Kudos chưa mở lần nào trong phiên | Không tải Kudos; lần mở tab đầu tiên tải và hiện theo ngôn ngữ đang dùng | "None — silent handling" |
| Đổi ngôn ngữ ở Home hoặc Profile khi tab Awards chưa mở lần nào trong phiên | Không tải Awards; lần mở tab đầu tiên tải và hiện theo ngôn ngữ đang dùng | "None — silent handling" |
| Lời nhắn, tên, hashtag, phòng ban, chip danh hiệu trên thẻ Kudos | Giữ nguyên văn ở cả ba ngôn ngữ; chữ quanh chúng ("Copy Link", "Xem chi tiết", số tim) đổi theo | "None — silent handling" |
| Số đếm bằng 0 hoặc 1 trên Kudos (ví dụ 1 Kudos, 0 tim) | Dùng dạng số ít/số nhiều đúng của ngôn ngữ đang chọn (EN phân biệt, VN và JA không) | "None — silent handling" |
| Văn bản rỗng "Hiện tại chưa có Kudos nào." đang hiện lúc đổi ngôn ngữ | Vẽ lại bằng ngôn ngữ mới, không tải lại | Văn bản rỗng hiện bằng ngôn ngữ vừa chọn |
| Đang cuộn xuống giữa trang Awards, Kudos hoặc Home | Header ghim ở trên cùng nên dropdown vẫn thấy và bấm được ở mọi vị trí cuộn; đổi ngôn ngữ không làm đổi vị trí cuộn | "None — silent handling" |

## 10. Edge Behaviours to Verify

- **FR-001** → Lần đầu mở app thấy VN; dropdown chỉ cho chọn VN, EN, JA.
- **FR-002** → Với từng ngôn ngữ, không còn chữ giao diện nào thiếu bản dịch hay hiện nguyên khoá; lời nhắn, tên, hashtag của người dùng giữ nguyên văn.
- **FR-003** → Snackbar "Sắp ra mắt", popup lỗi tải với "Đóng" và "Thử lại", gợi ý "Kéo xuống để tải lại", "Chưa có giải thưởng", chữ tĩnh Home và chữ Profile hiện đúng ở cả VN, EN, JA.
- **FR-004** → Mọi chuỗi UI mới của Awards (tiêu đề, nhãn ô chọn giải, "Số lượng giải thưởng", "Giá trị giải thưởng") hiện đúng ở cả VN, EN, JA, không hiện nguyên khoá.
- **FR-005** → Mọi chuỗi UI mới của Kudos (tiêu đề, nhãn bộ lọc, chỉ số, nhãn thẻ, toast sao chép và toast lỗi tim, "Hiện tại chưa có Kudos nào.", "Chưa có dữ liệu", nhãn trợ năng) hiện đúng ở cả VN, EN, JA, không hiện nguyên khoá.
- **FR-006** → Số đếm trên Kudos hiện đúng dạng số ít/số nhiều: EN phân biệt 1 và nhiều, VN và JA một dạng; đổi ngôn ngữ thì dạng đổi theo.
- **FR-101** → Màn Login có dropdown ngôn ngữ ngay trên header, không phải đi đâu thêm.
- **FR-102** → Header Home và Profile tạm đều có dropdown ngôn ngữ, không phải đi đâu thêm.
- **FR-103** → Header Awards có dropdown ngôn ngữ, không phải đi đâu thêm.
- **FR-104** → Cuộn xuống giữa trang Home, Awards hoặc Kudos: dropdown ngôn ngữ vẫn thấy và bấm được, chọn xong vị trí cuộn không đổi.
- **FR-105** → Header Kudos có dropdown ngôn ngữ, không phải đi đâu thêm.
- **FR-201** → Mặc định dropdown hiện cờ Việt Nam và "VN".
- **FR-202** → Bấm dropdown thì popup menu hiện ngay dưới dropdown.
- **FR-203** → Chọn EN/JA thì cờ (United Kingdom / Japan) và mã trên dropdown đổi đúng.
- **FR-204** → Dropdown ở Home và Profile tạm trông và chọn giống hệt dropdown ở Login.
- **FR-205** → Dropdown ở Awards trông và chọn giống hệt dropdown ở Login.
- **FR-206** → Dropdown ở Kudos trông và chọn giống hệt dropdown ở Login.
- **FR-401** → Sau khi chọn, Login, Home, Awards, Kudos, Profile tạm, hộp thoại, toast và thông báo lỗi đều hiện bằng ngôn ngữ mới; logo ROOT FURTHER và các nhãn tiếng Anh thương hiệu (Coming soon, DAYS/HOURS/MINUTES, ABOUT AWARD, ABOUT KUDOS, tên tab, "Sun* Annual Awards 2025") không đổi.
- **FR-403** → Đổi ngôn ngữ thì nhãn trợ năng (TalkBack) đổi theo.
- **FR-402** → Đóng hẳn rồi mở lại app, ngôn ngữ vẫn giữ; đổi ở Home, Awards hoặc Kudos thì Login sau đăng xuất cũng theo ngôn ngữ đó.
- **FR-404** → Đổi ngôn ngữ trên Home thì địa điểm, ghi chú tường thuật, tên và mô tả giải đổi theo; trường thiếu bản dịch hiện bản VN.
- **FR-405** → Ngày sự kiện hiện đúng định dạng: VN 26/12/2026, EN Dec 26, 2026, JA 2026年12月26日; đổi ngôn ngữ thì ngày đổi theo ngay.
- **FR-406** → Đổi ngôn ngữ trên Awards thì tên, mô tả, đơn vị số lượng, ghi chú giá trị đổi theo; trường thiếu bản dịch hiện bản VN, các trường khác vẫn theo ngôn ngữ mới.
- **FR-407** → Đổi ngôn ngữ trên Awards thì tiền đổi giữa "15.000.000 VNĐ" (VN) và "15,000,000 VND" (EN, JA); giải có hai dòng giá trị đổi cùng lúc.
- **FR-408** → Đổi ngôn ngữ trên Awards thì giải đang chọn và vị trí cuộn không đổi, và không có lần tải dữ liệu nào.
- **FR-409** → Đổi ngôn ngữ trên Kudos thì bộ lọc, trang carousel, vị trí cuộn và nút tim đang chờ không đổi, và không có lần tải dữ liệu nào.
- **FR-410** → Đổi ngôn ngữ trên Kudos thì tên quà đổi giữa VN/EN/JA; tên quà thiếu bản dịch hiện bản VN.
- **FR-411** → Đổi ngôn ngữ trên Kudos thì số có dấu phân cách đổi theo quy tắc Awards (VN dấu chấm, EN/JA dấu phẩy); thời gian đăng thẻ vẫn "HH:mm - MM/DD/YYYY" theo giờ máy, dòng thông báo Kudos mới ở Spotlight theo giờ máy.
- **FR-601** → Chọn ngôn ngữ được khi chưa đăng nhập.

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Bản dịch EN/JA do agent soạn (chuỗi trong app và nội dung Supabase, nay thêm chuỗi Kudos và tên quà), chưa có người bản ngữ duyệt | Người dùng Nhật hoặc Anh có thể thấy câu chữ chưa tự nhiên (xem D002) | [UNVERIFIED] |
| RISK-02 | risk | Chữ EN/JA dài hơn hoặc ngắn hơn VN có thể làm tràn hay lệch bố cục thiết kế (Login, thẻ giải thưởng cắt 3 dòng, ô đếm ngược, header Home, tiêu đề và ô chọn giải trên Awards, dòng đơn vị và ghi chú giá trị, nhãn bộ lọc, dòng chỉ số, nhãn thẻ và tên quà trên Kudos) | Màn lệch so với thiết kế khi đổi ngôn ngữ | [UNVERIFIED] |
| RISK-03 | risk | Cờ EN/JA là cờ vector tiêu chuẩn dùng tạm, chưa phải tài sản của designer | Cờ có thể lệch phong cách thiết kế cho tới khi thay bằng tài sản chính thức (xem D001) | [INFERRED] |
| RISK-04 | risk | Nội dung EN/JA của sự kiện và giải thưởng (kể cả đơn vị số lượng, ghi chú giá trị của Awards, tên quà của Kudos) lưu ở dữ liệu mẫu do agent soạn, chưa có người bản ngữ duyệt; các dòng mẫu EN/JA mang chú thích SQL "pending native review" để không bị bỏ sót | Dữ liệu mẫu có thể lên môi trường dùng thật mà chưa được duyệt | [UNVERIFIED] |
| RISK-05 | risk | Lần đầu repo dùng `<plurals>` (chuỗi có số đếm của Kudos); chưa kiểm chứng việc tra theo locale mà `ProvideAppLocale` ghi đè, và dạng số ít/số nhiều của EN dễ viết sai hoặc thiếu | Số đếm có thể hiện sai dạng, hoặc không đổi theo ngôn ngữ vừa chọn | [UNVERIFIED] |
| RISK-06 | risk | Dữ liệu thiết kế Kudos từ MoMorph V1 chưa đồng bộ với Figma và bản lưu của iOS thiếu nhiều chữ VN (xem D009) | Chữ VN "nguyên văn từ Figma" của một số khoá không có nguồn đối chiếu; so ảnh chụp với Figma yếu hơn Awards | [UNVERIFIED] |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F001_SunnerAuthentication | feature | Giữ khung màn Login, màn Profile tạm, tab Awards và Kudos cùng Back trong vỏ đã đăng nhập, việc giữ giải đang chọn và vị trí cuộn theo phiên, chỗ hiện toast chung, hộp thoại đăng xuất/phiên hết hạn và các chuỗi cần dịch | SCR001, FR-102, FR-103, FR-105, FR-401, FR-408, FR-409 |
| F003_HomeEventOverview | feature | Giữ khung màn Home và header dùng chung nơi đặt vùng ô chọn ngôn ngữ; chọn trường event theo ngôn ngữ, lùi về VN | FR-102, FR-404 |
| F004_AwardCatalog | feature | Giữ khung màn Awards (nơi đặt vùng ô chọn ngôn ngữ); chọn trường tên, mô tả, đơn vị, ghi chú giá trị theo ngôn ngữ và lùi về VN; định dạng tiền và số lượng | FR-103, FR-404, FR-406, FR-407 |
| F005_KudosBoard | feature | Giữ khung màn Kudos (nơi đặt vùng ô chọn ngôn ngữ), danh sách chuỗi Kudos, tên khoá, bảng `secret_boxes` với tên quà `_vn/_en/_ja`, việc chọn trường lùi về VN, định dạng thời gian và số, giữ bộ lọc và trang carousel khi đổi ngôn ngữ | FR-105, FR-005, FR-409, FR-410, FR-411 |
| F006_KudosHeart | feature | Giữ nút tim, toast lỗi tim và nhãn trợ năng của nút tim cần có đủ ba ngôn ngữ; giữ trạng thái tim đang chờ khi đổi ngôn ngữ | FR-005, FR-403, FR-409 |
| Thiết kế MoMorph [iOS] Login | data | Nguồn của cờ VN, nhãn mã và bố cục dropdown; cờ EN/JA dùng tạm cho tới khi designer giao tài sản | FR-201, D001 |
| Thiết kế MoMorph [iOS] Home | data | Nguồn của vị trí dropdown trên header Home (mục Header, ô Language Switcher) | FR-102, D004 |
| Thiết kế MoMorph [iOS] Award_MVP | data | Nguồn của header màn Awards (cùng kiểu header Home, có ô chọn ngôn ngữ) và các chữ cần dịch | FR-103, FR-004 |
| Thiết kế MoMorph [iOS] Sun*Kudos | data | Nguồn của header màn Kudos (ô "VN" cạnh logo) và các chữ VN của Kudos (dữ liệu V1 chưa đồng bộ, thiếu nhiều chữ — D009) | FR-105, FR-005, D009 |

## 13. Configuration

```text
DEFAULT_LANGUAGE = VN               # ngôn ngữ khi chưa có lựa chọn đã lưu
SUPPORTED_LANGUAGES = VN, EN, JA    # danh sách cố định hiển thị trong dropdown
```
