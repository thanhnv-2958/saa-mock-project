---
status: implemented
authored_by: takumi
created: 2026-12-16
lang: vi
fcode: F007
---

**Priority**: P1
**Type**: mixed

**See also:** [`technical-spec.md`](./technical-spec.md) — action, hàm SQL, chính sách Storage, thuật toán và cách kiểm thử cho nhóm Dev/QA/SA.

## 1. Overview

**Problem:** Sunner đã gửi được Kudos từ app, nhưng nội dung chỉ là chữ thuần: sáu nút định dạng chỉ báo "Sắp ra mắt" và dòng gợi ý "@ + tên" chỉ để nhìn. Vì vậy Sunner không nhấn mạnh được ý chính, không chèn được liên kết và không nhắc tên đồng nghiệp ngay trong lời cám ơn, dù thiết kế web đã có đủ các thao tác này. Việc gửi vẫn do máy chủ bảo đảm (ai là người gửi, ai nhận được, giới hạn độ dài, ảnh nào được tải lên), không chỉ do app tự giữ, vì Kudos mới hiện cho mọi Sunner trên bảng Kudos.

**Solution:** Màn Viết Kudo (màn con của tab Kudos) cho Sunner chọn người nhận, đặt danh hiệu (thành tiêu đề Kudos), soạn nội dung ngay trong ô và thấy kết quả tức thì (đậm, nghiêng, gạch ngang, danh sách số, liên kết, trích dẫn qua sáu nút công cụ; gõ "@" để chọn đồng nghiệp từ gợi ý và chèn tên tô màu), chọn 1 đến 5 hashtag có sẵn, đính 0 đến 5 ảnh và tuỳ chọn gửi ẩn danh kèm nickname. Nội dung lưu trong cột `content` hiện có dưới dạng tập con Markdown nên không đổi lược đồ; thẻ Kudos và màn chi tiết (F005) dựng lại định dạng, còn Kudos cũ chữ thuần hiện y như trước. Nút "Gửi đi" chỉ bật khi form hợp lệ; gửi xong thì về tab Kudos, hiện toast thành công và tải lại các khối để Kudos mới hiện ra. Nút "Tiêu chuẩn cộng đồng" trên thanh công cụ mở một màn tĩnh đọc quy định, quay lại form vẫn còn nguyên dữ liệu đã nhập.

**Scope:** Hai màn (Viết Kudo, Tiêu chuẩn cộng đồng); chọn người nhận từ danh sách không có email và không có chính mình; kiểm tra form; luồng gửi (chờ máy chủ, chống gửi đúp, lỗi, phiên hết hạn); nén lại ảnh thành JPEG, tải ảnh lên bucket riêng tư và ghi vào bảng ảnh của Kudos; hàm gửi và hàm ghi ảnh ở máy chủ, khung nhìn người nhận, chính sách tải ảnh, ràng buộc độ dài; chuỗi VN/EN/JA mới. Bản sửa này thêm: trình soạn nội dung trực quan với sáu nút định dạng thật (liên kết qua hộp thoại nhập địa chỉ); gợi ý và chèn nhắc tên đồng nghiệp bằng "@"; bộ mã hoá và phân tích tập con Markdown dùng chung; nâng giới hạn độ dài thô của nội dung ở DB từ 1000 lên 4000 ký tự (giới hạn 1000 chuyển sang đếm chữ nhìn thấy, do app giữ); dựng định dạng ở thẻ Kudos và màn chi tiết (thay đổi thuộc F005, xem Dependencies).

**Non-Scope:** Sửa hoặc xoá Kudos đã gửi; tạo hashtag mới; lưu nháp; áp quy tắc spam của Tiêu chuẩn cộng đồng (ví dụ nội dung dưới 30 ký tự) khi gửi; thông báo cho người được nhắc tên; mở hồ sơ người được nhắc khi bấm tên (chưa có màn Hồ sơ); bảng lưu nhắc tên riêng; tự nhận dạng địa chỉ gõ hoặc dán thành liên kết; định dạng ngoài sáu loại trên (tiêu đề, bảng, mã, ảnh nhúng, gạch chân); giữ định dạng của nguồn khi dán. Bố cục thẻ Kudos, All Kudos và màn chi tiết không đổi (F005_KudosBoard); riêng bộ dựng nội dung của thẻ là thay đổi chéo feature được mô tả ở CAP-05. Khung màn con, toast chung và hộp thoại phiên hết hạn thuộc F001_SunnerAuthentication; chuỗi ngôn ngữ thuộc F002_DisplayLanguage.

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Sunner đã đăng nhập | Nhân viên Sun* có phiên hợp lệ, đang ở tab Kudos, có hồ sơ Sunner khớp email tài khoản | Gửi lời cám ơn và ghi nhận tới một đồng nghiệp, kèm hashtag và ảnh, công khai hoặc ẩn danh |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Soạn và gửi một Kudos | Mở màn Viết Kudo từ tab Kudos hoặc từ nút nổi ở Home, chọn người nhận, nhập danh hiệu và nội dung, chọn hashtag, bật ẩn danh nếu muốn, thấy "Gửi đi" bật khi đủ điều kiện, gửi và thấy kết quả (thành công về tab Kudos, lỗi thì giữ form để gửi lại), hoặc huỷ để bỏ hết | US017, US018, US020, US021, US022 | FR-012, FR-013, FR-014, FR-015, FR-017, FR-116, FR-117, FR-310, FR-311, FR-312, FR-313, FR-314, FR-316, FR-318, FR-319, FR-320, FR-413, FR-415, FR-416, FR-417, FR-419, FR-420, FR-421, FR-605, FR-606, FR-609 | BR-019, BR-020, BR-021, BR-022, BR-023, BR-024, BR-025, BR-026, BR-029, BR-030, BR-031, DEC-014, DEC-015, DEC-016, DEC-017, SM-005 | SCR008_WriteKudo (màn con của tab Kudos) |
| CAP-02 | Đính kèm ảnh vào Kudos | Chọn tối đa 5 ảnh bằng bộ chọn ảnh của hệ thống, xem ảnh thu nhỏ, bỏ từng ảnh, và thấy ảnh được tải lên sau khi Kudos gửi xong; ảnh lỗi từng phần được báo bằng toast | US019 | FR-016, FR-317, FR-414, FR-418, FR-607, FR-608 | BR-027, BR-028, DEC-018, DEC-019 | — |
| CAP-03 | Xem Tiêu chuẩn cộng đồng | Mở màn tĩnh từ nút "Tiêu chuẩn cộng đồng", đọc tiêu chuẩn cộng đồng và tiêu chuẩn bảo mật, quay lại form còn nguyên dữ liệu | US023 | FR-118, FR-350, FR-351, FR-352 | — | SCR009_CommunityStandards |
| CAP-04 | Định dạng nội dung và nhắc tên đồng nghiệp | Dùng sáu nút công cụ để bật hoặc tắt đậm, nghiêng, gạch ngang, danh sách số, liên kết, trích dẫn cho vùng chọn hoặc chữ sắp gõ và thấy kết quả ngay trong ô; gõ "@" để chọn một đồng nghiệp từ gợi ý và chèn tên tô màu thành một khối | US024, US025 | FR-315, FR-321, FR-322, FR-323, FR-324, FR-325, FR-326 | BR-032, BR-033, BR-034, DEC-021, DEC-022, DEC-023, SM-006 | — |
| CAP-05 | Xem nội dung Kudos đã định dạng *(thay đổi chéo feature, thuộc F005)* | Thấy trên thẻ Kudos và màn chi tiết nội dung đúng định dạng người gửi soạn, không lộ ký tự đánh dấu; Kudos cũ chữ thuần hiện y như trước; bấm liên kết ở màn chi tiết mở trình duyệt ngoài | US026 | FR-353, FR-354, FR-355, FR-610 | BR-035, DEC-020 | SCR005_Kudos, SCR006_AllKudos, SCR007_KudoDetail (vùng nội dung) |

