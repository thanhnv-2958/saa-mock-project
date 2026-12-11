---
status: draft
authored_by: takumi
created: 2026-12-10
lang: vi
fcode: F005
---

**Priority**: P0
**Type**: mixed

## 1. Overview

**Problem:** Sunner muốn biết đồng nghiệp đang ghi nhận và cảm ơn nhau những gì: Kudos nào được yêu thích nhất, ai vừa nhận Kudos, mình đã nhận và gửi bao nhiêu, ai vừa nhận quà Secret Box. Tab Kudos hiện chỉ báo "Sắp ra mắt" nên chưa có nơi nào để xem. Sau khi có tab, Sunner mới chỉ thấy 3 Kudos mới nhất nên chưa duyệt hết được các Kudos đã gửi.
**Solution:** Một màn Kudos ở tab Kudos của lớp vỏ đã đăng nhập, dùng dữ liệu thật từ Supabase, gồm: Highlight (top 5 Kudos nhiều tim nhất, carousel), Spotlight board (tổng Kudos và tên người nhận, kéo và thu phóng được), chỉ số cá nhân kèm 10 Sunner nhận quà mới nhất, và 3 Kudos mới nhất kèm nút "View all Kudos" mở màn All Kudos (toàn bộ Kudos, mới nhất trước, cuộn vô hạn mỗi lần 10 thẻ, không lọc). Hai bộ lọc Hashtag và Phòng ban thu hẹp Highlight và 3 Kudos mới nhất; mỗi thẻ có nút Copy Link để chép đường dẫn chia sẻ.
**Scope:** Khung màn và việc tải độc lập từng khối (spinner, lỗi, thử lại, rỗng, kéo để làm mới); Highlight; Spotlight; chỉ số cá nhân và danh sách quà; 3 Kudos mới nhất; màn All Kudos (danh sách toàn bộ Kudos cuộn vô hạn, tải từng trang, trạng thái lỗi và rỗng, thanh trên và khối tiêu đề ghim); bộ lọc Hashtag và Phòng ban (kể cả bấm hashtag trên thẻ); Copy Link; dữ liệu nền (Sunner, Kudos, hashtag, Secret Box, khung nhìn đọc); quy tắc số sao và định dạng thời gian.
**Non-Scope:** Nút tim và luật tim (một người một tim, không tự thả tim, trọng số x2, ngày đặc biệt) thuộc F006_KudosHeart; tab Kudos, nút Back, giữ vị trí cuộn trong phiên, kiểm tra phiên, chỗ hiện toast chung và hành vi màn con của tab Kudos (mở All Kudos, nút back, Back hệ thống, bấm lại tab Kudos, ẩn header của vỏ) thuộc F001_SunnerAuthentication; chuỗi VN/EN/JA (kể cả chữ mới của màn All Kudos) và ô chọn ngôn ngữ ở header thuộc F002_DisplayLanguage; nút nổi "S", ABOUT KUDOS và "Chi tiết" của khối Kudos trên Home thuộc F003_HomeEventOverview; "Chi tiết" của khối Kudos trên Awards thuộc F004_AwardCatalog. Chưa làm: viết Kudo mới, chi tiết Kudo, hồ sơ Sunner khác, mở Secret Box, tìm Sunner, bộ lọc và tìm kiếm trên màn All Kudos, mở đường dẫn đã chép, ảnh đại diện thật (các thao tác này chỉ hiện "Sắp ra mắt").

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Sunner đã đăng nhập | Nhân viên Sun* đã vào được lớp vỏ ứng dụng, có thể khớp hoặc không khớp một hồ sơ Sunner theo email | Nắm tình hình ghi nhận trong công ty, xem chỉ số của mình, thu hẹp theo hashtag hoặc phòng ban, duyệt toàn bộ Kudos và chia sẻ một Kudos |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Khung màn và tải dữ liệu độc lập | Mở tab Kudos, thấy từng khối tải riêng với spinner, lỗi, thử lại, rỗng, kéo để làm mới; thao tác tới màn chưa có thì thấy "Sắp ra mắt" | US001, US008 | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-008, FR-101, FR-102, FR-201, FR-202, FR-203, FR-204, FR-401, FR-402, FR-601, FR-602 | BR-011, DEC-001, SM-001 | SCR005_Kudos |
| CAP-02 | Highlight Kudos (top 5) | Lướt carousel 5 Kudos nhiều tim nhất, đọc người gửi, người nhận, thời gian, nội dung, hashtag | US002 | FR-210, FR-211, FR-212, FR-213, FR-214, FR-215 | BR-001, BR-004, BR-005, DEC-002 | — |
| CAP-03 | Spotlight board | Xem tổng Kudos và tên người nhận trên bảng, kéo, chụm để thu phóng, xem dòng Kudos mới nhất | US003 | FR-220, FR-221, FR-222, FR-223, FR-224, FR-225 | BR-009, SM-002 | — |
| CAP-04 | Chỉ số cá nhân và danh sách quà | Xem số Kudos nhận và gửi, số tim nhận được, số Secret Box đã mở và chưa mở, 10 Sunner nhận quà mới nhất | US004 | FR-230, FR-231, FR-232, FR-233, FR-234, FR-235, FR-603 | BR-006, BR-007, BR-008, DEC-003 | — |
| CAP-05 | 3 Kudos mới nhất | Xem 3 Kudos mới nhất theo bộ lọc đang chọn và bấm "View all Kudos" để mở màn All Kudos | US005 | FR-240, FR-241 | BR-002 | — |
| CAP-06 | Bộ lọc Hashtag và Phòng ban | Chọn, bỏ chọn hashtag hoặc phòng ban để thu hẹp Highlight và 3 Kudos mới nhất; bấm hashtag trên thẻ để lọc | US006 | FR-250, FR-251, FR-252, FR-253, FR-254 | BR-003 | — |
| CAP-07 | Copy Link | Chép đường dẫn chia sẻ của một Kudos và thấy toast xác nhận | US007 | FR-260, FR-261 | BR-010 | — |
| CAP-08 | Màn All Kudos | Mở từ "View all Kudos", xem toàn bộ Kudos mới nhất trước, cuộn để tải thêm 10 thẻ mỗi lần, thả tim, chép link, kéo để làm mới, quay lại tab Kudos hoặc sang tab khác | US009, US010, US011 | FR-103, FR-104, FR-270, FR-271, FR-272, FR-273, FR-274, FR-275, FR-276, FR-277, FR-278 | BR-012, BR-013, DEC-004, DEC-005, SM-003 | SCR006_AllKudos |

