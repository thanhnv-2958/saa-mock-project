---
status: draft
authored_by: takumi
created: 2026-12-09
lang: vi
---

**Priority**: P1
**Type**: mixed

## 1. Overview

**Problem:** Sunner mở app SAA 2025 muốn nắm hệ thống giải thưởng của sự kiện: có những giải nào, mỗi giải vinh danh ai, có bao nhiêu giải và giá trị bao nhiêu, mà không phải tìm ở nơi khác. Home chỉ cho xem lướt từng thẻ cắt 3 dòng, chưa đủ để biết số lượng và giá trị.
**Solution:** Giữ vùng "Hệ thống giải thưởng" trên Home (danh sách thẻ cuộn ngang) và thêm màn Awards ở tab Awards: ô chọn giải mở popup menu để chọn 1 trong 6 giải, rồi xem ảnh, tên, mô tả giữ ngắt đoạn, số lượng 2 chữ số kèm đơn vị và 1..n dòng giá trị (số tiền theo ngôn ngữ kèm ghi chú), cuối màn là khối Sun* Kudos tĩnh có nút "Chi tiết ↗" mở tab Kudos. "Chi tiết" trên thẻ Home mở Awards với đúng giải đó. Awards tải dữ liệu RIÊNG ở lần mở tab đầu tiên, có spinner, popup lỗi Đóng/Thử lại, gợi ý "Kéo xuống để tải lại", kéo để làm mới và trạng thái rỗng "Chưa có giải thưởng" của riêng nó; Home giữ nguyên cách tải của mình.
**Scope:** 6 giải thưởng seed sẵn (Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP) với tên, mô tả, đơn vị, ghi chú ba ngôn ngữ, số lượng và dòng giá trị; ảnh đóng gói trong app theo image key; vùng Awards trên Home; màn Awards (header màn, ô chọn và popup menu, nội dung giải, khối Kudos tái dùng, F004 chỉ nối nút "Chi tiết" của khối sang tab Kudos); định dạng số lượng và tiền; trạng thái tải, lỗi, thử lại, rỗng của từng nơi; mô tả giữ ngắt đoạn trên Awards và thành khoảng trắng trên thẻ Home; quyền đọc cho người đã đăng nhập.
**Non-Scope:** Khung màn Home, header và thanh tab dùng chung, ABOUT AWARD, thao tác kéo để làm mới của Home, popup lỗi chung, khối Kudos và cơ chế snackbar dùng chung (F003_HomeEventOverview); tab Awards trong lớp vỏ đã đăng nhập, nút Back, việc giữ giải đang chọn và vị trí cuộn trong phiên, lệnh tải đầu tiên của Home và xử lý lỗi 401 (F001_SunnerAuthentication); chọn ngôn ngữ và ô chọn ngôn ngữ trên header Awards (F002_DisplayLanguage); nội dung màn Kudos và lệnh mở tab Kudos (F005_KudosBoard, F001_SunnerAuthentication; F004 chỉ gọi lệnh đó từ nút "Chi tiết" của khối Kudos trên Awards); bộ nhớ đệm offline; tagline ngắn của web Homepage.

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Sunner đã đăng nhập | Nhân viên Sun* đã vào được Home | Xem nhanh các giải của SAA 2025, rồi xem chi tiết một giải (số lượng, giá trị) bằng ngôn ngữ mình chọn |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Duyệt hệ thống giải thưởng trên Home | Xem danh sách thẻ giải theo ngôn ngữ đang chọn, thấy trạng thái tải/lỗi/rỗng và tải lại được | US001, US002 | FR-001, FR-002, FR-101, FR-201, FR-202, FR-203, FR-204, FR-205, FR-206, FR-207, FR-215, FR-402, FR-403, FR-404, FR-405, FR-406, FR-407, FR-601, FR-602 | BR-001, BR-002, BR-003, BR-004, BR-009, DEC-001, SM-001 | SCR002/REG002 |
| CAP-02 | Mở màn Awards đúng giải từ điểm vào | Bấm "Chi tiết" trên thẻ để sang Awards đúng giải đó; bấm tab Awards hoặc ABOUT AWARD để sang Awards với giải đầu tiên | US003, US006 | FR-102, FR-401 | BR-008 | — |
| CAP-03 | Chọn giải và xem chi tiết trên màn Awards | Chọn 1 trong 6 giải ở ô chọn, xem ảnh, mô tả, số lượng, giá trị theo ngôn ngữ, thấy trạng thái tải/lỗi/rỗng của màn và tải lại được; bấm "Chi tiết" của khối Kudos ở cuối màn để sang tab Kudos | US004, US005, US007 | FR-003, FR-004, FR-005, FR-006, FR-007, FR-208, FR-209, FR-210, FR-211, FR-212, FR-213, FR-214, FR-216, FR-217, FR-218, FR-408, FR-409, FR-410, FR-411, FR-412 | BR-005, BR-006, BR-007, DEC-002 | SCR004_Awards |