**Quy ước ghi mã:** mỗi mã chỉ ghi ở một CAP (CAP chủ). Các action ở technical-spec.md § 2 ghi đủ nơi dùng. Ảnh chỉ tải lên sau khi Kudos đã có mã, nên CAP-02 phụ thuộc kết quả của CAP-01. CAP-04 sửa nội dung ngay trong form của CAP-01 và CAP-05 đọc lại chuỗi mà CAP-04 tạo ra; cả hai dùng chung bộ mã hoá và phân tích Markdown ở technical-spec.md § 4.5.

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Thanh công cụ định dạng và "@ + tên" | **Đã đổi** (clarifications.md, Session 2026-12-15 và 2026-12-16, thay quyết định của 2026-12-13): sáu nút bật hoặc tắt định dạng thật, "@" gợi ý đồng nghiệp, nội dung lưu dạng tập con Markdown (FR-315, FR-324, BR-025); trước đó là văn bản thuần, toast "Sắp ra mắt" và không có gợi ý | Hành vi này đã có ở thiết kế web (Viết Kudo, ihQ26W78P2); giữ chữ thuần làm Sunner không nhấn mạnh hay nhắc tên được | no |
| D002 | Chọn hashtag | **Đã chốt** (cùng phiên): chỉ chọn từ bảng hashtag có sẵn, hiện thành chip có dấu x; 1 đến 5; không tạo hashtag mới (FR-015, FR-316, BR-023) | Tránh hashtag rác và không cần quyền ghi bảng hashtag | no |
| D003 | Ảnh đính kèm | **Đã chốt** (cùng phiên): đầy đủ — Android Photo Picker, tải lên bucket riêng tư `kudos-images` kèm chính sách INSERT mới chỉ cho thư mục của Kudos mình đã gửi, ghi bảng ảnh; nút thêm ảnh ẩn khi đủ 5 (FR-016, FR-317, FR-414, FR-607) | Màn chi tiết đã hiện ảnh; không có đường tải lên thì tính năng ảnh vô nghĩa | no |
| D004 | Lối vào và lối ra | **Đã chốt** (cùng phiên): ô E03 của tab Kudos mở màn Viết Kudo (thay "Sắp ra mắt"); gửi xong về tab Kudos, toast thành công, tải lại các khối (FR-116, FR-415) | Cùng kiểu màn con của All Kudos và chi tiết Kudo | no |
| D005 | Đường ghi | **Đã chốt** (cùng phiên): một hàm máy chủ gửi Kudos (quyền chủ sở hữu, suy người gửi từ email trong phiên, ghi Kudos và hashtag trong một giao dịch, trả mã Kudos); ảnh tải sau theo mã, rồi một hàm máy chủ ghi bảng ảnh; khung nhìn người nhận không có email (FR-413, FR-606, FR-608) | Bảng Sunner và Kudos đóng với app, nên ghi phải đi qua hàm có quyền chủ sở hữu | no |
| D006 | Kiểm tra form | **Đã chốt** (cùng phiên): Người nhận, Danh hiệu (tối đa 100), Nội dung (tối đa 1000), ít nhất 1 hashtag (tối đa 5), Nickname khi ẩn danh (tối đa 50, ràng buộc sẵn có) đều bắt buộc không trắng; "Gửi đi" tắt tới khi hợp lệ; DB giữ cùng giới hạn; quy tắc 30 ký tự của Tiêu chuẩn cộng đồng KHÔNG áp dụng (BR-019, FR-013) | Quy tắc spam do hệ thống gắn nhãn sau, không chặn lúc gửi | no |
| D007 | Các trường hợp bên lề | **Đã chốt** (cùng phiên): Huỷ và back thoát ngay, bỏ dữ liệu, không hỏi (theo spec web); tài khoản không khớp Sunner nào thì máy chủ từ chối, toast lỗi, form giữ nguyên; danh sách người nhận bỏ chính mình; lỗi mạng hoặc máy chủ thì toast lỗi, form giữ nguyên, gửi lại được (FR-117, FR-416, BR-020, BR-021) | Quyết định của người dùng | no |
| D008 | Ảnh tải lên lỗi một phần (Kudos đã lưu nhưng một số ảnh không lên được) | **Đã chốt** (clarifications.md, Session 2026-12-13 (spec gaps, Stage 1.5 Step 3)): giữ Kudos, về tab Kudos, toast báo số ảnh không tải được; ảnh lỗi không có dòng trong bảng ảnh; tệp mồ côi (nếu có) chấp nhận ở bản đầu; không tự thử lại (FR-418, DEC-018) | Máy chủ đã lưu Kudos nên không rút lại được; báo rõ tốt hơn báo thành công giả | no |
| D009 | Định dạng và dung lượng ảnh: bộ chọn ảnh của Android trả cả HEIC, WebP, GIF còn bucket chỉ nhận JPEG và PNG | **Đã chốt** (clarifications.md, Session 2026-12-13 (spec gaps, Stage 1.5 Step 3)): app giải mã mọi ảnh đã chọn và nén lại thành JPEG, cạnh dài tối đa khoảng 1920 px; bucket giữ nguyên; lưu dạng `<mã Kudos>/<vị trí>.jpg` (FR-016, FR-317, BR-027) | Một định dạng duy nhất, dung lượng nhỏ, bỏ luôn dữ liệu vị trí trong ảnh gốc | no |
| D010 | Bấm Huỷ hoặc Back khi đang gửi | **Đã chốt** (clarifications.md, Session 2026-12-13 (spec gaps, Stage 1.5 Step 3)): bị bỏ qua cho tới khi gửi xong, kể cả bước tải ảnh: nút Huỷ tắt, Back hệ thống không làm gì (FR-421, BR-026) | Tránh để một yêu cầu gửi chạy ngầm mà người dùng tưởng đã huỷ | no |
| D011 | Gửi lại sau khi mất mạng đúng lúc máy chủ đã lưu có thể tạo Kudos trùng | **Đã chốt** (clarifications.md, Session 2026-12-13 (spec gaps, Stage 1.5 Step 3)): app sinh mã Kudos (UUID) một lần cho mỗi form; hàm gửi nhận mã này làm tham số và trả lại Kudos đã có nếu cùng người gửi đã gửi mã đó; đường dẫn ảnh dùng cùng mã (FR-413, BR-030). Thay chữ ký trước đó (thêm tham số mã) | Gửi lại an toàn sau lỗi mạng mơ hồ; phần còn lại ghi ở RISK-01 | no |
| D012 | Khi nào hiện lỗi dưới trường (viền đỏ và thông báo) | **Đã chốt** (clarifications.md, Session 2026-12-13 (spec gaps, Stage 1.5 Step 3)): sau khi trường bắt buộc đã chạm rồi rời mà còn trống, toàn khoảng trắng hoặc vượt giới hạn độ dài; không hiện lúc mới mở; "Gửi đi" tắt cho tới khi hợp lệ; chữ thông báo do agent soạn VN/EN/JA (FR-320) | Thiết kế iOS không có spec cho biến thể lỗi (5c7PkAibyD); spec web chỉ nói "viền đỏ và thông báo" | no |
| D013 | Cách hiện danh sách người nhận và danh sách hashtag | **Đã chốt** (clarifications.md, Session 2026-12-13 (spec gaps, Stage 1.5 Step 3)): người nhận là bảng thả ngay dưới ô, mỗi dòng gồm tên và mã phòng ban, gõ để lọc theo tên (không phân biệt hoa thường và dấu); hashtag là bảng thả cùng kiểu danh sách của bộ lọc hashtag ở tab Kudos; tải danh sách lỗi thì toast lỗi, ô vẫn dùng được và mở lại bảng là thử tải lại (FR-312, FR-316) | Khung thiết kế của danh sách người nhận (QIMJNgFb8K) không có hạng mục spec để đối chiếu | no |
| D014 | Hai nút Huỷ và Gửi đi cuộn cùng nội dung hay ghim ở đáy | **Đã chốt** (clarifications.md, Session 2026-12-13 (spec gaps, Stage 1.5 Step 3)): cuộn cùng nội dung, nằm cuối form như hình Figma (FR-319) | Thiết kế chỉ cho thấy vị trí | no |
| D015 | Bản dịch EN/JA của chuỗi mới và của nội dung Tiêu chuẩn cộng đồng; tiêu đề thanh trên | **Đã chốt** (clarifications.md, Session 2026-12-13 (spec gaps, Stage 1.5 Step 3)): agent soạn EN và JA, chờ người bản ngữ duyệt; "New Kudo" giữ tiếng Anh ở cả ba ngôn ngữ (cùng quy tắc với "All Kudos" và "Kudo"); "Tiêu chuẩn chung" dịch theo ngôn ngữ (FR-351) | Nhất quán với các màn con đã giao | no |
| D016 | Hai Sunner trùng tên trong danh sách người nhận | **Đã chốt** (clarifications.md, Session 2026-12-13 (spec gaps, Stage 1.5 Step 3)): mỗi dòng hiện tên kèm mã phòng ban để phân biệt (FR-312) | Mã phòng ban đã có trong dữ liệu Sunner | no |
| D017 | Gửi xong thì tải lại khối nào của tab Kudos | Mọi khối đã mở của tab (cùng thao tác kéo để làm mới sẵn có), nên Highlight, ALL KUDOS và chỉ số cá nhân đều cập nhật (FR-415) [INFERRED] | clarifications.md nêu ba khối làm ví dụ; tải lại cả tab đơn giản nhất | no |
| D018 | Nút thêm hashtag khi đã đủ 5 | Ẩn, cùng cách với nút thêm ảnh (FR-316, DEC-016) [INFERRED] | Thiết kế và spec chỉ nói rõ cho ảnh | no |
| D019 | Mở form từ Home (sửa lỗi 2026-12-15) | **Đã chốt**: phần bút của nút nổi trên Home mở màn Viết Kudo (thay "Sắp ra mắt"); Back, nút back và "Huỷ" từ form mở ở Home về Home; gửi xong thì chuyển sang tab Kudos để thấy Kudos mới, như khi mở từ tab Kudos (bổ sung cho D004, FR-116, FR-117) | Nút bút là lối vào thiết kế sẵn cho việc gửi Kudos | no |
| D020 | Cách lưu nội dung có định dạng | **Đã chốt** (clarifications.md, Session 2026-12-15): tập con Markdown trong cột `kudos.content` hiện có; `send_kudos` giữ bảy tham số; Kudos cũ chữ thuần hiện y như trước (FR-017, BR-025, BR-035) | Không đổi lược đồ, không bảng nhắc tên riêng, tương thích ngược | no |
| D021 | Cách soạn và thư viện | **Đã chốt** (Session 2026-12-16): soạn trực quan bằng thư viện compose-rich-editor 1.3.0 ghim đúng bản, chỉ dùng trong một file adapter, kèm bộ mã hoá Markdown riêng; việc đầu tiên là spike nửa ngày trên máy thật với bàn phím Gboard (gõ, đậm, xoá, nhắc tên rồi Backspace, trích dẫn rồi Enter và dán); nếu nhắc tên không thành khối nguyên, bộ gõ lỗi hoặc ABI lúc chạy lỗi thì chuyển sang tự viết trên `TextFieldState` (FR-314, FR-315) | Thư viện ra ngày 2026-12-14, một người bảo trì, API thử nghiệm; cần chứng minh trên máy thật trước khi dựng tiếp | no |
| D022 | Gợi ý và hiển thị "@" | **Đã chốt** (Session 2026-12-15): lấy từ cùng danh sách của Người nhận (không có chính mình), lọc không phân biệt hoa thường và dấu; tên chèn vào tô màu nhấn ở ô soạn, thẻ và chi tiết; bấm vào tên không làm gì; không có bảng nhắc tên (FR-324, BR-034) | Chưa có màn Hồ sơ để dẫn tới; dùng lại danh sách đã tải nên không thêm lần đọc | no |
| D023 | Giới hạn 1000 ký tự của nội dung | **Đã chốt** (Session 2026-12-15): đếm chữ nhìn thấy (bỏ dấu đánh dấu; nhắc tên tính bằng tên); giới hạn thô ở DB nâng lên 4000 ký tự bằng một migration nhỏ (FR-013, BR-031). App giữ thêm giới hạn thô 4000 vì địa chỉ liên kết dài hoặc định dạng dày có thể vượt 4000 dù chữ nhìn thấy dưới 1000 (đã duyệt cùng spec, 2026-12-16) | Một giới hạn theo chữ nhìn thấy là thứ người dùng hiểu được | no |
| D024 | Trích dẫn (Figma không có trạng thái này) | **Đã chốt** (Session 2026-12-16): thụt lề kèm thanh nhấn bên trái, ở cả ô soạn, thẻ và chi tiết (FR-322, FR-353) | Thiết kế không có mẫu; cách này nhận ra được và rẻ để dựng | no |
| D025 | Địa chỉ gõ hoặc dán vào nội dung | **Đã chốt** (Session 2026-12-16): không tự thành liên kết; liên kết chỉ tạo bằng nút Liên kết và chỉ nhận http hoặc https (FR-323, BR-033) | Tránh liên kết ngoài ý muốn và địa chỉ có scheme nguy hiểm | no |
| D026 | Bấm liên kết trên thẻ và chi tiết | **Đã chốt** (Session 2026-12-16): ở màn chi tiết mở trình duyệt ngoài (chỉ http hoặc https); ở thẻ rút gọn bấm vào nội dung vẫn mở chi tiết, liên kết không nhận bấm riêng (FR-355, DEC-020) | Giữ nguyên cử chỉ mở chi tiết của thẻ | no |
| D027 | Cách hiện nhắc tên ở ô soạn và cách đếm | **Mặc định của orchestrator** (clarifications.md, 2026-12-16): ô soạn hiện "@Tên đầy đủ" vì thư viện cần dấu "@"; độ dài chỉ tính tên, không tính "@" (BR-031, BR-034) | Khớp câu trả lời 2026-12-15 | no |
| D028 | Dán vào ô nội dung | **Đã chốt** (clarifications.md, 2026-12-16): chỉ nhận chữ thường, bỏ định dạng của nguồn; chữ dán vào không tự thành liên kết hay nhắc tên (FR-326) | Định dạng lạ từ app khác không thuộc tập con lưu được | no |
| D029 | Chèn liên kết khi không có vùng chọn | **Đã chốt** (clarifications.md, 2026-12-16): chèn chính địa chỉ làm chữ liên kết (FR-323) | Hộp thoại chỉ có một ô địa chỉ theo hành vi web | no |
| D030 | Khi nào bảng gợi ý "@" mở | **Đã chốt** (clarifications.md, 2026-12-16): ngay khi gõ "@" ở đầu dòng hoặc sau khoảng trắng (danh sách đầy đủ), thu hẹp khi gõ thêm chữ; không Sunner nào khớp thì ẩn bảng (FR-324, DEC-023) | clarifications.md ghi "@ + chữ" nhưng cũng ghi "gõ @ thì gợi ý"; mở sớm cũng kích hoạt tải danh sách sớm | no |
| D031 | Hai Sunner trùng tên trong gợi ý "@" | **Đề xuất mặc định:** mỗi dòng gợi ý kèm mã phòng ban như bảng Người nhận (D016); khối chèn vào chỉ mang tên (FR-324) [INFERRED] | Mã phòng ban đã có trong danh sách | no |
| D032 | Enter trong đoạn trích dẫn hoặc danh sách số | **Đề xuất mặc định:** Enter giữ kiểu của đoạn, Enter ở dòng rỗng thoát khỏi kiểu (FR-322); kiểm trong spike của D021 [UNVERIFIED] | Thư viện chưa có khối trích dẫn nên chưa biết hành vi thật | no |