**Quy ước ghi mã:** mỗi mã FR/BR/DEC/SM/US/SCR chỉ ghi ở một CAP (CAP chủ). Mã dùng chung ghi ở CAP-01 (FR-001 tới FR-008, BR-011, FR-601, FR-602, SM-001) hoặc CAP-02 (thẻ Kudos dùng chung với CAP-05); các action ở technical-spec.md § 2 ghi đủ nơi dùng. Khung màn SCR005_Kudos chỉ ghi ở CAP-01, các CAP còn lại là vùng trên cùng màn đó; vùng có mã: `SCR005/REG001` ô chọn ngôn ngữ (F002), `SCR005/REG002` nút tim và huy hiệu "x2" (F006). Màn All Kudos (SCR006_AllKudos, tên nháp, mã SCR### cấp lúc promote) chỉ ghi ở CAP-08; "View all Kudos" (FR-241) vẫn thuộc CAP-05 vì là nút của khối 3 Kudos mới nhất.

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Dùng thiết kế nào cho UI và hành vi | **Đã chốt** (clarifications.md, Session 2026-12-09): UI theo iOS Sun*Kudos (fO0Kt19sZZ) và dropdown hashtag (V5GRjAdJyb); hành vi lấy từ spec web (MaZUn5xHXZ) ở chỗ spec iOS trống | Spec iOS gần như không có mô tả | no |
| D002 | Tải dữ liệu, lỗi, làm mới | **Đã chốt** (cùng phiên): tải ở lần mở tab đầu tiên trong phiên; spinner; lỗi → popup Đóng/Thử lại, sau Đóng hiện "Kéo xuống để tải lại"; kéo để làm mới; rỗng → "Hiện tại chưa có Kudos nào."; các khối tải độc lập; đăng xuất đặt lại. Popup là một popup chung cho mọi khối lỗi (kiểu Home), Thử lại chỉ tải lại khối đang lỗi | Giống Awards; một popup chung tránh nhiều popup chồng nhau | no |
| D003 | Quy mô Spotlight và độ sâu dữ liệu | **Đã chốt**: tổng Kudos và tên người nhận lấy từ DB, bày trong khung theo bố cục cố định; kéo, chụm, nhấn đúp để đặt lại; ô tìm Sunner → "Sắp ra mắt"; không chịu bộ lọc | Đủ để thấy bảng sống động mà không cần màn tìm kiếm | no |
| D004 | Số tên tối đa trên Spotlight | **Đã chốt** (clarifications.md, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3)): 100 người nhận khác nhau gần nhất (theo thời điểm nhận Kudos mới nhất của mỗi người) | Giữ bảng dễ đọc và truy vấn nhẹ | no |
| D005 | Người gửi có được trùng người nhận không | **Đã chốt** (orchestrator, clarifications.md): không; DB chặn bằng CHECK người gửi khác người nhận | Kudos tự gửi cho mình không có nghĩa; thẻ luôn có hai người khác nhau | no |
| D006 | Khớp tài khoản đăng nhập với hồ sơ Sunner | **Đã chốt**: theo email, phía server; không khớp thì mọi chỉ số cá nhân bằng 0 (không phải lỗi); việc tim vẫn ghi theo tài khoản (F006). So khớp email không phân biệt hoa thường [INFERRED] | Email Google có thể viết hoa khác bản seed | no |
| D007 | Huy hiệu "x2" ở khu thống kê thuộc feature nào | **Đã chốt** (clarifications.md, cùng phiên, dòng "Where does the x2 badge sit"): huy hiệu nằm trong khối thống kê cá nhân (iOS mục S), cạnh "Số tim bạn nhận được"; F005 vẽ khi cờ `is_special_day` của dòng chỉ số bằng đúng, cờ do máy chủ tính theo Asia/Ho_Chi_Minh; luật ngày đặc biệt và bảng ngày thuộc F006 | iOS đặt huy hiệu trong khu thống kê; luật ngày đặc biệt là của F006 | no |
| D008 | Tiêu đề khối Highlight | **Đã chốt** (orchestrator, clarifications.md): "HIGHLIGHT KUDOS" nguyên văn từ iOS kèm dòng nhỏ "Sun* Annual Awards 2025"; các tiêu đề khối giữ tiếng Anh ở cả ba ngôn ngữ (F002) | Khớp tiêu đề khối trong dữ liệu iOS | no |
| D009 | Khi bộ lọc không có Kudos nào | **Đã chốt** (orchestrator): Highlight và 3 Kudos mới nhất đều hiện "Hiện tại chưa có Kudos nào." trong vùng của mình, không thêm chuỗi mới | Không phát sinh chuỗi mới cần dịch | no |
| D010 | Bấm hashtag trên thẻ khi hashtag đó đang được lọc | **Đã chốt** (orchestrator): giữ nguyên lọc (chỉ bấm lại mục trong dropdown mới bỏ lọc) | Bấm trên thẻ là hành động "lọc theo hashtag này", không phải bật tắt | no |
| D011 | Danh sách "10 SUNNER NHẬN QUÀ MỚI NHẤT" khi chưa có hộp nào được mở | **Đã chốt** (clarifications.md, cùng phiên, mục "Remaining defaults" (5)): giữ tiêu đề và hiện "Chưa có dữ liệu" thay cho danh sách (chữ theo web spec MaZUn5xHXZ) | Có chữ chốt từ web spec nên không để vùng trống | no |
| D012 | Danh sách lọc tải thế nào và nếu lỗi | **Đã chốt** (orchestrator): tải cùng lần tải màn (một khối nhỏ riêng, khối thứ năm); lỗi thì góp vào popup chung, dropdown hiện danh sách rỗng cho tới khi thử lại thành công | Danh sách lọc cũng là dữ liệu DB nên theo cùng cách báo lỗi | no |
| D013 | Cách lấy danh sách phòng ban | **Đã chốt** (orchestrator): các mã phòng ban khác nhau từ hồ sơ Sunner, đọc qua một khung nhìn một cột vì app không đọc trực tiếp bảng Sunner; không lập bảng phòng ban riêng | KISS; không lộ cột nào khác của hồ sơ Sunner | no |
| D014 | Đường dẫn chia sẻ khi chưa cấu hình tiền tố | **Đã chốt** (orchestrator): dùng giá trị mặc định cho máy phát triển trong tệp cấu hình cục bộ; bản phát hành bắt buộc https như địa chỉ Supabase | Host thật được cung cấp sau; nút Copy Link vẫn dùng thử được | no |
| D015 | Giờ hiện trên dòng "đã nhận được một Kudos mới" của Spotlight | **Đã chốt** (clarifications.md, cùng phiên, mục "Remaining defaults" (4)): dạng "08:30PM" theo văn bản Figma, giờ địa phương của máy; thẻ Kudos dùng "HH:mm - MM/DD/YYYY" giờ địa phương của máy, không đổi theo ngôn ngữ; số có dấu phân cách hàng nghìn theo quy tắc Awards (VN dấu chấm, EN và JA dấu phẩy) | Hai định dạng khác nhau nằm sẵn trong thiết kế | no |
| D016 | Cạnh tên người gửi, người nhận trên thẻ hiện gì | **Đã chốt** (clarifications.md, cùng phiên, quyết định của người dùng): mã phòng ban (ví dụ CECV10), số sao và chip danh hiệu (ví dụ "Legend Hero") lấy từ cột seed của hồ sơ Sunner; Sunner không có danh hiệu thì ẩn chip | Khớp hàng "Employee Code" và "Badge" trong dữ liệu iOS | no |
| D017 | Bản EN/JA của chuỗi Kudos và tên quà | **Đã chốt** (clarifications.md, cùng phiên, và F002): chữ VN lấy nguyên văn từ Figma (iOS, thiếu thì web spec MaZUn5xHXZ, rồi bản agent soạn đánh dấu chờ duyệt); EN/JA dùng bản agent soạn, đánh dấu "pending native review" như các màn trước | Đã chốt cho Awards; chưa phải bản cuối | no |
| D018 | Có cần giới hạn ai được khớp hồ sơ Sunner và thả tim (phân quyền theo từng người dùng) trước khi ship không | Chưa giới hạn người đăng nhập: mọi tài khoản Google có email trùng email seed đều khớp hồ sơ đó (vấn đề cho phép người dùng nào, vẫn là mục còn mở của dự án, F005 chỉ đọc nên không chặn); phần quyền riêng tư đã chốt ở D019 [INFERRED] | Việc phân quyền thật theo từng người dùng đang là mục còn mở của dự án; email và ai đã tim gì thì không còn lộ | no |
| D019 | Ai đọc được `email` Sunner và biết ai đã tim gì | **Đã chốt** (clarifications.md, cùng phiên, mục "permissions"): không ai qua app; app chỉ đọc qua các khung nhìn không bao giờ trả `email`, tim chỉ lộ dạng số đếm, cờ "mình đã tim" và cờ "Kudos do mình gửi"; không đọc trực tiếp bảng Sunner hay bảng tim của người khác; pgTAP chứng minh. Thiết kế chung với F006: khung nhìn chạy bằng quyền chủ sở hữu, bảng gốc đóng | Đếm tim của mọi người cần đọc mọi dòng tim; khung nhìn quyền chủ sở hữu là cách vừa đếm đúng vừa giữ bảng gốc đóng | no |
| D020 | Chip danh hiệu có dịch theo ngôn ngữ không | **Đã chốt** (clarifications.md, Session 2026-12-10 RP6, quyết định của người dùng): không dịch; một cột chữ seed duy nhất, giữ nguyên văn như tên Sunner và hashtag. "Rising Hero" và "Legend Hero" vẽ bằng ảnh chip theo thiết kế; danh hiệu khác (như "New Hero", "Super Hero", chưa có thiết kế) dùng chip chữ chung | Danh hiệu là nhãn riêng (như "Legend Hero"), cùng loại nội dung người dùng với tên; thêm ba cột chưa có nhu cầu (YAGNI) | no |
| D021 | Thiết kế và nguồn hành vi của màn All Kudos | **Đã chốt** (clarifications.md của plan 261210-2113-view-all-kudos-screen, Session 2026-12-10): UI theo MoMorph [iOS] Sun*Kudos_All Kudos (j_a2GQWKDJ; 13 hàng spec chỉ có liên kết lớp, không mô tả; không có test case); hành vi theo các quyết định bên dưới và theo luật kế thừa của màn Kudos ở chỗ không bị ghi đè | Spec iOS không có mô tả nên hành vi dựa vào clarifications | no |
| D022 | Cách tải danh sách và có lọc không | **Đã chốt** (cùng phiên): cuộn vô hạn, 10 thẻ mỗi lần, mới nhất trước (hoà theo id); gần cuối thì tải 10 thẻ kế kèm spinner nhỏ ở cuối, hết Kudos thì dừng; luôn không lọc, bấm hashtag trên thẻ chỉ hiện "Sắp ra mắt", bộ lọc của tab giữ nguyên | Duyệt hết mà không cần bấm nút; giữ màn đơn giản | no |
| D023 | Điều hướng vào và ra màn All Kudos | **Đã chốt** (cùng phiên): màn con của tab Kudos, thanh tab dưới giữ Kudos được chọn; nút back trên thanh trên, Back hệ thống và bấm lại tab Kudos về tab Kudos ở vị trí cuộn trước đó; bấm tab khác thì rời All Kudos; header của vỏ (ngôn ngữ, tìm kiếm, chuông) không hiện, thanh trên của thiết kế (back, "All Kudos") thay vào | Khớp thiết kế; F001 sở hữu hành vi màn con | no |
| D024 | Tải, lỗi, làm mới của màn All Kudos | **Đã chốt** (cùng phiên, và Session 2026-12-10 spec gaps): mỗi lần mở tải lại từ trang đầu và ở đầu danh sách; spinner khi tải trang đầu; lỗi trang đầu → popup Đóng/Thử lại rồi "Kéo xuống để tải lại"; lỗi trang sau → toast lỗi tải, thẻ cũ giữ, không hàng thử lại, cuộn tới cuối lần nữa thì tải lại trang lỗi; kéo để làm mới tải từ trang đầu; rỗng → "Hiện tại chưa có Kudos nào."; đăng xuất và OK phiên hết hạn đặt lại; 401 đi đường kiểm tra phiên có sẵn | Dữ liệu luôn mới khi mở; dùng lại luật lỗi của tab, lỗi trang sau không chặn việc cuộn | no |
| D025 | Tim, các lần bấm khác và chữ trên màn All Kudos | **Đã chốt** (cùng phiên, mặc định của orchestrator): dùng chung dữ liệu tim với tab (đồng bộ ngay, luật tim không đổi); Copy Link như tab; bấm người gửi, người nhận, thẻ, "Xem chi tiết", hashtag → "Sắp ra mắt"; "All Kudos" và "ALL KUDOS" luôn tiếng Anh ở cả ba ngôn ngữ | Một Kudos chỉ có một trạng thái tim; dùng lại luật đã có | no |
| D026 | Phần nào ghim khi cuộn ở màn All Kudos | **Đã chốt** (cùng phiên): ghim thanh trên (back và "All Kudos") và khối tiêu đề "Sun* Annual Awards 2025" / "ALL KUDOS"; chỉ thẻ cuộn, nền key-visual nằm phía sau | Khớp thiết kế | no |
| D027 | Chữ khi trang kế lỗi và nhãn đọc của nút back | **Đã chốt** (clarifications.md, Session 2026-12-10 spec gaps): trang sau lỗi → toast qua toast chung của vỏ với chuỗi lỗi tải có sẵn "Không tải được dữ liệu. Vui lòng thử lại."; không hàng thử lại; cuộn tới cuối lần nữa tải lại trang lỗi; nhãn đọc của nút back dùng chuỗi back có sẵn của app | Không thêm chuỗi mới (YAGNI); toast không chặn cuộn | no |
| D028 | Có thêm chỉ mục `(created_at, id)` cho bảng Kudos cùng lần này không | **Đã chốt** (cùng phiên): có, trong bản cập nhật này bằng một migration mới kèm kiểm thử pgTAP (FR-008); đây là thay đổi lược đồ nên kiểm thử DB chạy đủ | Mỗi trang đọc theo con trỏ cần chỉ mục để không phải sắp lại cả bảng | no |
| D029 | Phân trang theo vị trí hay theo con trỏ | **Đã chốt** (cùng phiên): theo con trỏ; trang kế là các dòng đứng ngay sau thẻ cuối theo thứ tự (thời điểm tạo giảm dần, id) | Không lặp, không sót khi có Kudos thêm vào lúc đang cuộn | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** Dữ liệu Kudos nằm trong DB Supabase gồm: bảng Sunner, bảng Kudos, bảng hashtag, bảng nối Kudos–hashtag, bảng Secret Box và các khung nhìn đọc (thẻ Kudos, Spotlight, chỉ số cá nhân, quà mới nhất, danh sách phòng ban); bảng tim và ngày đặc biệt do F006 sở hữu. App chỉ đọc qua các khung nhìn (và bảng hashtag), không đọc trực tiếp bảng Sunner hay bảng tim.
- **FR-002** Mỗi Sunner có tên, mã phòng ban, danh hiệu (chip như "Legend Hero", có thể rỗng, chữ seed không dịch), email (duy nhất, chỉ dùng phía máy chủ, không bao giờ trả cho app) và ảnh đại diện (chưa dùng); dữ liệu seed lấy tên từ Figma.
- **FR-003** Mỗi Kudos có một người gửi, một người nhận, tiêu đề (ví dụ "IDOL GIỚI TRẺ"), nội dung, thời điểm tạo và 0..n hashtag.
- **FR-004** Mỗi Secret Box thuộc một Sunner, có thời điểm mở (trống nếu chưa mở) và tên quà VN, EN, JA; dữ liệu seed chỉ đọc, app không tạo hay mở hộp.
- **FR-005** Khung nhìn đọc trả cho mỗi Kudos: người gửi, người nhận (tên, mã phòng ban, danh hiệu), số Kudos đã nhận của người gửi và người nhận, hashtag, số người đã tim, trạng thái "mình đã tim" và "Kudos do mình gửi"; chạy bằng quyền chủ sở hữu, chỉ trả cột an toàn (không `email`, không cho biết ai đã tim) và tính các cờ của người gọi từ phiên đăng nhập.
- **FR-006** Dữ liệu seed đủ để thấy đủ 5 trang Highlight, ít nhất 3 hashtag và 3 phòng ban khác nhau cho bộ lọc, ít nhất 10 hộp quà đã mở, Sunner có mã phòng ban và danh hiệu, và một ngày đặc biệt mẫu cố định của F006 [INFERRED].
- **FR-007** Ràng buộc ở DB: nội dung Kudos, tên Sunner, tên hashtag không trống; email Sunner duy nhất; người gửi khác người nhận (D005); tên quà VN không trống. Dòng vi phạm bị DB từ chối.
- **FR-008** Bảng Kudos có chỉ mục theo `created_at` giảm dần rồi `id`, để mỗi trang của màn All Kudos đọc theo con trỏ mà không phải sắp lại cả bảng; thêm bằng một migration mới, không đổi cột hay quyền đọc.