**Quy ước ghi mã:** mỗi mã FR/BR/DEC/SM chỉ ghi ở một CAP (CAP chủ). Mã dùng chung cho nhiều CAP ghi ở CAP-01 (BR-001, BR-002, BR-003, FR-406, FR-601, FR-602, SM-001) hoặc CAP-02 (BR-008), dù CAP-03 cũng áp dụng; các action ở technical-spec.md § 2 ghi đủ nơi dùng.

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Khi nào tải lại danh sách giải trên Home | **Đã chốt** (clarifications.md, Session 2026-12-02 spec gaps; giữ nguyên): Home tải một lần khi vào lớp vỏ đã đăng nhập; tải lại khi kéo để làm mới trên Home (F003 sở hữu thao tác, tải lại cả hai khối của Home) hoặc khi bấm Thử lại; chuyển tab giữ dữ liệu và vị trí cuộn; không tải lại khi app về foreground. Tab Awards tải riêng: xem D010 | Đơn giản, khớp "không cache offline"; dữ liệu giải gần như không đổi | no |
| D002 | Cách báo lỗi tải giải thưởng | **Đã chốt** (cùng phiên): popup có "Đóng" và "Thử lại" do F003 sở hữu; trên Home gộp một popup khi cả event và giải thưởng cùng lỗi, Thử lại chỉ tải lại phần lỗi; lời nhắn VN "Không tải được dữ liệu. Vui lòng thử lại." (EN/JA agent soạn). Sau "Đóng", vùng danh sách rỗng kèm gợi ý nhỏ "Kéo xuống để tải lại" (VN/EN/JA). Danh sách rỗng không phải lỗi, hiện "Chưa có giải thưởng". Awards dùng lại đúng popup và chuỗi này cho lần tải của riêng nó (D010) | Một popup chung giữ giao diện nhất quán; gợi ý cho biết cách tải lại sau khi đóng | no |
| D003 | Nhãn trợ năng (TalkBack) của link "Chi tiết ↗" | **Đã chốt** (cùng phiên): đọc "Chi tiết" kèm tên giải, ví dụ "Chi tiết Top Talent" | Nhiều link "Chi tiết" giống nhau trên cùng một màn nên cần tên giải để phân biệt | no |
| D004 | Bản EN/JA của tên, mô tả, đơn vị, ghi chú giá trị giải và các chuỗi mới (lỗi, gợi ý, "Chưa có giải thưởng", "Sắp ra mắt", tiêu đề và nhãn màn Awards) chưa có người bản ngữ duyệt | Dùng bản agent soạn; các dòng seed EN/JA mang chú thích SQL "pending native review", chuỗi giao diện đánh dấu chờ duyệt | Đã chốt trong clarifications; chưa phải bản cuối | no |
| D005 | Kéo để làm mới lỗi khi danh sách đang có dữ liệu thì hiện gì | **Đã chốt** (clarifications.md, câu hỏi Pull-to-refresh fails while data is already shown): giữ dữ liệu cũ; trong lúc làm mới chỉ có chỉ báo kéo để làm mới ở đầu trang; lỗi thì popup "Đóng"/"Thử lại"; sau "Đóng" vẫn là dữ liệu cũ, không trạng thái rỗng, không gợi ý. Rỗng kèm "Kéo xuống để tải lại" chỉ khi chưa có dữ liệu. Áp dụng cho cả Home và Awards | Không làm mất thứ người dùng đang xem chỉ vì một lần tải lại lỗi | no |
| D006 | Số lượng giải và giá trị giải có lưu và hiện không (thay quyết định cũ "không lưu, thêm cùng màn Award Detail") | **Đã chốt, đổi** (clarifications.md, Session 2026-12-03): lưu trong cột `awards.quantity`, `awards.quantity_unit_vn/en/ja` và bảng con `award_prizes` (1..n dòng, số tiền VND nguyên, ghi chú VN/EN/JA); hiện trên màn Awards, vẫn không hiện trên thẻ Home. Chỉ đọc như `awards` | Màn Awards cần số lượng và giá trị; Signature có 2 dòng giá trị nên một cột không đủ | no |
| D007 | Giải không có dòng `award_prizes` nào thì khối "Giá trị giải thưởng" hiện gì | **Đã chốt** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3)): ẩn cả khối (không nhãn, không dòng); đây không phải lỗi tải (FR-217). Không có ràng buộc "ít nhất 1 dòng" ở DB | Dữ liệu seed luôn có ít nhất 1 dòng nên chỉ gặp khi nhập thiếu; thiếu dòng giá trị không đáng làm hỏng cả màn | no |
| D008 | Ô chọn giải và nội dung chi tiết hiện gì khi chưa có dữ liệu (đang tải, lỗi, rỗng) | **Đã chốt** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3)): ẩn ô chọn và khối chi tiết; header chung, banner KUDOS, tiêu đề "Hệ thống giải thưởng SAA 2025" và khối Kudos vẫn hiện; vùng ô chọn và chi tiết chỉ hiện spinner, gợi ý "Kéo xuống để tải lại" hoặc "Chưa có giải thưởng" (FR-216) | Chưa có giải nào để chọn | no |
| D009 | Số lượng giải, đơn vị và giá trị có bắt buộc cho mọi giải không | **Đã chốt** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3)): chặt ở DB — `quantity` NOT NULL và lớn hơn 0; `quantity_unit_vn` NOT NULL và không trống; `award_prizes.amount_vnd` lớn hơn 0; `award_prizes.note_vn` không trống (FR-007); đơn vị và ghi chú EN/JA vẫn tuỳ chọn như các cột `_en/_ja` khác (lùi về VN) | Tránh khối "Số lượng giải thưởng" hoặc dòng giá trị trống ngay từ dữ liệu | no |
| D010 | Awards dùng chung lần tải với Home hay tải riêng | **Đã chốt** (clarifications.md, hai câu cuối Session 2026-12-03, thay cho "dùng chung một lần tải"): Home và Awards tải riêng; mỗi tab tải ở lần mở đầu tiên của mình trong phiên (Home khi vào lớp vỏ như cũ; Awards ở lần mở tab Awards, ABOUT AWARD hoặc "Chi tiết" đầu tiên); các lần chuyển tab sau giữ dữ liệu; làm mới chỉ bằng kéo để làm mới hoặc Thử lại; đăng xuất đặt lại cả hai. Popup, Thử lại và kéo để làm mới của Awards chỉ liên quan tới lần tải của Awards; lỗi event không hiện popup trên Awards | Event không liên quan màn Awards; một lỗi event không nên cản người dùng xem giải | no |
| D011 | Kiểu giao diện của danh sách chọn giải (không có thiết kế) | **Đã chốt** (clarifications.md, Session 2026-12-03): popup menu bật ngay dưới ô, cùng kiểu ô chọn ngôn ngữ hiện có (nền tối, viền vàng nhạt, mục đang chọn tô sáng); chọn xong thì đóng menu, nội dung đổi và cuộn tới khối ảnh giải | Không có thiết kế cho danh sách mở ra; dùng lại kiểu đã duyệt để nhất quán | no |
| D012 | Header chung trên Awards cuộn cùng nội dung hay ghim | **Đã chốt, đổi** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3), quyết định của người dùng): ghim ở trên cùng, cả Awards lẫn Home (thay mặc định "header cuộn cùng nội dung" của Home do F003 sở hữu); Profile không đổi. Trong suốt ở đầu trang; khi nội dung đã cuộn lên dưới header thì có lớp nền bán trong suốt màu nền ứng dụng phía sau, liền với lớp phủ thanh trạng thái hiện có. Lệch thiết kế đã được chấp nhận (FR-218) | Ô chọn ngôn ngữ, tìm kiếm, chuông luôn dùng được khi đang cuộn | no |
| D013 | Giải đang chọn không còn trong dữ liệu sau khi làm mới (hoặc đích của "Chi tiết" không còn) | **Đã chốt** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3)): về giải đầu theo `sort_order` và cuộn lên đầu (BR-008) | Không để màn rơi vào trạng thái không có giải đang chọn | no |
| D014 | Cách ghi ngắt dòng trong mô tả | **Đã chốt** (clarifications.md, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3)): `\n` là xuống dòng, `\n\n` là một dòng trống, đặt theo từng giải đúng bản render Figma (Top Talent theo bản render web); EN/JA theo cùng cấu trúc đoạn (FR-006) | Dữ liệu MoMorph V1 mất ngắt dòng nên phải lấy từ ảnh render | no |
| D015 | Nút "Chi tiết" của khối Kudos trên màn Awards dẫn tới đâu | **Đã chốt** (clarifications.md, Session 2026-12-09 sau Study, Rest Point 1; thay cho quyết định cũ "chưa làm, vẫn "Sắp ra mắt""): mở tab Kudos, cuộn lên đầu, giữ bộ lọc Kudos và trang carousel Highlight đang có (chốt thêm ở clarifications.md, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3), mục "Remaining defaults" (2)); không snackbar, và toast đang hiện (nếu có) vẫn tự mất theo thời gian của nó (FR-412) | Màn Kudos đã có trong plan này (F005_KudosBoard); cùng cách với nút nổi "S", ABOUT KUDOS và "Chi tiết" của khối Kudos trên Home | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** Dữ liệu giải thưởng nằm trong bảng `awards` của Supabase; mỗi giải lưu tên và mô tả bằng VN, EN, JA, image key và thứ tự hiển thị (số lượng, đơn vị và giá trị giải: FR-004, FR-005).
- **FR-002** Dữ liệu seed gồm đúng 6 giải theo thứ tự Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP; tên và mô tả VN lấy nguyên văn từ Figma (tên giải thứ 6 giữ như màn Figma, "MVP (Most Valuable Person)"); mỗi giải kèm số lượng, đơn vị và dòng giá trị theo văn bản Figma; bản EN/JA do agent soạn, mang chú thích SQL "pending native review".
- **FR-003** Số lượng giải và giá trị giải được lưu trong dữ liệu và hiện trên màn Awards; thẻ Home không hiện chúng. *(Đổi so với bản đã ship: trước đây quy định không lưu và không hiển thị; xem D006.)*
- **FR-004** Mỗi giải lưu số lượng giải (số nguyên) và đơn vị bằng VN, EN, JA (ví dụ "Cá nhân", "Tập thể", "Cá nhân hoặc tập thể").
- **FR-005** Mỗi giải có 1..n dòng giá trị; mỗi dòng gồm số tiền (số nguyên VND), ghi chú VN, EN, JA (ví dụ "cho mỗi giải thưởng", "cho giải cá nhân") và thứ tự hiển thị; Signature 2025 - Creator có 2 dòng (cá nhân 5.000.000, tập thể 8.000.000), 5 giải còn lại 1 dòng.
- **FR-006** Mô tả VN của mỗi giải giữ ngắt đoạn theo bản render Figma bằng ký tự xuống dòng trong dữ liệu: `\n` là xuống dòng, `\n\n` là một dòng trống, đặt từng vị trí theo bản render Figma của từng giải (Top Talent theo bản render web); bản EN/JA theo cùng cấu trúc đoạn. Như đã giao: chỉ mô tả của Signature 2025 - Creator (`\n\n`) và MVP (`\n`) có ngắt đoạn, 4 giải còn lại là một đoạn.
- **FR-007** Ràng buộc dữ liệu ở DB: `awards.quantity` NOT NULL và lớn hơn 0; `awards.quantity_unit_vn` NOT NULL và không trống sau khi cắt khoảng trắng; `award_prizes.amount_vnd` lớn hơn 0; `award_prizes.note_vn` không trống sau khi cắt khoảng trắng. Dòng vi phạm bị DB từ chối nên không tới được app. Giải không có dòng `award_prizes` nào vẫn hợp lệ (xem FR-217).

### Navigation (1xx)

- **FR-101** Vùng giải thưởng nằm trên Home, giữa đoạn giới thiệu Root Further và khối Kudos; dữ liệu đã được tải khi Sunner vào app đã đăng nhập nên không phải đi đâu thêm để thấy nó.
- **FR-102** Bấm tab Awards hoặc nút ABOUT AWARD trên Home thì mở màn Awards với giải đầu tiên được chọn và màn ở đầu trang (tab và nút thuộc F001, F003; ý nghĩa của lựa chọn thuộc F004).

### Awards — vùng trên Home và màn Awards (2xx)