## 4. Requirements

### Foundation (0xx)

- **FR-012** Kudos mới lưu vào các bảng Kudos sẵn có (Kudos, liên kết hashtag, ảnh) và bucket ảnh riêng tư; không thêm bảng nào, chỉ thêm hàm gửi, hàm ghi ảnh, khung nhìn người nhận, chính sách tải ảnh và ràng buộc độ dài.
- **FR-013** DB giữ giới hạn của riêng nó: tiêu đề tối đa 100 ký tự, nội dung không trắng và tối đa 4000 ký tự thô (chuỗi Markdown gồm cả dấu định dạng, địa chỉ liên kết và mã nhắc tên; giới hạn 1000 ký tự nhìn thấy do app giữ, FR-314), tên ẩn danh không trắng và tối đa 50 ký tự khi gửi ẩn danh; dòng vi phạm bị DB từ chối.
- **FR-014** Danh sách người nhận lấy từ một khung nhìn riêng chỉ có mã, tên và mã phòng ban của các Sunner khác mình; không có email và không có chính mình; khung nhìn chỉ trả dòng khi người gọi chính là một Sunner (tài khoản Google không khớp Sunner nào đọc ra 0 dòng).
- **FR-015** Hashtag chọn từ bảng hashtag có sẵn; app không tạo hashtag mới.
- **FR-016** Ảnh nằm trong bucket riêng tư `kudos-images`, đường dẫn gồm mã Kudos, vị trí 1 đến 5 và đuôi jpg (mọi ảnh lưu dạng JPEG), và được ghi vào bảng ảnh của Kudos.
- **FR-017** Nội dung Kudos lưu trong cột `content` sẵn có dưới dạng tập con Markdown: `**đậm**`, `*nghiêng*`, `~~gạch ngang~~`, danh sách số "1. ", liên kết `[chữ](địa chỉ)`, trích dẫn "> " và nhắc tên `@[Tên đầy đủ](mã Sunner)`; không thêm bảng hay cột; Kudos cũ chữ thuần vẫn hợp lệ và hiện như trước.

### Navigation (1xx)

- **FR-116** Ô "Hôm nay, bạn muốn gửi kudos đến ai?" của tab Kudos (E03) hoặc phần bút của nút nổi trên Home (E21 của SCR002_Home) mở màn Viết Kudo thay cho "Sắp ra mắt"; đây là màn con của tab Kudos: thanh tab dưới vẫn chọn Kudos, header của vỏ không hiện và được thay bằng thanh trên có nút back và "New Kudo".
- **FR-117** Nút back, Back hệ thống và nút "Huỷ" thoát ngay về nơi đã mở form (tab Kudos đúng vị trí cũ, hoặc Home nếu mở từ nút nổi), bỏ mọi dữ liệu đã nhập, không hỏi xác nhận; bấm lại tab Kudos về tab Kudos, bấm tab khác thì sang tab đó và bỏ form. Khi bàn phím đang hiện, lần Back hệ thống đầu chỉ đóng bàn phím (hành vi chuẩn của Android), lần kế tiếp mới thoát; nếu bảng người nhận đang mở thì lần Back đầu đóng cả bàn phím lẫn bảng; nút back và "Huỷ" không bị bàn phím chặn; riêng khi một bảng chọn (người nhận, hashtag) đang mở thì lần Back hoặc bấm nút đầu tiên đóng bảng trước.
- **FR-118** Nút chữ "Tiêu chuẩn cộng đồng" trên thanh công cụ mở màn Tiêu chuẩn cộng đồng; nút back hoặc Back hệ thống ở đó về lại form còn nguyên dữ liệu đã nhập.

### Viết Kudo (3xx)

- **FR-310** Màn có thanh trên ghim (nút back và "New Kudo") và nền hình key-visual; thanh tab dưới cố định ở đáy với Kudos đang chọn.
- **FR-311** Thẻ form hiện từ trên xuống: tiêu đề "Gửi lời cám ơn và ghi nhận đến đồng đội", Người nhận, Danh hiệu kèm chú thích, thanh công cụ và ô nội dung kèm dòng gợi ý "@", Hashtag, Image, hộp chọn ẩn danh, Nickname ẩn danh (chỉ khi bật ẩn danh); màn cuộn khi dài.
- **FR-312** Người nhận là ô tìm-chọn: bấm mở bảng thả ngay dưới ô, mỗi dòng gồm tên và mã phòng ban; gõ để lọc theo tên (không phân biệt hoa thường và dấu); chọn một người thì tên điền vào ô kèm mũi tên xuống; bắt buộc; danh sách không có chính mình; tải danh sách lỗi thì hiện toast lỗi, ô vẫn dùng được và mở lại bảng là thử tải lại.
- **FR-313** Danh hiệu là ô một dòng, chữ gợi ý "Dành tặng một danh hiệu cho...", bắt buộc, tối đa 100 ký tự (gõ vượt vẫn nhận nhưng ô báo lỗi và "Gửi đi" tắt); chú thích dưới ô nói danh hiệu sẽ hiện làm tiêu đề Kudos; giá trị lưu thành tiêu đề của Kudos.
- **FR-314** Nội dung là ô nhiều dòng soạn trực quan: định dạng hiện ngay trong ô và không bao giờ lộ ký tự đánh dấu Markdown; chữ gợi ý "Hãy gửi gắm lời cám ơn và ghi nhận đến đồng đội tại đây nhé!", bắt buộc, tối đa 1000 ký tự nhìn thấy (dấu định dạng không tính, nhắc tên tính bằng tên; gõ vượt vẫn nhận nhưng ô báo lỗi và "Gửi đi" tắt, BR-031); dòng gợi ý "Bạn có thể “@ + tên” để nhắc tới đồng nghiệp khác" luôn hiện.
- **FR-315** Sáu nút định dạng (đậm, nghiêng, gạch ngang, danh sách số, liên kết, trích dẫn) vẽ đúng Figma; bấm nút bật hoặc tắt định dạng đó cho vùng chọn, hoặc cho chữ sắp gõ khi không chọn gì; nút Liên kết mở hộp thoại nhập địa chỉ (FR-323); các nút tắt khi form đang gửi.
- **FR-316** Hashtag bắt buộc, từ 1 đến 5: mỗi hashtag đã chọn là một chip "#tên" có dấu x để bỏ; nút "+ Hashtag (Tối đa 5)" mở danh sách hashtag có sẵn, không chọn trùng; đủ 5 thì nút thêm ẩn.
- **FR-317** Image không bắt buộc, từ 0 đến 5 ảnh: nút "+ Image (Tối đa 5)" mở bộ chọn ảnh của hệ thống (không cần xin quyền đọc bộ nhớ), ảnh chọn hiện thành ô thu nhỏ có dấu x để bỏ; đủ 5 ảnh thì nút thêm ẩn; khi gửi, app giải mã mọi ảnh và nén lại thành JPEG với cạnh dài tối đa khoảng 1920 px.
- **FR-318** Hộp chọn "Gửi lời cám ơn và ghi nhận ẩn danh": bật thì hiện ô "Nickname ẩn danh" bắt buộc, tối đa 50 ký tự (gõ vượt vẫn nhận nhưng ô báo lỗi và "Gửi đi" tắt); tắt thì ẩn ô và Kudos gửi công khai.
- **FR-319** "Huỷ" luôn bật; "Gửi đi" chỉ bật khi form hợp lệ; hai nút nằm cuối nội dung, ngay dưới thẻ.
- **FR-320** Trường bắt buộc đã chạm rồi rời mà còn trống, toàn khoảng trắng hoặc vượt giới hạn độ dài hiện viền đỏ và một dòng thông báo ngay dưới trường; không hiện lúc mới mở màn; sửa cho hợp lệ thì thông báo mất; "Gửi đi" tắt cho tới khi mọi trường hợp lệ.
- **FR-321** Nút công cụ phản ánh trạng thái: nút ở trạng thái đã chọn khi vùng chọn (hoặc vị trí con trỏ khi không chọn) đang mang định dạng đó, và bình thường khi không; trình đọc màn hình nhận biết đây là nút bật hoặc tắt.
- **FR-322** Định dạng hiện ngay trong ô: đậm, nghiêng, gạch ngang; danh sách số tự đánh "1.", "2.", ...; trích dẫn thụt lề kèm thanh nhấn bên trái; liên kết màu nhấn gạch chân. Trích dẫn và danh sách số không đi cùng một đoạn (BR-032).
- **FR-323** Nút Liên kết mở hộp thoại một ô nhập địa chỉ kèm "Huỷ" và "Chèn": địa chỉ hợp lệ (http hoặc https) thì "Chèn" bật và biến vùng chọn thành chữ liên kết (không chọn gì thì chèn chính địa chỉ làm chữ liên kết, D029); địa chỉ khác hoặc rỗng thì "Chèn" tắt kèm một dòng báo lỗi; "Huỷ" đóng hộp thoại và không đổi gì (BR-033).
- **FR-324** Gõ "@" ở đầu dòng hoặc sau khoảng trắng mở bảng gợi ý Sunner lấy từ cùng danh sách của Người nhận (không có chính mình): mỗi dòng gồm tên và mã phòng ban, gõ thêm chữ thì lọc không phân biệt hoa thường và dấu; chọn một dòng thì chữ "@..." đang gõ được thay bằng khối "@Tên đầy đủ" tô màu nhấn; không Sunner nào khớp thì bảng ẩn; tải danh sách lỗi thì bảng vẫn mở với một dòng lỗi không bấm được (không toast, bàn phím giữ nguyên) và ô vẫn gõ được; gõ "@" mới thì thử tải lại; nếu lần tải thất bại khi truy vấn "@" đã kết thúc (Backspace, xuống dòng, ô mất focus) thì cũng im lặng, không toast; toast lỗi tải danh sách chỉ có khi bảng Người nhận đang mở (BR-034, D030).
- **FR-325** Nhắc tên là một khối nguyên: con trỏ không dừng giữa khối, Backspace ngay sau khối xoá cả khối, không sửa được từng chữ của khối. Vừa chọn xong thì con trỏ nằm sau khoảng trắng tự thêm, nên Backspace lần đầu xoá khoảng trắng, lần hai xoá cả khối.
- **FR-326** Dán vào ô nội dung chỉ nhận chữ thường, bỏ định dạng của nguồn; chữ dán vào không tự thành liên kết hay nhắc tên (D028).

### Tiêu chuẩn cộng đồng (3xx)