### Navigation (1xx)

- **FR-101** Màn Kudos là tab Kudos của lớp vỏ; tab, nút nổi "S", ABOUT KUDOS và hai "Chi tiết" (Home, Awards) đều mở tab này ở đầu trang, giữ nguyên bộ lọc đang chọn và trang carousel Highlight (toast đang hiện, nếu có, vẫn tự mất theo thời gian của nó).
- **FR-102** Rời tab Kudos rồi quay lại bằng thanh tab dưới thì giữ vị trí cuộn, bộ lọc và trang carousel cho tới khi phiên kết thúc (đăng xuất, bấm OK ở hộp thoại phiên hết hạn) hoặc app khởi động lại.
- **FR-103** Nút "View all Kudos" mở màn All Kudos, là màn con của tab Kudos: thanh tab dưới vẫn chọn Kudos, header của vỏ (ngôn ngữ, tìm kiếm, chuông) không hiện và được thay bằng thanh trên của thiết kế (nút back và "All Kudos").
- **FR-104** Nút back trên thanh trên, Back hệ thống và bấm lại tab Kudos đều đưa về tab Kudos đúng vị trí cuộn, bộ lọc và trang carousel trước đó, không tải lại tab; bấm tab khác thì sang tab đó và rời All Kudos (lần sau bấm tab Kudos vào tab, không vào All Kudos).

### Màn Kudos (2xx)

- **FR-201** Đầu màn có banner "Hệ thống ghi nhận và cảm ơn" với logo KUDOS và ô "Hôm nay, bạn muốn gửi kudos đến ai?" (hiện "Sắp ra mắt" khi bấm); màn không có nút nổi.
- **FR-202** Lần mở tab đầu tiên trong phiên tải dữ liệu, hiện spinner trong lúc tải, cho kéo để làm mới; đăng xuất, bấm OK ở hộp thoại phiên hết hạn hoặc khởi động lại app thì xoá dữ liệu, bộ lọc, trang carousel và danh sách All Kudos.
- **FR-203** Highlight, Spotlight, chỉ số cá nhân kèm quà, 3 Kudos mới nhất và danh sách lọc tải độc lập; khối lỗi báo lỗi trong vùng của mình, mọi khối lỗi chung một popup "Đóng"/"Thử lại", Thử lại chỉ tải lại khối đang lỗi, sau "Đóng" vùng khối đó hiện "Kéo xuống để tải lại".
- **FR-204** Khi không có Kudos nào (kể cả do bộ lọc), Highlight và 3 Kudos mới nhất hiện "Hiện tại chưa có Kudos nào." trong vùng của mình; đây không phải lỗi.

### Highlight (21x)

- **FR-210** Highlight là carousel ngang tối đa 5 thẻ, thẻ giữa nổi bật, có chỉ báo trang "n/m" và nút trước, sau (vô hiệu ở thẻ đầu, thẻ cuối); vuốt ngang cũng chuyển thẻ.
- **FR-211** Mỗi thẻ hiện người gửi và người nhận (tên, mã phòng ban, sao, chip danh hiệu), thời gian, tiêu đề, nội dung, hashtag, số tim, nút tim (F006) và nút Copy Link.
- **FR-212** Thời gian trên thẻ theo dạng "HH:mm - MM/DD/YYYY" giờ địa phương của máy, ví dụ "10:00 - 10/30/2025".
- **FR-213** Người gửi và người nhận có 1, 2, 3 sao khi số Kudos đã nhận từ 10, 20, 50; dưới 10 thì không hiện sao.
- **FR-214** Ảnh đại diện là chữ cái đầu của tên trên nền tròn (chưa tải ảnh).
- **FR-215** Có ít hơn 5 Kudos (kể cả sau khi lọc) thì hiện đúng số thẻ đó và chỉ báo "n/m" theo số thẻ thật; không có thẻ nào thì xem FR-204.

### Spotlight (22x)

- **FR-220** Spotlight hiện tiêu đề "SPOTLIGHT BOARD", tổng số Kudos (toàn bộ, không theo bộ lọc) và tên người nhận Kudos trong một khung.
- **FR-221** Tên được bày theo bố cục cố định tính từ id, nên cùng dữ liệu thì cùng vị trí ở mọi lần tải.
- **FR-222** Kéo để dịch bảng khi đã phóng, chụm để thu phóng trong khoảng 1x tới 4x, nhấn đúp để về 1x; ở 1x bảng không chặn cuộn dọc cả màn.
- **FR-223** Dòng "08:30PM X đã nhận được một Kudos mới" lấy từ Kudos mới nhất của toàn hệ thống; chưa có Kudos nào thì ẩn dòng.
- **FR-224** Ô tìm Sunner trên Spotlight chỉ hiện "Sắp ra mắt" khi bấm.
- **FR-225** Bộ lọc không tác động Spotlight, chỉ số cá nhân, danh sách quà và màn All Kudos.

### Chỉ số cá nhân và quà (23x)

- **FR-230** Khu thống kê hiện số Kudos đã nhận, số Kudos đã gửi, số tim nhận được, số Secret Box đã mở và chưa mở của chính người đăng nhập.
- **FR-231** Tài khoản khớp một Sunner theo email phía server; không khớp thì mọi số bằng 0 và không báo lỗi.
- **FR-232** "Số tim bạn nhận được" là tổng trọng số tim trên các Kudos mình đã gửi.
- **FR-233** Huy hiệu "x2" nằm trong khu thống kê, cạnh "Số tim bạn nhận được", và hiện khi cờ `is_special_day` của dòng chỉ số bằng đúng (máy chủ tính theo Asia/Ho_Chi_Minh; luật ngày đặc biệt thuộc F006).
- **FR-234** Danh sách "10 SUNNER NHẬN QUÀ MỚI NHẤT" hiện tên, chữ cái đầu và tên quà theo ngôn ngữ của 10 hộp quà mở gần nhất, mới nhất trước; chưa có hộp nào mở thì giữ tiêu đề và hiện "Chưa có dữ liệu".
- **FR-235** Nút "Mở quà" hiện "Sắp ra mắt" khi bấm; khi số Secret Box chưa mở bằng 0 thì nút vô hiệu (màu vô hiệu của Material3, đã chấp nhận ở clarifications.md RP3) và bấm không làm gì.

### 3 Kudos mới nhất (24x)

- **FR-240** Hiện tối đa 3 Kudos mới nhất, theo bộ lọc đang chọn, cùng kiểu thẻ với Highlight, dưới tiêu đề "ALL KUDOS".
- **FR-241** Nút "View all Kudos" mở màn All Kudos (FR-103).

### Bộ lọc (25x)

- **FR-250** Hai nút "Hashtag" và "Phòng ban" mở dropdown theo thiết kế dropdown hashtag của iOS (V5GRjAdJyb); mục đang chọn được tô sáng.
- **FR-251** Dropdown liệt kê hashtag và phòng ban có trong DB; chọn một mục thì lọc, bấm lại đúng mục đang chọn thì bỏ lọc.
- **FR-252** Hashtag và Phòng ban (phòng ban của người nhận) kết hợp bằng AND, áp cho Highlight và 3 Kudos mới nhất; đổi bộ lọc thì carousel về trang 1.
- **FR-253** Bấm một hashtag trên thẻ cũng đặt bộ lọc hashtag đó.
- **FR-254** Dropdown đang mở thì Back hệ thống chỉ đóng dropdown, không đổi bộ lọc và không rời tab.

### Copy Link (26x)

- **FR-260** Nút Copy Link chép "tiền tố cấu hình + /kudos/ + id Kudos" vào clipboard.
- **FR-261** Luôn hiện toast "Link copied — ready to share!" (VN/EN/JA), kể cả khi Android 13+ đã hiện khung xác nhận của hệ thống.

### All Kudos (27x)