- **FR-201** Header vùng trên Home hiện nhãn "Sun* Annual Awards 2025" và tiêu đề "Hệ thống giải thưởng" dưới dạng chữ tĩnh chỉ để đọc, luôn hiện kể cả khi đang tải hay lỗi.
- **FR-202** Các thẻ trên Home xếp thành danh sách cuộn ngang, vuốt trái/phải để xem, theo đúng thứ tự hiển thị của dữ liệu.
- **FR-203** Mỗi thẻ trên Home gồm ảnh giải, tên giải, mô tả đầy đủ bị cắt ở dòng thứ 3 kèm dấu "…" khi dài hơn, và link "Chi tiết ↗".
- **FR-204** Ảnh của thẻ và ảnh giải trên Awards là ảnh đóng gói sẵn trong app, tra theo image key; key không nhận ra thì dùng nền giải thưởng chung.
- **FR-205** Tên và mô tả (và trên Awards cả đơn vị, ghi chú giá trị) hiện theo ngôn ngữ đang chọn; trường nào thiếu bản dịch thì dùng bản VN của trường đó.
- **FR-206** Khi chưa có dữ liệu mà tải lỗi, sau khi đóng popup vùng danh sách (Home) hoặc phần giữa của màn Awards vẫn rỗng và hiện gợi ý nhỏ "Kéo xuống để tải lại" bằng ngôn ngữ đang chọn; khi đã có dữ liệu thì không có trạng thái rỗng và không có gợi ý.
- **FR-207** TalkBack đọc link "Chi tiết ↗" là "Chi tiết" kèm tên giải đang hiển thị.
- **FR-208** Màn Awards có header tĩnh gồm nhãn "Sun* Annual Awards 2025" và tiêu đề "Hệ thống giải thưởng SAA 2025", chỉ để đọc, luôn hiện kể cả khi đang tải hay lỗi.
- **FR-209** Ô chọn giải (viền, nền tối) hiện tên giải đang chọn theo ngôn ngữ kèm mũi tên xuống; bấm ô thì mở popup menu.
- **FR-210** Popup menu bật ngay dưới ô, kiểu giống ô chọn ngôn ngữ (nền tối, viền vàng nhạt, mục đang chọn tô sáng), liệt kê 6 giải theo thứ tự hiển thị; chọn một giải thì menu đóng, nội dung đổi sang giải đó và màn cuộn tới khối ảnh giải; chạm ra ngoài menu thì chỉ đóng menu.
- **FR-211** Nội dung giải gồm ảnh giải căn giữa, hàng tên giải (biểu tượng mục tiêu + tên) và mô tả; mô tả hiện đúng ngắt đoạn có trong dữ liệu.
- **FR-212** Khối "Số lượng giải thưởng" hiện số lượng luôn có tối thiểu 2 chữ số (01, 02, 10) kèm đơn vị theo ngôn ngữ.
- **FR-213** Khối "Giá trị giải thưởng" có một dòng cho mỗi dòng giá trị của giải, gồm số tiền định dạng theo ngôn ngữ (VN "15.000.000 VNĐ"; EN và JA "15,000,000 VND") và ghi chú theo ngôn ngữ.
- **FR-214** Cuối màn Awards luôn có khối Sun* Kudos tĩnh (dùng lại nguyên khối của Home: "Phong trào ghi nhận", "Sun* Kudos", banner, "ĐIỂM MỚI CỦA SAA 2025", nút "Chi tiết ↗"), hiện ở mọi trạng thái tải.
- **FR-215** Thẻ giải trên Home hiện mô tả với mỗi cụm ký tự xuống dòng liền nhau (`\n` hoặc `\n\n`) thành đúng một khoảng trắng, để giao diện Home đã duyệt không đổi [INFERRED: `\n\n` chỉ thành một khoảng trắng].
- **FR-216** Khi màn Awards chưa có dữ liệu (đang tải lần đầu, tải lỗi chưa có dữ liệu, hoặc rỗng) thì ô chọn giải và khối chi tiết giải (ảnh, tên, mô tả, số lượng, giá trị) bị ẩn; header chung, banner KUDOS, tiêu đề màn "Hệ thống giải thưởng SAA 2025" và khối Kudos vẫn hiện; vùng giữa chỉ hiện spinner, gợi ý "Kéo xuống để tải lại" hoặc dòng "Chưa có giải thưởng" tuỳ trạng thái.
- **FR-217** Giải không có dòng `award_prizes` nào thì ẩn cả khối "Giá trị giải thưởng" (nhãn lẫn dòng); đây không phải lỗi tải và không có popup.
- **FR-218** Trên màn Awards, header chung ghim ở trên cùng và không cuộn theo nội dung (nền trong suốt ở đầu trang, lớp nền mờ khi đã cuộn do F003 định nghĩa vì header thuộc F003); chỉ báo kéo để làm mới vẫn thấy được ngay dưới header ghim; các lần cuộn tự động (tới khối ảnh giải, lên đầu trang) không để header che mất nội dung đích [INFERRED]. *(Đổi so với thiết kế: thiết kế để header cuộn cùng nội dung; lệch này đã được chấp nhận.)*

### Interaction (4xx)

- **FR-401** Bấm "Chi tiết" trên một thẻ giải ở Home thì mở màn Awards với đúng giải của thẻ được chọn và màn ở đầu trang. *(Đổi so với bản đã ship: trước đây hiện snackbar "Sắp ra mắt" và ở lại Home.)*
- **FR-402** Trong lúc tải, vùng danh sách trên Home hiện spinner.
- **FR-403** Khi tải lỗi, popup chung của Home (do F003 sở hữu) hiện với nút "Đóng" và "Thử lại"; bấm "Thử lại" chỉ tải lại phần giải thưởng khi chính phần này lỗi.
- **FR-404** Khi không có giải nào, vùng danh sách trên Home hiện dòng "Chưa có giải thưởng" ngay trong vùng; đây không phải lỗi nên không có popup.
- **FR-405** Không có bộ nhớ đệm offline: dữ liệu giải luôn lấy từ Supabase và chỉ giữ trong bộ nhớ lúc app chạy; mất mạng ở lần tải thì báo lỗi.
- **FR-406** Đổi ngôn ngữ thì mọi thẻ trên Home và toàn bộ chữ trên màn Awards (ô chọn, tên, mô tả, đơn vị, ghi chú, tiền) hiện lại ngay bằng ngôn ngữ mới, không tải lại dữ liệu; giải đang chọn giữ nguyên.
- **FR-407** Danh sách trên Home tải một lần khi vào app đã đăng nhập, tải lại khi kéo để làm mới trên Home hoặc khi bấm "Thử lại"; chuyển tab giữ nguyên dữ liệu và vị trí cuộn; không tải lại khi app về foreground. Khi kéo để làm mới lúc đã có dữ liệu, danh sách cũ vẫn hiện, chỉ có chỉ báo kéo để làm mới ở đầu trang; tải lại lỗi thì vẫn giữ danh sách cũ.
- **FR-408** Màn Awards tải dữ liệu riêng của mình ở lần mở đầu tiên trong phiên (qua tab Awards, ABOUT AWARD hoặc "Chi tiết" trên thẻ); các lần chuyển tab sau giữ nguyên dữ liệu, không tải lại; chỉ tải lại bằng kéo để làm mới hoặc "Thử lại"; đăng xuất thì lần mở đầu của phiên sau tải lại. Home không bị ảnh hưởng.
- **FR-409** Trong lúc tải, màn Awards hiện spinner thay cho nội dung giải; tải lỗi thì hiện popup "Đóng"/"Thử lại" giống Home, chỉ nói về lần tải của Awards (lỗi event không hiện); sau "Đóng" khi chưa có dữ liệu, phần giữa của màn trống kèm gợi ý "Kéo xuống để tải lại".
- **FR-410** Kéo xuống ở đầu màn Awards thì tải lại danh sách giải (chỉ phần Awards); nội dung cũ vẫn hiện trong lúc tải và khi tải lại lỗi; bỏ qua khi đang tải.
- **FR-411** Khi không có giải nào, màn Awards hiện dòng "Chưa có giải thưởng"; đây không phải lỗi nên không có popup.
- **FR-412** Bấm "Chi tiết" của khối Kudos ở Awards thì mở tab Kudos ở đầu trang, bộ lọc Kudos và trang carousel Highlight đang có giữ nguyên, không hiện snackbar mới (toast đang hiện tự mất theo thời gian của nó); quay lại tab Awards thì dữ liệu, giải đang chọn và vị trí cuộn của Awards như cũ (F001 giữ theo phiên). *(Đổi so với bản đã ship: trước đây hiện snackbar "Sắp ra mắt" và ở lại Awards.)*

### Security (6xx)

- **FR-601** Chỉ người đã đăng nhập đọc được dữ liệu giải thưởng (bảng giải và bảng dòng giá trị); người chưa đăng nhập đọc được 0 dòng và không ai ghi được qua API.
- **FR-602** Khi Supabase trả 401 lúc tải giải thưởng (ở Home hoặc ở Awards) và app xác nhận phiên bị từ chối (F001 FR-108), không hiện popup lỗi và vùng không hiện lỗi riêng; luồng chuyển cho hộp thoại phiên hết hạn của F001. Chưa xác nhận thì là lỗi tải thường (popup Đóng / Thử lại).

## 5. Business Rules