- **FR-350** Màn tĩnh có thanh trên ghim (nút back và tiêu đề "Tiêu chuẩn chung"), nền key-visual và thanh tab dưới với Kudos đang chọn; là màn con của tab Kudos, header của vỏ không hiện.
- **FR-351** Nội dung cuộn: ảnh logo "ROOT FURTHER", mục "Tiêu chuẩn cộng đồng" (đoạn giới thiệu, lời cảnh báo nhãn Spam, 10 tiêu chí vi phạm), đường kẻ, mục "Tiêu chuẩn bảo mật" (đoạn cam kết, hai ý, dòng liên hệ hỗ trợ); chữ đổi theo ngôn ngữ đang chọn.
- **FR-352** Màn chỉ đọc: không gọi mạng, không lưu gì, không có nút nào ngoài nút back; dòng liên hệ là chữ thường, không bấm được.

### Thẻ Kudos và màn chi tiết — vùng nội dung (3xx) *(thay đổi chéo feature, thuộc F005)*

- **FR-353** Thẻ Kudos (rút gọn 3 dòng, kết thúc bằng "…") và màn chi tiết (đủ dòng) dựng nội dung từ Markdown thành chữ đậm, nghiêng, gạch ngang; danh sách số hiện tiền tố "1. ", "2. ", ...; trích dẫn thụt lề kèm thanh nhấn bên trái; liên kết màu nhấn gạch chân; nhắc tên "@Tên" màu nhấn; không bao giờ lộ ký tự đánh dấu của cú pháp hợp lệ.
- **FR-354** Nội dung cũ chữ thuần, hoặc đánh dấu không hợp lệ hay không ghép đôi, hiện nguyên chữ như trước khi có định dạng; không bao giờ lỗi hay mất chữ (BR-035).
- **FR-355** Bấm liên kết ở màn chi tiết mở địa chỉ ở trình duyệt ngoài; ở thẻ rút gọn bấm vào nội dung (kể cả chỗ có liên kết) vẫn mở màn chi tiết; nhắc tên không bấm được riêng ở đâu vì chưa có màn Hồ sơ.

### Interaction (4xx)

- **FR-413** Bấm "Gửi đi" khi form hợp lệ thì app kiểm lại rồi gọi máy chủ một lần để tạo Kudos và liên kết hashtag, với nội dung là chuỗi Markdown do trình soạn mã hoá (đã cắt khoảng trắng hai đầu); mã Kudos (UUID) do app sinh một lần cho mỗi form và gửi kèm, người gửi do máy chủ xác định từ phiên đăng nhập, không do app gửi; máy chủ trả mã Kudos (BR-030).
- **FR-414** Có ảnh thì sau khi có mã Kudos app tải từng ảnh (đã nén thành JPEG) lên đường dẫn theo mã và vị trí, rồi ghi vào bảng ảnh những ảnh đã tải thành công; không có ảnh thì bỏ bước này.
- **FR-415** Gửi xong (kể cả bước ảnh) thì về tab Kudos, hiện toast thành công qua chỗ hiện toast chung của vỏ, xoá form, và tab Kudos tải lại các khối đã mở để Kudos mới hiện ra.
- **FR-416** Gửi lỗi (mất mạng, lỗi máy chủ, tài khoản không khớp Sunner nào) thì hiện toast lỗi, ở lại form với dữ liệu và mã Kudos giữ nguyên, bấm "Gửi đi" lại được (gửi lại không tạo Kudos trùng, BR-030); không tự thử lại.
- **FR-417** Máy chủ từ chối phiên (401) khi gửi thì hiện hộp thoại phiên hết hạn của F001; bấm OK thì phiên bị xoá, về Login và form bị bỏ.
- **FR-418** Ảnh lỗi một phần: Kudos vẫn là đã gửi; chỉ ảnh tải thành công được ghi vào bảng ảnh; app về tab Kudos và toast báo số ảnh không tải được (D008). Cả đợt tải ảnh bị giới hạn 60 giây: hết hạn thì mọi ảnh chưa xong tính là lỗi và màn mở khoá như trên.
- **FR-419** Đăng xuất hoặc bấm OK ở hộp thoại phiên hết hạn đặt lại form về trống; thoát form (FR-117) cũng xoá dữ liệu; Kudos không có bản nháp.
- **FR-420** Đổi ngôn ngữ khi đang ở form đổi ngay mọi chữ và giữ nguyên dữ liệu đã nhập (kể cả định dạng và nhắc tên); xoay màn hình cũng giữ dữ liệu.
- **FR-421** Khi đang gửi (kể cả đang tải ảnh) nút "Gửi đi" hiện spinner và các trường khoá; nút "Huỷ" tắt, Back hệ thống và nút back không làm gì, bấm "Gửi đi" thêm không có tác dụng, cho tới khi xong (D010). Khoá này có giới hạn trên: bước tải ảnh tối đa 60 giây cho cả đợt (FR-418). Bấm "Gửi đi" cũng bỏ focus và ẩn bàn phím trước khi gửi.

### Security (6xx)

- **FR-605** Chỉ người đã đăng nhập gọi được hàm gửi, hàm ghi ảnh và đọc khung nhìn người nhận; người chưa đăng nhập bị từ chối.
- **FR-606** Máy chủ tự xác định người gửi bằng email trong phiên đăng nhập đối chiếu hồ sơ Sunner; không khớp Sunner nào thì từ chối và không ghi gì; phiên đăng nhập ẩn danh của Supabase (`is_anonymous` trong JWT) không bao giờ là người gửi dù mang email của một Sunner (cùng lỗi `sender_not_found`; hàm kiểm "Kudos này do người gọi gửi" cũng trả sai cho phiên đó, nên ghi dòng ảnh và tải ảnh cũng bị từ chối); không tạo được Kudos tự gửi cho chính mình.
- **FR-607** Chỉ được tải ảnh vào thư mục `<mã Kudos>/` của một Kudos do chính mình đã gửi, tên tệp đúng dạng `<vị trí 1..5>.jpg`; không ghi đè và không xoá được tệp đã tải.
- **FR-608** Chỉ được ghi dòng ảnh cho Kudos do chính mình gửi, vị trí từ 1 đến 5 khớp tên tệp và tệp tương ứng đã có trong bucket dưới đúng thư mục của Kudos đó.
- **FR-609** Máy chủ tự kiểm lại dữ liệu gửi (người nhận, độ dài của danh hiệu và tên ẩn danh, nội dung không trắng và tối đa 4000 ký tự thô, số hashtag sau khi bỏ trùng) không dựa vào app; máy chủ không phân tích Markdown nên không ép giới hạn 1000 ký tự nhìn thấy; dữ liệu sai thì từ chối cả lần gửi.
- **FR-610** Khi hiển thị, chỉ địa chỉ http hoặc https thành liên kết bấm được; liên kết mang địa chỉ khác (ví dụ javascript, intent, tel) hiện như chữ thường, kể cả khi chuỗi trong DB do client khác ghi.

## 5. Business Rules

- Form hợp lệ khi: có người nhận; danh hiệu không trắng và tối đa 100 ký tự; nội dung có chữ nhìn thấy không trắng và trong hai giới hạn độ dài của nó (BR-031); có từ 1 đến 5 hashtag; nếu bật ẩn danh thì nickname không trắng và tối đa 50 ký tự (vượt giới hạn là không hợp lệ); khoảng trắng hai đầu được cắt trước khi gửi (BR-019)
- Không gửi Kudos cho chính mình: danh sách người nhận không có mình và máy chủ từ chối nếu người gửi trùng người nhận (BR-020)
- Người gửi luôn do máy chủ suy ra từ email trong phiên (không phân biệt hoa thường); không khớp Sunner nào thì không tạo gì (BR-021)
- Kudos và các liên kết hashtag của nó cùng được lưu hoặc cùng không; ảnh là bước sau, không nằm trong lần lưu này (BR-022)
- Hashtag của một Kudos từ 1 đến 5 sau khi máy chủ bỏ mã trùng, đều có sẵn trong bảng hashtag; app không cho chọn trùng (BR-023)
- Bật ẩn danh thì gửi kèm cờ và nickname; tắt thì Kudos công khai và không có nickname, dù ô nickname từng có chữ (BR-024)
- Nội dung lưu dạng tập con Markdown; ký tự người dùng tự gõ mà trùng ký tự đánh dấu được thoát khi lưu nên hiện lại đúng như đã gõ, không tự thành định dạng (BR-025)
- Trong lúc đang gửi, mọi lần bấm "Gửi đi" thêm đều bị bỏ qua, nên một lần bấm chỉ tạo tối đa một Kudos (BR-026)
- Ảnh từ 0 đến 5, theo thứ tự đã chọn thành vị trí 1 đến n; mọi ảnh được app giải mã và nén lại thành JPEG (cạnh dài tối đa khoảng 1920 px) nên luôn lưu dạng .jpg (BR-027)
- Chỉ ảnh đã tải lên thành công và có trong thư mục của Kudos mình đã gửi mới được ghi vào bảng ảnh, và vị trí 1 đến 5 của dòng ảnh luôn lấy từ tên tệp (BR-028)
- Gửi xong thì form được xoá; gửi lỗi thì form giữ nguyên để gửi lại (BR-029)
- Mỗi form có một mã Kudos do app sinh một lần và dùng lại cho mọi lần gửi lại; máy chủ gặp mã đã được cùng người gửi dùng thì trả lại Kudos đã có mà không tạo thêm, gặp mã của người gửi khác thì từ chối; form mới (sau khi gửi xong hoặc thoát) có mã mới (BR-030)
- Giới hạn nội dung có hai tầng: tối đa 1000 ký tự nhìn thấy (bỏ dấu đánh dấu, tiền tố danh sách và địa chỉ liên kết; nhắc tên tính bằng tên không kèm "@"; ngắt đoạn tính một ký tự) và tối đa 4000 ký tự thô của chuỗi Markdown; nội dung phải có ít nhất một ký tự nhìn thấy: khoảng trắng, ký tự vô hình (ký tự định dạng Unicode như U+200B) và ký tự độn trống (như U+3164) không tính (BR-031)
- Trong một đoạn, trích dẫn và danh sách số loại trừ nhau: bật cái này thì cái kia tắt (BR-032)
- Liên kết chỉ nhận địa chỉ http hoặc https và chỉ được tạo bằng nút Liên kết; địa chỉ gõ hoặc dán vẫn là chữ thường (BR-033)
- Một nhắc tên là một khối nguyên mang tên đầy đủ và mã của đúng một Sunner trong danh sách gợi ý, lưu dạng `@[Tên đầy đủ](mã Sunner)`, hiện màu nhấn và không bấm được; tên là bản chụp lúc gõ (BR-034)
- Khi hiển thị, đánh dấu không hợp lệ hoặc không ghép đôi hiện nguyên chữ nên Kudos cũ chữ thuần hiện y như trước; việc phân tích không bao giờ lỗi hay làm mất chữ (BR-035)
- Nút "Gửi đi" chọn giữa: tắt (form chưa hợp lệ), bật, đang gửi (DEC-014)
- Ô Nickname ẩn danh hiện khi hộp chọn ẩn danh được bật, ẩn khi tắt (DEC-015)
- Nút thêm hashtag hiện khi mới có dưới 5 hashtag, ẩn khi đủ 5 (DEC-016)
- Kết quả một lần gửi: thành công về tab Kudos; lỗi mạng, lỗi máy chủ hoặc không khớp Sunner thì toast lỗi và ở lại form; phiên bị từ chối thì hộp thoại phiên hết hạn (DEC-017)
- Kết quả bước ảnh: tất cả lên được thì toast thành công; một phần lỗi thì toast báo số ảnh lỗi nhưng Kudos vẫn đã gửi (DEC-018)
- Nút thêm ảnh hiện khi mới có dưới 5 ảnh, ẩn khi đủ 5 (DEC-019)
- Form đi qua các trạng thái đang soạn, đang gửi Kudos, đang tải ảnh, đã gửi (SM-005)
- Liên kết trong nội dung: ở màn chi tiết bấm mở trình duyệt ngoài; ở thẻ rút gọn bấm vào nội dung vẫn mở chi tiết; nhắc tên không bấm được ở đâu (DEC-020)
- Nút công cụ định dạng chọn giữa: đã chọn (vùng chọn mang định dạng), bình thường, tắt (đang gửi) (DEC-021)
- Hộp thoại nhập địa chỉ liên kết chọn giữa: "Chèn" bật (địa chỉ http hoặc https) và "Chèn" tắt kèm dòng báo lỗi (DEC-022)
- Bảng gợi ý nhắc tên chọn giữa: đang tải, có kết quả, một dòng lỗi (tải lỗi), ẩn (không khớp hoặc con trỏ rời đoạn) (DEC-023)
- Bảng gợi ý nhắc tên đi qua các trạng thái đóng, đang gợi ý (SM-006)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Viết Kudo (màn con của tab Kudos) | SCR008_WriteKudo (màn con của SCR005_Kudos) | Thanh trên có nút back và "New Kudo"; thẻ form gồm Người nhận, Danh hiệu, thanh công cụ định dạng (nút đang bật được đánh dấu) và ô nội dung soạn trực quan, dòng gợi ý "@", Hashtag, Image, hộp ẩn danh và Nickname khi bật; bảng gợi ý đồng nghiệp khi gõ "@"; hộp thoại nhập địa chỉ liên kết; hai nút Huỷ và Gửi đi; thanh tab dưới với Kudos đang chọn | Chọn người nhận, nhập danh hiệu, soạn nội dung có định dạng và nhắc tên, thêm hoặc bỏ hashtag và ảnh, bật ẩn danh, mở Tiêu chuẩn cộng đồng, gửi hoặc huỷ |
| Tiêu chuẩn cộng đồng (màn con, tĩnh) | SCR009_CommunityStandards (màn con của SCR005_Kudos) | Thanh trên có nút back và "Tiêu chuẩn chung"; logo "ROOT FURTHER"; mục Tiêu chuẩn cộng đồng với 10 tiêu chí; mục Tiêu chuẩn bảo mật; dòng liên hệ hỗ trợ | Cuộn đọc và quay lại form bằng nút back |
| Thẻ Kudos và màn chi tiết Kudo, vùng nội dung *(thuộc F005, chỉ bộ dựng nội dung đổi)* | SCR005_Kudos, SCR006_AllKudos, SCR007_KudoDetail (vùng nội dung, mã vùng TBD (draft)) | Nội dung Kudos đúng định dạng người gửi soạn: đậm, nghiêng, gạch ngang, danh sách số, trích dẫn có thanh nhấn, liên kết và nhắc tên màu nhấn; thẻ rút gọn 3 dòng kèm "…" | Ở màn chi tiết bấm liên kết để mở trình duyệt ngoài; ở thẻ bấm nội dung để mở màn chi tiết |