- **FR-270** Màn All Kudos ghim thanh trên (nút back, "All Kudos") và khối tiêu đề "Sun* Annual Awards 2025" / "ALL KUDOS"; chỉ danh sách thẻ cuộn, nền hình key-visual nằm phía sau.
- **FR-271** Mỗi lần mở màn đều tải lại từ trang đầu và ở đầu danh sách, hiện spinner trong lúc tải trang đầu; danh sách luôn không lọc, không đọc bộ lọc Hashtag và Phòng ban của tab.
- **FR-272** Danh sách hiện mọi Kudos, mới nhất trước (hoà theo id), mỗi lần tải 10 thẻ bắt đầu ngay sau thẻ cuối đang hiện; cuộn tới gần cuối thì tải 10 thẻ kế và hiện spinner nhỏ ở cuối danh sách; trang trả về ít hơn 10 thẻ là hết, không tải nữa; Kudos thêm vào trong lúc cuộn không làm lặp hay sót thẻ ở chỗ nối trang.
- **FR-273** Trang đầu tải lỗi thì hiện popup "Đóng"/"Thử lại" (cùng popup như tab); "Thử lại" tải lại trang đầu; sau "Đóng" vùng danh sách trống kèm "Kéo xuống để tải lại".
- **FR-274** Trang sau tải lỗi thì giữ các thẻ đã có và hiện toast "Không tải được dữ liệu. Vui lòng thử lại." qua toast chung của vỏ, không popup và không hàng thử lại; cuộn tới cuối lần nữa thì tải lại đúng trang lỗi.
- **FR-275** Kéo xuống để làm mới tải lại từ trang đầu: thẻ cũ vẫn hiện trong lúc tải; thành công thì thay bằng 10 thẻ đầu và việc tải trang kế bắt đầu lại; lỗi thì popup, sau "Đóng" vẫn là thẻ cũ.
- **FR-276** Không có Kudos nào thì hiện "Hiện tại chưa có Kudos nào." trong vùng danh sách, không popup.
- **FR-277** Thẻ ở màn All Kudos cùng kiểu thẻ ở Highlight và 3 Kudos mới nhất. Nút tim dùng chung dữ liệu tim với tab Kudos: thả hoặc bỏ tim ở đâu thì số tim và màu tim của cùng Kudos đổi ngay ở cả hai nơi, luật tim giữ nguyên (F006); Copy Link chép link và hiện toast như ở tab (FR-260, FR-261).
- **FR-278** Trên màn All Kudos, bấm người gửi, người nhận, thẻ, "Xem chi tiết" hoặc một hashtag trên thẻ chỉ hiện "Sắp ra mắt" và không rời màn; hashtag ở đây không lọc và không đổi bộ lọc của tab.

### Interaction (4xx)

- **FR-401** Đổi ngôn ngữ thì mọi chữ trên màn (nhãn, toast, tên quà) đổi ngay không tải lại; thiếu bản dịch thì lùi về VN. Riêng tiêu đề khối "HIGHLIGHT KUDOS", "SPOTLIGHT BOARD", "ALL KUDOS", "All Kudos" (thanh trên màn All Kudos), nút "View all Kudos" và nhãn nút lọc "Hashtag" luôn tiếng Anh ở cả ba ngôn ngữ; tên, mã phòng ban, chip danh hiệu và hashtag giữ nguyên văn.
- **FR-402** Bấm người gửi, người nhận, thẻ, "Xem chi tiết", ô gửi Kudos, ô tìm Sunner hoặc "Mở quà" chỉ hiện "Sắp ra mắt" và không rời màn (màn All Kudos xem FR-278).

### Security (6xx)

- **FR-601** Chỉ người đã đăng nhập đọc được dữ liệu Kudos, và chỉ qua các khung nhìn không bao giờ trả `email` Sunner và không cho biết ai đã tim; người chưa đăng nhập bị từ chối; app không ghi vào bảng của F005 và không đọc trực tiếp bảng Sunner.
- **FR-602** Khi một lần đọc (kể cả một trang của màn All Kudos) trả 401 và phiên bị xác nhận là hết hạn thì không hiện popup lỗi, hộp thoại phiên hết hạn của F001 xử lý.
- **FR-603** Chỉ số cá nhân chỉ trả dữ liệu của chính người đang đăng nhập, không đọc được chỉ số của người khác.

## 5. Business Rules