- Mỗi trường (tên, mô tả, đơn vị, ghi chú giá trị) lấy theo ngôn ngữ đang chọn; trống hoặc thiếu thì lấy bản VN của đúng trường đó (BR-001)
- Ảnh tra theo image key trong ánh xạ có sẵn trong app; key không có trong ánh xạ thì dùng nền giải thưởng chung (BR-002)
- Giải và dòng giá trị xếp theo thứ tự hiển thị tăng dần của dữ liệu, app không tự sắp lại (BR-003)
- Dữ liệu giải chỉ đọc: người đã đăng nhập đọc được, người chưa đăng nhập đọc 0 dòng, không vai trò nào ghi được qua API, áp dụng cho cả bảng giải và bảng dòng giá trị (BR-004)
- Số lượng giải luôn hiện tối thiểu 2 chữ số: 01, 02, 10; đơn vị đi sau số theo ngôn ngữ (BR-005)
- Tiền hiện theo ngôn ngữ từ số nguyên VND: VN "15.000.000 VNĐ", EN và JA "15,000,000 VND"; ghi chú đi sau số tiền (BR-006)
- Số khối giá trị của một giải bằng số dòng giá trị của giải đó, theo thứ tự hiển thị: 1 dòng thì 1 khối, Signature 2025 - Creator 2 dòng thì 2 khối (BR-007)
- Giải đang chọn trên màn Awards xác định bằng giải chứ không bằng tên; mặc định là giải đầu; mở từ tab hoặc ABOUT AWARD thì giải đầu, từ "Chi tiết" thì giải của thẻ; chọn từ menu đổi giải; đổi ngôn ngữ giữ giải; giải không còn trong dữ liệu (sau khi làm mới, hoặc đích của "Chi tiết" không còn tồn tại) thì về giải đầu theo thứ tự hiển thị và cuộn lên đầu (BR-008)
- Thẻ Home hiện mô tả với ngắt dòng thành khoảng trắng (mỗi cụm `\n` hoặc `\n\n` thành một khoảng trắng); màn Awards giữ nguyên ngắt đoạn: `\n` là xuống dòng, `\n\n` là một dòng trống, vị trí theo bản render Figma của từng giải (BR-009)
- Vùng danh sách trên Home hiện spinner khi tải, danh sách thẻ khi có giải, "Chưa có giải thưởng" khi rỗng, vùng rỗng khi lỗi (kèm gợi ý "Kéo xuống để tải lại" sau khi đóng popup) và không hiện gì thêm khi 401; header luôn hiện (DEC-001)
- Màn Awards: header chung, tiêu đề màn và khối Kudos luôn hiện; ô chọn và nội dung giải ẩn khi chưa có dữ liệu; phần giữa hiện spinner khi tải, ô chọn kèm nội dung giải khi có giải (khối "Giá trị giải thưởng" ẩn nếu giải không có dòng giá trị), "Chưa có giải thưởng" khi rỗng, phần trống khi lỗi (kèm gợi ý sau khi đóng popup), nội dung cũ khi làm mới hoặc làm mới lỗi, và không hiện gì thêm khi 401 (DEC-002)
- Việc tải danh sách (của Home và của Awards, mỗi nơi một máy trạng thái độc lập) đi qua các trạng thái: chưa tải, đang tải, có giải, rỗng, lỗi, lỗi đã đóng popup, đang làm mới (đã có dữ liệu), làm mới lỗi, phiên bị từ chối; từ lỗi chỉ tải lại khi bấm "Thử lại" hoặc kéo để làm mới, còn khi đã có dữ liệu thì dữ liệu cũ luôn được giữ (SM-001)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Home — vùng Awards (khung màn thuộc F003_HomeEventOverview) | SCR002/REG002 | Header "Sun* Annual Awards 2025" / "Hệ thống giải thưởng", rồi danh sách thẻ giải cuộn ngang; mỗi thẻ có ảnh, tên, mô tả cắt 3 dòng (ngắt đoạn thành khoảng trắng) và "Chi tiết ↗"; hoặc spinner, dòng "Chưa có giải thưởng", hoặc (chỉ khi chưa có dữ liệu) vùng rỗng kèm gợi ý "Kéo xuống để tải lại" sau khi đóng popup lỗi | Vuốt ngang xem các thẻ; bấm "Chi tiết ↗" thì sang màn Awards đúng giải đó; kéo để làm mới Home (thao tác của F003) |
| Awards (màn mới, F004 sở hữu khung màn) | SCR004_Awards | Header màn "Sun* Annual Awards 2025" / "Hệ thống giải thưởng SAA 2025", ô chọn giải, ảnh giải, tên, mô tả giữ ngắt đoạn, "Số lượng giải thưởng" (2 chữ số + đơn vị), "Giá trị giải thưởng" (1..n dòng), khối Sun* Kudos ở cuối; hoặc spinner, "Chưa có giải thưởng", phần trống kèm "Kéo xuống để tải lại" | Bấm ô chọn rồi chọn 1 trong 6 giải; cuộn xem; kéo để làm mới; bấm "Chi tiết ↗" của Kudos thì sang tab Kudos ở đầu trang; header chung (ghim ở trên cùng, không cuộn theo nội dung), ô chọn ngôn ngữ, thanh tab dưới do F003, F002, F001 sở hữu |

Vùng trên Home gồm hai phần theo thiết kế MoMorph Home: header vùng (mục 4.1, chỉ để đọc) và danh sách thẻ cuộn ngang (mục 4.2). Popup lỗi do F003 hiện chứ không nằm trong vùng. Màn Awards theo thiết kế MoMorph [iOS] Award_MVP (b2BuS8HYIt) và các màn award khác cùng template (FQoJZLkG_d, QQvsfK3yaK, 7y195PPTxQ, O98TwiHaJe); Top Talent không có màn iOS nên dùng nội dung của màn web zFYDgyj_pD; danh sách mở ra của ô chọn không có thiết kế. Không mô tả giá trị hình ảnh ở đây; so khớp hình ảnh với Figma do tester thực hiện.

### User Journey

1. Sunner đăng nhập xong (hoặc mở app khi còn phiên); app tải dữ liệu Home một lần ở nền.
2. Sunner ở Home, cuộn xuống "Hệ thống giải thưởng", dưới đoạn giới thiệu Root Further; thấy các thẻ Top Talent, Top Project, Top Project Leader… và vuốt ngang tới MVP. Đổi ngôn ngữ ở header thì tên và mô tả các thẻ đổi ngay.
3. Sunner bấm "Chi tiết ↗" trên thẻ Top Project; app sang màn Awards (tab Awards) với Top Project được chọn, ở đầu trang. Lần mở Awards đầu tiên này thấy spinner rồi nội dung, vì Awards tải dữ liệu riêng của mình.
4. Sunner đọc ảnh, tên, mô tả, "Số lượng giải thưởng" 02 Tập thể và "Giá trị giải thưởng" 15.000.000 VNĐ cho mỗi giải thưởng; cuộn xuống thấy khối Sun* Kudos tĩnh; bấm "Chi tiết ↗" của khối thì sang tab Kudos ở đầu trang (bộ lọc Kudos giữ nguyên), quay lại tab Awards thì mọi thứ như cũ.
5. Sunner cuộn lên, bấm ô chọn; popup menu bật dưới ô với 6 giải, Top Project được tô sáng; chọn Signature 2025 - Creator thì menu đóng, nội dung đổi và màn cuộn tới khối ảnh giải; thấy 2 dòng giá trị (5.000.000 cho cá nhân, 8.000.000 cho tập thể).
6. Sunner đổi ngôn ngữ sang EN: tiền hiện "5,000,000 VND", đơn vị và ghi chú đổi theo, giải vẫn là Signature.
7. Sunner sang Home rồi quay lại tab Awards: không tải lại, giải đang chọn và vị trí cuộn như cũ (do F001). Bấm ABOUT AWARD trên Home thì Awards mở với giải đầu tiên ở đầu trang.
8. Nếu lần tải Awards lỗi, popup "Đóng"/"Thử lại" hiện; "Thử lại" tải lại, "Đóng" để phần giữa trống kèm "Kéo xuống để tải lại" và Sunner kéo xuống để tải lại. Lỗi chỉ của event (Home) không làm hiện popup trên Awards.

## 7. User Stories

### US001_BrowseAwardCatalog — Xem hệ thống giải thưởng trên Home

**Actor:** Sunner đã đăng nhập
**Goal:** Xem danh sách các giải của SAA 2025 ngay trên Home, bằng ngôn ngữ mình đã chọn.
**Business value:** Sunner hiểu sự kiện trao những giải nào mà không phải tìm ở nơi khác.

**Acceptance Criteria:**
- [ ] Vùng giải thưởng nằm giữa đoạn Root Further và khối Kudos, có header "Sun* Annual Awards 2025" và "Hệ thống giải thưởng".
- [ ] Có đúng 6 thẻ theo thứ tự Top Talent, Top Project, Top Project Leader, Best Manager, Signature 2025 - Creator, MVP; vuốt ngang xem được hết.
- [ ] Mỗi thẻ có ảnh, tên, mô tả cắt 3 dòng kèm "…" khi dài hơn (ngắt đoạn của dữ liệu hiện thành khoảng trắng, giao diện không đổi), và "Chi tiết ↗".
- [ ] Đổi ngôn ngữ thì tên và mô tả đổi theo ngay; trường thiếu bản dịch hiện bản VN.
- [ ] Thẻ có image key lạ vẫn hiện, với nền giải thưởng chung.
- [ ] TalkBack đọc mỗi link là "Chi tiết" kèm tên giải.

### US002_SeeAwardListState — Thấy trạng thái tải danh sách giải trên Home

**Actor:** Sunner đã đăng nhập
**Goal:** Biết danh sách giải đang tải, tải lỗi, hay chưa có giải, và tải lại được khi lỗi.
**Business value:** Sunner không phải đoán một vùng trống là lỗi hay là chưa có dữ liệu.