**Thay đổi trên SCR008_WriteKudo ở bản này** (màn khác không đổi bố cục; spec màn `docs/screens/SCR008_WriteKudo/spec.md` cập nhật khi promote):

- Thanh công cụ (E09): sáu nút bật hoặc tắt định dạng thật, thay cho toast "Sắp ra mắt"; nút đang bật hiện trạng thái đã chọn; nút Liên kết mở hộp thoại.
- Ô nội dung (E11): từ ô chữ thuần thành trình soạn trực quan hiện đậm, nghiêng, gạch ngang, danh sách số, liên kết, trích dẫn (thụt lề kèm thanh nhấn trái) và nhắc tên (màu nhấn); giới hạn đếm theo chữ nhìn thấy.
- Dòng gợi ý "@ + tên" (E12): vẫn hiện, nay dẫn tới bảng gợi ý thật.
- Phần tử mới (chưa có mã phần tử, mã TBD (draft)): bảng gợi ý đồng nghiệp (mỗi dòng gồm tên và mã phòng ban) và hộp thoại "Chèn liên kết" (ô địa chỉ, "Huỷ", "Chèn", dòng báo lỗi).

### User Journey

1. Sunner ở tab Kudos bấm ô "Hôm nay, bạn muốn gửi kudos đến ai?" (hoặc ở Home bấm phần bút của nút nổi); màn Viết Kudo mở với form trống, thanh tab dưới vẫn chọn Kudos.
2. Sunner bấm ô Người nhận, gõ vài chữ để lọc, chọn một đồng nghiệp; tên hiện trong ô.
3. Sunner nhập danh hiệu và nội dung; có thể bôi đen chữ rồi bấm nút đậm, nghiêng, gạch ngang, danh sách số hoặc trích dẫn, bấm Liên kết để nhập địa chỉ, hoặc gõ "@" để chọn một đồng nghiệp từ gợi ý; nếu muốn đọc quy định thì bấm "Tiêu chuẩn cộng đồng", đọc rồi back về form còn nguyên chữ và định dạng.
4. Sunner bấm "+ Hashtag", chọn từ một đến năm hashtag; bấm "+ Image", chọn ảnh từ bộ chọn ảnh của hệ thống và có thể bỏ bớt.
5. Nếu muốn ẩn danh, Sunner bật hộp chọn và nhập nickname.
6. Khi đủ điều kiện, nút "Gửi đi" bật; Sunner bấm, nút hiện spinner trong lúc chờ.
7. Gửi xong, màn đóng về tab Kudos, toast thành công hiện và Kudos mới xuất hiện ở khối ALL KUDOS và các khối khác với nội dung đúng định dạng; bấm vào thẻ để xem chi tiết, ở đó bấm liên kết sẽ mở trình duyệt ngoài.
8. Nếu gửi lỗi, toast lỗi hiện, form còn nguyên và Sunner bấm "Gửi đi" lại; muốn bỏ thì bấm "Huỷ" để về tab Kudos.

## 7. User Stories

### US017_SendKudos — Gửi Kudos cho một đồng nghiệp

**Actor:** Sunner đã đăng nhập
**Goal:** Gửi lời cám ơn và ghi nhận tới một đồng nghiệp, kèm danh hiệu, nội dung và hashtag.
**Business value:** Văn hoá ghi nhận lẫn nhau của Sun* chạy được ngay trong app; Kudos mới hiện cho mọi người trên bảng Kudos.

**Acceptance Criteria:**
- [ ] Chọn người nhận từ danh sách (không có mình), nhập danh hiệu và nội dung, chọn ít nhất một hashtag thì "Gửi đi" bật.
- [ ] Bấm "Gửi đi": gửi một lần, về tab Kudos, toast thành công, Kudos mới hiện ở khối ALL KUDOS với danh hiệu làm tiêu đề và người gửi là mình.

### US018_SendKudosAnonymously — Gửi Kudos ẩn danh

**Actor:** Sunner đã đăng nhập
**Goal:** Gửi Kudos mà người xem chỉ thấy nickname thay cho tên mình.
**Business value:** Cho phép ghi nhận một cách thoải mái hơn, trong khi thẻ và chi tiết Kudos của F005 vẫn che người gửi.

**Acceptance Criteria:**
- [ ] Bật hộp ẩn danh thì hiện ô Nickname bắt buộc, tối đa 50 ký tự; để trống thì "Gửi đi" tắt.
- [ ] Kudos gửi xong hiện trên thẻ theo kiểu ẩn danh của F005 (tên ẩn danh, "Người gửi ẩn danh").

### US019_AttachImagesToKudos — Đính kèm ảnh vào Kudos

**Actor:** Sunner đã đăng nhập
**Goal:** Đính từ 1 đến 5 ảnh kèm lời cám ơn.
**Business value:** Kudos có ảnh sinh động hơn và tận dụng màn chi tiết đã có dải ảnh.

**Acceptance Criteria:**
- [ ] "+ Image" mở bộ chọn ảnh của hệ thống; ảnh chọn hiện thành ô thu nhỏ có dấu x để bỏ; đủ 5 ảnh thì nút thêm ẩn.
- [ ] Sau khi gửi, ảnh (đã nén thành JPEG) hiện ở màn chi tiết của Kudos đúng thứ tự đã chọn; ảnh lỗi thì Kudos vẫn gửi và toast báo số ảnh lỗi.

### US020_SeeSendDisabledUntilValid — Biết vì sao chưa gửi được

**Actor:** Sunner đã đăng nhập
**Goal:** Thấy nút "Gửi đi" tắt khi form chưa đủ và biết trường nào còn thiếu.
**Business value:** Tránh gửi một Kudos thiếu hoặc quá dài và tránh phải đoán lỗi.

**Acceptance Criteria:**
- [ ] "Gửi đi" tắt khi thiếu người nhận, danh hiệu, nội dung, hashtag, hoặc nickname lúc đang ẩn danh.
- [ ] Trường bắt buộc đã chạm rồi rời mà còn trống hiện viền đỏ và thông báo; nhập đủ thì mất.

### US021_ResendAfterFailure — Gửi lại sau khi gửi lỗi

**Actor:** Sunner đã đăng nhập
**Goal:** Không mất dữ liệu đã soạn khi gửi gặp lỗi.
**Business value:** Soạn một lời cám ơn tốn công; lỗi mạng không được làm mất công đó.

**Acceptance Criteria:**
- [ ] Gửi lỗi thì thấy toast lỗi, form giữ nguyên mọi trường, ảnh và mã Kudos, và bấm "Gửi đi" lại được mà không tạo Kudos trùng.
- [ ] Trong lúc đang gửi, bấm "Gửi đi" thêm không tạo Kudos thứ hai.

### US022_LeaveWithoutSending — Thoát mà không gửi

**Actor:** Sunner đã đăng nhập
**Goal:** Bỏ Kudos đang soạn bằng một thao tác.
**Business value:** Người dùng kiểm soát được việc mình không gửi gì; không có bản nháp tồn đọng.

**Acceptance Criteria:**
- [ ] "Huỷ", nút back và Back hệ thống về tab Kudos ngay, không hỏi; mở lại màn thì form trống.
- [ ] Bấm tab khác trên thanh tab dưới thì sang tab đó và form cũng bị bỏ.

### US023_ReadCommunityStandards — Đọc Tiêu chuẩn cộng đồng

**Actor:** Sunner đã đăng nhập
**Goal:** Đọc quy định cộng đồng và quy định bảo mật trước khi gửi Kudos.
**Business value:** Giảm Kudos vi phạm (spam, thông tin nhạy cảm) nhờ người gửi biết quy định.

**Acceptance Criteria:**
- [ ] Bấm "Tiêu chuẩn cộng đồng" mở màn tĩnh có 10 tiêu chí vi phạm và mục tiêu chuẩn bảo mật.
- [ ] Bấm back về form: người nhận, chữ, hashtag, ảnh và ẩn danh đã nhập còn nguyên.