- Highlight xếp theo số người đã tim giảm dần; hoà thì Kudos mới hơn trước, rồi theo id; lấy tối đa 5; trọng số x2 không ảnh hưởng thứ hạng (BR-001)
- 3 Kudos mới nhất xếp theo thời điểm tạo giảm dần, hoà thì theo id, và giới hạn 3 dòng ngay trong truy vấn (BR-002)
- Bộ lọc kết hợp bằng AND, phòng ban là của người nhận, chỉ áp cho Highlight và 3 Kudos mới nhất (màn All Kudos luôn không lọc), bấm lại mục đang chọn thì bỏ lọc, đổi lọc thì carousel về trang 1 (BR-003)
- Thời gian trên thẻ hiện "HH:mm - MM/DD/YYYY" theo giờ địa phương của máy, không đổi theo ngôn ngữ (BR-004)
- Số sao theo số Kudos đã nhận: từ 10 thì 1 sao, từ 20 thì 2 sao, từ 50 thì 3 sao, dưới 10 thì không sao (BR-005)
- Chỉ số cá nhân tính cho Sunner khớp email của tài khoản; không khớp thì mọi số bằng 0 và không phải lỗi (BR-006)
- "Số tim bạn nhận được" là tổng trọng số tim trên Kudos mình gửi, khác với số người tim hiện trên thẻ (BR-007)
- Số Secret Box đã mở là số hộp có thời điểm mở, chưa mở là số hộp chưa có; danh sách quà là 10 hộp mở gần nhất của mọi Sunner (BR-008)
- Vị trí tên trên Spotlight chỉ phụ thuộc id nên ổn định giữa các lần tải (BR-009)
- Đường dẫn chia sẻ là tiền tố cấu hình, "/kudos/", id Kudos; chép xong luôn hiện toast xác nhận (BR-010)
- Dữ liệu của F005 chỉ đọc: người đã đăng nhập đọc được qua các khung nhìn (không `email`, tim chỉ là số đếm), người chưa đăng nhập bị từ chối, app không ghi (BR-011)
- Mỗi khối hiện spinner khi tải, nội dung khi có dữ liệu, "Hiện tại chưa có Kudos nào." khi rỗng (Highlight, 3 Kudos mới nhất), vùng trống khi lỗi (kèm gợi ý "Kéo xuống để tải lại" sau khi đóng popup), nội dung cũ khi làm mới, không hiện gì thêm khi 401 (DEC-001)
- Thẻ Kudos ẩn sao khi dưới 10 Kudos nhận, ẩn chip danh hiệu khi Sunner không có danh hiệu, ẩn hàng hashtag khi không có hashtag, ảnh đại diện luôn là chữ cái đầu (DEC-002)
- Khu thống kê hiện 0 cho mọi số khi tài khoản không khớp Sunner, chỉ hiện huy hiệu "x2" khi hôm nay là ngày đặc biệt, và hiện "Chưa có dữ liệu" khi chưa có hộp quà nào được mở (DEC-003)
- Việc tải của từng khối đi qua: chưa tải, đang tải, có dữ liệu, rỗng, lỗi, lỗi đã đóng popup, đang làm mới, làm mới lỗi, phiên bị từ chối; từ lỗi chỉ tải lại bằng "Thử lại" hoặc kéo để làm mới, đã có dữ liệu thì dữ liệu cũ luôn được giữ; trang đầu của danh sách All Kudos cũng đi qua máy này (SM-001)
- Bảng Spotlight có hai trạng thái nhìn: mặc định 1x, và đã phóng (tới 4x); chụm phóng đi sang đã phóng, nhấn đúp hoặc thu về 1x thì về mặc định (SM-002)
- All Kudos luôn không lọc, xếp theo thời điểm tạo giảm dần, hoà thì theo id; mỗi trang 10 dòng và trang kế gồm các dòng đứng ngay sau thẻ cuối đang hiện theo đúng thứ tự đó (không lặp, không sót khi có Kudos thêm vào); trang trả về ít hơn 10 dòng là hết, không đọc thêm (BR-012)
- Mỗi lần mở màn All Kudos tải lại từ trang đầu và bỏ thẻ cũ; danh sách không giữ lại khi rời màn (về tab Kudos, sang tab khác, đăng xuất); tab Kudos giữ nguyên vị trí cuộn, bộ lọc và trang carousel, không tải lại (BR-013)
- Màn All Kudos hiện: spinner khi tải trang đầu mà chưa có thẻ; các thẻ khi có dữ liệu; "Hiện tại chưa có Kudos nào." khi rỗng; spinner nhỏ ở cuối khi đang tải trang kế; toast lỗi tải khi trang kế lỗi (thẻ giữ nguyên, không hàng thử lại); không thêm gì ở cuối khi đã hết; vùng trống kèm "Kéo xuống để tải lại" khi trang đầu lỗi và đã đóng popup; thẻ cũ khi làm mới; không hiện gì thêm khi 401 (DEC-004)
- Màn All Kudos đóng khi: bấm back trên thanh trên, Back hệ thống hoặc bấm lại tab Kudos (về tab Kudos giữ vị trí); bấm tab khác (sang tab đó); đăng xuất hoặc bấm OK ở hộp thoại phiên hết hạn (về Login). Vào Kudos từ nút nổi "S", ABOUT KUDOS hoặc "Chi tiết" luôn mở tab Kudos, không mở All Kudos (DEC-005)
- Việc tải trang kế của danh sách All Kudos đi qua: chờ (còn trang để tải), đang tải trang kế, đã hết; chỉ tải khi đang chờ; trang kế lỗi thì về chờ kèm một toast lỗi, thẻ giữ nguyên, và cuộn tới cuối lần nữa sẽ tải lại; đã hết thì không tải nữa; làm mới hoặc mở lại đưa về chờ hoặc đã hết theo trang đầu mới (SM-003)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Kudos (màn mới, F005 sở hữu khung màn) | SCR005_Kudos | Header chung, banner "Hệ thống ghi nhận và cảm ơn", ô gửi Kudos, khối HIGHLIGHT KUDOS (hai nút lọc, carousel, "n/m"), SPOTLIGHT BOARD (tổng Kudos, tên, dòng Kudos mới nhất, ô tìm), ALL KUDOS (khu thống kê kèm huy hiệu x2, "Mở quà", 10 Sunner nhận quà, 3 Kudos mới nhất, "View all Kudos"), thanh tab dưới; hoặc spinner, vùng trống kèm "Kéo xuống để tải lại", "Hiện tại chưa có Kudos nào." | Vuốt carousel hoặc bấm nút trước, sau; chọn lọc Hashtag, Phòng ban và bấm hashtag trên thẻ; kéo, chụm, nhấn đúp Spotlight; bấm Copy Link; kéo để làm mới; bấm "View all Kudos" để mở màn All Kudos; bấm các nút chưa có màn thì thấy "Sắp ra mắt"; đổi ngôn ngữ ở header; nút tim trên thẻ do F006 |
| All Kudos (màn mới, F005 sở hữu; tên nháp, mã SCR### cấp lúc promote) | SCR006_AllKudos | Thanh trên ghim (nút back, "All Kudos"), khối tiêu đề ghim "Sun* Annual Awards 2025" / "ALL KUDOS", danh sách thẻ Kudos (cùng kiểu thẻ của tab) mới nhất trước, spinner nhỏ ở cuối danh sách khi đang tải trang kế, thanh tab dưới (Kudos đang chọn), nền key-visual; hoặc spinner trang đầu, vùng trống kèm "Kéo xuống để tải lại", "Hiện tại chưa có Kudos nào." | Cuộn để tải thêm 10 thẻ mỗi lần; kéo để làm mới; thả tim, Copy Link; bấm người gửi, người nhận, thẻ, "Xem chi tiết", hashtag thì thấy "Sắp ra mắt"; back, Back hệ thống hoặc bấm lại tab Kudos để về tab Kudos; bấm tab khác để rời |

Màn theo thiết kế MoMorph [iOS] Sun*Kudos (fO0Kt19sZZ) và dropdown hashtag (V5GRjAdJyb); hành vi bổ sung từ spec web (MaZUn5xHXZ); màn All Kudos theo MoMorph [iOS] Sun*Kudos_All Kudos (j_a2GQWKDJ, 13 hàng spec chỉ có liên kết lớp, không mô tả). Mô tả hầu hết hạng mục iOS để trống nên phần lớn hành vi dựa vào clarifications và spec web. Không mô tả giá trị hình ảnh ở đây; so khớp hình ảnh với Figma do tester thực hiện.

### User Journey

1. Sunner bấm tab Kudos (hoặc nút nổi "S", ABOUT KUDOS, "Chi tiết" trên Home hoặc Awards); màn mở ở đầu trang (giữ bộ lọc và trang carousel đã chọn), lần đầu trong phiên thì mỗi khối hiện spinner rồi nội dung.
2. Sunner thấy banner, rồi khối HIGHLIGHT KUDOS với carousel 5 Kudos nhiều tim nhất; vuốt hoặc bấm nút sau để sang thẻ kế, chỉ báo đổi từ "1/5" sang "2/5".
3. Sunner bấm nút "Hashtag", chọn một hashtag; carousel về thẻ 1 và chỉ còn Kudos có hashtag đó, 3 Kudos mới nhất ở cuối màn cũng thu hẹp theo. Chọn thêm "Phòng ban" thì lọc cả hai (AND). Bấm lại mục đang chọn thì bỏ lọc.
4. Sunner cuộn tới SPOTLIGHT BOARD, thấy tổng Kudos và tên người nhận; chụm để phóng, kéo để dịch, nhấn đúp để về 1x; đọc dòng "08:30PM X đã nhận được một Kudos mới".
5. Sunner cuộn xuống khu thống kê, thấy số Kudos nhận và gửi, số tim nhận được kèm huy hiệu x2 nếu hôm nay là ngày đặc biệt, Secret Box đã mở và chưa mở, rồi 10 Sunner nhận quà mới nhất (chưa có hộp nào mở thì thấy "Chưa có dữ liệu"); bấm "Mở quà" thì thấy "Sắp ra mắt".
6. Sunner xem 3 Kudos mới nhất, bấm Copy Link trên một thẻ; thấy toast "Link copied — ready to share!"; bấm "View all Kudos" để mở màn All Kudos (bước 9).
7. Sunner sang tab khác rồi quay lại: màn giữ vị trí cuộn, bộ lọc và trang carousel; đăng xuất, bấm OK ở hộp thoại phiên hết hạn hoặc mở lại app thì mọi thứ về trạng thái chưa tải.
8. Nếu một khối tải lỗi, popup "Đóng"/"Thử lại" hiện; "Thử lại" chỉ tải lại khối lỗi, "Đóng" để vùng khối đó trống kèm "Kéo xuống để tải lại" và Sunner kéo xuống để tải lại.
9. Sunner ở màn All Kudos thấy thanh trên (back, "All Kudos") và khối "ALL KUDOS" ghim, danh sách Kudos mới nhất trước; cuộn gần cuối thì tải thêm 10 thẻ kèm spinner nhỏ ở cuối, hết Kudos thì dừng.
10. Sunner thả tim hoặc bấm Copy Link trên một thẻ; bấm người gửi, người nhận, thẻ, "Xem chi tiết" hoặc hashtag thì thấy "Sắp ra mắt"; kéo xuống để làm mới từ trang đầu.
11. Sunner bấm back, Back hệ thống hoặc bấm lại tab Kudos để về tab Kudos đúng chỗ cũ (số tim của Kudos vừa thả đã đổi theo); bấm tab khác thì rời All Kudos.
12. Nếu trang đầu tải lỗi, popup "Đóng"/"Thử lại" hiện; nếu một trang sau lỗi, toast "Không tải được dữ liệu. Vui lòng thử lại." hiện, các thẻ đã có vẫn còn và cuộn tới cuối lần nữa sẽ tải lại trang lỗi.

## 7. User Stories

### US001_SeeKudosBoardState — Thấy trạng thái tải của màn Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Biết mỗi khối của màn đang tải, đã có nội dung, rỗng hay lỗi, và tải lại được.
**Business value:** Sunner không bị kẹt trước một màn trống mà không biết lý do hay cách tải lại.

**Acceptance Criteria:**
- [ ] Mở tab Kudos lần đầu trong phiên thì mỗi khối hiện spinner rồi nội dung
- [ ] Một khối lỗi thì chỉ vùng khối đó trống, các khối còn lại vẫn hiện; popup chung có "Đóng" và "Thử lại"
- [ ] "Thử lại" chỉ tải lại khối lỗi; "Đóng" để vùng khối đó hiện "Kéo xuống để tải lại"
- [ ] Không có Kudos nào thì hiện "Hiện tại chưa có Kudos nào." và không có popup
- [ ] Kéo để làm mới tải lại các khối mà vẫn giữ nội dung cũ trong lúc tải
- [ ] Phiên bị từ chối (401) thì không có popup lỗi; hộp thoại phiên hết hạn của F001 hiện lên

### US002_BrowseHighlightKudos — Xem Highlight Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Xem 5 Kudos được yêu thích nhất và đọc từng thẻ.
**Business value:** Những lời ghi nhận nổi bật được nhiều người biết tới, khuyến khích văn hoá cảm ơn.

**Acceptance Criteria:**
- [ ] Carousel có tối đa 5 thẻ theo thứ tự số tim giảm dần, hoà thì mới hơn trước
- [ ] Chỉ báo "n/m" đổi theo thẻ đang xem; nút trước vô hiệu ở thẻ đầu, nút sau vô hiệu ở thẻ cuối
- [ ] Thẻ hiện người gửi, người nhận kèm mã phòng ban, số sao và chip danh hiệu, thời gian "HH:mm - MM/DD/YYYY", tiêu đề, nội dung, hashtag, số tim
- [ ] Bấm người gửi, người nhận hoặc thẻ thì thấy "Sắp ra mắt"

### US003_ExploreSpotlightBoard — Khám phá Spotlight board

**Actor:** Sunner đã đăng nhập
**Goal:** Xem tổng Kudos, tên những người đã nhận Kudos và Kudos mới nhất trên một bảng kéo, thu phóng được.
**Business value:** Cho thấy quy mô và nhịp độ ghi nhận của cả công ty.

**Acceptance Criteria:**
- [ ] Bảng hiện tổng số Kudos và tên người nhận ở vị trí không đổi giữa các lần tải
- [ ] Chụm để phóng tới 4x, kéo để dịch khi đã phóng, nhấn đúp để về 1x
- [ ] Ở 1x vuốt dọc vẫn cuộn cả màn
- [ ] Dòng "08:30PM X đã nhận được một Kudos mới" theo Kudos mới nhất; ô tìm Sunner hiện "Sắp ra mắt"

### US004_SeePersonalKudosStats — Xem chỉ số cá nhân và người nhận quà

**Actor:** Sunner đã đăng nhập
**Goal:** Xem mình đã nhận, gửi bao nhiêu Kudos, được bao nhiêu tim, có bao nhiêu Secret Box, và ai vừa nhận quà.
**Business value:** Sunner thấy đóng góp của mình được ghi nhận bằng con số cụ thể.

**Acceptance Criteria:**
- [ ] Hiện số Kudos nhận, Kudos gửi, số tim nhận được (tổng trọng số), Secret Box đã mở và chưa mở
- [ ] Tài khoản không khớp Sunner nào thì mọi số hiện 0, không lỗi
- [ ] Huy hiệu "x2" chỉ hiện khi hôm nay là ngày đặc biệt
- [ ] Danh sách có tối đa 10 Sunner nhận quà mở gần nhất, tên quà theo ngôn ngữ; chưa có hộp nào mở thì hiện "Chưa có dữ liệu"; "Mở quà" hiện "Sắp ra mắt"

### US005_SeeNewestKudos — Xem 3 Kudos mới nhất

**Actor:** Sunner đã đăng nhập
**Goal:** Đọc 3 Kudos mới nhất và biết còn nhiều hơn nữa.
**Business value:** Sunner theo dõi được những lời cảm ơn vừa mới gửi.

**Acceptance Criteria:**
- [ ] Hiện tối đa 3 Kudos mới nhất, theo bộ lọc đang chọn
- [ ] "View all Kudos" mở màn All Kudos

### US006_FilterKudos — Lọc Kudos theo hashtag và phòng ban

**Actor:** Sunner đã đăng nhập
**Goal:** Thu hẹp Highlight và 3 Kudos mới nhất theo hashtag hoặc phòng ban người nhận.
**Business value:** Sunner tìm nhanh những Kudos mình quan tâm.

**Acceptance Criteria:**
- [ ] Chọn hashtag hoặc phòng ban thì Highlight và 3 Kudos mới nhất thu hẹp theo (AND khi chọn cả hai), Spotlight và chỉ số không đổi
- [ ] Bấm lại mục đang chọn thì bỏ lọc; đổi lọc thì carousel về trang 1
- [ ] Bấm một hashtag trên thẻ thì đặt lọc hashtag đó
- [ ] Dropdown đang mở thì Back chỉ đóng dropdown

### US007_CopyKudosLink — Chép link một Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Chép đường dẫn của một Kudos để gửi cho người khác.
**Business value:** Việc chia sẻ một lời ghi nhận chỉ mất một lần bấm.

**Acceptance Criteria:**
- [ ] Bấm Copy Link thì clipboard chứa "tiền tố cấu hình + /kudos/ + id"
- [ ] Luôn hiện toast "Link copied — ready to share!" bằng ngôn ngữ đang chọn
- [ ] Copy Link trên màn All Kudos chép và báo đúng như ở tab Kudos

### US008_TryUnbuiltAction — Bấm thao tác chưa có màn

**Actor:** Sunner đã đăng nhập
**Goal:** Biết thao tác mình bấm chưa sẵn sàng thay vì tưởng app bị lỗi.
**Business value:** Màn không có nút "chết"; người dùng hiểu đó là tính năng sắp tới.

**Acceptance Criteria:**
- [ ] Bấm ô gửi Kudos, người gửi, người nhận, thẻ, "Xem chi tiết", ô tìm Sunner, "Mở quà" đều hiện "Sắp ra mắt" (trên màn All Kudos: người gửi, người nhận, thẻ, "Xem chi tiết" và hashtag, xem US009)
- [ ] Màn không đổi, bấm liên tiếp không xếp chồng thông báo

### US009_BrowseAllKudos — Xem toàn bộ Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Xem toàn bộ Kudos, mới nhất trước, và cuộn để tải thêm.
**Business value:** Sunner đọc hết những lời ghi nhận trong công ty, không dừng ở 3 Kudos mới nhất.

**Acceptance Criteria:**
- [ ] Bấm "View all Kudos" thì mở màn All Kudos; thanh tab dưới vẫn chọn Kudos, header của vỏ không hiện; thanh trên "All Kudos" và khối tiêu đề "ALL KUDOS" luôn ghim, chỉ thẻ cuộn
- [ ] Hiện 10 Kudos mới nhất trước; cuộn gần cuối thì tải 10 thẻ kế kèm spinner nhỏ ở cuối; hết Kudos thì dừng và không tải nữa
- [ ] Danh sách luôn không lọc: bộ lọc của tab không tác động, bấm hashtag trên thẻ chỉ hiện "Sắp ra mắt" và không đổi bộ lọc của tab
- [ ] Thả hoặc bỏ tim ở một thẻ thì cùng Kudos ở tab Kudos đổi theo ngay; Copy Link chép link và hiện toast
- [ ] Bấm người gửi, người nhận, thẻ hoặc "Xem chi tiết" thì hiện "Sắp ra mắt"

### US010_LeaveAllKudos — Rời màn All Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Quay lại tab Kudos đúng chỗ đang xem, hoặc sang tab khác.
**Business value:** Đi xem toàn bộ Kudos không làm mất vị trí Sunner đang đọc ở tab Kudos.

**Acceptance Criteria:**
- [ ] Nút back trên thanh trên, Back hệ thống hoặc bấm lại tab Kudos đều về tab Kudos đúng vị trí cuộn, bộ lọc và trang carousel trước đó, tab không tải lại
- [ ] Bấm tab khác thì sang tab đó; bấm tab Kudos sau đó vào tab Kudos, không vào All Kudos
- [ ] Mở lại All Kudos thì tải lại từ trang đầu và ở đầu danh sách

### US011_SeeAllKudosLoadState — Thấy trạng thái tải của màn All Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Biết danh sách All Kudos đang tải, rỗng hay lỗi, và tải lại được.
**Business value:** Sunner không bị kẹt trước một danh sách trống hay đứng im mà không biết lý do hay cách tải lại.

**Acceptance Criteria:**
- [ ] Trang đầu đang tải thì hiện spinner; tải xong thì hiện thẻ
- [ ] Trang đầu lỗi thì hiện popup "Đóng"/"Thử lại"; "Thử lại" tải lại trang đầu; "Đóng" để vùng danh sách trống kèm "Kéo xuống để tải lại"
- [ ] Trang sau lỗi thì giữ các thẻ đã có và hiện toast lỗi tải, không popup, không hàng thử lại; cuộn tới cuối lần nữa tải lại trang lỗi
- [ ] Kéo để làm mới tải lại từ trang đầu mà thẻ cũ vẫn hiện trong lúc tải
- [ ] Không có Kudos nào thì hiện "Hiện tại chưa có Kudos nào." và không có popup
- [ ] Phiên bị từ chối (401) thì không có popup lỗi; hộp thoại phiên hết hạn của F001 hiện lên

## 8. Scenarios

### US001_SeeKudosBoardState — Happy Path

**Given** Sunner đã đăng nhập và chưa mở tab Kudos trong phiên, **When** bấm tab Kudos, **Then** mỗi khối hiện spinner rồi nội dung của mình.

### US001_SeeKudosBoardState — Error: một khối tải lỗi, đóng popup rồi kéo để làm mới

**Given** khối 3 Kudos mới nhất tải lỗi còn các khối khác thành công, **When** Sunner bấm "Đóng" rồi kéo xuống, **Then** vùng 3 Kudos mới nhất trống kèm "Kéo xuống để tải lại" cho tới khi tải được, các khối còn lại giữ nguyên.

### US001_SeeKudosBoardState — Error: không có Kudos nào

**Given** bảng Kudos rỗng, **When** màn tải xong, **Then** Highlight và 3 Kudos mới nhất hiện "Hiện tại chưa có Kudos nào." và không có popup.

### US001_SeeKudosBoardState — Error: phiên hết hạn

**Given** máy chủ trả 401 và phiên bị xác nhận hết hạn, **When** màn đang tải, **Then** không có popup lỗi và hộp thoại phiên hết hạn của F001 hiện lên.

### US002_BrowseHighlightKudos — Happy Path

**Given** DB có từ 5 Kudos, **When** Sunner mở màn, **Then** carousel hiện "1/5", đúng 5 thẻ theo số tim giảm dần; bấm nút sau thì sang thẻ 2 và chỉ báo thành "2/5".

### US002_BrowseHighlightKudos — Error: chỉ có 3 Kudos

**Given** DB chỉ có 3 Kudos, **When** Sunner mở màn, **Then** carousel hiện 3 thẻ với chỉ báo "1/3" và nút sau vô hiệu ở thẻ thứ 3.

### US003_ExploreSpotlightBoard — Happy Path

**Given** bảng đã hiện ở 1x, **When** Sunner chụm hai ngón để phóng rồi kéo, **Then** bảng phóng và dịch theo; nhấn đúp thì về 1x.

### US003_ExploreSpotlightBoard — Error: chưa có Kudos nào

**Given** chưa có Kudos nào, **When** Sunner mở màn, **Then** bảng hiện tổng 0 và không có tên, dòng "đã nhận được một Kudos mới" ẩn.

### US004_SeePersonalKudosStats — Happy Path

**Given** email tài khoản khớp một Sunner đã nhận 12 Kudos, **When** Sunner mở màn, **Then** số Kudos nhận hiện 12 cùng các số khác của Sunner đó.

### US004_SeePersonalKudosStats — Error: tài khoản không khớp Sunner nào

**Given** email tài khoản không có trong bảng Sunner, **When** Sunner mở màn, **Then** mọi số cá nhân hiện 0 và không có popup lỗi; 10 Sunner nhận quà vẫn hiện.

### US004_SeePersonalKudosStats — Error: chưa có hộp quà nào được mở

**Given** chưa có hộp quà nào có thời điểm mở, **When** Sunner mở màn, **Then** tiêu đề "10 SUNNER NHẬN QUÀ MỚI NHẤT" còn đó và hiện "Chưa có dữ liệu" thay cho danh sách, không popup.

### US005_SeeNewestKudos — Happy Path

**Given** DB có hơn 3 Kudos, **When** Sunner mở màn, **Then** hiện đúng 3 Kudos mới nhất; bấm "View all Kudos" thì mở màn All Kudos (xem US009).

### US005_SeeNewestKudos — Error: bộ lọc không có kết quả

**Given** Sunner chọn hashtag chưa có Kudos nào, **When** bộ lọc áp dụng, **Then** vùng 3 Kudos mới nhất hiện "Hiện tại chưa có Kudos nào.".

### US006_FilterKudos — Happy Path

**Given** Highlight đang ở trang 3, **When** Sunner chọn hashtag "Dedicated" trong dropdown, **Then** carousel về trang 1 và chỉ còn Kudos có hashtag đó; 3 Kudos mới nhất cũng thu hẹp.

### US006_FilterKudos — Error: bấm lại để bỏ lọc và Back khi dropdown mở

**Given** hashtag "Dedicated" đang được chọn, **When** Sunner mở dropdown rồi bấm lại mục đó, **Then** bộ lọc được bỏ; nếu Sunner bấm Back khi dropdown đang mở thì chỉ dropdown đóng, bộ lọc và tab giữ nguyên.

### US007_CopyKudosLink — Happy Path

**Given** thẻ Kudos có id "k-1" và tiền tố cấu hình "https://host", **When** Sunner bấm Copy Link, **Then** clipboard chứa "https://host/kudos/k-1" và toast "Link copied — ready to share!" hiện.

### US007_CopyKudosLink — Error: toast đang hiện khi bấm tiếp

**Given** toast "Sắp ra mắt" đang hiện, **When** Sunner bấm Copy Link, **Then** link vẫn được chép và toast xác nhận Copy Link vẫn hiện (không bị bỏ rơi).

### US008_TryUnbuiltAction — Happy Path

**Given** Sunner đang xem màn Kudos, **When** bấm "Mở quà", **Then** toast "Sắp ra mắt" hiện và màn không đổi.

### US008_TryUnbuiltAction — Error: bấm liên tiếp

**Given** toast "Sắp ra mắt" đang hiện, **When** Sunner bấm tiếp ô gửi Kudos, **Then** không xếp thêm toast chồng lên nhau.

### US009_BrowseAllKudos — Happy Path

**Given** DB có 25 Kudos, **When** Sunner bấm "View all Kudos" rồi cuộn xuống tới cuối, **Then** màn All Kudos hiện 10 thẻ mới nhất trước, gần cuối thì tải thêm 10 thẻ, rồi 5 thẻ còn lại, sau đó không tải nữa.

### US009_BrowseAllKudos — Error: bộ lọc của tab không tác động

**Given** Sunner đã chọn hashtag "Dedicated" ở tab Kudos, **When** mở All Kudos và bấm một hashtag trên thẻ, **Then** danh sách vẫn hiện mọi Kudos, toast "Sắp ra mắt" hiện và bộ lọc của tab giữ nguyên.

### US009_BrowseAllKudos — Error: tim đồng bộ với tab Kudos

**Given** cùng một Kudos có ở Highlight và ở All Kudos, **When** Sunner thả tim ở All Kudos rồi bấm lại tab Kudos, **Then** số tim và màu tim của Kudos đó ở Highlight đã đổi theo.

### US010_LeaveAllKudos — Happy Path

**Given** Sunner đã cuộn tab Kudos tới Spotlight và chọn hashtag, rồi mở All Kudos, **When** bấm nút back (hoặc Back hệ thống, hoặc bấm lại tab Kudos), **Then** về tab Kudos đúng vị trí cuộn, bộ lọc và trang carousel cũ, không hiện spinner tải lại.

### US010_LeaveAllKudos — Error: sang tab khác rồi quay lại

**Given** Sunner đang ở All Kudos, **When** bấm tab Awards rồi bấm tab Kudos, **Then** thấy tab Kudos (không phải All Kudos); bấm "View all Kudos" lần nữa thì All Kudos tải lại từ trang đầu.

### US011_SeeAllKudosLoadState — Happy Path

**Given** Sunner vừa mở All Kudos, **When** trang đầu đang tải, **Then** spinner hiện ở vùng danh sách; tải xong thì thẻ hiện, thanh trên và khối tiêu đề vẫn ở nguyên chỗ.

### US011_SeeAllKudosLoadState — Error: trang đầu lỗi, đóng popup rồi kéo để làm mới

**Given** trang đầu tải lỗi, **When** Sunner bấm "Đóng" rồi kéo xuống, **Then** vùng danh sách trống kèm "Kéo xuống để tải lại" cho tới khi tải được từ trang đầu.

### US011_SeeAllKudosLoadState — Error: trang sau lỗi

**Given** Sunner đã thấy 10 thẻ và trang kế tải lỗi, **When** toast lỗi hiện rồi Sunner cuộn rời và tới cuối lần nữa, **Then** các thẻ cũ giữ nguyên, không có popup, và trang lỗi được tải lại.

### US011_SeeAllKudosLoadState — Error: không có Kudos nào

**Given** bảng Kudos rỗng, **When** Sunner mở All Kudos, **Then** vùng danh sách hiện "Hiện tại chưa có Kudos nào." và không có popup.

### US011_SeeAllKudosLoadState — Error: phiên hết hạn

**Given** máy chủ trả 401 và phiên bị xác nhận hết hạn, **When** trang đầu hoặc một trang sau đang tải, **Then** không có popup lỗi và hộp thoại phiên hết hạn của F001 hiện lên.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Một khối tải lỗi, các khối khác thành công | Chỉ vùng khối lỗi trống; popup chung hiện; Thử lại chỉ tải lại khối lỗi | "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại" |
| Đóng popup lỗi khi khối chưa có dữ liệu | Popup tắt; vùng khối đó trống | "Kéo xuống để tải lại" |
| Kéo để làm mới lỗi khi đã có dữ liệu | Giữ nội dung cũ; popup chung hiện; sau Đóng vẫn là nội dung cũ, không vùng trống | "Không tải được dữ liệu. Vui lòng thử lại." |
| Bảng Kudos rỗng hoặc bộ lọc không có kết quả | Highlight và 3 Kudos mới nhất hiện trạng thái rỗng, không popup; Spotlight và chỉ số vẫn hiện | "Hiện tại chưa có Kudos nào." |
| Có ít hơn 5 Kudos trong Highlight | Carousel hiện đúng số thẻ, chỉ báo "n/m" theo số thẻ thật | "None — silent handling" |
| Đổi bộ lọc trong lúc Highlight đang tải lại | Kết quả của bộ lọc cũ bị bỏ, chỉ kết quả bộ lọc mới được hiện | "None — silent handling" |
| Tài khoản không khớp Sunner nào | Mọi số cá nhân bằng 0, không lỗi; các khối khác bình thường | "None — silent handling" |
| Người nhận có đúng 9 hoặc 10 Kudos | 9 thì không sao, 10 thì 1 sao (tương tự 19/20, 49/50) | "None — silent handling" |
| Chưa có hộp quà nào được mở | Giữ tiêu đề danh sách quà, hiện "Chưa có dữ liệu"; không popup | "Chưa có dữ liệu" |
| Sunner không có danh hiệu | Ẩn chip danh hiệu; mã phòng ban và sao vẫn hiện | "None — silent handling" |
| Gọi thẳng máy chủ để đọc hồ sơ Sunner hoặc tim của người khác | Máy chủ từ chối hoặc chỉ trả dòng của chính mình; không khung nhìn nào có `email` | "None — chỉ xảy ra ngoài app" |
| Kudos không có hashtag | Ẩn hàng hashtag trên thẻ; Kudos đó không xuất hiện khi lọc theo bất kỳ hashtag | "None — silent handling" |
| Bấm Copy Link trong lúc toast khác đang hiện | Link vẫn được chép, toast xác nhận hiện (không bị bỏ qua) | "Link copied — ready to share!" |
| Android 13+ hiện khung xác nhận clipboard của hệ thống | Toast của app vẫn hiện (chấp nhận trùng) | "Link copied — ready to share!" |
| Chụm phóng hoặc kéo Spotlight khi ở 1x | Cuộn dọc cả màn vẫn hoạt động; chỉ khi đã phóng thì kéo mới dịch bảng | "None — silent handling" |
| Rời tab Kudos rồi quay lại | Giữ vị trí cuộn, bộ lọc, trang carousel; không tải lại | "None — silent handling" |
| Máy chủ trả 401 lúc tải | Phiên xác nhận bị từ chối: không popup, F001 hiện hộp thoại phiên hết hạn | Hộp thoại phiên hết hạn của F001 |
| Sunner chưa đăng nhập đọc dữ liệu | DB trả 0 dòng (không lỗi) | "None — silent handling" |
| Tên Sunner rất dài hoặc chữ EN/JA dài hơn VN | Tên bị cắt gọn trên thẻ, bố cục không vỡ | "None — silent handling" |
| All Kudos: trang đầu tải lỗi | Popup chung hiện; Thử lại tải lại trang đầu; sau Đóng vùng danh sách trống | "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại"; sau Đóng: "Kéo xuống để tải lại" |
| All Kudos: một trang sau tải lỗi | Giữ các thẻ đã có; hiện toast qua toast chung; không popup, không hàng thử lại; cuộn tới cuối lần nữa tải lại đúng trang lỗi | "Không tải được dữ liệu. Vui lòng thử lại." (toast) |
| All Kudos: trang sau lỗi rồi lại lỗi | Mỗi lần cuộn tới cuối là một lần tải lại; toast cùng chữ đang hiện thì bỏ qua, không xếp chồng | "Không tải được dữ liệu. Vui lòng thử lại." (toast) |
| All Kudos: tổng số Kudos là bội của 10 | Trang cuối đủ 10 thẻ; một lần đọc nữa trả 0 dòng thì dừng, không hiện gì thêm | "None — silent handling" |
| All Kudos: có Kudos mới thêm vào trong lúc đang cuộn | Trang kế vẫn nối đúng sau thẻ cuối (không lặp, không sót); Kudos mới hơn chỉ hiện khi mở lại hoặc kéo để làm mới | "None — silent handling" |
| All Kudos: kéo để làm mới khi đang tải trang kế | Việc tải trang kế bị huỷ; tải lại từ trang đầu, thẻ cũ vẫn hiện cho tới khi có kết quả | "None — silent handling" |
| All Kudos: mở lại màn sau khi đã rời | Thẻ cũ bỏ, spinner trang đầu, ở đầu danh sách | "None — silent handling" |
| All Kudos: thả tim cho Kudos cũng có ở Highlight hoặc 3 Kudos mới nhất | Số tim và màu tim đổi ngay ở mọi nơi hiện Kudos đó; lỗi tim thì toast lỗi của F006 | Toast lỗi tim của F006 |
| All Kudos: bấm hashtag trên thẻ | Chỉ hiện toast; không lọc, không đổi bộ lọc của tab | "Sắp ra mắt" |
| All Kudos: bấm lại tab Kudos, Back hệ thống hoặc nút back | Về tab Kudos đúng vị trí cũ; tab không tải lại | "None — silent handling" |
| All Kudos: máy chủ trả 401 khi tải một trang | Phiên xác nhận bị từ chối: không popup, giữ thẻ đã có, F001 hiện hộp thoại phiên hết hạn | Hộp thoại phiên hết hạn của F001 |

## 10. Edge Behaviours to Verify

- **FR-001** → Sau khi dựng DB, các bảng Kudos, Sunner, hashtag, bảng nối, Secret Box và khung nhìn đọc đều tồn tại, có dữ liệu seed
- **FR-005** → Thẻ Kudos có đủ người gửi, người nhận, phòng ban, số Kudos đã nhận, hashtag, số tim trong một lần đọc
- **FR-007** → Thêm Kudos có nội dung trống hoặc người gửi trùng người nhận bị DB từ chối
- **FR-008** → Sau khi chạy migration, bảng Kudos có chỉ mục `(created_at giảm dần, id)`; đọc một trang theo con trỏ trả đúng thứ tự, kể cả khi nhiều Kudos cùng thời điểm tạo
- **FR-101** → Từ Home bấm nút nổi "S" hoặc "Chi tiết" của khối Kudos thì tab Kudos mở ở đầu trang
- **FR-102** → Chọn hashtag, sang tab khác rồi quay lại: bộ lọc và vị trí cuộn còn nguyên
- **FR-103** → Bấm "View all Kudos" thì mở All Kudos; thanh tab dưới vẫn chọn Kudos, header của vỏ không hiện, thanh trên có nút back và "All Kudos"
- **FR-104** → Từ All Kudos bấm nút back, Back hệ thống hoặc bấm lại tab Kudos đều về tab Kudos đúng vị trí cuộn, bộ lọc và trang carousel; bấm tab Awards thì sang Awards và bấm tab Kudos sau đó vào tab Kudos
- **FR-203** → Làm một khối lỗi thì chỉ khối đó trống và popup có Đóng, Thử lại; Thử lại không tải lại khối đã thành công
- **FR-210** → Chỉ báo "n/m" đổi theo thẻ; nút trước vô hiệu ở thẻ đầu, nút sau vô hiệu ở thẻ cuối
- **FR-212** → Một Kudos tạo lúc 10:00 ngày 30/10/2025 hiện "10:00 - 10/30/2025" ở múi giờ máy
- **FR-213** → Người nhận có 9, 10, 19, 20, 49, 50 Kudos hiện 0, 1, 1, 2, 2, 3 sao
- **FR-221** → Tải lại màn hai lần với cùng dữ liệu thì tên Spotlight ở cùng vị trí
- **FR-222** → Ở 1x vuốt dọc cuộn cả màn; phóng rồi kéo thì bảng dịch; nhấn đúp về 1x
- **FR-231** → Đăng nhập bằng tài khoản không có trong bảng Sunner thì mọi số cá nhân bằng 0
- **FR-232** → Số tim nhận được bằng tổng trọng số, khác số người tim hiện trên thẻ
- **FR-234** → Danh sách quà có đúng 10 dòng, mở gần nhất trước, tên quà đổi theo ngôn ngữ; chưa có hộp nào mở thì thấy "Chưa có dữ liệu"
- **FR-241** → Bấm "View all Kudos" mở màn All Kudos, không hiện "Sắp ra mắt"
- **FR-252** → Chọn cả hashtag và phòng ban thì chỉ còn Kudos thoả cả hai; đổi lọc thì carousel về "1/m"
- **FR-254** → Mở dropdown rồi bấm Back: chỉ dropdown đóng
- **FR-261** → Bấm Copy Link luôn thấy toast, kể cả trên Android 13 trở lên
- **FR-270** → Cuộn danh sách All Kudos: thanh trên và khối tiêu đề "ALL KUDOS" đứng yên, chỉ thẻ cuộn
- **FR-271** → Mở All Kudos lần hai thì thẻ cũ không còn, spinner hiện rồi trang đầu tải lại ở đầu danh sách; bộ lọc đang chọn ở tab không làm đổi danh sách
- **FR-272** → Với 25 Kudos: 10 thẻ, cuộn gần cuối thêm 10, rồi 5, sau đó không tải nữa; thứ tự mới nhất trước; thêm một Kudos giữa hai lần tải trang không làm lặp hay sót thẻ
- **FR-273** → Ép lỗi trang đầu: popup có Đóng, Thử lại; sau Đóng thấy "Kéo xuống để tải lại"
- **FR-274** → Ép lỗi trang sau: thấy toast lỗi tải, thẻ cũ còn, không popup, không hàng thử lại; cuộn tới cuối lần nữa tải lại trang lỗi
- **FR-275** → Kéo xuống để làm mới: thẻ cũ còn trong lúc tải, xong thì chỉ còn 10 thẻ đầu
- **FR-276** → Bảng Kudos rỗng: thấy "Hiện tại chưa có Kudos nào." và không popup
- **FR-277** → Thả tim ở All Kudos rồi về tab Kudos: số tim và màu tim của cùng Kudos đã đổi; Copy Link luôn có toast
- **FR-278** → Bấm hashtag, người gửi, người nhận, thẻ, "Xem chi tiết" ở All Kudos chỉ hiện "Sắp ra mắt", bộ lọc của tab không đổi
- **FR-402** → Mọi nút chưa có màn đều hiện "Sắp ra mắt" và không rời màn
- **FR-601** → Người chưa đăng nhập bị từ chối; người đã đăng nhập không đọc được `email` Sunner hay dòng tim của người khác (không bảng nào, không khung nhìn nào trả ra); app không ghi được vào bảng của F005

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Dữ liệu thiết kế nhập từ MoMorph V1, chưa đối chiếu lại với Figma, không có PNG (chỉ SVG), và hầu hết mô tả hạng mục iOS để trống; màn All Kudos (j_a2GQWKDJ) chỉ có 13 hàng spec liên kết lớp, không mô tả | Chữ, bố cục hoặc hành vi có thể lệch thiết kế mới nhất; tester so khớp ảnh yếu hơn Awards | [UNVERIFIED] |
| RISK-02 | risk | Bản EN/JA của chuỗi Kudos (khoảng 40 khoá, lần đầu dùng số nhiều) và tên quà do agent soạn, chưa có người bản ngữ duyệt | Người dùng EN/JA có thể thấy câu chữ chưa tự nhiên | [UNVERIFIED] |
| RISK-03 | risk | Khối thống kê và 10 Sunner nhận quà dựa trên dữ liệu seed theo tên Figma; không có dữ liệu thật hay quy tắc nghiệp vụ cho Secret Box | Số liệu chỉ có ý nghĩa với dữ liệu seed | [INFERRED] |
| RISK-04 | risk | Spotlight kéo, thu phóng nằm trong màn cuộn dọc; cử chỉ có thể tranh nhau ở một số máy | Người dùng có thể thấy bảng không phản hồi hoặc màn giật | [INFERRED] |
| RISK-05 | risk | Thứ hạng Highlight tính theo số người tim; vào ngày đặc biệt trọng số x2 không đổi thứ hạng nên số trên thẻ và "Số tim bạn nhận được" có thể khác nhau | Người dùng có thể thắc mắc vì hai con số tim khác nhau | [EXPECTED] (đã chốt trong clarifications) |
| RISK-06 | risk | Bảng tim đầu tiên là bảng ghi và chính sách theo từng người dùng đầu tiên của app; email Google khớp email seed là đủ để khớp hồ sơ Sunner (không có giới hạn tên miền) | Ai có tài khoản Google trùng email seed đều thấy chỉ số của hồ sơ đó; cần chốt việc phân quyền theo từng người dùng (xem D018 và F006) | [UNVERIFIED] |
| RISK-07 | risk | Android 13+ tự hiện khung xác nhận clipboard nên toast của app bị trùng | Người dùng thấy hai thông báo cho một lần chép | [EXPECTED] (đã chấp nhận) |
| RISK-08 | risk | Khung nhìn chạy bằng quyền chủ sở hữu bỏ qua RLS của bảng gốc (D019): thêm nhầm cột `email` hay `user_id` vào khung nhìn là lộ dữ liệu | Lộ email Sunner hoặc ai đã tim gì cho mọi tài khoản đăng nhập | [EXPECTED] (pgTAP kiểm danh sách cột và quyền đọc bảng gốc) |
| RISK-09 | risk | Màn All Kudos đọc trang theo con trỏ `(created_at, id)` trên `kudos_feed`; mốc thời gian của con trỏ phải đúng tới micro giây, nên một lỗi mã hoá mốc (làm tròn, múi giờ) làm trang kế lặp hoặc sót thẻ ở chỗ nối trang | Thẻ lặp hoặc thiếu ở ranh giới trang | [INFERRED] (kiểm bằng dữ liệu có nhiều Kudos cùng thời điểm tạo, SC-009) |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F001_SunnerAuthentication | feature | Giữ lớp vỏ có tab Kudos, Back, vị trí cuộn trong phiên, đặt lại khi đăng xuất, kiểm tra phiên và hộp thoại phiên hết hạn khi 401, chỗ hiện toast chung cho "Sắp ra mắt" và Copy Link (toast mới thay toast đang hiện, cùng chữ bỏ qua); mở và rời màn con All Kudos, ẩn header của vỏ khi màn này mở | FR-101, FR-102, FR-103, FR-104, FR-274, FR-402, FR-602, FR-261 |
| F002_DisplayLanguage | feature | Ngôn ngữ đang chọn, chuỗi VN/EN/JA của màn Kudos và màn All Kudos (tiêu đề "All Kudos" giữ tiếng Anh; toast lỗi trang kế dùng lại chuỗi lỗi tải có sẵn; nhãn nút back dùng chuỗi back có sẵn), ô chọn ngôn ngữ trên header | FR-401, FR-211, FR-274 |
| F003_HomeEventOverview | feature | Header chung, thanh tab dưới, kiểu spinner, popup lỗi và gợi ý tải lại dùng lại; nút nổi "S", ABOUT KUDOS, "Chi tiết" trên Home là lối vào | FR-101, FR-203, FR-201, FR-273 |
| F004_AwardCatalog | feature | "Chi tiết" của khối Kudos trên Awards là một lối vào | FR-101 |
| F006_KudosHeart | feature | Bảng tim và ngày đặc biệt mà khung nhìn đọc số tim, "mình đã tim", "Kudos do mình gửi", "Số tim bạn nhận được" và cờ `is_special_day` cần; nút tim trên thẻ; dữ liệu tim dùng chung giữa tab Kudos và màn All Kudos | FR-005, FR-211, FR-232, FR-233, FR-277 |
| Supabase local stack | infrastructure | Lưu các bảng, khung nhìn, chính sách đọc và dữ liệu seed | FR-001, FR-005, FR-008, FR-272, FR-601 |
| Cấu hình tiền tố đường dẫn chia sẻ | config | Host thật được cung cấp sau; cần để ghép đường dẫn Copy Link | FR-260, BR-010 |
| Tên Sunner, Kudos mẫu và quà từ Figma | data | Nguồn dữ liệu seed cho Sunner, Kudos, hashtag, Secret Box | FR-002, FR-006 |
| Biểu tượng và ảnh của màn Kudos (tim, copy, sao, logo KUDOS, banner) | data | Chưa có trong app, cần xuất từ Figma | FR-201, FR-211 |
| Thiết kế MoMorph [iOS] Sun*Kudos_All Kudos (j_a2GQWKDJ) | data | Nguồn bố cục của màn All Kudos (thanh trên, khối tiêu đề, danh sách thẻ, nền key-visual); dữ liệu V1, chưa đối chiếu lại với Figma, không có PNG | FR-103, FR-270 |

## 13. Configuration

```text
HIGHLIGHT_MAX_CARDS = 5            # số Kudos tối đa trong carousel Highlight (BR-001)
NEWEST_KUDOS_COUNT = 3             # số Kudos mới nhất hiện cuối màn (BR-002)
GIFT_RECIPIENTS_COUNT = 10         # số Sunner nhận quà mới nhất trong danh sách (BR-008)
SPOTLIGHT_MAX_NAMES = 100          # số tên tối đa trên Spotlight (D004)
SPOTLIGHT_ZOOM_RANGE = 1x..4x      # khoảng thu phóng của Spotlight (FR-222)
STAR_THRESHOLDS = 10, 20, 50       # số Kudos nhận để được 1, 2, 3 sao (BR-005)
CARD_TIME_FORMAT = HH:mm - MM/DD/YYYY   # định dạng thời gian trên thẻ, giờ địa phương (BR-004)
FALLBACK_LANGUAGE = VN             # ngôn ngữ dùng khi thiếu bản dịch (FR-401)
ALL_KUDOS_PAGE_SIZE = 10           # số thẻ mỗi lần tải ở màn All Kudos (BR-012, FR-272)
ALL_KUDOS_LOAD_AHEAD = 3           # tải trang kế khi còn tối đa 3 thẻ nữa là tới cuối danh sách [INFERRED] (FR-272)
```