**Acceptance Criteria:**
- [ ] Đang tải thì vùng danh sách hiện spinner, header vẫn hiện.
- [ ] Tải lỗi thì popup chung hiện với "Đóng" và "Thử lại"; "Thử lại" chỉ tải lại phần giải thưởng khi phần này lỗi.
- [ ] Khi chưa có dữ liệu, sau "Đóng" vùng danh sách rỗng kèm gợi ý "Kéo xuống để tải lại"; kéo để làm mới thì tải lại.
- [ ] Khi đã có danh sách, kéo để làm mới giữ nguyên danh sách cũ (chỉ có chỉ báo kéo để làm mới); nếu lỗi thì popup hiện và sau "Đóng" danh sách cũ vẫn hiện, không rỗng, không gợi ý.
- [ ] Không có giải nào thì hiện "Chưa có giải thưởng" trong vùng, không popup.
- [ ] Nếu Supabase từ chối vì phiên hết hạn thì chỉ hiện hộp thoại phiên hết hạn của F001, không popup lỗi.
- [ ] Chuyển tab không làm Home tải lại; không có dữ liệu lưu offline.

### US003_OpenAwardDetailFromCard — Bấm "Chi tiết" trên thẻ giải để xem chi tiết giải đó

**Actor:** Sunner đã đăng nhập
**Goal:** Từ một thẻ giải trên Home, đi thẳng tới trang chi tiết của chính giải đó.
**Business value:** Sunner không phải tự tìm lại giải mình vừa quan tâm trên màn Awards.

**Acceptance Criteria:**
- [ ] Bấm "Chi tiết ↗" trên thẻ nào thì sang màn Awards với đúng giải của thẻ đó được chọn (ô chọn hiện tên giải đó).
- [ ] Màn Awards ở đầu trang, bất kể vị trí cuộn trước đó.
- [ ] Không còn snackbar "Sắp ra mắt" cho link này. *(Đổi so với bản đã ship.)*
- [ ] Nếu giải của thẻ không còn trong dữ liệu Awards khi tải xong thì màn hiện giải đầu tiên, ở đầu trang.

### US004_SelectAward — Chọn một giải từ ô chọn

**Actor:** Sunner đã đăng nhập
**Goal:** Chuyển sang xem một giải khác trong 6 giải ngay trên màn Awards.
**Business value:** Sunner so sánh các giải mà không phải quay lại Home.

**Acceptance Criteria:**
- [ ] Ô chọn hiện tên giải đang chọn theo ngôn ngữ kèm mũi tên xuống; bấm thì popup menu bật ngay dưới ô.
- [ ] Menu liệt kê 6 giải theo thứ tự hiển thị, kiểu như ô chọn ngôn ngữ, giải đang chọn được tô sáng.
- [ ] Chọn một giải thì menu đóng, nội dung đổi sang giải đó và màn cuộn tới khối ảnh giải.
- [ ] Chạm ra ngoài menu thì menu đóng và giải đang chọn không đổi.

### US005_ViewAwardDetail — Xem chi tiết một giải

**Actor:** Sunner đã đăng nhập
**Goal:** Biết đầy đủ về giải đang chọn: ảnh, mô tả, có bao nhiêu giải, giá trị bao nhiêu, bằng ngôn ngữ mình chọn.
**Business value:** Sunner hiểu mức vinh danh và phần thưởng của từng giải.

**Acceptance Criteria:**
- [ ] Màn hiện ảnh giải, tên giải và mô tả giữ ngắt đoạn.
- [ ] "Số lượng giải thưởng" hiện số 2 chữ số (01, 02, 10) kèm đơn vị đúng ngôn ngữ.
- [ ] "Giá trị giải thưởng" có 1 khối cho giải 1 dòng, 2 khối cho Signature 2025 - Creator; số tiền VN "15.000.000 VNĐ", EN/JA "15,000,000 VND", kèm ghi chú đúng ngôn ngữ.
- [ ] Đổi ngôn ngữ thì mọi chữ đổi ngay, giải đang chọn giữ nguyên; trường thiếu bản dịch hiện bản VN.
- [ ] Cuối màn là khối Sun* Kudos tĩnh; bấm "Chi tiết ↗" của khối thì sang tab Kudos ở đầu trang, bộ lọc Kudos giữ nguyên, không snackbar. *(Đổi so với bản đã ship.)*
- [ ] Giải không có dòng giá trị thì khối "Giá trị giải thưởng" ẩn hẳn (không nhãn, không dòng), không lỗi.
- [ ] Mô tả hiện `\n` là xuống dòng và `\n\n` là một dòng trống, đúng vị trí theo bản render Figma của từng giải.
- [ ] Header chung ghim ở trên cùng khi cuộn: trong suốt ở đầu trang, đã cuộn thì có lớp nền mờ phía sau (F003 định nghĩa).

### US006_OpenAwardsFromTabOrAbout — Mở màn Awards bằng tab hoặc ABOUT AWARD

**Actor:** Sunner đã đăng nhập
**Goal:** Vào màn Awards mà chưa chọn giải cụ thể nào và thấy ngay giải đầu tiên.
**Business value:** Sunner có điểm bắt đầu rõ ràng khi khám phá hệ thống giải thưởng.

**Acceptance Criteria:**
- [ ] Bấm tab Awards thì thấy giải đầu tiên, ở đầu trang (lần đầu trong phiên; các lần sau giữ như F001 quy định).
- [ ] Bấm ABOUT AWARD trên Home thì sang Awards với giải đầu tiên, ở đầu trang, bất kể giải đang chọn trước đó.

### US007_SeeAwardsScreenState — Thấy trạng thái tải của màn Awards

**Actor:** Sunner đã đăng nhập
**Goal:** Biết màn Awards đang tải, tải lỗi, hay chưa có giải, và tải lại được khi lỗi, độc lập với Home.
**Business value:** Một lỗi của Home không cản Sunner xem giải; một vùng trống không bị nhầm là lỗi.

**Acceptance Criteria:**
- [ ] Lần mở tab đầu tiên trong phiên thì màn tải dữ liệu riêng: spinner thay cho ô chọn và nội dung giải (cả hai ẩn), header chung, tiêu đề màn và khối Kudos vẫn hiện; tải lỗi hoặc rỗng thì ô chọn và nội dung giải cũng ẩn.
- [ ] Tải lỗi thì popup "Đóng"/"Thử lại" hiện; "Thử lại" chỉ tải lại phần Awards.
- [ ] Khi chưa có dữ liệu, sau "Đóng" phần giữa trống kèm gợi ý "Kéo xuống để tải lại"; kéo để làm mới thì tải lại.
- [ ] Khi đã có nội dung, kéo để làm mới giữ nội dung cũ (chỉ có chỉ báo); nếu lỗi thì popup hiện và sau "Đóng" nội dung cũ vẫn ở đó, không rỗng, không gợi ý.
- [ ] Không có giải nào thì hiện "Chưa có giải thưởng", không popup.
- [ ] Nếu Supabase từ chối vì phiên hết hạn thì chỉ hiện hộp thoại phiên hết hạn của F001.
- [ ] Lỗi chỉ ở event của Home thì Awards không hiện popup; chuyển tab rồi quay lại không tải lại.
- [ ] Kéo để làm mới ở đầu trang: chỉ báo thấy được ngay dưới header ghim.
- [ ] Làm mới xong mà giải đang chọn không còn trong dữ liệu thì về giải đầu theo thứ tự hiển thị và cuộn lên đầu.

## 8. Scenarios

### US001_BrowseAwardCatalog — Happy Path

**Given** Sunner đã đăng nhập và Home đang ở VN, **When** Sunner tới Home sau khi dữ liệu tải xong, **Then** vùng giải thưởng hiện 6 thẻ theo thứ tự seed, mỗi thẻ có ảnh, tên, mô tả cắt 3 dòng và "Chi tiết ↗".

### US001_BrowseAwardCatalog — Error: thiếu bản dịch của một trường

**Given** một giải thiếu mô tả bản EN, **When** Sunner đổi ngôn ngữ sang EN, **Then** tên giải hiện bằng EN còn mô tả của giải đó hiện bằng VN, không có chỗ trống.

### US002_SeeAwardListState — Happy Path

**Given** Sunner vào app đã đăng nhập khi mạng bình thường, **When** dữ liệu đang tải, **Then** vùng danh sách hiện spinner rồi chuyển thành danh sách thẻ khi tải xong.

### US002_SeeAwardListState — Error: tải lần đầu lỗi, đóng popup rồi kéo để làm mới

**Given** lần tải đầu giải thưởng lỗi (chưa có dữ liệu) nên popup chung hiện với "Đóng" và "Thử lại", **When** Sunner bấm "Đóng", **Then** popup tắt và vùng danh sách trống kèm "Kéo xuống để tải lại"; khi mạng có lại và Sunner kéo Home xuống, vùng hiện spinner rồi danh sách thẻ.

### US002_SeeAwardListState — Error: kéo để làm mới lỗi khi đã có dữ liệu