### US024_FormatKudoContent — Định dạng nội dung ngay khi soạn

**Actor:** Sunner đã đăng nhập
**Goal:** Nhấn mạnh ý chính, thêm liên kết và trích dẫn trong lời cám ơn và thấy kết quả ngay khi soạn.
**Business value:** Lời cám ơn rõ ý và sinh động hơn; bỏ được thông báo "Sắp ra mắt" cho một thanh công cụ đã có trong thiết kế.

**Acceptance Criteria:**
- [ ] Bôi đen chữ rồi bấm nút "B": chữ đậm ngay trong ô và nút ở trạng thái đã chọn; bấm lần nữa thì hết đậm.
- [ ] Bấm Liên kết, nhập địa chỉ https hợp lệ rồi bấm "Chèn": chữ thành liên kết; địa chỉ không phải http hoặc https thì không chèn được.
- [ ] Bật trích dẫn rồi bật danh sách số trên cùng một đoạn: đoạn chỉ còn là danh sách số.
- [ ] Gửi xong, thẻ Kudos hiện đúng định dạng và không lộ ký tự đánh dấu.

### US025_MentionColleagueInKudo — Nhắc tên đồng nghiệp trong nội dung

**Actor:** Sunner đã đăng nhập
**Goal:** Nhắc tên một hay nhiều đồng nghiệp ngay trong lời cám ơn mà không cần thêm người nhận.
**Business value:** Ghi nhận được nhiều người trong một Kudos và kéo sự chú ý tới người được nhắc.

**Acceptance Criteria:**
- [ ] Gõ "@" kèm vài chữ thì thấy bảng gợi ý đồng nghiệp (không có chính mình); chọn một dòng thì "@Tên đầy đủ" hiện màu nhấn trong ô.
- [ ] Backspace ngay sau khối nhắc tên xoá cả khối.
- [ ] Sau khi gửi, thẻ và chi tiết hiện tên được nhắc màu nhấn; bấm vào tên không có gì xảy ra.

### US026_ReadFormattedKudoContent — Đọc Kudos có định dạng

**Actor:** Sunner đã đăng nhập
**Goal:** Đọc lời cám ơn đúng như người gửi đã soạn, trên thẻ và ở màn chi tiết.
**Business value:** Định dạng người gửi chọn đến được người đọc; Kudos cũ không bị ảnh hưởng.

**Acceptance Criteria:**
- [ ] Thẻ rút gọn hiện định dạng trong 3 dòng và kết thúc bằng "…" khi dài; màn chi tiết hiện đủ.
- [ ] Ở màn chi tiết bấm liên kết mở trình duyệt ngoài; ở thẻ bấm nội dung vẫn mở chi tiết.
- [ ] Kudos cũ chữ thuần, và chữ có ký tự đánh dấu không ghép đôi, hiện y như trước.

## 8. Scenarios

### US017_SendKudos — Happy Path

**Given** Sunner đang ở màn Viết Kudo và đã chọn người nhận, nhập danh hiệu "Người truyền động lực cho tôi", nội dung và một hashtag, **When** Sunner bấm "Gửi đi", **Then** nút hiện spinner, máy chủ lưu Kudos, màn đóng về tab Kudos, toast thành công hiện và Kudos mới có mặt ở khối ALL KUDOS.

### US017_SendKudos — Error: tài khoản không khớp Sunner

**Given** tài khoản đang đăng nhập không có hồ sơ Sunner nào khớp email, **When** Sunner bấm "Gửi đi", **Then** máy chủ từ chối, toast lỗi hiện, form còn nguyên và không có Kudos nào được tạo.

### US018_SendKudosAnonymously — Happy Path

**Given** Sunner bật hộp ẩn danh và nhập nickname "Doraemon", **When** Sunner gửi, **Then** Kudos được lưu là ẩn danh và thẻ của nó hiện "Doraemon" cùng "Người gửi ẩn danh".

### US018_SendKudosAnonymously — Error: nickname trống

**Given** Sunner bật ẩn danh nhưng chưa nhập nickname, **When** Sunner nhìn nút "Gửi đi", **Then** nút tắt; rời ô nickname mà còn trống thì ô viền đỏ kèm thông báo.

### US019_AttachImagesToKudos — Happy Path

**Given** Sunner đã soạn xong form và chọn 3 ảnh, **When** Sunner gửi, **Then** Kudos lưu, 3 ảnh tải lên lần lượt, về tab Kudos với toast thành công, và màn chi tiết của Kudos đó hiện 3 ảnh đúng thứ tự.

### US019_AttachImagesToKudos — Error: một ảnh không tải được

**Given** Sunner gửi Kudos có 3 ảnh và ảnh thứ hai tải lỗi, **When** các lần tải xong, **Then** Kudos vẫn đã gửi với 2 ảnh, app về tab Kudos và toast báo có 1 ảnh không tải được. Nếu cả đợt tải ảnh kéo quá 60 giây thì màn không bị khoá thêm: ảnh chưa xong tính là lỗi, Kudos đã gửi và toast báo số ảnh đó.

### US020_SeeSendDisabledUntilValid — Happy Path

**Given** form còn thiếu hashtag, **When** Sunner chọn một hashtag, **Then** "Gửi đi" chuyển từ tắt sang bật.

### US020_SeeSendDisabledUntilValid — Error: nội dung toàn khoảng trắng

**Given** Sunner chỉ nhập khoảng trắng vào ô nội dung và rời ô, **When** các trường khác đã đủ, **Then** "Gửi đi" vẫn tắt và ô nội dung viền đỏ kèm thông báo.

### US021_ResendAfterFailure — Happy Path

**Given** lần gửi đầu bị lỗi mạng (kể cả khi máy chủ thật ra đã lưu) và form còn nguyên, **When** mạng lại và Sunner bấm "Gửi đi" lần nữa, **Then** chỉ có đúng một Kudos của lần soạn này tồn tại và Sunner về tab Kudos.

### US021_ResendAfterFailure — Error: bấm liên tiếp khi đang gửi

**Given** nút "Gửi đi" đang hiện spinner, **When** Sunner bấm thêm nhiều lần, **Then** chỉ có một yêu cầu gửi và chỉ một Kudos được tạo.

### US022_LeaveWithoutSending — Happy Path

**Given** Sunner đã nhập một phần form, **When** Sunner bấm "Huỷ", **Then** về tab Kudos đúng vị trí cũ, không có gì được gửi, và lần mở sau form trống.

### US022_LeaveWithoutSending — Error: bấm Huỷ khi đang gửi

**Given** Kudos đang được gửi, **When** Sunner nhìn nút "Huỷ" và bấm Back, **Then** nút "Huỷ" tắt, Back không làm gì, cho tới khi lần gửi kết thúc. **Given** Sunner đang gõ với bàn phím hiện, **When** Sunner bấm Back hệ thống, **Then** bàn phím đóng và màn vẫn mở; bấm Back lần nữa mới về tab Kudos.

### US023_ReadCommunityStandards — Happy Path

**Given** Sunner đã nhập người nhận và nội dung, **When** Sunner bấm "Tiêu chuẩn cộng đồng", đọc rồi bấm back, **Then** Sunner về form với mọi dữ liệu đã nhập còn nguyên.

### US023_ReadCommunityStandards — Error: phiên bị từ chối khi đang đọc

**Given** Sunner đang ở màn Tiêu chuẩn cộng đồng, **When** app quay lại từ nền và máy chủ từ chối phiên, **Then** hộp thoại phiên hết hạn hiện trên màn đang mở; bấm OK thì về Login.

### US024_FormatKudoContent — Happy Path

**Given** Sunner đã gõ "Cảm ơn bạn rất nhiều" và bôi đen "rất nhiều", **When** Sunner bấm nút "B", **Then** "rất nhiều" đậm ngay trong ô, nút "B" ở trạng thái đã chọn; sau khi gửi, thẻ Kudos hiện "rất nhiều" đậm mà không có dấu `**`.

### US024_FormatKudoContent — Error: địa chỉ liên kết không hợp lệ

**Given** Sunner bấm nút Liên kết, **When** Sunner nhập "ftp://may-chu" hoặc "javascript:alert(1)", **Then** "Chèn" tắt kèm dòng báo địa chỉ phải bắt đầu bằng http:// hoặc https://, và nội dung không đổi.

### US025_MentionColleagueInKudo — Happy Path

**Given** Sunner đang soạn nội dung và danh sách đồng nghiệp tải được, **When** Sunner gõ "@ng" rồi chọn "Nguyễn An" từ gợi ý, **Then** "@Nguyễn An" hiện màu nhấn thành một khối trong ô; Backspace ngay sau đó xoá cả khối; sau khi gửi, thẻ hiện "@Nguyễn An" màu nhấn và bấm vào tên không có gì xảy ra.

### US025_MentionColleagueInKudo — Error: không tải được danh sách đồng nghiệp

**Given** mạng hỏng khi danh sách đồng nghiệp chưa tải, **When** Sunner gõ "@", **Then** bảng gợi ý hiện một dòng lỗi không bấm được (không có toast, bàn phím giữ nguyên) và "@" vẫn gõ được như chữ thường; dòng lỗi mất khi hết truy vấn, gõ "@" mới thì thử tải lại.

### US026_ReadFormattedKudoContent — Happy Path

**Given** một Kudos có chữ đậm, một liên kết https và một đoạn trích dẫn, **When** Sunner xem thẻ rút gọn rồi mở chi tiết và bấm liên kết, **Then** thẻ hiện đúng kiểu trong 3 dòng, chi tiết hiện đủ, và liên kết mở ở trình duyệt ngoài.

### US026_ReadFormattedKudoContent — Error: đánh dấu không ghép đôi

