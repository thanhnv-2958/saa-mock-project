---
status: draft
authored_by: takumi
created: 2026-12-11
lang: vi
fcode: F005
---

**Priority**: P0
**Type**: mixed

## 1. Overview

**Problem:** Sunner muốn biết đồng nghiệp đang ghi nhận và cảm ơn nhau những gì: Kudos nào được yêu thích nhất, ai vừa nhận Kudos, mình đã nhận và gửi bao nhiêu, ai vừa nhận quà Secret Box. Tab Kudos hiện chỉ báo "Sắp ra mắt" nên chưa có nơi nào để xem. Sau khi có tab, Sunner mới chỉ thấy 3 Kudos mới nhất nên chưa duyệt hết được các Kudos đã gửi. Thẻ lại cắt nội dung và hashtag, nên chưa đọc trọn một lời cảm ơn hay xem ảnh đính kèm của nó.
**Solution:** Một màn Kudos ở tab Kudos của lớp vỏ đã đăng nhập, dùng dữ liệu thật từ Supabase, gồm: Highlight (top 5 Kudos nhiều tim nhất, carousel), Spotlight board (tổng Kudos và tên người nhận, kéo và thu phóng được), chỉ số cá nhân kèm 10 Sunner nhận quà mới nhất, và 3 Kudos mới nhất kèm nút "View all Kudos" mở màn All Kudos (toàn bộ Kudos, mới nhất trước, cuộn vô hạn mỗi lần 10 thẻ, không lọc). Hai bộ lọc Hashtag và Phòng ban thu hẹp Highlight và 3 Kudos mới nhất; mỗi thẻ có nút Copy Link để chép đường dẫn chia sẻ. Bấm thân thẻ hoặc "Xem chi tiết" mở màn chi tiết Kudo (màn con của tab Kudos): đọc theo id, hiện đủ nội dung và mọi hashtag, tối đa 5 ảnh xem được toàn màn hình, thả tim và chép link ngay tại đó. Kudos có thể do người gửi ẩn danh: mọi thẻ khi đó chỉ hiện tên ẩn danh và máy chủ không bao giờ trả danh tính người gửi. Nội dung Kudos có thể mang định dạng (đậm, nghiêng, gạch ngang, danh sách số, trích dẫn, liên kết, nhắc tên) do F007_KudosCompose lưu dưới dạng Markdown trong cột `content`; thẻ và màn chi tiết dựng lại định dạng đó, còn Kudos cũ chữ thuần hiện y như trước.
**Scope:** Khung màn và việc tải độc lập từng khối (spinner, lỗi, thử lại, rỗng, kéo để làm mới); Highlight; Spotlight; chỉ số cá nhân và danh sách quà; 3 Kudos mới nhất; màn All Kudos (danh sách toàn bộ Kudos cuộn vô hạn, tải từng trang, trạng thái lỗi và rỗng, thanh trên và khối tiêu đề ghim); bộ lọc Hashtag và Phòng ban (kể cả bấm hashtag trên thẻ); Copy Link; màn chi tiết Kudo (đọc theo id, nội dung đầy đủ, dải ảnh và trình xem ảnh, trạng thái tải, lỗi, không tìm thấy); Kudos ẩn danh (che người gửi ở mọi danh sách); dữ liệu nền (Sunner, Kudos kể cả cờ ẩn danh, hashtag, Secret Box, ảnh Kudos lưu ở Supabase Storage, khung nhìn đọc); quy tắc số sao và định dạng thời gian.
**Non-Scope:** Nút tim và luật tim (một người một tim, không tự thả tim, trọng số x2, ngày đặc biệt) thuộc F006_KudosHeart; tab Kudos, nút Back, giữ vị trí cuộn trong phiên, kiểm tra phiên, chỗ hiện toast chung và hành vi màn con của tab Kudos (mở All Kudos và màn chi tiết Kudo, nút back, Back hệ thống, bấm lại tab Kudos, ẩn header của vỏ) thuộc F001_SunnerAuthentication; chuỗi VN/EN/JA (kể cả chữ mới của màn All Kudos và màn chi tiết Kudo) và ô chọn ngôn ngữ ở header thuộc F002_DisplayLanguage; nút nổi "S", ABOUT KUDOS và "Chi tiết" của khối Kudos trên Home thuộc F003_HomeEventOverview; "Chi tiết" của khối Kudos trên Awards thuộc F004_AwardCatalog. Chưa làm: viết Kudo mới (kể cả đính ảnh và chọn gửi ẩn danh; ảnh và cờ ẩn danh hiện chỉ có từ dữ liệu seed), hồ sơ Sunner khác, mở Secret Box, tìm Sunner, bộ lọc và tìm kiếm trên màn All Kudos, mở đường dẫn đã chép, ảnh đại diện thật (các thao tác này chỉ hiện "Sắp ra mắt").

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Sunner đã đăng nhập | Nhân viên Sun* đã vào được lớp vỏ ứng dụng, có thể khớp hoặc không khớp một hồ sơ Sunner theo email | Nắm tình hình ghi nhận trong công ty, xem chỉ số của mình, thu hẹp theo hashtag hoặc phòng ban, duyệt toàn bộ Kudos, đọc trọn một Kudos kèm ảnh và chia sẻ một Kudos |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Khung màn và tải dữ liệu độc lập | Mở tab Kudos, thấy từng khối tải riêng với spinner, lỗi, thử lại, rỗng, kéo để làm mới; thao tác tới màn chưa có thì thấy "Sắp ra mắt" | US001, US008 | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-008, FR-009, FR-010, FR-011, FR-101, FR-102, FR-201, FR-202, FR-203, FR-204, FR-401, FR-402, FR-601, FR-602 | BR-011, DEC-001, SM-001 | SCR005_Kudos |
| CAP-02 | Highlight Kudos (top 5) | Lướt carousel 5 Kudos nhiều tim nhất, đọc người gửi, người nhận, thời gian, nội dung, hashtag | US002 | FR-210, FR-211, FR-212, FR-213, FR-214, FR-215 | BR-001, BR-004, BR-005, DEC-002 | — |
| CAP-03 | Spotlight board | Xem tổng Kudos và tên người nhận trên bảng, kéo, chụm để thu phóng, xem dòng Kudos mới nhất | US003 | FR-220, FR-221, FR-222, FR-223, FR-224, FR-225 | BR-009, SM-002 | — |
| CAP-04 | Chỉ số cá nhân và danh sách quà | Xem số Kudos nhận và gửi, số tim nhận được, số Secret Box đã mở và chưa mở, 10 Sunner nhận quà mới nhất | US004 | FR-230, FR-231, FR-232, FR-233, FR-234, FR-235, FR-603 | BR-006, BR-007, BR-008, DEC-003 | — |
| CAP-05 | 3 Kudos mới nhất | Xem 3 Kudos mới nhất theo bộ lọc đang chọn và bấm "View all Kudos" để mở màn All Kudos | US005 | FR-240, FR-241 | BR-002 | — |
| CAP-06 | Bộ lọc Hashtag và Phòng ban | Chọn, bỏ chọn hashtag hoặc phòng ban để thu hẹp Highlight và 3 Kudos mới nhất; bấm hashtag trên thẻ để lọc | US006 | FR-250, FR-251, FR-252, FR-253, FR-254 | BR-003 | — |
| CAP-07 | Copy Link | Chép đường dẫn chia sẻ của một Kudos và thấy toast xác nhận | US007 | FR-260, FR-261 | BR-010 | — |
| CAP-08 | Màn All Kudos | Mở từ "View all Kudos", xem toàn bộ Kudos mới nhất trước, cuộn để tải thêm 10 thẻ mỗi lần, thả tim, chép link, kéo để làm mới, quay lại tab Kudos hoặc sang tab khác | US009, US010, US011 | FR-103, FR-104, FR-270, FR-271, FR-272, FR-273, FR-274, FR-275, FR-276, FR-277, FR-278 | BR-012, BR-013, DEC-004, DEC-005, SM-003 | SCR006_AllKudos |
| CAP-09 | Màn chi tiết Kudo | Mở một Kudos từ thẻ (Highlight, 3 Kudos mới nhất, All Kudos), đọc trọn người gửi, người nhận, thời gian, tiêu đề, nội dung và mọi hashtag; xem dải ảnh và mở ảnh toàn màn hình; thả tim, chép link; thấy người gửi ẩn danh được che ở mọi nơi; thấy trạng thái tải, lỗi, không tìm thấy; quay về nơi đã mở | US012, US013, US014, US015, US016 | FR-105, FR-106, FR-280, FR-281, FR-282, FR-283, FR-284, FR-285, FR-286, FR-287, FR-288, FR-290, FR-291, FR-292 | BR-014, BR-015, BR-016, BR-017, BR-018, DEC-006, DEC-007, DEC-008, DEC-009, SM-004 | SCR007_KudoDetail |