**Given** danh sách đang hiện 6 thẻ, **When** Sunner kéo để làm mới và lần tải lỗi rồi bấm "Đóng" trên popup, **Then** trong lúc tải 6 thẻ vẫn hiện, và sau "Đóng" 6 thẻ cũ vẫn ở đó, không trạng thái rỗng, không gợi ý.

### US002_SeeAwardListState — Error: tải lỗi rồi bấm Thử lại

**Given** popup lỗi đang hiện chỉ vì phần giải thưởng lỗi, **When** mạng có lại và Sunner bấm "Thử lại", **Then** chỉ phần giải thưởng tải lại và hiện danh sách thẻ.

### US002_SeeAwardListState — Error: chưa có giải nào

**Given** dữ liệu giải thưởng đang trống, **When** tải xong, **Then** vùng hiện "Chưa có giải thưởng", không có popup.

### US002_SeeAwardListState — Error: phiên hết hạn

**Given** phiên đã hết hạn, **When** Supabase trả 401 lúc tải giải thưởng, **Then** chỉ hộp thoại phiên hết hạn của F001 hiện lên và popup lỗi không hiện.

### US003_OpenAwardDetailFromCard — Happy Path

**Given** danh sách thẻ đã hiện, **When** Sunner bấm "Chi tiết ↗" trên thẻ Top Project, **Then** màn Awards mở ở đầu trang với Top Project được chọn, thấy "Số lượng giải thưởng" 02 Tập thể.

### US003_OpenAwardDetailFromCard — Error: Awards chưa có dữ liệu và tải lỗi

**Given** đây là lần mở Awards đầu tiên và mạng vừa mất, **When** Sunner bấm "Chi tiết ↗" trên thẻ Best Manager, **Then** sang Awards, thấy spinner rồi popup lỗi; sau khi bấm "Thử lại" và tải xong, màn hiện Best Manager (giải đã chọn được giữ).

### US004_SelectAward — Happy Path

**Given** Awards đang hiện Top Talent, **When** Sunner bấm ô chọn rồi chọn "Best Manager", **Then** menu đóng, ô chọn hiện Best Manager, nội dung và số lượng 01 Cá nhân, giá trị 10.000.000 VNĐ hiện ra, màn cuộn tới khối ảnh giải.

### US004_SelectAward — Error: chạm ra ngoài menu

**Given** menu chọn giải đang mở, **When** Sunner chạm ra ngoài menu, **Then** menu đóng và giải đang chọn không đổi.

### US005_ViewAwardDetail — Happy Path

**Given** Awards đang hiện MVP ở VN, **When** Sunner xem màn, **Then** thấy ảnh MVP, tên "MVP (Most Valuable Person)", mô tả giữ ngắt đoạn, "Số lượng giải thưởng" 01 Cá nhân, "Giá trị giải thưởng" 15.000.000 VNĐ cho giải cá nhân, rồi khối Kudos ở cuối.

### US005_ViewAwardDetail — Happy Path: giải có 2 dòng giá trị

**Given** Awards đang hiện Signature 2025 - Creator, **When** Sunner xem màn, **Then** thấy 2 dòng giá trị: 5.000.000 VNĐ cho giải cá nhân và 8.000.000 VNĐ cho giải tập thể, đơn vị số lượng "Cá nhân hoặc tập thể".

### US005_ViewAwardDetail — Error: thiếu bản dịch của một trường

**Given** một giải thiếu ghi chú giá trị bản JA, **When** Sunner đổi ngôn ngữ sang JA, **Then** số tiền vẫn hiện theo định dạng JA (ví dụ "5,000,000 VND") còn ghi chú của dòng đó hiện bằng VN, không có chỗ trống.

### US005_ViewAwardDetail — Error: giải không có dòng giá trị

**Given** một giải không có dòng `award_prizes` nào, **When** Sunner xem giải đó, **Then** khối "Giá trị giải thưởng" ẩn hẳn (không nhãn, không dòng), các khối còn lại vẫn hiện, không popup.

### US005_ViewAwardDetail — Happy Path: header ghim khi cuộn

**Given** Awards đang hiện một giải, **When** Sunner cuộn xuống đọc mô tả, **Then** header chung vẫn ở trên cùng; ở đầu trang header trong suốt, khi nội dung đã cuộn lên dưới header thì có lớp nền mờ phía sau, ô chọn ngôn ngữ, tìm kiếm, chuông vẫn dùng được.

### US005_ViewAwardDetail — Happy Path: "Chi tiết" của khối Kudos mở tab Kudos

**Given** Awards đang hiện một giải và Sunner đã cuộn tới khối Kudos ở cuối, **When** Sunner bấm "Chi tiết ↗" của khối, **Then** app sang tab Kudos ở đầu trang với bộ lọc Kudos như đang có, không snackbar; khi Sunner quay lại tab Awards bằng thanh tab thì giải đang chọn và vị trí cuộn như cũ.

### US006_OpenAwardsFromTabOrAbout — Happy Path

**Given** Sunner ở Home và đang chưa mở Awards trong phiên, **When** Sunner bấm tab Awards, **Then** Awards mở với giải đầu tiên (Top Talent) ở đầu trang.

### US006_OpenAwardsFromTabOrAbout — Error: ABOUT AWARD khi đang chọn giải khác

**Given** trước đó Sunner đã chọn MVP trên Awards rồi về Home, **When** Sunner bấm ABOUT AWARD, **Then** Awards mở với giải đầu tiên, không phải MVP, ở đầu trang.

### US007_SeeAwardsScreenState — Happy Path

**Given** Sunner mở tab Awards lần đầu khi mạng bình thường, **When** dữ liệu đang tải, **Then** phần giữa hiện spinner (header màn và khối Kudos vẫn hiện) rồi chuyển thành ô chọn kèm nội dung giải.

### US007_SeeAwardsScreenState — Error: tải lần đầu lỗi, đóng popup rồi kéo để làm mới

**Given** lần tải đầu của Awards lỗi nên popup hiện, **When** Sunner bấm "Đóng", **Then** popup tắt và phần giữa trống kèm "Kéo xuống để tải lại"; khi mạng có lại và Sunner kéo xuống, hiện spinner rồi nội dung.

### US007_SeeAwardsScreenState — Error: kéo để làm mới lỗi khi đã có nội dung

**Given** Awards đang hiện một giải, **When** Sunner kéo để làm mới và lần tải lỗi rồi bấm "Đóng", **Then** nội dung cũ vẫn hiện suốt, không trạng thái rỗng, không gợi ý.

### US007_SeeAwardsScreenState — Error: chỉ event của Home lỗi

**Given** khối event của Home đã lỗi còn awards tải ổn, **When** Sunner mở tab Awards, **Then** Awards tải và hiện nội dung bình thường, không có popup lỗi.

### US007_SeeAwardsScreenState — Error: chưa có giải nào

**Given** dữ liệu giải thưởng đang trống, **When** Awards tải xong, **Then** hiện "Chưa có giải thưởng", không popup, khối Kudos vẫn hiện.

### US007_SeeAwardsScreenState — Error: phiên hết hạn

**Given** phiên đã hết hạn, **When** Supabase trả 401 lúc Awards tải, **Then** chỉ hộp thoại phiên hết hạn của F001 hiện lên và popup lỗi không hiện.

### US007_SeeAwardsScreenState — Error: giải đang chọn không còn sau khi làm mới