**Given** một Kudos cũ có nội dung "Đạt 100% ** nhờ bạn" (dấu "**" lẻ), **When** Sunner xem thẻ và chi tiết, **Then** nội dung hiện nguyên chữ, kể cả hai dấu "**", không lỗi và không mất chữ.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Gửi khi mất mạng hoặc máy chủ lỗi | Form và mã Kudos giữ nguyên, bấm lại được; nếu máy chủ đã lưu từ lần trước thì lần gửi lại trả đúng Kudos đó, không tạo thêm (FR-416, BR-030) | "Không gửi được Kudos. Vui lòng thử lại." |
| Máy chủ từ chối phiên khi gửi | Hộp thoại phiên hết hạn của F001; bấm OK mới xoá phiên và về Login (FR-417) | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." |
| Tài khoản không khớp Sunner nào | Máy chủ từ chối, form giữ nguyên (FR-416, BR-021) | "Không gửi được Kudos. Vui lòng thử lại." |
| Phiên đăng nhập ẩn danh của Supabase mang email của một Sunner | Máy chủ từ chối như không có người gửi (`sender_not_found`), form giữ nguyên (FR-606) | "Không gửi được Kudos. Vui lòng thử lại." |
| Tải ảnh kéo dài (mạng chậm, treo) | Cả đợt tải ảnh dừng ở 60 giây, ảnh chưa xong tính là lỗi, Kudos đã lưu, màn đóng về tab Kudos (FR-418, FR-421) | "Kudos đã gửi, nhưng N ảnh không tải lên được." |
| Back hệ thống khi bàn phím đang hiện | Lần đầu chỉ đóng bàn phím (và bảng người nhận nếu đang mở), lần kế tiếp mới thoát (FR-117) | "None — silent handling" |
| Tải danh sách người nhận hoặc hashtag lỗi khi bàn phím đang hiện | Bỏ focus và ẩn bàn phím trước khi hiện toast, để toast không bị bàn phím che (FR-312) | "Không tải được dữ liệu. Vui lòng thử lại." |
| Danh sách người nhận (khi bảng Người nhận đang mở) hoặc hashtag không tải được | Toast lỗi tải; ô vẫn dùng được và mở lại bảng là thử tải lại; chưa chọn được thì "Gửi đi" vẫn tắt (FR-312) | "Không tải được dữ liệu. Vui lòng thử lại." |
| Gõ tên không có trong danh sách người nhận | Danh sách rỗng, chưa chọn được ai | "Không tìm thấy Sunner nào." |
| Bấm nhanh "Gửi đi" nhiều lần | Chỉ lần đầu được nhận, các lần sau bỏ qua; kể cả nếu lọt qua, cùng mã Kudos nên máy chủ không tạo thêm (BR-026, BR-030) | "None — silent handling" |
| Chọn ảnh khi đã đủ 5 | Nút thêm ảnh đã ẩn nên không thể; bộ chọn ảnh chỉ cho chọn số ảnh còn trống (FR-317) | "None — silent handling" |
| Một số ảnh tải lên lỗi | Kudos vẫn đã gửi, chỉ ảnh thành công được ghi nhận (FR-418) | "Kudos đã gửi, nhưng 1 ảnh không tải lên được." |
| Gõ quá giới hạn ký tự | Ô vẫn nhận chữ; rời ô thì ô viền đỏ kèm thông báo và "Gửi đi" tắt; nội dung đếm theo chữ nhìn thấy (FR-313, FR-314, FR-318, FR-320, BR-031) | "Danh hiệu tối đa 100 ký tự." (tương tự cho nội dung 1000 và nickname 50) |
| Đổi ngôn ngữ hoặc xoay máy giữa lúc soạn | Chữ đổi ngay, dữ liệu nhập giữ nguyên (FR-420) | "None — silent handling" |
| Thoát hoặc đăng xuất giữa lúc soạn | Dữ liệu bị bỏ, mở lại là form trống (FR-117, FR-419) | "None — silent handling" |
| Người dùng chưa đăng nhập gọi thẳng hàm gửi | Máy chủ từ chối, không ghi gì (FR-605) | "None — silent handling" |
| Định dạng dày hoặc địa chỉ liên kết rất dài làm chuỗi thô vượt 4000 ký tự dù chữ nhìn thấy dưới 1000 | Ô nội dung báo lỗi độ dài thô và "Gửi đi" tắt (BR-031) | "Nội dung có quá nhiều định dạng hoặc liên kết quá dài." |
| Bật trích dẫn trên đoạn đang là danh sách số (hoặc ngược lại) | Kiểu cũ tắt, đoạn mang kiểu mới (BR-032) | "None — silent handling" |
| Người dùng tự gõ `**chữ**` hoặc `[a](b)` | Vẫn là chữ thường trong ô; lưu dạng đã thoát nên thẻ hiện đúng chuỗi đã gõ (BR-025) | "None — silent handling" |
| Địa chỉ liên kết rỗng hoặc không phải http hoặc https (ftp, javascript, thiếu scheme) | "Chèn" tắt, dòng báo lỗi, không chèn (FR-323, BR-033) | "Địa chỉ phải bắt đầu bằng http:// hoặc https://." |
| Gõ "@" giữa chữ (ví dụ địa chỉ email) | Không mở bảng gợi ý (FR-324) | "None — silent handling" |
| Gõ "@" khi danh sách đồng nghiệp chưa tải xong | Bảng hiện spinner rồi danh sách; lỗi tải thì bảng còn mở với một dòng lỗi không bấm được, không toast, ô vẫn gõ được, "@" mới thì thử tải lại; nếu truy vấn "@" đã kết thúc trước khi lỗi về (Backspace, xuống dòng, rời ô) thì không toast và không có dòng lỗi (FR-324, DEC-023) | "Không tải được dữ liệu. Vui lòng thử lại." |
| Backspace ngay sau khối nhắc tên | Xoá cả khối (FR-325) | "None — silent handling" |
| Dán nội dung có định dạng từ app khác | Chỉ nhận chữ thường, không tự thành liên kết hay nhắc tên (FR-326) | "None — silent handling" |
| Kudos cũ chữ thuần, hoặc có ký tự đánh dấu không ghép đôi | Thẻ và chi tiết hiện nguyên chữ như trước (FR-354, BR-035) | "None — silent handling" |
| Liên kết mang địa chỉ không phải http hoặc https do client khác ghi vào DB | Hiện như chữ thường, không bấm được (FR-610) | "None — silent handling" |
| Bấm liên kết ở thẻ rút gọn | Mở màn chi tiết như bấm vào nội dung; liên kết không nhận bấm riêng (FR-355, DEC-020) | "None — silent handling" |
| Bấm liên kết ở màn chi tiết khi không có ứng dụng nào mở được địa chỉ | Không có gì xảy ra, không sập [INFERRED] (FR-355) | "None — silent handling" |
| Nhắc tên một Sunner rồi Sunner đó đổi tên hoặc bị xoá | Thẻ vẫn hiện tên lúc gõ; mã không được dùng để dẫn đi đâu (BR-034) | "None — silent handling" |

## 10. Edge Behaviours to Verify