**Quy ước ghi mã:** mỗi mã FR/BR/DEC/SM/US/SCR chỉ ghi ở một CAP (CAP chủ). Mã dùng chung ghi ở CAP-01 (FR-001 tới FR-008, BR-011, FR-601, FR-602, SM-001) hoặc CAP-02 (thẻ Kudos dùng chung với CAP-05); các action ở technical-spec.md § 2 ghi đủ nơi dùng. Khung màn SCR005_Kudos chỉ ghi ở CAP-01, các CAP còn lại là vùng trên cùng màn đó; vùng có mã: `SCR005/REG001` ô chọn ngôn ngữ (F002), `SCR005/REG002` nút tim và huy hiệu "x2" (F006). Màn All Kudos (SCR006_AllKudos, tên nháp, mã SCR### cấp lúc promote) chỉ ghi ở CAP-08; "View all Kudos" (FR-241) vẫn thuộc CAP-05 vì là nút của khối 3 Kudos mới nhất. Màn chi tiết Kudo (SCR007_KudoDetail, tên nháp, mã SCR### cấp lúc promote) chỉ ghi ở CAP-09; FR-009 tới FR-011 (dữ liệu nền mới) ghi ở CAP-01 như FR-001 tới FR-008, còn FR-290 tới FR-292 (ẩn danh, áp cho mọi danh sách) ghi ở CAP-09.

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
| D025 | Tim, các lần bấm khác và chữ trên màn All Kudos | **Đã chốt** (cùng phiên, mặc định của orchestrator): dùng chung dữ liệu tim với tab (đồng bộ ngay, luật tim không đổi); Copy Link như tab; bấm người gửi, người nhận, hashtag → "Sắp ra mắt" (thẻ và "Xem chi tiết" nay mở màn chi tiết Kudo, ghi đè ở D031); "All Kudos" và "ALL KUDOS" luôn tiếng Anh ở cả ba ngôn ngữ | Một Kudos chỉ có một trạng thái tim; dùng lại luật đã có | no |
| D026 | Phần nào ghim khi cuộn ở màn All Kudos | **Đã chốt** (cùng phiên): ghim thanh trên (back và "All Kudos") và khối tiêu đề "Sun* Annual Awards 2025" / "ALL KUDOS"; chỉ thẻ cuộn, nền key-visual nằm phía sau | Khớp thiết kế | no |
| D027 | Chữ khi trang kế lỗi và nhãn đọc của nút back | **Đã chốt** (clarifications.md, Session 2026-12-10 spec gaps): trang sau lỗi → toast qua toast chung của vỏ với chuỗi lỗi tải có sẵn "Không tải được dữ liệu. Vui lòng thử lại."; không hàng thử lại; cuộn tới cuối lần nữa tải lại trang lỗi; nhãn đọc của nút back dùng chuỗi back có sẵn của app | Không thêm chuỗi mới (YAGNI); toast không chặn cuộn | no |
| D028 | Có thêm chỉ mục `(created_at, id)` cho bảng Kudos cùng lần này không | **Đã chốt** (cùng phiên): có, trong bản cập nhật này bằng một migration mới kèm kiểm thử pgTAP (FR-008); đây là thay đổi lược đồ nên kiểm thử DB chạy đủ | Mỗi trang đọc theo con trỏ cần chỉ mục để không phải sắp lại cả bảng | no |
| D029 | Phân trang theo vị trí hay theo con trỏ | **Đã chốt** (cùng phiên): theo con trỏ; trang kế là các dòng đứng ngay sau thẻ cuối theo thứ tự (thời điểm tạo giảm dần, id) | Không lặp, không sót khi có Kudos thêm vào lúc đang cuộn | no |
| D030 | Có thêm ảnh và ẩn danh vào DB không | **Đã chốt** (clarifications.md của plan 261211-1648-kudo-detail-screen, Session 2026-12-11, quyết định của người dùng): có; bảng mới `kudos_images` (0..5 ảnh có thứ tự mỗi Kudos) và hai cột `kudos.is_anonymous`, `kudos.anonymous_name`; là thay đổi lược đồ nên cỡ `large`, kiểm thử DB chạy đủ | Thiết kế có dải 5 ảnh và biến thể ẩn danh mà bảng Kudos chưa có | no |
| D031 | Màn chi tiết mở từ đâu | **Đã chốt** (cùng phiên): "Xem chi tiết" và bấm thân thẻ, trên Highlight, khối ALL KUDOS của tab Kudos và màn All Kudos; bấm tên hay ảnh người gửi, người nhận và hashtag giữ cách hiện có. Ghi đè "Sắp ra mắt" của D025 và FR-402 cho thân thẻ và "Xem chi tiết" | Thẻ cắt nội dung nên cần một chỗ đọc trọn | no |
| D032 | Nội dung dài và nút "Xem chi tiết" trên chính màn chi tiết | **Đã chốt** (cùng phiên): hiện đủ nội dung và mọi hashtag (màn cuộn); ẩn "Xem chi tiết" (Figma vẫn vẽ nút này, đây là lệch có chủ đích) | Nút trỏ về chính màn đang xem là thừa | no |
| D033 | Chi tiết lấy dữ liệu thế nào | **Đã chốt** (cùng phiên): đọc theo id từ Supabase (`kudos_feed` một dòng cộng ảnh) ở mỗi lần mở: spinner rồi nội dung; lỗi → popup Đóng/Thử lại; Kudos không còn → trạng thái không tìm thấy; tim dùng chung kho tim với tab | Dữ liệu luôn mới; không phụ thuộc thẻ đã tải | no |
| D034 | Lưu và tải ảnh | **Đã chốt** (cùng phiên): bucket Supabase Storage `kudos-images` trên Supabase local (chỉ người đã đăng nhập đọc), `kudos_images` lưu đường dẫn đối tượng, seed ảnh mẫu, Android thêm Coil; ảnh đang tải hoặc lỗi là ô xám | Ảnh là tệp, không để trong bảng; Coil là cách tải ảnh chuẩn của Compose | no |
| D035 | Bấm một ảnh | **Đã chốt** (cùng phiên): mở trình xem ảnh toàn màn hình (lớp phủ), đóng bằng bấm ngoài ảnh, nút đóng hoặc Back hệ thống; Figma không có thiết kế nên theo màu sẵn có của app, không bịa dữ liệu | Xem ảnh đủ lớn | no |
| D036 | Ẩn danh và ảnh áp cho thẻ danh sách không | **Đã chốt** (cùng phiên): ẩn danh có, `kudos_feed` che người gửi ở mọi danh sách (không lộ danh tính ở đâu cả); ảnh chỉ ở màn chi tiết, thẻ danh sách giữ nguyên | Một chỗ lộ là mất ẩn danh; ảnh làm thẻ nặng | no |
| D037 | Luật của người gửi ẩn danh | **Đã chốt** (cùng phiên): giữ luật cũ: vẫn tính vào "Kudos đã gửi" của chính người gửi (chỉ họ thấy), vẫn không tự thả tim (`sent_by_me` tính ở máy chủ, danh tính không lộ); chỉ đổi cách hiện: biểu tượng ẩn danh, `anonymous_name`, "Người gửi ẩn danh" | Không đổi luật đang chạy ở F005, F006 | no |
| D038 | Điều hướng và hành vi mặc định của màn chi tiết | **Đã chốt** (clarifications.md, ghi chú mặc định của orchestrator, theo mẫu màn con All Kudos D023): màn con của tab Kudos; thanh trên có nút back và "Kudo" (tiếng Anh ở cả ba ngôn ngữ như "All Kudos"), không header của vỏ, thanh tab dưới giữ Kudos; back và Back hệ thống về nơi đã mở ở vị trí cuộn cũ; bấm lại tab Kudos về tab Kudos; tab khác thì rời; đăng xuất và OK phiên hết hạn đặt lại; tim, Copy Link như thẻ; bấm hashtag → "Sắp ra mắt" | Kế thừa mẫu đã duyệt, F001 sở hữu hành vi màn con | no |
| D039 | Chính sách kiểm thử | **Đã chốt** (cùng phiên): `visual-contract` (e2e-red-first chỉ cho web, Android mobile bị chặn); tester so ảnh máy thử với hai khung Figma; logic (repository, trạng thái, điều hướng, che ẩn danh, đường dẫn ảnh) kiểm RED-first bằng unit và pgTAP; thêm đoạn E2E trên máy thử: Kudos → "Xem chi tiết" → chi tiết → back | Màn tĩnh theo Figma, logic vẫn RED-first | no |
| D040 | Kéo để làm mới trên màn chi tiết | **Đã chốt** (clarifications.md, Session 2026-12-12 (spec gaps, Stage 1.5 Step 3), quyết định của người dùng): có, ở mọi trạng thái; thẻ đang hiện vẫn hiện trong lúc tải lại (như tab Kudos và All Kudos); gợi ý "Kéo xuống để tải lại" sau khi đóng popup lỗi giữ nguyên | Gợi ý chỉ trung thực khi có cử chỉ; một vùng kéo bọc cả màn thì đơn giản nhất | no |
| D041 | Chữ của trạng thái Kudos không tìm thấy | **Đã chốt** (cùng phiên): VN "Kudos này không còn tồn tại."; EN "This Kudos no longer exists."; JA "このKudosはもう存在しません。" (EN/JA dịch từ câu VN, chờ người bản ngữ duyệt) | Cần một câu rõ lý do; chuỗi do F002 sở hữu | no |
| D042 | Trình xem ảnh: chuyển ảnh và phóng to | **Đã chốt** (cùng phiên): mở ở ảnh đã bấm; vuốt ngang chuyển giữa các ảnh của Kudos đó; không phóng to; đóng bằng nút đóng, bấm ngoài ảnh hoặc Back hệ thống | Dải tối đa 5 ảnh nên vuốt là tự nhiên; phóng là thêm việc chưa ai cần (YAGNI) | no |
| D043 | Độ dài tối đa của tên ẩn danh | **Đã chốt** (cùng phiên): tối đa 50 ký tự, CHECK ở DB, không trống khi ẩn danh; thẻ cắt gọn một dòng bằng dấu ba chấm | Đủ cho biệt danh như "Anh Hùng Xạ Điêu"; chặn chuỗi dài vô lý | no |
| D044 | Bộ nhớ đệm ảnh sau khi đăng xuất | **Đã chốt** (cùng phiên): xoá cả bộ nhớ đệm bộ nhớ và đĩa của Coil khi đăng xuất và khi bấm OK ở hộp thoại phiên hết hạn; F001 sở hữu hai đường này, F005 móc vào (BR-018) | Ảnh chỉ dành cho người đã đăng nhập; không để ảnh nằm lại trên máy dùng chung | no |
| D045 | Cách xác thực ảnh trong bucket riêng tư | **Đã chốt** (cùng phiên): header xác thực (Authorization) chứa mã truy cập của phiên, do interceptor của Coil gắn vào `/storage/v1/object/authenticated/kudos-images/<path>`; không dùng URL ký sẵn; khoá bộ nhớ đệm là đường dẫn đối tượng ổn định | Đường dẫn ổn định thì ảnh đã lưu không tải lại khi đổi token; không thêm module Storage cho app | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** Dữ liệu Kudos nằm trong DB Supabase gồm: bảng Sunner, bảng Kudos, bảng hashtag, bảng nối Kudos–hashtag, bảng Secret Box và các khung nhìn đọc (thẻ Kudos, Spotlight, chỉ số cá nhân, quà mới nhất, danh sách phòng ban); bảng tim và ngày đặc biệt do F006 sở hữu. App chỉ đọc qua các khung nhìn (và bảng hashtag), không đọc trực tiếp bảng Sunner hay bảng tim.
- **FR-002** Mỗi Sunner có tên, mã phòng ban, danh hiệu (chip như "Legend Hero", có thể rỗng, chữ seed không dịch), email (duy nhất, chỉ dùng phía máy chủ, không bao giờ trả cho app) và ảnh đại diện (chưa dùng); dữ liệu seed lấy tên từ Figma.
- **FR-003** Mỗi Kudos có một người gửi, một người nhận, tiêu đề (ví dụ "IDOL GIỚI TRẺ"), nội dung, thời điểm tạo và 0..n hashtag.
- **FR-004** Mỗi Secret Box thuộc một Sunner, có thời điểm mở (trống nếu chưa mở) và tên quà VN, EN, JA; dữ liệu seed chỉ đọc, app không tạo hay mở hộp.
- **FR-005** Khung nhìn đọc trả cho mỗi Kudos: người gửi, người nhận (tên, mã phòng ban, danh hiệu), số Kudos đã nhận của người gửi và người nhận, hashtag, số người đã tim, trạng thái "mình đã tim" và "Kudos do mình gửi"; chạy bằng quyền chủ sở hữu, chỉ trả cột an toàn (không `email`, không cho biết ai đã tim) và tính các cờ của người gọi từ phiên đăng nhập. Với Kudos ẩn danh khung nhìn không trả danh tính người gửi (FR-291) mà trả cờ `is_anonymous` và `anonymous_name`.
- **FR-006** Dữ liệu seed đủ để thấy đủ 5 trang Highlight, ít nhất 3 hashtag và 3 phòng ban khác nhau cho bộ lọc, ít nhất 10 hộp quà đã mở, Sunner có mã phòng ban và danh hiệu, và một ngày đặc biệt mẫu cố định của F006 [INFERRED].
- **FR-007** Ràng buộc ở DB: nội dung Kudos, tên Sunner, tên hashtag không trống; email Sunner duy nhất; người gửi khác người nhận (D005); tên quà VN không trống. Dòng vi phạm bị DB từ chối.
- **FR-008** Bảng Kudos có chỉ mục theo `created_at` giảm dần rồi `id`, để mỗi trang của màn All Kudos đọc theo con trỏ mà không phải sắp lại cả bảng; thêm bằng một migration mới, không đổi cột hay quyền đọc.
- **FR-009** Mỗi Kudos có cờ ẩn danh `is_anonymous` (mặc định sai) và `anonymous_name`; Kudos ẩn danh bắt buộc có `anonymous_name` không trống, tối đa 50 ký tự (D043); dòng vi phạm bị DB từ chối.
- **FR-010** Mỗi Kudos có 0..5 ảnh có thứ tự, lưu ở bảng `kudos_images` (Kudos, vị trí 1..5, đường dẫn đối tượng); tệp ảnh nằm trong bucket Supabase Storage `kudos-images`, riêng tư, chỉ người đã đăng nhập đọc; app chỉ đọc, không tải ảnh lên.
- **FR-011** Dữ liệu seed thêm Kudos có 0, 1 và 5 ảnh (kèm tệp ảnh mẫu trong bucket) và ít nhất một Kudos ẩn danh [INFERRED].

### Navigation (1xx)

- **FR-101** Màn Kudos là tab Kudos của lớp vỏ; tab, nút nổi "S", ABOUT KUDOS và hai "Chi tiết" (Home, Awards) đều mở tab này ở đầu trang, giữ nguyên bộ lọc đang chọn và trang carousel Highlight (toast đang hiện, nếu có, vẫn tự mất theo thời gian của nó).
- **FR-102** Rời tab Kudos rồi quay lại bằng thanh tab dưới thì giữ vị trí cuộn, bộ lọc và trang carousel cho tới khi phiên kết thúc (đăng xuất, bấm OK ở hộp thoại phiên hết hạn) hoặc app khởi động lại.
- **FR-103** Nút "View all Kudos" mở màn All Kudos, là màn con của tab Kudos: thanh tab dưới vẫn chọn Kudos, header của vỏ (ngôn ngữ, tìm kiếm, chuông) không hiện và được thay bằng thanh trên của thiết kế (nút back và "All Kudos").
- **FR-104** Nút back trên thanh trên, Back hệ thống và bấm lại tab Kudos đều đưa về tab Kudos đúng vị trí cuộn, bộ lọc và trang carousel trước đó, không tải lại tab; bấm tab khác thì sang tab đó và rời All Kudos (lần sau bấm tab Kudos vào tab, không vào All Kudos).
- **FR-105** Bấm thân thẻ hoặc "Xem chi tiết" trên một thẻ ở Highlight, khối ALL KUDOS của tab Kudos hoặc màn All Kudos mở màn chi tiết Kudo của Kudos đó. Đây là màn con của tab Kudos: thanh tab dưới vẫn chọn Kudos, header của vỏ (ngôn ngữ, tìm kiếm, chuông) không hiện và được thay bằng thanh trên của thiết kế (nút back và "Kudo"). Bấm người gửi, người nhận hoặc hashtag trên thẻ không mở chi tiết.
- **FR-106** Nút back trên thanh trên và Back hệ thống đưa về nơi đã mở chi tiết (tab Kudos hoặc All Kudos) đúng vị trí cuộn trước đó, không tải lại nơi đó; bấm lại tab Kudos đưa về tab Kudos; bấm tab khác thì sang tab đó và rời chi tiết (lần sau bấm tab Kudos vào tab, không vào chi tiết); đăng xuất hoặc bấm OK ở hộp thoại phiên hết hạn thì đặt lại và chi tiết đóng. Trình xem ảnh đang mở thì Back chỉ đóng trình xem (FR-285).

### Màn Kudos (2xx)

- **FR-201** Đầu màn có banner "Hệ thống ghi nhận và cảm ơn" với logo KUDOS và ô "Hôm nay, bạn muốn gửi kudos đến ai?" (bấm thì mở màn Viết Kudo của F007_KudosCompose); màn không có nút nổi.
- **FR-202** Lần mở tab đầu tiên trong phiên tải dữ liệu, hiện spinner trong lúc tải, cho kéo để làm mới; đăng xuất, bấm OK ở hộp thoại phiên hết hạn hoặc khởi động lại app thì xoá dữ liệu, bộ lọc, trang carousel và danh sách All Kudos.
- **FR-203** Highlight, Spotlight, chỉ số cá nhân kèm quà, 3 Kudos mới nhất và danh sách lọc tải độc lập; khối lỗi báo lỗi trong vùng của mình, mọi khối lỗi chung một popup "Đóng"/"Thử lại", Thử lại chỉ tải lại khối đang lỗi, sau "Đóng" vùng khối đó hiện "Kéo xuống để tải lại".
- **FR-204** Khi không có Kudos nào (kể cả do bộ lọc), Highlight và 3 Kudos mới nhất hiện "Hiện tại chưa có Kudos nào." trong vùng của mình; đây không phải lỗi.

### Highlight (21x)

- **FR-210** Highlight là carousel ngang tối đa 5 thẻ, thẻ giữa nổi bật, có chỉ báo trang "n/m" và nút trước, sau (vô hiệu ở thẻ đầu, thẻ cuối); vuốt ngang cũng chuyển thẻ.
- **FR-211** Mỗi thẻ hiện người gửi và người nhận (tên, mã phòng ban, sao, chip danh hiệu), thời gian, tiêu đề, nội dung, hashtag, số tim, nút tim (F006) và nút Copy Link; nội dung cắt 3 dòng và hiện định dạng Markdown (đậm, nghiêng, gạch ngang, danh sách số tính từ số đã gõ, trích dẫn thụt lề kèm thanh nhấn trái, liên kết gạch chân và nhắc tên màu nhấn, không lộ ký tự đánh dấu; liên kết trên thẻ không bấm được riêng, bấm vào nội dung vẫn mở chi tiết; nhắc tên không bấm được; Kudos cũ chữ thuần hiện y như trước; trình đọc màn hình đọc từng đoạn ở một dòng riêng; FR-353 đến FR-355 của F007); bấm thân thẻ hoặc "Xem chi tiết" mở màn chi tiết Kudo (FR-105); người gửi ẩn danh xem FR-290.
- **FR-212** Thời gian trên thẻ theo dạng "HH:mm - MM/DD/YYYY" giờ địa phương của máy, ví dụ "10:00 - 10/30/2025".
- **FR-213** Người gửi và người nhận có 1, 2, 3 sao khi số Kudos đã nhận từ 10, 20, 50; dưới 10 thì không hiện sao.
- **FR-214** Ảnh đại diện là chữ cái đầu của tên trên nền tròn (chưa tải ảnh đại diện thật); người gửi ẩn danh dùng biểu tượng ẩn danh (FR-290).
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
- **FR-278** Trên màn All Kudos, bấm người gửi, người nhận hoặc một hashtag trên thẻ chỉ hiện "Sắp ra mắt" và không rời màn; hashtag ở đây không lọc và không đổi bộ lọc của tab. Bấm thân thẻ hoặc "Xem chi tiết" mở màn chi tiết Kudo (FR-105; trước đây cũng là "Sắp ra mắt").

### Chi tiết Kudo (28x)

- **FR-280** Mỗi lần mở màn chi tiết đều đọc lại Kudos và ảnh của nó theo id từ máy chủ (không dùng bản ghi của thẻ đã hiện), hiện spinner ở vùng nội dung trong lúc tải; thanh trên và thanh tab dưới vẫn hiện.
- **FR-281** Tải lỗi thì hiện popup "Đóng"/"Thử lại" (popup riêng của màn chi tiết, cùng kiểu popup của tab); "Thử lại" tải lại; sau "Đóng" vùng nội dung trống kèm "Kéo xuống để tải lại" và kéo xuống thì tải lại. Kéo xuống để làm mới có ở mọi trạng thái của màn; thẻ đang hiện vẫn hiện trong lúc tải lại (D040).
- **FR-282** Kudos không còn tồn tại (đã bị xoá hoặc id không có) thì hiện trạng thái không tìm thấy với câu "Kudos này không còn tồn tại." (D041) thay cho thẻ; không popup; nút back vẫn dùng được.
- **FR-283** Thẻ chi tiết hiện, từ trên xuống: khối người gửi → khối người nhận, thời gian "HH:mm - MM/DD/YYYY" (BR-004), tiêu đề (giữa, đậm), nội dung đầy đủ không cắt dòng và hiện định dạng như thẻ (FR-211); chạm liên kết http hoặc https trong nội dung mở địa chỉ ở trình duyệt ngoài, địa chỉ khác hiện như chữ thường (FR-355, FR-610 của F007), dải ảnh (FR-284), mọi hashtag không cắt dòng, hàng thao tác gồm số tim kèm nút tim và Copy Link; màn cuộn khi nội dung dài. Không có nút "Xem chi tiết" trên màn này (D032).
- **FR-284** Dải ảnh hiện 0..5 ảnh của Kudos theo thứ tự vị trí tăng dần; không có ảnh thì ẩn dải; ảnh đang tải hoặc tải lỗi hiện ô xám, không popup; ảnh chỉ có ở màn chi tiết, thẻ trong danh sách không hiện ảnh.
- **FR-285** Bấm một ảnh mở trình xem toàn màn hình (lớp phủ) ở ảnh đó, ảnh vừa khít màn hình không bị cắt; đóng bằng nút đóng, bấm vùng ngoài ảnh hoặc Back hệ thống (Back chỉ đóng trình xem, không rời chi tiết). Vuốt ngang chuyển giữa các ảnh của Kudos đó; không phóng to (D042).
- **FR-286** Nút tim trên chi tiết theo luật của F006 và dùng chung kho tim với tab Kudos và All Kudos: thả hoặc bỏ tim ở đâu thì số tim và màu tim của cùng Kudos đổi ngay ở mọi nơi; Kudos do mình gửi (kể cả ẩn danh) nút xám vô hiệu. Copy Link chép link và hiện toast như ở thẻ (FR-260, FR-261).
- **FR-287** Bấm người gửi, người nhận hoặc một hashtag trên chi tiết chỉ hiện "Sắp ra mắt" và không rời màn; hashtag không lọc và không đổi bộ lọc của tab.
- **FR-288** Đăng xuất hoặc bấm OK ở hộp thoại phiên hết hạn xoá bộ nhớ đệm ảnh Kudos (cả trong bộ nhớ và trên đĩa) để ảnh chỉ dành cho người đã đăng nhập không còn trên máy; ảnh được lưu bộ nhớ đệm theo đường dẫn đối tượng ổn định (BR-018).

### Ẩn danh (29x)

- **FR-290** Người gửi ẩn danh hiện giống nhau ở thẻ (Highlight, 3 Kudos mới nhất, All Kudos) và ở chi tiết: ảnh đại diện là biểu tượng ẩn danh, dòng tên là `anonymous_name`, dòng thứ hai là "Người gửi ẩn danh"; không hiện mã phòng ban, sao hay chip danh hiệu của người gửi. Người nhận hiện như thường.
- **FR-291** Với Kudos ẩn danh, máy chủ không trả cho app id, tên, mã phòng ban, danh hiệu hay số Kudos đã nhận của người gửi ở khung nhìn nào, chỉ trả `is_anonymous` và `anonymous_name`; Kudos thường không đổi.
- **FR-292** Kudos ẩn danh vẫn tính vào "Kudos đã gửi" của chính người gửi (chỉ họ thấy); người gửi vẫn không tự thả tim Kudos đó (cờ "Kudos do mình gửi" tính ở máy chủ); Spotlight chỉ đếm người nhận nên không lộ người gửi.

### Interaction (4xx)

- **FR-401** Đổi ngôn ngữ thì mọi chữ trên màn (nhãn, toast, tên quà) đổi ngay không tải lại; thiếu bản dịch thì lùi về VN. Riêng tiêu đề khối "HIGHLIGHT KUDOS", "SPOTLIGHT BOARD", "ALL KUDOS", "All Kudos" (thanh trên màn All Kudos), "Kudo" (thanh trên màn chi tiết Kudo), nút "View all Kudos" và nhãn nút lọc "Hashtag" luôn tiếng Anh ở cả ba ngôn ngữ; tên, tên ẩn danh, mã phòng ban, chip danh hiệu và hashtag giữ nguyên văn. Chữ mới của màn chi tiết Kudo (câu không tìm thấy, "Người gửi ẩn danh", nhãn đọc ảnh và nút đóng trình xem) có đủ VN/EN/JA.
- **FR-402** Bấm người gửi, người nhận, ô tìm Sunner hoặc "Mở quà" chỉ hiện "Sắp ra mắt" và không rời màn (màn All Kudos xem FR-278); bấm thân thẻ hoặc "Xem chi tiết" mở màn chi tiết Kudo (FR-105).

### Security (6xx)

- **FR-601** Chỉ người đã đăng nhập đọc được dữ liệu Kudos, và chỉ qua các khung nhìn không bao giờ trả `email` Sunner và không cho biết ai đã tim; người chưa đăng nhập bị từ chối; app không ghi vào bảng của F005 và không đọc trực tiếp bảng Sunner. Ảnh Kudos cũng chỉ người đã đăng nhập đọc được (bảng `kudos_images` và bucket `kudos-images`); người chưa đăng nhập bị từ chối.
- **FR-602** Khi một lần đọc (kể cả một trang của màn All Kudos và lần đọc của màn chi tiết Kudo) trả 401 và phiên bị xác nhận là hết hạn thì không hiện popup lỗi, hộp thoại phiên hết hạn của F001 xử lý.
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
- Thẻ Kudos ẩn sao khi dưới 10 Kudos nhận, ẩn chip danh hiệu khi Sunner không có danh hiệu, ẩn hàng hashtag khi không có hashtag, ảnh đại diện luôn là chữ cái đầu trừ người gửi ẩn danh (DEC-002)
- Khu thống kê hiện 0 cho mọi số khi tài khoản không khớp Sunner, chỉ hiện huy hiệu "x2" khi hôm nay là ngày đặc biệt, và hiện "Chưa có dữ liệu" khi chưa có hộp quà nào được mở (DEC-003)
- Việc tải của từng khối đi qua: chưa tải, đang tải, có dữ liệu, rỗng, lỗi, lỗi đã đóng popup, đang làm mới, làm mới lỗi, phiên bị từ chối; từ lỗi chỉ tải lại bằng "Thử lại" hoặc kéo để làm mới, đã có dữ liệu thì dữ liệu cũ luôn được giữ; trang đầu của danh sách All Kudos cũng đi qua máy này (SM-001)
- Bảng Spotlight có hai trạng thái nhìn: mặc định 1x, và đã phóng (tới 4x); chụm phóng đi sang đã phóng, nhấn đúp hoặc thu về 1x thì về mặc định (SM-002)
- All Kudos luôn không lọc, xếp theo thời điểm tạo giảm dần, hoà thì theo id; mỗi trang 10 dòng và trang kế gồm các dòng đứng ngay sau thẻ cuối đang hiện theo đúng thứ tự đó (không lặp, không sót khi có Kudos thêm vào); trang trả về ít hơn 10 dòng là hết, không đọc thêm (BR-012)
- Mỗi lần mở màn All Kudos tải lại từ trang đầu và bỏ thẻ cũ; danh sách không giữ lại khi rời màn (về tab Kudos, sang tab khác, đăng xuất); tab Kudos giữ nguyên vị trí cuộn, bộ lọc và trang carousel, không tải lại; quay lại từ màn chi tiết Kudo không phải là mở lại, danh sách và vị trí giữ nguyên (BR-013)
- Màn All Kudos hiện: spinner khi tải trang đầu mà chưa có thẻ; các thẻ khi có dữ liệu; "Hiện tại chưa có Kudos nào." khi rỗng; spinner nhỏ ở cuối khi đang tải trang kế; toast lỗi tải khi trang kế lỗi (thẻ giữ nguyên, không hàng thử lại); không thêm gì ở cuối khi đã hết; vùng trống kèm "Kéo xuống để tải lại" khi trang đầu lỗi và đã đóng popup; thẻ cũ khi làm mới; không hiện gì thêm khi 401 (DEC-004)
- Màn All Kudos đóng khi: bấm back trên thanh trên, Back hệ thống hoặc bấm lại tab Kudos (về tab Kudos giữ vị trí); bấm tab khác (sang tab đó); đăng xuất hoặc bấm OK ở hộp thoại phiên hết hạn (về Login). Vào Kudos từ nút nổi "S", ABOUT KUDOS hoặc "Chi tiết" luôn mở tab Kudos, không mở All Kudos (DEC-005)
- Việc tải trang kế của danh sách All Kudos đi qua: chờ (còn trang để tải), đang tải trang kế, đã hết; chỉ tải khi đang chờ; trang kế lỗi thì về chờ kèm một toast lỗi, thẻ giữ nguyên, và cuộn tới cuối lần nữa sẽ tải lại; đã hết thì không tải nữa; làm mới hoặc mở lại đưa về chờ hoặc đã hết theo trang đầu mới (SM-003)
- Mỗi lần mở màn chi tiết đọc lại Kudos và ảnh theo id từ máy chủ, không dùng bản ghi trong danh sách và không giữ lại khi rời màn; quay về nơi đã mở (tab Kudos hoặc All Kudos) không tải lại nơi đó (BR-014)
- Người gửi của Kudos ẩn danh không bao giờ ra khỏi DB: khung nhìn đọc che id, tên, mã phòng ban, danh hiệu và số Kudos đã nhận của người gửi, chỉ trả cờ ẩn danh và tên ẩn danh, ở mọi danh sách và ở màn chi tiết (BR-015)
- Luật của Kudos ẩn danh giữ như Kudos thường: vẫn tính vào "Kudos đã gửi" của chính người gửi, người gửi vẫn không tự thả tim (nhận ra ở máy chủ), Spotlight chỉ đếm người nhận; chỉ cách hiện người gửi đổi (BR-016)
- Mỗi Kudos có tối đa 5 ảnh xếp theo vị trí tăng dần; ảnh chỉ hiện ở màn chi tiết; không ảnh thì ẩn dải; ảnh đang tải hoặc lỗi là ô xám, không popup (BR-017)
- Ảnh Kudos chỉ dành cho người đã đăng nhập: khi phiên kết thúc (đăng xuất hoặc bấm OK ở hộp thoại phiên hết hạn) bộ nhớ đệm ảnh trong bộ nhớ và trên đĩa bị xoá; khoá bộ nhớ đệm là đường dẫn đối tượng ổn định, không chứa token (BR-018)
- Màn chi tiết hiện: spinner khi đang tải; thẻ đầy đủ khi có Kudos; ẩn dải ảnh khi không có ảnh; câu không tìm thấy khi Kudos không còn; vùng trống khi lỗi (popup, rồi gợi ý "Kéo xuống để tải lại" sau "Đóng"); nội dung cũ khi làm mới; không hiện gì thêm khi 401 (DEC-006)
- Màn chi tiết mở khi bấm thân thẻ hoặc "Xem chi tiết" ở Highlight, 3 Kudos mới nhất hoặc All Kudos; đóng khi back hoặc Back hệ thống (về nơi đã mở, giữ vị trí), bấm lại tab Kudos (về tab Kudos), bấm tab khác (sang tab đó), đăng xuất hoặc OK ở hộp thoại phiên hết hạn (về Login); nút nổi "S", ABOUT KUDOS, "Chi tiết" luôn mở tab Kudos, không mở chi tiết (DEC-007)
- Khối người gửi hiện: Kudos thường thì chữ cái đầu, tên, mã phòng ban, sao, chip danh hiệu; Kudos ẩn danh thì biểu tượng ẩn danh, tên ẩn danh, "Người gửi ẩn danh", không mã phòng ban, sao, chip (DEC-008)
- Dải ảnh: không ảnh thì ẩn; ảnh đang tải hoặc lỗi là ô xám; bấm ảnh mở trình xem ở ảnh đó, vuốt ngang chuyển ảnh, không phóng; trình xem đóng bằng nút đóng, bấm ngoài ảnh hoặc Back hệ thống (DEC-009)
- Việc tải màn chi tiết đi qua: chưa tải, đang tải, có Kudos, không tìm thấy, lỗi, lỗi đã đóng popup, đang làm mới, làm mới lỗi, phiên bị từ chối; mở lại từ mọi trạng thái về đang tải; từ lỗi, lỗi đã đóng popup và không tìm thấy chỉ tải lại bằng "Thử lại" hoặc kéo để làm mới; đã có Kudos thì nội dung cũ giữ khi làm mới (SM-004)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Kudos (màn mới, F005 sở hữu khung màn) | SCR005_Kudos | Header chung, banner "Hệ thống ghi nhận và cảm ơn", ô gửi Kudos, khối HIGHLIGHT KUDOS (hai nút lọc, carousel, "n/m"), SPOTLIGHT BOARD (tổng Kudos, tên, dòng Kudos mới nhất, ô tìm), ALL KUDOS (khu thống kê kèm huy hiệu x2, "Mở quà", 10 Sunner nhận quà, 3 Kudos mới nhất, "View all Kudos"), thanh tab dưới; hoặc spinner, vùng trống kèm "Kéo xuống để tải lại", "Hiện tại chưa có Kudos nào." | Vuốt carousel hoặc bấm nút trước, sau; chọn lọc Hashtag, Phòng ban và bấm hashtag trên thẻ; kéo, chụm, nhấn đúp Spotlight; bấm Copy Link; kéo để làm mới; bấm "View all Kudos" để mở màn All Kudos; bấm thân thẻ hoặc "Xem chi tiết" để mở màn chi tiết Kudo; bấm các nút chưa có màn khác thì thấy "Sắp ra mắt"; đổi ngôn ngữ ở header; nút tim trên thẻ do F006 |
| All Kudos (màn mới, F005 sở hữu; tên nháp, mã SCR### cấp lúc promote) | SCR006_AllKudos | Thanh trên ghim (nút back, "All Kudos"), khối tiêu đề ghim "Sun* Annual Awards 2025" / "ALL KUDOS", danh sách thẻ Kudos (cùng kiểu thẻ của tab) mới nhất trước, spinner nhỏ ở cuối danh sách khi đang tải trang kế, thanh tab dưới (Kudos đang chọn), nền key-visual; hoặc spinner trang đầu, vùng trống kèm "Kéo xuống để tải lại", "Hiện tại chưa có Kudos nào." | Cuộn để tải thêm 10 thẻ mỗi lần; kéo để làm mới; thả tim, Copy Link; bấm thân thẻ hoặc "Xem chi tiết" để mở màn chi tiết Kudo; bấm người gửi, người nhận, hashtag thì thấy "Sắp ra mắt"; back, Back hệ thống hoặc bấm lại tab Kudos để về tab Kudos; bấm tab khác để rời |
| Chi tiết Kudo (màn mới, F005 sở hữu; tên nháp, mã SCR### cấp lúc promote) | SCR007_KudoDetail | Thanh trên ghim (nút back, "Kudo"), nền key-visual, một thẻ Kudo đầy đủ: người gửi (hoặc người gửi ẩn danh) → người nhận, thời gian, tiêu đề, nội dung đầy đủ, dải 0..5 ảnh, mọi hashtag, số tim kèm nút tim, Copy Link; thanh tab dưới (Kudos đang chọn); hoặc spinner, vùng trống kèm "Kéo xuống để tải lại", câu không tìm thấy; trình xem ảnh toàn màn hình | Cuộn thẻ; bấm ảnh để xem toàn màn hình rồi đóng; thả tim, Copy Link; bấm người gửi, người nhận, hashtag thì thấy "Sắp ra mắt"; kéo để làm mới; back hoặc Back hệ thống để về nơi đã mở; bấm lại tab Kudos hoặc tab khác để rời |

Màn theo thiết kế MoMorph [iOS] Sun*Kudos (fO0Kt19sZZ) và dropdown hashtag (V5GRjAdJyb); hành vi bổ sung từ spec web (MaZUn5xHXZ); màn All Kudos theo MoMorph [iOS] Sun*Kudos_All Kudos (j_a2GQWKDJ, 13 hàng spec chỉ có liên kết lớp, không mô tả). Mô tả hầu hết hạng mục iOS để trống nên phần lớn hành vi dựa vào clarifications và spec web. Không mô tả giá trị hình ảnh ở đây; so khớp hình ảnh với Figma do tester thực hiện. Màn chi tiết Kudo theo hai khung Figma "[iOS] Sun*Kudos_View kudo" (6885:10128) và biến thể ẩn danh (6885:10194); mục MoMorph "[iOS] Sun*Kudos_Kudo detail" (IzYIL5Q1mp) không có ảnh, hạng mục spec hay test case, nên hành vi lấy từ clarifications.md; trình xem ảnh không có thiết kế.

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
10. Sunner thả tim hoặc bấm Copy Link trên một thẻ; bấm người gửi, người nhận hoặc hashtag thì thấy "Sắp ra mắt", bấm thân thẻ hoặc "Xem chi tiết" thì mở chi tiết (bước 13); kéo xuống để làm mới từ trang đầu.
11. Sunner bấm back, Back hệ thống hoặc bấm lại tab Kudos để về tab Kudos đúng chỗ cũ (số tim của Kudos vừa thả đã đổi theo); bấm tab khác thì rời All Kudos.
12. Nếu trang đầu tải lỗi, popup "Đóng"/"Thử lại" hiện; nếu một trang sau lỗi, toast "Không tải được dữ liệu. Vui lòng thử lại." hiện, các thẻ đã có vẫn còn và cuộn tới cuối lần nữa sẽ tải lại trang lỗi.
13. Sunner bấm thân thẻ hoặc "Xem chi tiết" ở Highlight, 3 Kudos mới nhất hoặc All Kudos; màn chi tiết mở với spinner rồi thẻ đầy đủ: nội dung không cắt dòng, mọi hashtag, dải ảnh nếu Kudos có ảnh.
14. Sunner bấm một ảnh; trình xem toàn màn hình mở ở ảnh đó; bấm nút đóng, bấm ngoài ảnh hoặc Back hệ thống để đóng và về chi tiết.
15. Sunner thả tim hoặc bấm Copy Link ở chi tiết (cùng Kudos ở tab và All Kudos đổi tim theo ngay); bấm người gửi, người nhận hoặc hashtag thì thấy "Sắp ra mắt". Với Kudos ẩn danh, Sunner thấy biểu tượng ẩn danh, tên ẩn danh và "Người gửi ẩn danh" thay cho người gửi.
16. Sunner bấm back hoặc Back hệ thống để về nơi đã mở (tab Kudos hoặc All Kudos) đúng chỗ cũ, không tải lại; bấm lại tab Kudos để về tab Kudos; bấm tab khác để rời. Nếu tải lỗi thì thấy popup "Đóng"/"Thử lại", nếu Kudos không còn thì thấy câu không tìm thấy.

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
- [ ] Bấm người gửi hoặc người nhận thì thấy "Sắp ra mắt"; bấm thân thẻ hoặc "Xem chi tiết" mở màn chi tiết (US012)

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
- [ ] Copy Link trên màn chi tiết Kudo cũng chép và báo đúng như ở tab Kudos

### US008_TryUnbuiltAction — Bấm thao tác chưa có màn

**Actor:** Sunner đã đăng nhập
**Goal:** Biết thao tác mình bấm chưa sẵn sàng thay vì tưởng app bị lỗi.
**Business value:** Màn không có nút "chết"; người dùng hiểu đó là tính năng sắp tới.

**Acceptance Criteria:**
- [ ] Bấm ô gửi Kudos, người gửi, người nhận, ô tìm Sunner, "Mở quà" đều hiện "Sắp ra mắt" (thân thẻ và "Xem chi tiết" mở màn chi tiết, xem US012; trên màn All Kudos: người gửi, người nhận và hashtag, xem US009)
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
- [ ] Bấm người gửi hoặc người nhận thì hiện "Sắp ra mắt"; bấm thân thẻ hoặc "Xem chi tiết" mở màn chi tiết (US012)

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

### US012_ViewKudoDetail — Xem chi tiết một Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Đọc trọn một Kudos (người gửi, người nhận, thời gian, tiêu đề, nội dung đầy đủ, mọi hashtag) và thả tim hoặc chép link ngay tại đó.
**Business value:** Sunner đọc hết lời cảm ơn mà thẻ chỉ hiện một phần, và chia sẻ hoặc thả tim không cần quay lại danh sách.

**Acceptance Criteria:**
- [ ] Bấm thân thẻ hoặc "Xem chi tiết" ở Highlight, khối ALL KUDOS của tab Kudos hoặc All Kudos mở chi tiết của đúng Kudos đó; thanh tab dưới vẫn chọn Kudos, header của vỏ không hiện, thanh trên có nút back và "Kudo"
- [ ] Nội dung hiện đầy đủ không cắt dòng và mọi hashtag hiện; màn cuộn khi dài; không có nút "Xem chi tiết"
- [ ] Thả hoặc bỏ tim ở chi tiết thì cùng Kudos ở tab Kudos và All Kudos đổi theo ngay; Kudos do mình gửi nút xám; Copy Link chép link và hiện toast
- [ ] Bấm người gửi, người nhận hoặc hashtag thì hiện "Sắp ra mắt"; hashtag không đổi bộ lọc của tab

### US013_LeaveKudoDetail — Rời màn chi tiết Kudo

**Actor:** Sunner đã đăng nhập
**Goal:** Quay về nơi đã mở chi tiết đúng chỗ đang xem, hoặc sang tab khác.
**Business value:** Đọc chi tiết không làm mất vị trí Sunner đang đọc ở tab Kudos hay All Kudos.

**Acceptance Criteria:**
- [ ] Nút back hoặc Back hệ thống về nơi đã mở (tab Kudos hoặc All Kudos) đúng vị trí cuộn, bộ lọc và trang carousel trước đó, nơi đó không tải lại
- [ ] Bấm lại tab Kudos về tab Kudos; bấm tab khác thì sang tab đó; bấm tab Kudos sau đó vào tab Kudos, không vào chi tiết
- [ ] Mở lại chi tiết (của bất kỳ Kudos nào) thì đọc lại từ máy chủ

### US014_SeeKudoDetailLoadState — Thấy trạng thái tải của màn chi tiết Kudo

**Actor:** Sunner đã đăng nhập
**Goal:** Biết chi tiết đang tải, đã có nội dung, bị lỗi hay Kudos không còn, và tải lại được.
**Business value:** Sunner không bị kẹt trước một màn trống mà không biết lý do hay cách tải lại.

**Acceptance Criteria:**
- [ ] Đang tải thì hiện spinner ở vùng nội dung; tải xong thì hiện thẻ
- [ ] Tải lỗi thì hiện popup "Đóng"/"Thử lại"; "Thử lại" tải lại; "Đóng" để vùng nội dung trống kèm "Kéo xuống để tải lại" và kéo xuống thì tải lại
- [ ] Kudos không còn thì hiện câu không tìm thấy, không popup, nút back dùng được
- [ ] Phiên bị từ chối (401) thì không có popup lỗi; hộp thoại phiên hết hạn của F001 hiện lên

### US015_ViewKudoImages — Xem ảnh của một Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Xem các ảnh đính kèm một Kudos và xem từng ảnh toàn màn hình.
**Business value:** Lời cảm ơn có ảnh sống động hơn và Sunner nhìn rõ ảnh mà không cần thiết bị khác.

**Acceptance Criteria:**
- [ ] Dải ảnh hiện 0..5 ảnh theo thứ tự; Kudos không có ảnh thì không có dải
- [ ] Ảnh đang tải hoặc lỗi là ô xám, không popup, các ô khác không bị ảnh hưởng
- [ ] Bấm ảnh mở trình xem toàn màn hình ở ảnh đó; đóng bằng nút đóng, bấm ngoài ảnh hoặc Back hệ thống (Back không rời chi tiết)
- [ ] Ảnh chỉ có ở chi tiết, thẻ trong danh sách không hiện ảnh
- [ ] Trong trình xem, vuốt ngang chuyển giữa các ảnh của Kudos; không phóng to
- [ ] Đăng xuất hoặc bấm OK ở hộp thoại phiên hết hạn thì ảnh đã xem không còn trong bộ nhớ đệm của máy

### US016_SeeAnonymousKudos — Thấy Kudos của người gửi ẩn danh

**Actor:** Sunner đã đăng nhập
**Goal:** Đọc Kudos do người gửi ẩn danh mà không biết người gửi là ai.
**Business value:** Người gửi muốn giấu tên vẫn cảm ơn được, và danh tính không lộ ở bất kỳ chỗ nào.

**Acceptance Criteria:**
- [ ] Thẻ ở mọi danh sách và ở chi tiết hiện biểu tượng ẩn danh, tên ẩn danh và "Người gửi ẩn danh"; không có mã phòng ban, sao, chip danh hiệu của người gửi
- [ ] Không đường nào trong app, kể cả gọi thẳng máy chủ, cho biết người gửi là ai
- [ ] Người gửi vẫn thấy Kudos đó tính vào "Kudos đã gửi" của mình và không thả tim được (nút xám)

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

**Given** toast "Sắp ra mắt" đang hiện, **When** Sunner bấm tiếp ô tìm Sunner của Spotlight, **Then** không xếp thêm toast chồng lên nhau (ô gửi Kudos không còn là đích "Sắp ra mắt": nó mở màn Viết Kudo, F007).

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

### US012_ViewKudoDetail — Happy Path

**Given** Sunner đang xem Highlight có thẻ của một Kudos, **When** bấm "Xem chi tiết" (hoặc thân thẻ), **Then** màn chi tiết mở với spinner rồi thẻ đầy đủ của đúng Kudos đó, thanh tab dưới vẫn chọn Kudos.

### US012_ViewKudoDetail — Error: nội dung dài, thả tim rồi quay lại

**Given** Kudos có nội dung dài và nhiều hashtag, **When** Sunner mở chi tiết, thả tim rồi bấm back, **Then** chi tiết đã hiện đủ nội dung và mọi hashtag mà không có "Xem chi tiết", và số tim ở thẻ của nơi đã mở đã đổi theo.

### US013_LeaveKudoDetail — Happy Path

**Given** Sunner mở chi tiết từ All Kudos sau khi đã cuộn tới thẻ thứ 25, **When** bấm nút back (hoặc Back hệ thống), **Then** về All Kudos đúng chỗ đó, không hiện spinner tải lại.

### US013_LeaveKudoDetail — Error: bấm lại tab Kudos hoặc sang tab khác

**Given** chi tiết đang mở từ All Kudos, **When** Sunner bấm lại tab Kudos, **Then** về tab Kudos (không về All Kudos); bấm tab Awards rồi tab Kudos thì thấy tab Kudos.

### US014_SeeKudoDetailLoadState — Happy Path

**Given** Sunner vừa mở chi tiết, **When** đang tải, **Then** spinner hiện ở vùng nội dung, thanh trên và thanh tab dưới vẫn ở nguyên chỗ; tải xong thì thẻ hiện.

### US014_SeeKudoDetailLoadState — Error: tải lỗi, đóng popup rồi kéo để tải lại

**Given** lần đọc lỗi, **When** Sunner bấm "Đóng" rồi kéo xuống, **Then** vùng nội dung trống kèm "Kéo xuống để tải lại" cho tới khi tải được theo id.

### US014_SeeKudoDetailLoadState — Error: Kudos không còn

**Given** Kudos đã bị xoá sau khi thẻ được tải, **When** Sunner bấm thẻ đó để mở chi tiết, **Then** hiện câu không tìm thấy thay cho thẻ, không popup, nút back vẫn dùng được.

### US014_SeeKudoDetailLoadState — Error: phiên hết hạn

**Given** máy chủ trả 401 và phiên bị xác nhận hết hạn, **When** chi tiết đang tải, **Then** không có popup lỗi và hộp thoại phiên hết hạn của F001 hiện lên.

### US015_ViewKudoImages — Happy Path

**Given** Kudos có 5 ảnh, **When** Sunner mở chi tiết rồi bấm ảnh thứ 3, **Then** dải hiện 5 ô theo thứ tự và trình xem toàn màn hình mở ở ảnh thứ 3; vuốt ngang sang ảnh thứ 4 (không phóng to); bấm nút đóng thì về chi tiết.

### US015_ViewKudoImages — Error: không có ảnh hoặc ảnh lỗi

**Given** một Kudos không có ảnh và một Kudos có một ảnh tải lỗi, **When** Sunner mở từng chi tiết, **Then** cái đầu không có dải ảnh; cái sau có ô xám ở ảnh lỗi, các ô khác bình thường, không popup; bấm Back khi trình xem đang mở chỉ đóng trình xem.

### US015_ViewKudoImages — Error: đăng xuất để xoá ảnh khỏi máy

**Given** Sunner đã xem ảnh của một Kudos, **When** đăng xuất (hoặc bấm OK ở hộp thoại phiên hết hạn), **Then** bộ nhớ đệm ảnh trong bộ nhớ và trên đĩa bị xoá; đăng nhập lại thì ảnh được tải lại từ máy chủ.

### US016_SeeAnonymousKudos — Happy Path

**Given** Kudos ẩn danh có tên ẩn danh "Anh Hùng Xạ Điêu", **When** nó hiện ở Highlight, All Kudos hoặc chi tiết, **Then** thẻ có biểu tượng ẩn danh, "Anh Hùng Xạ Điêu" và "Người gửi ẩn danh", không có mã phòng ban, sao hay chip của người gửi; người nhận hiện như thường.

### US016_SeeAnonymousKudos — Error: người gửi chính chủ và gọi thẳng máy chủ

**Given** tài khoản đang đăng nhập chính là người gửi, **When** mở thẻ đó, **Then** thẻ vẫn ở dạng ẩn danh, nút tim xám và Kudos này vẫn tính vào "Kudos đã gửi" của họ; còn một tài khoản khác đọc thẳng `kudos_feed` thì mọi cột của người gửi đều rỗng.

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
| Chi tiết: tải lỗi | Popup riêng của chi tiết hiện; Thử lại tải lại; sau Đóng vùng nội dung trống, kéo xuống để tải lại | "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại"; sau Đóng: "Kéo xuống để tải lại" |
| Chi tiết: Kudos không còn | Hiện trạng thái không tìm thấy thay cho thẻ; không popup; nút back dùng được | "Kudos này không còn tồn tại." (D041) |
| Chi tiết: mở lại sau khi rời | Đọc lại từ máy chủ, spinner, dữ liệu lần trước bỏ | "None — silent handling" |
| Chi tiết: nội dung rất dài hoặc nhiều hashtag | Hiện đủ không cắt dòng, màn cuộn | "None — silent handling" |
| Chi tiết: Kudos không có ảnh | Ẩn dải ảnh, không chừa khoảng trống | "None — silent handling" |
| Chi tiết: một ảnh tải chậm hoặc lỗi (kể cả không có phiên) | Ô xám đúng chỗ ảnh; các ảnh khác và cả màn bình thường; không popup | "None — silent handling" |
| Chi tiết: Back khi trình xem ảnh đang mở | Chỉ đóng trình xem, chi tiết giữ nguyên | "None — silent handling" |
| Chi tiết: vuốt ngang trong trình xem ảnh | Sang ảnh kề của cùng Kudos; ở ảnh đầu hoặc cuối thì dừng; không phóng to | "None — silent handling" |
| Chi tiết: kéo xuống để làm mới khi đã có thẻ | Thẻ cũ vẫn hiện trong lúc tải; thành công thì thay; lỗi thì popup, sau Đóng vẫn thẻ cũ | "Không tải được dữ liệu. Vui lòng thử lại." khi lỗi |
| Chi tiết: kéo xuống để làm mới khi lần làm mới trước đã lỗi (thẻ cũ còn, popup đã đóng) | Thẻ cũ bỏ, spinner rồi thẻ mới hoặc lỗi | "Không tải được dữ liệu. Vui lòng thử lại." khi lỗi |
| Đăng xuất hoặc OK ở hộp thoại phiên hết hạn sau khi xem ảnh | Bộ nhớ đệm ảnh Kudos (bộ nhớ và đĩa) bị xoá | "None — silent handling" |
| Chi tiết: nút back hoặc Back hệ thống | Về nơi đã mở (tab Kudos hoặc All Kudos) đúng vị trí cũ; nơi đó không tải lại | "None — silent handling" |
| Chi tiết mở từ All Kudos: bấm lại tab Kudos | Về tab Kudos, cả hai màn con đóng | "None — silent handling" |
| Chi tiết: bấm người gửi, người nhận, hashtag | Chỉ hiện toast; không lọc, không đổi bộ lọc của tab | "Sắp ra mắt" |
| Chi tiết: thả tim | Số tim và màu đổi ngay ở mọi nơi hiện Kudos đó; lỗi tim thì toast lỗi của F006 | Toast lỗi tim của F006 |
| Chi tiết: máy chủ trả 401 | Phiên xác nhận bị từ chối: không popup, F001 hiện hộp thoại phiên hết hạn | Hộp thoại phiên hết hạn của F001 |
| Chi tiết: bấm thẻ khi chưa đăng nhập hoặc phiên đang bị từ chối | Màn chi tiết không mở; chỉ hộp thoại của F001 (nếu có) hiện | "None — silent handling" |
| Chi tiết: xoay máy khi trình xem ảnh mở ở ảnh đã vuốt tới | Trình xem mở lại đúng ảnh đang xem | "None — silent handling" |
| Chi tiết mở từ All Kudos khi danh sách đã hết, rồi back | Danh sách vẫn ở trạng thái đã hết, không đòi thêm trang | "None — silent handling" |
| Kudos ẩn danh (mọi danh sách và chi tiết) | Biểu tượng ẩn danh, tên ẩn danh, dòng "Người gửi ẩn danh"; không mã phòng ban, sao, chip của người gửi; người nhận như thường | "Người gửi ẩn danh" |
| Người gửi xem Kudos ẩn danh của chính mình | Vẫn dạng ẩn danh; nút tim xám; Kudos đó tính vào "Kudos đã gửi" của họ | "None — silent handling" |
| Gọi thẳng máy chủ để biết người gửi Kudos ẩn danh | Mọi cột của người gửi rỗng; lọc theo cột người gửi không khớp dòng ẩn danh nào | "None — chỉ xảy ra ngoài app" |
| Người chưa đăng nhập đọc `kudos_images` hoặc ảnh trong bucket | Bị từ chối | "None — chỉ xảy ra ngoài app" |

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
- **FR-278** → Bấm hashtag, người gửi, người nhận ở All Kudos chỉ hiện "Sắp ra mắt", bộ lọc của tab không đổi; bấm thân thẻ hoặc "Xem chi tiết" mở chi tiết
- **FR-402** → Mọi nút chưa có màn đều hiện "Sắp ra mắt" và không rời màn (trừ thân thẻ và "Xem chi tiết": mở chi tiết)
- **FR-601** → Người chưa đăng nhập bị từ chối; người đã đăng nhập không đọc được `email` Sunner hay dòng tim của người khác (không bảng nào, không khung nhìn nào trả ra); app không ghi được vào bảng của F005; không đọc được ảnh trong bucket `kudos-images` nếu chưa đăng nhập
- **FR-009** → Thêm Kudos ẩn danh với tên ẩn danh trống hoặc dài hơn 50 ký tự bị DB từ chối; Kudos thường có `is_anonymous` sai
- **FR-010** → Một Kudos không nhận được ảnh thứ 6 (vị trí ngoài 1..5 bị từ chối); xoá Kudos thì ảnh của nó mất; người chưa đăng nhập không đọc được `kudos_images` và tệp ảnh
- **FR-011** → Sau khi dựng DB có Kudos với 0, 1 và 5 ảnh, tệp ảnh mở được bằng tài khoản đăng nhập, và có ít nhất một Kudos ẩn danh
- **FR-105** → Bấm thân thẻ hoặc "Xem chi tiết" ở Highlight, ALL KUDOS và All Kudos mở chi tiết đúng Kudos; thanh tab dưới giữ Kudos, header của vỏ không hiện, thanh trên có back và "Kudo"; bấm người gửi, người nhận, hashtag thì không mở
- **FR-106** → Back, nút back về nơi đã mở đúng vị trí và không tải lại nơi đó; bấm lại tab Kudos về tab Kudos; bấm tab Awards rồi tab Kudos vào tab Kudos
- **FR-280** → Mở chi tiết hai lần: lần hai có spinner rồi đọc lại; thẻ của danh sách cũ không được dùng thay cho dữ liệu đọc về
- **FR-281** → Ép lỗi: popup có Đóng, Thử lại; sau Đóng thấy "Kéo xuống để tải lại" và kéo xuống tải lại
- **FR-282** → Mở chi tiết của Kudos đã bị xoá: thấy câu không tìm thấy, không popup, back dùng được
- **FR-283** → Kudos nội dung dài, nhiều hashtag: hiện đủ, màn cuộn, không có "Xem chi tiết"; ảnh chụp máy thử khớp Figma 6885:10128
- **FR-284** → Kudos có 0, 1, 5 ảnh: không dải, 1 ô, 5 ô theo thứ tự; ảnh lỗi là ô xám; thẻ trong danh sách không có ảnh
- **FR-285** → Bấm ảnh mở trình xem ở đúng ảnh; đóng bằng nút đóng, bấm ngoài ảnh, Back hệ thống; Back không rời chi tiết; vuốt ngang sang ảnh kề, không phóng
- **FR-286** → Thả tim ở chi tiết rồi back: tim ở nơi đã mở đã đổi; Kudos của mình nút xám; Copy Link luôn có toast
- **FR-287** → Bấm người gửi, người nhận, hashtag ở chi tiết chỉ hiện "Sắp ra mắt", bộ lọc của tab không đổi
- **FR-288** → Xem ảnh rồi đăng xuất (hoặc OK phiên hết hạn): bộ nhớ đệm ảnh bị xoá; đăng nhập lại thì ảnh tải lại từ máy chủ
- **FR-290** → Kudos ẩn danh: biểu tượng ẩn danh, tên ẩn danh, "Người gửi ẩn danh", không mã phòng ban, sao, chip; ảnh chụp máy thử khớp Figma 6885:10194
- **FR-291** → Đọc thẳng `kudos_feed` của một Kudos ẩn danh: mọi cột `sender_*` rỗng, `is_anonymous` đúng, `anonymous_name` có giá trị; Kudos thường không đổi
- **FR-292** → Người gửi ẩn danh: "Kudos đã gửi" của họ đếm Kudos này, nút tim xám trên Kudos đó, Spotlight chỉ có người nhận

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
| RISK-10 | risk | Màn chi tiết Kudo chỉ có hai khung Figma (thường và ẩn danh) đọc qua plugin; mục MoMorph IzYIL5Q1mp không có ảnh, hạng mục spec hay test case; trình xem ảnh toàn màn hình và các trạng thái lỗi, không tìm thấy không có thiết kế | Bố cục thẻ so ảnh được, còn hành vi và trạng thái phụ dựa vào clarifications và mặc định của người soạn, có thể lệch ý định | [EXPECTED] (ảnh chụp máy thật đã đối chiếu với hai khung Figma, không lệch vật chất; chưa chụp trạng thái cuộn, popup lỗi và vuốt giữa ảnh trong trình xem) |
| RISK-11 | risk | Che người gửi ẩn danh chỉ làm ở `kudos_feed`: một cột `sender_*` thêm nhầm, một khung nhìn mới có thông tin người gửi, hoặc `storage_path` chứa tên người gửi đều làm lộ danh tính cho mọi tài khoản đã đăng nhập | Mất ẩn danh | [EXPECTED] (pgTAP kiểm danh sách cột và giá trị rỗng; `storage_path` không chứa thông tin người gửi) |
| RISK-12 | risk | Ảnh nằm trong bucket riêng tư, tải bằng token phiên qua thư viện Coil mới, đã chạy thử trên máy thật (5 ảnh tải được, đăng xuất rồi đăng nhập tải lại); bộ nhớ đệm ảnh phải được xoá khi phiên kết thúc (BR-018), và token hết hạn giữa chừng làm ảnh thành ô xám mà không báo | Người dùng khác trên cùng máy có thể thấy ảnh đã cache; hoặc thấy ô xám dù mạng ổn | [EXPECTED] (xoá cache khi phiên kết thúc đã chốt: D044, BR-018; bộ nhớ đệm xoá ở `SignedOut` và ở `SignedIn` kế tiếp, kiểm bằng unit test; cách bộ nhớ đệm của Storage ứng xử khi quyền bị thu hồi chưa kiểm) |
| RISK-13 | risk | Màn chi tiết cần vỏ giữ vị trí cuộn của All Kudos (hiện nằm trong màn All Kudos và mất khi màn rời khung) | Back từ chi tiết có thể về đầu danh sách hoặc tải lại All Kudos | [EXPECTED] (đã xử lý: vỏ giữ vị trí cuộn của All Kudos trong `ShellScrollStates.allKudos`; E2E E9 kiểm back về đúng thẻ, không tải lại) |
| RISK-14 | risk | Thay đổi lược đồ (cột `kudos`, bảng `kudos_images`, khung nhìn `kudos_feed`, bucket) trên DB đã có seed và pgTAP đóng băng danh sách cột; seed ảnh cần bước ngoài SQL | Test hiện có đỏ cho tới khi đổi cùng lúc; seed ảnh có thể thiếu nếu quên nạp bucket | [EXPECTED] (đã xử lý: pgTAP đổi cùng lúc; `supabase db reset` tự nạp ảnh seed vào bucket) |
| RISK-15 | risk | Bản app cũ không giải mã được dòng `kudos_feed` ẩn danh (`sender_id`, `sender_name` rỗng), nên một Kudos ẩn danh làm cả danh sách lỗi; migration `20261212013450` không có bản lùi | Trên cơ sở dữ liệu dùng chung, bản app mới phải lên trước hoặc cùng lúc với migration; local không bị ảnh hưởng | [EXPECTED] (ghi ở `backend/README.md`, đầu tệp migration và technical-spec § 5.3) |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F001_SunnerAuthentication | feature | Giữ lớp vỏ có tab Kudos, Back, vị trí cuộn trong phiên, đặt lại khi đăng xuất, kiểm tra phiên và hộp thoại phiên hết hạn khi 401, chỗ hiện toast chung cho "Sắp ra mắt" và Copy Link (toast mới thay toast đang hiện, cùng chữ bỏ qua); mở và rời màn con All Kudos và màn chi tiết Kudo (cờ màn con, back, bấm lại tab, giữ vị trí cuộn của nơi đã mở), ẩn header của vỏ khi các màn này mở; đường đăng xuất và OK phiên hết hạn (F001 sở hữu) kết thúc ở tín hiệu phiên `SignedOut` mà F005 móc vào để xoá bộ nhớ đệm ảnh Kudos | FR-101, FR-102, FR-103, FR-104, FR-105, FR-106, FR-274, FR-288, FR-402, FR-602, FR-261 |
| F002_DisplayLanguage | feature | Ngôn ngữ đang chọn, chuỗi VN/EN/JA của màn Kudos và màn All Kudos (tiêu đề "All Kudos" giữ tiếng Anh; toast lỗi trang kế dùng lại chuỗi lỗi tải có sẵn; nhãn nút back dùng chuỗi back có sẵn), chữ mới của màn chi tiết Kudo (tiêu đề "Kudo" giữ tiếng Anh, "Người gửi ẩn danh", câu không tìm thấy, nhãn đọc ảnh và nút đóng trình xem), ô chọn ngôn ngữ trên header | FR-401, FR-211, FR-274, FR-282, FR-290 |
| F003_HomeEventOverview | feature | Header chung, thanh tab dưới, kiểu spinner, popup lỗi và gợi ý tải lại dùng lại; nút nổi "S", ABOUT KUDOS, "Chi tiết" trên Home là lối vào | FR-101, FR-203, FR-201, FR-273 |
| F004_AwardCatalog | feature | "Chi tiết" của khối Kudos trên Awards là một lối vào | FR-101 |
| F006_KudosHeart | feature | Bảng tim và ngày đặc biệt mà khung nhìn đọc số tim, "mình đã tim", "Kudos do mình gửi", "Số tim bạn nhận được" và cờ `is_special_day` cần; nút tim trên thẻ; dữ liệu tim dùng chung giữa tab Kudos, màn All Kudos và màn chi tiết Kudo | FR-005, FR-211, FR-232, FR-233, FR-277, FR-286 |
| Supabase local stack | infrastructure | Lưu các bảng, khung nhìn, chính sách đọc và dữ liệu seed | FR-001, FR-005, FR-008, FR-009, FR-272, FR-601 |
| Cấu hình tiền tố đường dẫn chia sẻ | config | Host thật được cung cấp sau; cần để ghép đường dẫn Copy Link | FR-260, BR-010 |
| Tên Sunner, Kudos mẫu và quà từ Figma | data | Nguồn dữ liệu seed cho Sunner, Kudos, hashtag, Secret Box | FR-002, FR-006 |
| Biểu tượng và ảnh của màn Kudos (tim, copy, sao, logo KUDOS, banner) | data | Chưa có trong app, cần xuất từ Figma | FR-201, FR-211 |
| Thiết kế MoMorph [iOS] Sun*Kudos_All Kudos (j_a2GQWKDJ) | data | Nguồn bố cục của màn All Kudos (thanh trên, khối tiêu đề, danh sách thẻ, nền key-visual); dữ liệu V1, chưa đối chiếu lại với Figma, không có PNG | FR-103, FR-270 |
| Thiết kế Figma "[iOS] Sun*Kudos_View kudo" (6885:10128) và biến thể ẩn danh (6885:10194), MoMorph IzYIL5Q1mp | data | Nguồn bố cục của màn chi tiết Kudo; MoMorph không có ảnh, hạng mục spec hay test case, hai khung được đọc qua plugin Figma và lưu ở `momorph/` của plan | FR-105, FR-283, FR-290 |
| Supabase Storage (bucket `kudos-images`) | infrastructure | Lưu tệp ảnh của Kudos, chỉ người đã đăng nhập đọc; tệp seed nạp ngoài SQL | FR-010, FR-011, FR-284, FR-601 |
| Thư viện Coil | library | Tải và hiện ảnh Kudos có kèm token phiên; thư viện ảnh đầu tiên của app (trước đây ảnh đại diện chỉ là chữ cái đầu) | FR-284, FR-285 |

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
KUDO_IMAGES_MAX = 5                # số ảnh tối đa của một Kudos (BR-017, FR-010)
ANONYMOUS_NAME_MAX_LENGTH = 50     # độ dài tối đa của tên ẩn danh, CHECK ở DB (D043, FR-009)
```