**Given** Awards đang hiện MVP, **When** Sunner kéo để làm mới và dữ liệu mới không còn MVP, **Then** màn hiện giải đầu tiên theo thứ tự hiển thị và cuộn lên đầu; chỉ báo kéo để làm mới đã thấy được ngay dưới header ghim trong lúc tải.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Mất mạng hoặc máy chủ lỗi khi tải (Home) | Popup chung của Home hiện; vùng danh sách trống; header và các phần khác của Home vẫn hiện | "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại" |
| Mất mạng hoặc máy chủ lỗi khi Awards tải | Popup Đóng/Thử lại hiện; phần giữa của Awards trống; header màn và khối Kudos vẫn hiện | "Không tải được dữ liệu. Vui lòng thử lại." kèm "Đóng" và "Thử lại" |
| Sunner bấm "Đóng" trên popup lỗi của lần tải đầu (chưa có dữ liệu) | Popup tắt; vùng danh sách (Home) hoặc phần giữa (Awards) trống kèm gợi ý | "Kéo xuống để tải lại" |
| Bảng giải thưởng không có dòng nào | Home và Awards đều hiện trạng thái rỗng, không popup | "Chưa có giải thưởng" |
| Supabase trả 401 lúc tải | Phiên xác nhận bị từ chối: không popup, không lỗi riêng, F001 hiện hộp thoại phiên hết hạn. Chưa xác nhận: popup lỗi thường | Hộp thoại phiên hết hạn của F001 |
| Cả event và giải thưởng cùng lỗi trên Home | Một popup chung; "Thử lại" chỉ tải lại phần lỗi | "Không tải được dữ liệu. Vui lòng thử lại." |
| Chỉ event lỗi, mở tab Awards | Awards tải và hiện bình thường; không popup | "None — silent handling" |
| Kéo để làm mới hoặc bấm "Thử lại" khi đang tải | Bỏ qua, không sinh thêm lần tải | "None — silent handling" |
| Chuyển tab sau khi cả hai đã tải, hoặc app về foreground | Không tải lại; dữ liệu giữ nguyên | "None — silent handling" |
| Đăng xuất rồi đăng nhập lại | Home và Awards về chưa tải; lần mở đầu của phiên mới tải lại | "None — silent handling" |
| Một giải thiếu tên, mô tả, đơn vị hoặc ghi chú ở ngôn ngữ đang chọn | Trường thiếu dùng bản VN, trường còn lại vẫn theo ngôn ngữ đang chọn | "None — silent handling" |
| Image key không có trong app (hoặc để trống) | Thẻ và ảnh giải dùng nền giải thưởng chung | "None — silent handling" |
| Mô tả dài hơn 3 dòng, hoặc ngắn hơn 3 dòng (thẻ Home) | Dài thì cắt ở dòng 3 kèm "…"; ngắn thì hiện đủ, không thêm "…" | "None — silent handling" |
| Mô tả có ngắt đoạn | Thẻ Home hiện như một dòng liền (ngắt thành khoảng trắng); Awards giữ ngắt đoạn | "None — silent handling" |
| Giải có 1 hoặc 2 dòng giá trị | Awards hiện 1 hoặc 2 khối "Giá trị giải thưởng" | "None — silent handling" |
| Giải không có dòng giá trị nào | Ẩn cả khối "Giá trị giải thưởng" (nhãn lẫn dòng); không lỗi, không popup (FR-217, D007) | "None — silent handling" |
| Số lượng 1, 2, 10 | Hiện "01", "02", "10" | "None — silent handling" |
| Đổi ngôn ngữ khi đang tải, đang lỗi hoặc đang mở menu chọn giải | Chữ tĩnh, popup, gợi ý, ô chọn, nhãn menu đổi ngay; tải xong thì nội dung theo ngôn ngữ đang chọn; giải đang chọn giữ nguyên | Chữ hiện bằng ngôn ngữ vừa chọn |
| Chọn lại đúng giải đang chọn | Menu đóng, màn vẫn cuộn tới khối ảnh giải | "None — silent handling" |
| Bấm "Chi tiết" trên thẻ Home khi Awards chưa tải | Sang Awards, thấy spinner rồi giải của thẻ khi tải xong | "None — silent handling" |
| Làm mới xong mà giải đang chọn không còn trong dữ liệu | Về giải đầu tiên theo thứ tự hiển thị và cuộn lên đầu (D013) | "None — silent handling" |
| Kéo để làm mới khi đang có dữ liệu | Nội dung cũ vẫn hiện trong lúc làm mới, chỉ có chỉ báo kéo để làm mới ở đầu trang | "None — silent handling" |
| Kéo để làm mới lỗi khi đang có dữ liệu | Popup hiện; nội dung cũ vẫn hiện; sau "Đóng" vẫn là nội dung cũ, không trạng thái rỗng, không gợi ý | "Không tải được dữ liệu. Vui lòng thử lại." |
| Bấm "Chi tiết ↗" của khối Kudos liên tiếp | Mở tab Kudos một lần (tab đã đổi); không snackbar | "None — silent handling" |
| Bấm "Chi tiết ↗" của khối Kudos khi Awards đang tải, lỗi hoặc rỗng | Vẫn sang tab Kudos (khối luôn hiện, nút không phụ thuộc dữ liệu Awards); trạng thái tải của Awards không đổi | "None — silent handling" |
| Bấm "Chi tiết ↗" của khối Kudos khi Kudos chưa tải | Sang Kudos, thấy spinner rồi nội dung do màn Kudos tự tải (F005_KudosBoard) | "None — silent handling" |
| Bấm "Chi tiết" trên thẻ Home mà giải của thẻ không còn trong dữ liệu Awards khi tải xong | Màn hiện giải đầu tiên ở đầu trang (D013) | "None — silent handling" |
| Awards chưa có dữ liệu (đang tải, lỗi, rỗng) | Ô chọn và khối chi tiết ẩn; header chung, banner, tiêu đề màn và khối Kudos vẫn hiện (D008) | "None — silent handling" |
| Cuộn trên Awards (hoặc Home) khi header ghim | Header đứng yên ở trên cùng; trong suốt ở đầu trang, có lớp nền mờ khi nội dung đã cuộn lên dưới header; chỉ báo kéo để làm mới vẫn thấy được dưới header (D012) | "None — silent handling" |
| Mô tả có `\n\n` | Awards hiện một dòng trống đúng vị trí; thẻ Home hiện một khoảng trắng | "None — silent handling" |

## 10. Edge Behaviours to Verify