- **FR-012** → Sau khi gửi một Kudos có hashtag và ảnh, các bảng Kudos, liên kết hashtag, ảnh và tệp trong bucket đều có dữ liệu mới của đúng Kudos đó.
- **FR-013** → Ghi thẳng vào DB tiêu đề 101 ký tự, nội dung thô 4001 ký tự hoặc tên ẩn danh 51 ký tự bị từ chối; đúng 100, 4000 và 50 ký tự được nhận (nội dung thô 1001 ký tự không còn bị DB từ chối).
- **FR-014** → Danh sách người nhận không có chính mình, mỗi dòng có tên và mã phòng ban, không có cột email và người chưa đăng nhập không đọc được; tài khoản đã đăng nhập nhưng không khớp Sunner nào đọc ra danh sách rỗng.
- **FR-015** → Danh sách hashtag của form giống danh sách hashtag của bộ lọc ở tab Kudos; không có chỗ tạo hashtag mới.
- **FR-016** → Ảnh đã gửi nằm ở đường dẫn mã Kudos, vị trí và đuôi jpg, và hiện ở màn chi tiết (sắp theo vị trí; ảnh lỗi để lại khoảng trống vị trí, không ảnh hưởng thứ tự).
- **FR-017** → Gửi một Kudos có chữ đậm, liên kết và nhắc tên: cột `content` chứa chuỗi Markdown đúng cú pháp, không có bảng hay cột mới; Kudos cũ chữ thuần vẫn đọc được.
- **FR-116** → Bấm ô gửi Kudos ở tab Kudos, hoặc phần bút của nút nổi ở Home, mở màn Viết Kudo với thanh tab dưới vẫn chọn Kudos, không còn header của vỏ, có nút back và "New Kudo".
- **FR-117** → Huỷ, nút back, Back hệ thống đều về nơi đã mở form (tab Kudos đúng vị trí cũ, hoặc Home nếu mở từ nút nổi) và mở lại thì form trống; bấm lại tab Kudos hoặc tab khác cũng bỏ form. Với bàn phím đang hiện, Back hệ thống lần đầu chỉ đóng bàn phím (kèm bảng người nhận nếu đang mở), lần hai mới thoát.
- **FR-118** → Bấm "Tiêu chuẩn cộng đồng" rồi back: mọi trường vẫn như cũ.
- **FR-310** → Màn khớp Figma 6885:9883 ở thanh trên, nền và thanh tab dưới.
- **FR-311** → Thứ tự các trường đúng thiết kế; Nickname chỉ có khi ẩn danh bật.
- **FR-312** → Bấm ô Người nhận thì bảng thả hiện dưới ô với tên và mã phòng ban; gõ một phần tên (không dấu, chữ thường cũng được) thì danh sách lọc theo; chọn một người thì tên hiện trong ô; không có chính mình; ép lỗi tải thì có toast và mở lại bảng thử tải lại.
- **FR-313** → Danh hiệu 101 ký tự: rời ô thì viền đỏ kèm thông báo và "Gửi đi" tắt; 100 ký tự thì hợp lệ; sau khi gửi, thẻ Kudos dùng danh hiệu làm tiêu đề.
- **FR-314** → Nội dung 1001 ký tự nhìn thấy báo lỗi và "Gửi đi" tắt, 1000 ký tự thì hợp lệ; chữ in đậm hay nhắc tên không làm đổi số đếm ngoài chữ nhìn thấy; dòng gợi ý "@" luôn hiện; không bao giờ thấy ký tự `**` hay `[](...)` trong ô.
- **FR-315** → Sáu nút bật hoặc tắt đúng định dạng cho vùng chọn và cho chữ sắp gõ; Liên kết mở hộp thoại; đang gửi thì các nút tắt.
- **FR-316** → Chọn hashtag hiện chip có x; bỏ được; không chọn trùng; đủ 5 thì nút thêm ẩn.
- **FR-318** → Bật ẩn danh hiện ô nickname, tắt thì ẩn; nickname 51 ký tự báo lỗi; Kudos gửi lúc tắt là công khai.
- **FR-319** → "Huỷ" luôn bật; "Gửi đi" chỉ bật khi hợp lệ.
- **FR-320** → Mở màn thì chưa có thông báo lỗi nào; rời một trường bắt buộc còn trống hoặc vượt giới hạn thì ô viền đỏ kèm thông báo, sửa đủ thì mất; "Gửi đi" tắt cho tới khi mọi trường hợp lệ.
- **FR-321** → Nút B sáng khi con trỏ nằm trong chữ đậm và tắt sáng khi ra ngoài; nút ở trạng thái tắt khi đang gửi.
- **FR-322** → Đậm, nghiêng, gạch ngang, "1." tự đánh số và trích dẫn có thanh nhấn hiện ngay trong ô; bật trích dẫn trên đoạn danh sách số thì còn trích dẫn.
- **FR-323** → Nhập https://example.com rồi "Chèn" thì vùng chọn thành liên kết; nhập ftp://x hoặc để rỗng thì "Chèn" tắt kèm dòng báo lỗi; "Huỷ" không đổi gì; không chọn gì thì chèn chính địa chỉ.
- **FR-324** → Gõ "@" đầu dòng hoặc sau khoảng trắng thì bảng hiện với tên và mã phòng ban, không có chính mình; gõ thêm chữ không dấu vẫn lọc đúng; chọn thì "@Tên" màu nhấn thay chữ đang gõ; "@" giữa chữ không mở bảng; ép lỗi tải thì bảng hiện một dòng lỗi, không có toast.
- **FR-325** → Backspace ngay sau khối nhắc tên xoá cả khối; con trỏ không dừng giữa khối.
- **FR-326** → Dán chữ có định dạng từ app khác chỉ ra chữ thường.
- **FR-350** → Màn Tiêu chuẩn cộng đồng khớp Figma 6885:10806 ở thanh trên và nền.
- **FR-351** → Đủ logo, 10 tiêu chí, mục bảo mật và dòng liên hệ; đổi ngôn ngữ thì chữ đổi.
- **FR-352** → Mở màn không phát sinh yêu cầu mạng nào; dòng liên hệ không bấm được.
- **FR-353** → Thẻ rút gọn và chi tiết hiện đúng đậm, nghiêng, gạch ngang, "1." , trích dẫn có thanh nhấn, liên kết và nhắc tên màu nhấn; thẻ dài thì 3 dòng kết thúc bằng "…"; không lộ ký tự đánh dấu.
- **FR-354** → Kudos cũ chữ thuần, và chữ có `**` hay `*` lẻ, hiện y như trước.
- **FR-355** → Ở chi tiết bấm liên kết mở trình duyệt ngoài; ở thẻ bấm liên kết mở chi tiết; bấm nhắc tên không có gì.
- **FR-413** → Bấm "Gửi đi" tạo đúng một Kudos có người gửi là chính mình dù app không gửi người gửi; app gửi kèm mã Kudos do mình sinh và Kudos lưu mang đúng mã đó.
- **FR-414** → Kudos có 3 ảnh thì có 3 dòng ảnh vị trí 1, 2, 3 và 3 tệp .jpg trong bucket; ảnh chọn là PNG, HEIC hoặc WebP vẫn lưu thành JPEG với cạnh dài không quá khoảng 1920 px.
- **FR-415** → Gửi xong về tab Kudos, có toast thành công, form xoá và Kudos mới hiện ở khối ALL KUDOS và chỉ số cá nhân.
- **FR-416** → Ép lỗi mạng khi gửi: toast lỗi, form còn nguyên, gửi lại được và chỉ có một Kudos dù lần đầu đã lưu ở máy chủ.
- **FR-417** → Ép 401 khi gửi: hộp thoại phiên hết hạn; bấm OK thì về Login và form trống khi đăng nhập lại.
- **FR-418** → Ép lỗi một ảnh: Kudos đã gửi, chỉ ảnh thành công có dòng ảnh, toast báo số ảnh lỗi. Ép tải ảnh treo quá 60 giây: màn mở khoá và đóng, toast đếm ảnh chưa xong là lỗi.
- **FR-419** → Đăng xuất rồi đăng nhập lại và mở màn Viết Kudo: form trống.
- **FR-420** → Đổi ngôn ngữ hoặc xoay máy giữa lúc soạn không làm mất chữ, định dạng và khối nhắc tên đã nhập.
- **FR-421** → Khi đang gửi: nút Gửi đi có spinner, các trường khoá, nút Huỷ tắt, Back và nút back không làm gì; khoá không kéo quá 60 giây ở bước ảnh.
- **FR-605** → Người chưa đăng nhập gọi hàm gửi, hàm ghi ảnh hoặc đọc khung nhìn người nhận đều bị từ chối.
- **FR-606** → Tài khoản không khớp Sunner nào gọi hàm gửi bị từ chối và không có dòng nào được ghi; phiên ẩn danh mang email Sunner cũng bị từ chối; truyền người nhận là chính mình bị từ chối.
- **FR-607** → Tải ảnh vào thư mục của Kudos do người khác gửi, tên tệp không đúng dạng `<1..5>.jpg` (ví dụ .png), ghi đè tệp đã có và xoá tệp đều bị từ chối.
- **FR-608** → Ghi dòng ảnh cho Kudos của người khác, vị trí không khớp tên tệp, vị trí ngoài 1 đến 5 hoặc tệp chưa có dưới thư mục của Kudos đó đều bị từ chối.
- **FR-609** → Gọi thẳng hàm gửi với 0 hoặc 6 hashtag, hashtag không tồn tại, nội dung toàn khoảng trắng hoặc nội dung thô 4001 ký tự bị từ chối và không ghi gì; nội dung thô 4000 ký tự được nhận; mảng có hashtag trùng được bỏ trùng rồi mới đếm.
- **FR-610** → Ghi thẳng vào DB một Kudos có liên kết javascript hoặc intent: thẻ và chi tiết hiện như chữ thường, không bấm được.

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Mã Kudos giữ nguyên cho cả form: nếu lần gửi trước thật ra đã lưu ở máy chủ rồi người dùng sửa nội dung trước khi gửi lại, máy chủ trả Kudos cũ và bản sửa bị bỏ (D011) | Kudos hiện bản chưa sửa dù người dùng tưởng đã sửa; không có đường sửa từ app | [INFERRED] |
| RISK-02 | risk | Ảnh đã tải lên nhưng bước ghi bảng ảnh lỗi (hoặc cả đợt hết 60 giây trước khi ghi) để lại tệp mồ côi trong bucket; chính sách chỉ cho INSERT nên app không xoá được | Tốn dung lượng, không lộ ra cho người dùng | [INFERRED] |
| RISK-03 | risk | Tài khoản không khớp hồ sơ Sunner nào luôn gặp toast lỗi chung khi gửi và không biết nguyên nhân | Người dùng thử lại vô ích | [UNVERIFIED] |
| RISK-04 | risk | Danh tính người gửi tin claim `email` của JWT, an toàn chỉ khi provider email và đăng nhập ẩn danh của Supabase đều TẮT ở môi trường đích; bản release (R8) chưa chạy đường tải ảnh thật trên máy (chỉ kiểm khởi động, đăng nhập và ánh xạ lỗi) | Bật provider email ở môi trường host thì ai đăng ký bằng email đồng nghiệp gửi được Kudos mạo danh; thiếu quy tắc giữ lớp có thể làm tải ảnh lỗi chỉ ở bản release | Chốt trong danh mục kiểm trước khi phát hành, xem `docs/system/permissions.md` § 3 |
| RISK-05 | risk | Thư viện soạn văn bản compose-rich-editor 1.3.0 mới ra 2026-12-14, một người bảo trì, API thử nghiệm; chạy thật trên Compose 1.13 và bộ gõ Gboard (nhắc tên thành khối nguyên, trích dẫn rồi Enter, dán) chưa chứng minh (D021) | Có thể phải bỏ thư viện giữa chừng; ô soạn lỗi trên một số bộ gõ | [UNVERIFIED] |
| RISK-06 | risk | Máy chủ chỉ giới hạn độ dài thô 4000, không phân tích Markdown: client khác có thể ghi nội dung dài hơn 1000 ký tự nhìn thấy hoặc ghi liên kết có địa chỉ lạ | Chỉ ảnh hưởng cách hiển thị; app đã chặn ở lúc gửi và bộ dựng chỉ mở http hoặc https (FR-610) | [INFERRED] |
| RISK-07 | risk | Kudos cũ chữ thuần có cặp đánh dấu ghép đôi tình cờ (ví dụ `*a*`) sẽ hiện thành định dạng; dữ liệu seed hiện có đã kiểm, không có ký tự đánh dấu nào | Chữ cũ hiện khác hình dạng ban đầu, không mất chữ | [INFERRED] |
| RISK-08 | risk | Nhắc tên lưu tên lúc gõ cùng mã Sunner, không kiểm mã còn tồn tại và không cập nhật khi Sunner đổi tên | Thẻ có thể hiện tên cũ; không có tác động khác vì tên chưa bấm được | [INFERRED] |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F001_SunnerAuthentication | feature | Cờ màn con của vỏ và hành vi back, tab, ẩn header; chỗ hiện toast chung; hộp thoại phiên hết hạn; đặt lại trạng thái khi đăng xuất | FR-116, FR-117, FR-415, FR-417, FR-419 |
| F002_DisplayLanguage | feature | Chuỗi VN/EN/JA mới của hai màn, thông báo lỗi trường và toast | FR-351, FR-420 |
| F003_HomeEventOverview | feature | Dùng lại kiểu spinner, popup lỗi và thanh tab dưới | FR-310, FR-421 |
| F005_KudosBoard | feature | Ô gửi Kudos của màn Kudos là lối vào; bảng Kudos, hashtag, ảnh, bucket và khung nhìn đọc; tải lại các khối của tab; màn chi tiết hiện ảnh; che người gửi ẩn danh. **Thay đổi chéo feature:** bộ dựng nội dung duy nhất của thẻ và chi tiết (`KudosMessageBox`) đổi từ chữ thuần sang chữ có kiểu; spec F005 phải cập nhật tương ứng khi promote | FR-012, FR-116, FR-415, FR-016, FR-353, FR-354, FR-355 |
| Thư viện compose-rich-editor 1.3.0 | external-service | Trình soạn trực quan (đậm, nghiêng, gạch ngang, danh sách số, liên kết, nhắc tên); ghim đúng bản, giấy phép Apache-2.0, minSdk 23, kiểu thử nghiệm chỉ dùng trong một file adapter; thất bại ở spike thì thay bằng bản tự viết (D021) | FR-314, FR-315, FR-325 |
| Supabase local (Postgres, PostgREST, Storage, Auth) | infrastructure | Lưu Kudos, chạy hai hàm máy chủ, khung nhìn người nhận, chính sách Storage | FR-413, FR-414, FR-605 |
| Bộ chọn ảnh của Android (Photo Picker) | external-service | Chọn ảnh không cần xin quyền đọc bộ nhớ | FR-317 |
| Thư viện Storage của supabase-kt (`storage-kt`) | config | Tải tệp lên bucket; đã thêm vào app, cùng phiên bản (BOM) với các mô-đun Supabase đang dùng | FR-414 |
| Thiết kế MoMorph [iOS] Sun*Kudos_Gửi lời chúc Kudos (PV7jBVZU1N, Figma 6885:9883), web "Viết Kudo" (ihQ26W78P2, hạng mục C đến C.6, D, D.1 cho thanh công cụ và "@") và [iOS] Sun*Kudos_Tiêu chuẩn cộng đồng (xms7csmDhD, Figma 6885:10806) | data | Nguồn bố cục, chữ và hành vi; bản iOS không có mô tả hạng mục, hành vi lấy từ web và clarifications.md | FR-310, FR-315, FR-324, FR-350 |

## 13. Configuration

```text
KUDOS_TITLE_MAX_LENGTH = 100        # độ dài tối đa của danh hiệu (tiêu đề Kudos), do app và DB cùng giữ (FR-313)
KUDOS_CONTENT_MAX_LENGTH = 1000     # độ dài tối đa của nội dung tính theo chữ nhìn thấy, do app giữ (FR-314, BR-031)
KUDOS_CONTENT_RAW_MAX_LENGTH = 4000 # độ dài tối đa của chuỗi Markdown thô, do app và DB cùng giữ (FR-013, BR-031)
KUDOS_LINK_SCHEMES = http, https    # scheme duy nhất được tạo và hiển thị thành liên kết (BR-033, FR-610)
KUDOS_MENTION_TRIGGER = "@"         # ký tự mở bảng gợi ý nhắc tên, đứng đầu dòng hoặc sau khoảng trắng (FR-324)
KUDOS_HASHTAGS_MIN = 1              # số hashtag tối thiểu của một Kudos (BR-023)
KUDOS_HASHTAGS_MAX = 5              # số hashtag tối đa của một Kudos (BR-023)
KUDO_IMAGES_MAX = 5                 # số ảnh tối đa của một Kudos, dùng chung với màn chi tiết (BR-027)
KUDO_IMAGE_MAX_EDGE_PX = 1920       # cạnh dài tối đa của ảnh sau khi nén lại thành JPEG, xấp xỉ (FR-317)
ANONYMOUS_NAME_MAX_LENGTH = 50      # độ dài tối đa của nickname ẩn danh, ràng buộc sẵn có ở DB (FR-318)
```