- **FR-001** → Dữ liệu giải có tên và mô tả đủ ba ngôn ngữ, image key và thứ tự.
- **FR-002** → Có đúng 6 giải theo thứ tự quy định; tên và mô tả VN trùng văn bản Figma (không còn khoảng trắng thừa); dòng seed EN/JA có chú thích "pending native review"; số lượng, đơn vị, dòng giá trị khớp văn bản Figma.
- **FR-003** → Màn Awards hiện số lượng và giá trị giải; thẻ Home không hiện số lượng hay giá trị giải.
- **FR-004** → Mỗi giải có số lượng và đơn vị đủ ba ngôn ngữ (Top Talent 10 Cá nhân, Top Project 02 Tập thể, Signature 01 Cá nhân hoặc tập thể).
- **FR-005** → Signature có đúng 2 dòng giá trị, 5 giải còn lại 1 dòng; số tiền lưu là số nguyên VND.
- **FR-006** → Mô tả trên Awards ngắt đoạn đúng như ảnh Figma render (`\n` xuống dòng, `\n\n` dòng trống, đúng vị trí từng giải; chỉ Signature và MVP có ngắt đoạn); bản EN/JA theo cùng cấu trúc đoạn.
- **FR-007** → DB từ chối `quantity` null hoặc không dương, `quantity_unit_vn` null hoặc trống, `amount_vnd` không dương, `note_vn` trống; một giải không có dòng `award_prizes` vẫn thêm được.
- **FR-101** → Vùng giải thưởng nằm giữa đoạn Root Further và khối Kudos; vào Home thì dữ liệu đã sẵn hoặc đang tải.
- **FR-102** → Tab Awards và ABOUT AWARD đều mở Awards với giải đầu tiên, ở đầu trang.
- **FR-201** → Header vùng trên Home luôn hiện, kể cả khi đang tải hay lỗi, và không bấm được.
- **FR-202** → Vuốt ngang xem được cả 6 thẻ theo đúng thứ tự.
- **FR-203** → Mô tả dài bị cắt đúng 3 dòng kèm "…"; mô tả ngắn hiện đủ.
- **FR-204** → Mỗi giải hiện đúng ảnh của mình ở cả thẻ lẫn màn Awards; key lạ hiện nền chung.
- **FR-205** → Chuyển VN/EN/JA thì tên, mô tả, đơn vị, ghi chú đổi đúng; trường thiếu hiện bản VN.
- **FR-206** → Sau "Đóng" popup lỗi của lần tải đầu, thấy "Kéo xuống để tải lại" ở vùng giải thưởng (Home) hoặc phần giữa (Awards) bằng đúng ngôn ngữ đang chọn; sau "Đóng" lỗi làm mới khi đã có dữ liệu thì không thấy gợi ý.
- **FR-207** → TalkBack đọc link là "Chi tiết" kèm tên giải.
- **FR-208** → Header màn Awards luôn hiện, kể cả khi đang tải hay lỗi, và không bấm được.
- **FR-209** → Ô chọn hiện đúng tên giải đang chọn theo ngôn ngữ kèm mũi tên; bấm thì menu mở.
- **FR-210** → Menu liệt kê 6 giải đúng thứ tự, giải đang chọn tô sáng; chọn thì menu đóng, nội dung đổi, màn cuộn tới khối ảnh giải; chạm ra ngoài chỉ đóng menu.
- **FR-211** → Ảnh, tên và mô tả của đúng giải đang chọn hiện ra; ngắt đoạn của mô tả hiện đúng.
- **FR-212** → Số lượng hiện tối thiểu 2 chữ số kèm đơn vị đúng ngôn ngữ.
- **FR-213** → Số khối giá trị bằng số dòng giá trị của giải; tiền VN "15.000.000 VNĐ", EN/JA "15,000,000 VND"; ghi chú đúng ngôn ngữ.
- **FR-214** → Khối Kudos nằm cuối màn ở mọi trạng thái tải và giống khối Kudos của Home.
- **FR-215** → Thẻ Home không hiện ngắt dòng của mô tả mà thành khoảng trắng (cả `\n\n` chỉ một khoảng trắng); hình thẻ không đổi so với bản đã duyệt.
- **FR-216** → Khi Awards đang tải lần đầu, lỗi chưa có dữ liệu hoặc rỗng: không thấy ô chọn và khối chi tiết; vẫn thấy header chung, banner KUDOS, tiêu đề màn và khối Kudos.
- **FR-217** → Giải không có dòng giá trị: không thấy nhãn "Giá trị giải thưởng" và không có lỗi.
- **FR-218** → Cuộn trên Awards: header đứng yên, trong suốt ở đầu trang, có lớp nền mờ khi đã cuộn; chỉ báo kéo để làm mới thấy được dưới header; cuộn tự động tới khối ảnh giải không bị header che.
- **FR-401** → Bấm "Chi tiết ↗" trên thẻ mở Awards với đúng giải của thẻ, ở đầu trang, không có snackbar.
- **FR-402** → Trong lúc tải thấy spinner ở vùng danh sách trên Home.
- **FR-403** → Tải lỗi thì popup chung hiện với "Đóng" và "Thử lại"; "Thử lại" chỉ tải lại phần giải thưởng khi phần này lỗi.
- **FR-404** → Dữ liệu trống thì Home thấy "Chưa có giải thưởng" trong vùng, không popup.
- **FR-405** → Mất mạng ở lần tải thì thấy lỗi, không thấy dữ liệu cũ từ lần chạy trước.
- **FR-406** → Đổi ngôn ngữ thì thẻ Home và toàn bộ chữ Awards đổi ngay, không có spinner, giải đang chọn giữ nguyên.
- **FR-407** → Home chỉ tải khi vào app đã đăng nhập, khi kéo để làm mới, khi bấm "Thử lại"; chuyển tab và về foreground không tải lại; làm mới lúc đã có dữ liệu thì danh sách cũ không biến mất, kể cả khi lỗi.
- **FR-408** → Awards chỉ tải ở lần mở tab đầu tiên trong phiên; mở lại tab không tải lại; đăng xuất rồi vào lại thì tải lại; Home không bị tải lại bởi Awards.
- **FR-409** → Awards tải thì có spinner; lỗi thì popup Đóng/Thử lại; sau Đóng khi chưa có dữ liệu thấy "Kéo xuống để tải lại"; lỗi riêng của event không hiện popup trên Awards.
- **FR-410** → Kéo xuống trên Awards thì chỉ Awards tải lại; nội dung cũ không biến mất, kể cả khi lỗi.
- **FR-411** → Dữ liệu trống thì Awards thấy "Chưa có giải thưởng", không popup.
- **FR-412** → Bấm "Chi tiết ↗" của khối Kudos trên Awards thì sang tab Kudos ở đầu trang, bộ lọc Kudos giữ nguyên, không snackbar; quay lại Awards thì giải đang chọn và vị trí cuộn như cũ.
- **FR-601** → Chưa đăng nhập thì đọc được 0 dòng ở cả hai bảng; người đã đăng nhập không thêm/sửa/xoá được qua API.
- **FR-602** → Khi 401 lúc tải (Home hoặc Awards) chỉ thấy hộp thoại phiên hết hạn của F001, không popup lỗi.

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Bản EN/JA của tên, mô tả, đơn vị, ghi chú giá trị giải và chuỗi mới do agent soạn, chưa có người bản ngữ duyệt (xem D004) | Người dùng EN/JA có thể thấy câu chữ chưa tự nhiên | [UNVERIFIED] |
| RISK-02 | risk | Dữ liệu Figma nhập từ MoMorph V1, chưa đối chiếu lại với khung Figma hiện tại; tên và mô tả lấy từ nhiều màn khác nhau; chữ trong dữ liệu mất ngắt dòng nên ngắt đoạn lấy từ ảnh render | Chữ, ảnh hoặc ngắt đoạn trong app có thể lệch thiết kế mới nhất | [UNVERIFIED] |
| RISK-03 | risk | Khung Home iOS chỉ vẽ 3 thẻ (Top Talent, Top Project, Top Project Leader, thẻ thứ 3 bị cắt); 3 thẻ còn lại dùng cùng component nhưng chưa có hình thiết kế riêng cho khung Home | Thẻ Best Manager, Signature, MVP có thể lệch chút so với kỳ vọng của designer | [INFERRED] |
| RISK-04 | risk | Chữ EN/JA dài hoặc ngắn hơn VN nên chỗ cắt 3 dòng khác nhau giữa các ngôn ngữ; trên Awards, mô tả và ghi chú EN/JA dài ngắn khác VN | Thẻ có thể cao thấp khác nhau hoặc lệch bố cục khi đổi ngôn ngữ | [INFERRED] |
| RISK-05 | risk | Tên giải thứ 6 giữ đúng như Figma là "MVP (Most Valuable Person)", dài hơn các tên còn lại; clarifications chỉ gọi tắt "MVP"; tên cũng nằm trong ô chọn và hàng tên giải của Awards | Tên có thể xuống dòng hoặc chiếm nhiều chỗ hơn trên thẻ, ô chọn | [INFERRED] |
| RISK-06 | risk | Select lồng `awards` kèm `award_prizes` cần khoá ngoại và chính sách đọc trên bảng con; thiếu chính sách thì giải vẫn trả về nhưng không có dòng giá trị, không có lỗi | Awards có thể hiện thiếu khối giá trị mà không ai biết | [INFERRED] |
| RISK-07 | risk | Đổi mô tả VN thêm ký tự xuống dòng làm thay đổi cách ngắt của thẻ Home nếu không thay bằng khoảng trắng; EN/JA tự soạn nên cấu trúc đoạn có thể không khớp VN | Giao diện Home đã duyệt có thể đổi; Awards EN/JA ngắt đoạn lệch VN | [INFERRED] |
| RISK-08 | risk | Danh sách popup chọn giải không có thiết kế, dựng theo kiểu ô chọn ngôn ngữ | Designer có thể đòi chỉnh kiểu sau khi thấy bản chạy | [UNVERIFIED] |
| RISK-09 | risk | Header ghim với lớp nền mờ khi cuộn là điểm lệch thiết kế (Figma để header cuộn cùng nội dung, không vẽ trạng thái đã cuộn) | Designer có thể đòi chỉnh độ mờ hoặc bỏ lớp nền; tester không có ảnh Figma để so trạng thái đã cuộn | [EXPECTED] (đã chấp nhận, D012) |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F003_HomeEventOverview | feature | Giữ khung màn Home chứa vùng Awards, thao tác kéo để làm mới Home, popup lỗi chung (đọc trạng thái tải của Home), nút ABOUT AWARD (đích là Awards), header và thanh tab dùng chung, khối Kudos dùng lại trên Awards | SCR002_Home, FR-101, FR-102, FR-214, FR-403, FR-407 |
| F002_DisplayLanguage | feature | Cung cấp ngôn ngữ đang chọn, chuỗi tĩnh VN/EN/JA, kiểu popup menu của ô chọn ngôn ngữ mà ô chọn giải bắt chước, và ô chọn ngôn ngữ trên header Awards | FR-205, FR-206, FR-210, FR-406 |
| F001_SunnerAuthentication | feature | Giữ lớp vỏ đã đăng nhập: lệnh tải đầu tiên của Home, tab Awards, nút Back, việc giữ giải đang chọn và vị trí cuộn trong phiên (đặt lại khi đăng xuất), lệnh mở tab Kudos (cuộn lên đầu, giữ bộ lọc) mà "Chi tiết" của khối Kudos trên Awards gọi, kiểm tra phiên và hộp thoại phiên hết hạn khi 401; quyền đọc dữ liệu giải gắn với phiên | FR-102, FR-407, FR-408, FR-412, FR-601, FR-602 |
| F005_KudosBoard | feature | Sở hữu màn Kudos là đích của "Chi tiết" khối Kudos trên Awards, gồm lần tải đầu của tab Kudos và bộ lọc mà việc mở từ Awards giữ nguyên | FR-412 |
| Supabase local stack | infrastructure | Lưu bảng giải thưởng, bảng dòng giá trị, chính sách chỉ đọc và dữ liệu seed | FR-001, FR-002, FR-004, FR-005, FR-601 |
| Văn bản giải thưởng từ Figma (award-texts-from-figma.md) | data | Nguồn nguyên văn tên, mô tả VN, số lượng, đơn vị, giá trị của 6 giải | FR-002, FR-004, FR-005 |
| Ảnh giải thưởng xuất từ Figma vào app | data | Mỗi image key cần một ảnh có sẵn trong app, cộng một nền chung; ảnh giải trên Awards có cỡ gần bằng ảnh thẻ Home nên dùng lại cùng ánh xạ ảnh (`AwardImageResolver`) cho cả hai màn | FR-204, BR-002 |
| Biểu tượng và ảnh banner của màn Awards (mục tiêu, kim cương, huy chương, banner Kudos) | data | Hàng tên giải, nhãn số lượng, nhãn giá trị cần biểu tượng riêng; xuất từ Figma | FR-211, FR-212, FR-213, FR-214 |

## 13. Configuration

```text
FALLBACK_LANGUAGE = VN            # ngôn ngữ dùng khi thiếu bản dịch của một trường
DESCRIPTION_MAX_LINES = 3         # mô tả thẻ Home bị cắt sau số dòng này, kèm "…"
SEEDED_AWARD_COUNT = 6            # số giải seed sẵn, theo thứ tự quy định ở FR-002
QUANTITY_MIN_DIGITS = 2           # số chữ số tối thiểu của số lượng giải trên Awards (BR-005)
```
