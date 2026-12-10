---
status: draft
authored_by: takumi
created: 2026-12-09
lang: vi
---

**Priority**: P0
**Type**: mixed

**See also:** [`technical-spec.md`](./technical-spec.md) — chi tiết kỹ thuật (action, luồng gọi, tích hợp, kiểm thử) cho Dev/QA/SA.

## 1. Overview

**Problem:** Người dùng cần vào app SAA bằng tài khoản Google sẵn có mà không phải nhớ thêm mật khẩu. Yêu cầu giới hạn chỉ tài khoản Sun* đã bị gỡ (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"): đăng nhập tài khoản Workspace công ty vào máy buộc phải cài công cụ quản lý thiết bị của Google, điều không chấp nhận được.
**Solution:** Màn Login có một nút "LOGIN With Google". Người dùng chọn một tài khoản Google bất kỳ, máy chủ xác minh ID token rồi mở Home. Phiên đăng nhập được giữ lại nên lần mở sau vào thẳng Home. Từ 2026-12-02, Logout không còn ở Home: Sunner mở màn Profile tạm bằng tab Profile và đăng xuất ở đó. Mỗi lần quay lại app, phiên được kiểm lại ở Home lẫn Profile; nếu máy chủ từ chối khi Home tải dữ liệu thì cũng báo bằng cùng hộp thoại. Back trên Profile về Home, Back trên Home thoát app. Từ 2026-12-03, tab Awards trên thanh tab dưới mở màn Awards thật; Back trên Awards cũng về Home, giải đang xem và vị trí cuộn của Awards được giữ suốt phiên và đặt lại khi đăng xuất hoặc mở lại app. Từ 2026-12-09, tab Kudos mở màn Kudos thật (thay cho toast "Sắp ra mắt"); Back trên Kudos về Home; vị trí cuộn, bộ lọc và trang carousel của Kudos được giữ suốt phiên và đặt lại khi đăng xuất hoặc mở lại app; nút nổi "S", ABOUT KUDOS và "Chi tiết" của khối Kudos (ở Home, Awards) mở thẳng tab Kudos. Vỏ có một chỗ hiện toast chung, thay cho snackbar "Sắp ra mắt" chỉ phục vụ một loại thông báo, dùng cho "Sắp ra mắt", xác nhận Copy Link và lỗi thả tim.
**Scope:** Đăng nhập bằng Google (mọi tài khoản Google, không giới hạn domain), khôi phục phiên khi mở app, kiểm phiên mỗi lần quay lại app và khi Home tải dữ liệu bị máy chủ từ chối, hộp thoại phiên hết hạn, đăng xuất, khung màn Login (logo, "ROOT FURTHER", mô tả, bản quyền) và màn Profile tạm (email + nút Logout, dùng chung header và thanh tab dưới với Home); lớp vỏ đã đăng nhập có bốn tab (Home, Awards, Kudos, Profile): tab đang chọn, nút Back, vòng đời giải đang chọn cùng vị trí cuộn của Awards, vòng đời trạng thái đang xem của Kudos (cuộn, bộ lọc, trang carousel) trong phiên, thao tác mở tab Kudos cho các lối vào ở Home và Awards, và chỗ hiện toast chung cùng quy tắc xếp hàng của nó.
**Non-Scope:** Giới hạn domain `@sun-asterisk.com` (đã gỡ 2026-12-01); đăng nhập bằng email/mật khẩu, quên mật khẩu, đăng ký (provider email tắt, chỉ đăng nhập Google); chọn và lưu ngôn ngữ (thuộc F002_DisplayLanguage); khung màn Home (SCR002_Home), giao diện thanh tab dưới và header dùng chung, tải và hiển thị dữ liệu Home (thuộc F003_HomeEventOverview — F001 chỉ điều hướng tới Home và sở hữu lớp vỏ đã đăng nhập, tab đang chọn, kiểm phiên, nút Back); nội dung màn Awards, bộ chọn giải, nghĩa của giải đang chọn và việc tải dữ liệu giải thưởng (thuộc F004_AwardCatalog — F001 chỉ giữ tab và vòng đời lựa chọn); nội dung màn Kudos, bộ lọc, carousel, Copy Link, nút tim và việc tải dữ liệu Kudos (thuộc F005_KudosBoard và F006_KudosHeart — F001 chỉ giữ tab và vòng đời trạng thái đang xem); luật tim, bảng `kudos_hearts` và RLS theo từng người dùng (thuộc F006_KudosHeart); chữ của từng toast (thuộc feature kích hoạt toast đó — F001 chỉ sở hữu chỗ hiện và quy tắc xếp hàng); phân quyền theo vai trò.

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Sunner | Người dùng app SAA trên Android; mọi tài khoản Google đều đăng nhập được (không kiểm tra thuộc Sun* hay không) | Đăng nhập bằng tài khoản Google, vào Home, chuyển giữa các tab Home, Awards, Kudos và Profile, xem mình đang dùng email nào ở Profile và đăng xuất khi cần |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Đăng nhập bằng Google @sun-asterisk.com *(tên cũ; không còn giới hạn domain)* | Đăng nhập bằng tài khoản Google bất kỳ, thấy trạng thái đang xử lý và lỗi rõ ràng khi thất bại | US001, US002 | FR-001, FR-002, FR-102, FR-201, FR-202, FR-203, FR-204 | BR-002, BR-003, DEC-001, DEC-003, SM-001 | SCR001_Login |
| CAP-02 | Khôi phục và kiểm tra phiên | Mở lại app khi có phiên đã lưu thì vào thẳng Home (kể cả khi không có mạng), không đăng nhập lại; mỗi lần quay lại app, phiên được kiểm lại ở Home, Awards, Kudos hoặc Profile; phiên bị máy chủ từ chối (kể cả khi Home, Awards hoặc Kudos tải dữ liệu) thì hiện thông báo trên màn đang mở, bấm OK rồi về Login | US003 | FR-101, FR-104, FR-105, FR-107, FR-108 | BR-004, DEC-004, DEC-005, DEC-006, DEC-007, DEC-011 | — |
| CAP-03 | Chuyển tab của vỏ, Profile tạm và đăng xuất | Chuyển giữa Home, Awards, Kudos và Profile bằng thanh tab dưới hoặc nút Back; thấy giải đang xem cùng vị trí cuộn của Awards, và bộ lọc, trang carousel cùng vị trí cuộn của Kudos, được giữ khi qua lại các tab; mở Kudos từ nút nổi "S", ABOUT KUDOS hoặc "Chi tiết" của khối Kudos (Home, Awards); mở Profile để thấy mình đang đăng nhập bằng email nào, đăng xuất sau khi xác nhận ở hộp thoại | US004, US005, US006, US007 | FR-103, FR-106, FR-109, FR-110, FR-111, FR-112, FR-113, FR-114, FR-115, FR-301, FR-302, FR-303, FR-304, FR-305, FR-306 | BR-005, BR-006, SM-002, DEC-008, DEC-009, DEC-010, DEC-012, DEC-013 | SCR003_Profile |
| CAP-04 | Toast chung của vỏ | Thấy thông báo ngắn ("Sắp ra mắt", "Link copied — ready to share!", lỗi thả tim) ở một chỗ chung của vỏ; toast mới thay toast đang hiện, toast cùng nội dung không chồng lên | US008 | FR-401 | BR-007, SM-003 | — |

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Nội dung thông báo lỗi (mạng / chung), chữ trên Profile tạm, hộp thoại xác nhận đăng xuất và hộp thoại thông báo phiên hết hạn bằng VN/EN/JA do agent soạn — cần product xác nhận; bản JA chờ người bản ngữ duyệt. | Dùng bản agent soạn (xem SCR001_Login § 6 và SCR003_Profile § 3). Còn mở. | Thiết kế ghi rõ "nội dung chính xác sẽ xác nhận sau". | no |
| D002 | Sau khi đăng nhập thành công hoặc đăng xuất, nút Back có quay về màn trước không? | **Đã chốt** (clarifications.md của plan 261130-2228-login-screen, Session 2026-12-01): Không — Login và các màn đã đăng nhập thay thế nhau trong lịch sử màn hình; Back sau khi đăng nhập hoặc đăng xuất không quay về màn trước (FR-105). Plan 2026-12-02 áp dụng nguyên cho Home và Profile. | Tránh quay lại màn đã không còn đúng với trạng thái phiên. | no |
| D003 | Mở app khi có phiên đã lưu nhưng không làm mới được vì mất mạng thì đi đâu? | **Đã chốt** (clarifications.md của plan 261130-2228-login-screen, Session 2026-12-01): Vào Home bằng phiên đã lưu; chỉ về Login khi máy chủ từ chối phiên (FR-104). | Không nên đuổi người dùng ra chỉ vì mất sóng. | no |
| D004 | Spinner trong nút lúc đang đăng nhập có thay nhãn không? | **Đã chốt** (clarifications.md của plan 261130-2228-login-screen, Session 2026-12-01): Biểu tượng spinner hiện ở bên TRÁI trong nút; nhãn và biểu tượng Google vẫn hiện; nút không bấm được khi đang xử lý (FR-203). | Thiết kế chỉ ghi "spinner hoặc trạng thái khoá, sẽ xác nhận". | no |
| D005 | Nhãn nút "LOGIN With Google" có đổi theo ngôn ngữ không? | **Đã chốt** (clarifications.md của plan 261130-2228-login-screen, Session 2026-12-01): Không — "LOGIN With Google" là nhãn cố định ở mọi ngôn ngữ (FR-201). | Thiết kế chỉ liệt kê mô tả và bản quyền là chữ đổi theo ngôn ngữ. | no |
| D006 | Logout có hỏi xác nhận không? | **Đã chốt** (clarifications.md của plan 261130-2228-login-screen, Session 2026-12-01): Có — hiện hộp thoại xác nhận (VN/EN/JA) trước khi đăng xuất; Huỷ thì ở lại màn Profile (FR-304). | Thiết kế không vẽ hộp thoại nên nội dung do agent soạn, chờ product xác nhận (D001). | no |
| D007 | Logout khi mất mạng thì sao? | Vẫn xoá phiên trên thiết bị và về Login. Còn mở (mặc định). | Người dùng muốn thoát được ngay cả khi không có mạng. | no |
| D008 | Giới hạn đăng nhập chỉ cho tài khoản Sun*? | **Đã chốt** (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"): Không — mọi tài khoản Google đều đăng nhập được; thay thế các quyết định domain trước đó (gợi ý `hd` ở client, hook server, lỗi sai domain, kiểm `hd`). Phần "sai domain" trong D001 không còn áp dụng. | Đăng nhập tài khoản Workspace công ty vào máy buộc cài công cụ quản lý thiết bị của Google, không chấp nhận được. Hệ quả: ai có tài khoản Google cũng vào được Home; cần lớp phân quyền khi app giữ dữ liệu thật. | no |
| D009 | Nút Back hệ thống khi đang ở Profile thì làm gì: thoát app hay về Home? | **Đã chốt** (clarifications.md của plan home-screen, Session 2026-12-02 (spec gaps, Stage 1.5 Step 3), dòng "System Back on the temporary Profile"): về Home (theo thói quen app có thanh tab); Back trên Home thoát app. Thay thế mặc định cũ "thoát app" (FR-306). | Back về tab gốc là quy ước thường gặp của app có thanh tab dưới. | no |
| D010 | Logout đặt ở đâu khi thiết kế Home mới không có Logout? | **Đã chốt** (clarifications.md của plan home-screen, Session 2026-12-02, dòng đầu): tab Profile mở màn Profile tạm (email + Logout), dùng lại hộp thoại xác nhận đăng xuất và hộp thoại phiên hết hạn cùng test hiện có. | Home mới không có chỗ cho Logout nhưng người dùng vẫn cần đăng xuất. | no |
| D011 | Ai sở hữu khung màn Home và kiểm phiên khi quay lại app? | **Đã chốt** (clarifications.md của plan home-screen, dòng "Rest Point 1.5a" và "Ownership (orchestrator)"): khung SCR002_Home, giao diện thanh tab dưới và nội dung Home thuộc F003_HomeEventOverview; F001 chỉ điều hướng tới Home và sở hữu lớp vỏ đã đăng nhập, tab đang chọn (Home, Awards, Kudos hoặc Profile, không lưu, về Home mỗi lần đăng nhập hoặc mở app), kiểm phiên foreground, nút Back và định tuyến 401. | Tách "phiên hợp lệ" (F001) khỏi "tổng quan sự kiện" (F003). | no |
| D012 | Máy chủ trả 401 khi Home đang tải dữ liệu sự kiện hoặc giải thưởng thì sao? | **Đã chốt** (clarifications.md của plan home-screen, Session 2026-12-02 (spec gaps, Stage 1.5 Step 3), dòng 401): đi vào hộp thoại phiên hết hạn của F001 (chỉ nút OK, bấm OK mới xoá phiên và về Login); khối dữ liệu không hiện lỗi riêng (FR-108). | Phiên đã bị từ chối thì popup lỗi dữ liệu với "Thử lại" vô nghĩa. | no |
| D013 | Profile có nút nổi (FAB) không? Kiểm phiên chạy khi nào? | **Đã chốt** (clarifications.md của plan home-screen, Session 2026-12-02 (spec gaps), mục "Remaining defaults" 5 và 6): Profile không có FAB; kiểm phiên chỉ chạy khi app quay lại foreground, không chạy khi đổi tab (FR-107, FR-305). | Giữ Profile tối giản và tránh gọi mạng thừa mỗi lần đổi tab. | no |
| D014 | Tab Awards mở màn Awards thật chưa, Back và việc giữ lựa chọn thế nào? | **Đã chốt** (clarifications.md của plan awards-screen, Session 2026-12-03, dòng "Selected award + scroll on tab switch" và "Rest Point 1 + 1.5a"): có — tab Awards mở Awards, tab sáng khi hiện, thôi báo "Sắp ra mắt" (FR-109); Back trên Awards về Home như Profile (FR-110); giải đang chọn và vị trí cuộn giữ suốt phiên, đặt lại khi đăng xuất hoặc mở lại app (FR-111). Tab Awards không lưu: mọi phiên bắt đầu ở Home. | Cùng thói quen với Profile; giữ chỗ đang xem để Sunner không phải chọn lại giải mỗi lần đổi tab. | no |
| D015 | Home và Awards tải dữ liệu thế nào, F001 có tải gì không? | **Đã chốt** (clarifications.md của plan awards-screen, Session 2026-12-03, hai dòng "Only `event` fails…" và "When does each tab load?"; thay thế câu "tải chung" trước đó): hai tab tải RIÊNG, mỗi tab ở lần mở đầu tiên của nó trong phiên, đổi tab không tải lại; F001 không tải gì, chỉ áp dụng kiểm phiên foreground và hộp thoại phiên hết hạn (kể cả 401) lên cả Awards (FR-107, FR-108). Lỗi tải `event` của Home không ảnh hưởng Awards. | Awards không liên quan tới `event`; mỗi tab tự chịu trách nhiệm lỗi của mình. | no |
| D016 | Bấm lại tab Awards khi đang ở Awards thì làm gì? | **Đã chốt** (clarifications.md của plan awards-screen, Session 2026-12-03 (spec gaps, Stage 1.5 Step 3)): không làm gì (no-op, như tab Profile đang chọn, DEC-012). | Giữ khớp hành vi tab đang chọn hiện có; cuộn lên đầu cần quyết định thiết kế riêng. | no |
| D017 | Tab Kudos mở màn Kudos thật chưa; Back và bấm lại tab Kudos thế nào? | **Đã chốt** (clarifications.md của plan kudos-screen, Session 2026-12-09, dòng "Interaction scope this round" và "Rest Point 1.5a"; hàng F001 của feature-list.md đã duyệt — clarifications.md không có dòng riêng cho Back và bấm lại): có — tab Kudos mở SCR005_Kudos, tab sáng khi Kudos hiện, thôi báo "Sắp ra mắt" (FR-112); Back trên Kudos về Home như Awards và Profile (FR-113); bấm lại tab Kudos khi đang ở Kudos không làm gì (DEC-013). | Cùng thói quen với Awards và Profile; Kudos là tab thật nên không còn lý do báo "Sắp ra mắt". | no |
| D018 | Rời tab Kudos rồi quay lại qua thanh tab dưới thì giữ gì; các lối vào từ Home/Awards thì sao? | **Đã chốt** (clarifications.md của plan kudos-screen, Session 2026-12-09 (after Study, Rest Point 1), dòng "Leave the Kudos tab and come back via the bottom bar" và dòng "Other entry points and FAB"): giữ vị trí cuộn, bộ lọc và trang carousel suốt phiên cho đến khi đăng xuất; nút nổi "S", ABOUT KUDOS và "Chi tiết" của khối Kudos (Home, Awards) mở tab Kudos, cuộn lên đầu, bộ lọc giữ nguyên (FR-114, FR-115, BR-006). Bấm OK ở hộp thoại phiên hết hạn và khởi động lại app cũng đặt lại, cùng cách với Awards (BR-005) [INFERRED]. | Giữ chỗ đang xem để Sunner không phải chọn lại bộ lọc; lối vào ngoài thanh tab chủ ý đưa Sunner về đầu trang. | no |
| D019 | Toast mới đến khi một toast khác đang hiện thì xếp hàng thế nào? | **Đã chốt** (clarifications.md của plan kudos-screen, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3), mục "Remaining defaults" (1)): toast mới có nội dung khác thì thay ngay toast đang hiện (mới nhất thắng, không xếp hàng chờ); cùng nội dung với toast đang hiện thì bỏ qua, không chồng lên và không đặt lại thời gian hiện (BR-007). | Quy tắc cũ "bấm khi đang hiện thì bỏ qua" làm rơi toast mới (Copy Link, lỗi tim) khi "Sắp ra mắt" đang hiện; xếp hàng lần lượt thì phản hồi của thao tác vừa làm hiện trễ vài giây. | no |
| D020 | Kudos có thêm lớp kiểm quyền ở vỏ không; quyền theo từng người dùng thuộc ai? | **Đã chốt** (clarifications.md của plan kudos-screen, Session 2026-12-09, các dòng "Heart rules depth" và ghi chú kỹ thuật; hàng F001 và F006 của feature-list.md): route guard theo phiên của vỏ không đổi — mọi phiên hợp lệ mở được tab Kudos, không có kiểm vai trò ở vỏ; luật tim và RLS theo từng người dùng (mục còn mở về phân quyền theo từng người dùng trong `docs/system/permissions.md`) thuộc F006_KudosHeart, F001 chỉ tham chiếu. | Tách "phiên hợp lệ" (F001) khỏi quyền trên dữ liệu (F006). | no |
| D021 | Ghi tim (F006) gặp 401 có đi vào hộp thoại phiên hết hạn không? | **Đã chốt** (clarifications.md của plan kudos-screen, Session 2026-12-09 (spec gaps, Stage 1.5 Step 3), quyết định của người dùng): không — chỉ toast lỗi, tim giữ trạng thái cũ; đường 401 của FR-108 chỉ áp cho các lần tải dữ liệu (Home, Awards, Kudos), các lần đọc giữ nguyên. F001 không thêm mã cho nhánh này (F006 FR-604). | Lần ghi tim là thao tác nhỏ; phiên hỏng thật sẽ lộ ra ở lần đọc kế tiếp. | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** Client ID Google do người dùng tạo trên Google Cloud và điền vào tệp cấu hình cục bộ không đưa lên git; app đọc giá trị này khi đăng nhập.
- **FR-002** Backend Supabase chạy local, bật đăng nhập Google và tắt đăng nhập/đăng ký bằng email và mật khẩu (chỉ đăng nhập Google); không có quy tắc chặn theo domain.

### Navigation (1xx)

- **FR-101** Mở app: có phiên đã lưu thì vào thẳng Home — kể cả khi không có mạng; không có thì hiện Login.
- **FR-102** Đăng nhập thành công thì chuyển sang Home.
- **FR-103** Đăng xuất từ Profile (sau khi người dùng xác nhận, FR-304) xoá phiên trên thiết bị và đưa về Login; mở lại app vẫn thấy Login.
- **FR-104** Khi đang dùng app mà máy chủ từ chối phiên (token bị từ chối hoặc làm mới thất bại vì phiên không còn hợp lệ — hết hạn hoặc bị thu hồi), app KHÔNG chuyển màn ngay mà hiện hộp thoại thông báo (VN/EN/JA, chỉ một nút OK) đè lên màn đang mở (Home, Awards, Kudos hoặc Profile); bấm OK thì app xoá phiên trên thiết bị và đưa về Login. Mất mạng đơn thuần không tính là phiên bị từ chối.
- **FR-105** Login và các màn đã đăng nhập (Home, Awards, Kudos, Profile) thay thế nhau trong lịch sử màn hình: sau khi đăng nhập, đăng xuất hoặc bị đưa về Login do phiên bị từ chối (sau khi bấm OK), nút Back không quay về màn trước; Back trên Home thoát app.
- **FR-106** Thanh tab dưới có bốn đích đổi màn — SAA 2025 (Home), Awards, Kudos, Profile: bấm tab Profile trên Home thì mở Profile; bấm tab SAA 2025 trên Profile, Awards hoặc Kudos thì về Home. Tab đang chọn không được lưu: mỗi phiên bắt đầu ở Home, kể cả khi lần trước app tắt lúc đang ở Awards, Kudos hoặc Profile.
- **FR-107** Mỗi lần app quay lại foreground khi đã đăng nhập, app kiểm phiên với máy chủ, dù đang ở Home, Awards, Kudos hay Profile (đổi tab không kiểm); không có mạng thì bỏ qua im lặng, không báo lỗi.
- **FR-108** Khi Home tải dữ liệu sự kiện hoặc giải thưởng, Awards tải dữ liệu giải thưởng, hoặc Kudos tải dữ liệu Kudos, mà máy chủ trả 401, app coi là phiên bị từ chối: hiện đúng hộp thoại của FR-104 (chỉ nút OK, bấm OK mới xoá phiên và về Login), khối dữ liệu không hiện lỗi riêng. "Coi là bị từ chối" chỉ khi app kiểm lại phiên với máy chủ (cùng bộ lọc FR-107) và xác nhận phiên bị từ chối; chưa xác nhận thì là lỗi tải thường, hiện popup Đóng / Thử lại của tab đang tải, Home, Awards hoặc Kudos (clarifications.md của plan home-screen, dòng "401 during event/awards load"). Lần ghi tim của F006 gặp 401 không đi vào đường này: chỉ hiện toast lỗi, không hộp thoại (D021).
- **FR-109** Bấm tab Awards trên thanh tab dưới (ở Home hoặc Profile) thì mở Awards (SCR004_Awards, do F004_AwardCatalog đặc tả); tab Awards sáng khi Awards hiện và không còn báo "Sắp ra mắt". Awards dùng chung header và thanh tab dưới với Home, không có nút nổi; tìm kiếm và chuông vẫn báo "Sắp ra mắt".
- **FR-110** Nút Back hệ thống trên Awards về Home, cùng quy tắc với Profile (D014); Back trên Home thoát app.
- **FR-111** Giải đang chọn và vị trí cuộn của Awards sống suốt phiên: chuyển qua lại Home, Awards, Profile không làm mất; đăng xuất, bấm OK ở hộp thoại phiên hết hạn (phiên kết thúc) hoặc khởi động lại app thì đặt lại về giải đầu tiên, đầu trang. Các điểm vào từ Home (nút ABOUT AWARD, nút "Chi tiết" của thẻ giải) đặt giải và cuộn lên đầu — phần đó thuộc F003 và F004. F001 chỉ sở hữu vòng đời và trạng thái tab; ý nghĩa của lựa chọn thuộc F004_AwardCatalog.
- **FR-112** Bấm tab Kudos trên thanh tab dưới (ở Home, Awards hoặc Profile) thì mở Kudos (SCR005_Kudos, do F005_KudosBoard đặc tả); tab Kudos sáng khi Kudos hiện và không còn báo "Sắp ra mắt"; bấm lại tab Kudos khi đang ở Kudos thì không làm gì (D017). Kudos dùng chung header và thanh tab dưới với Home, không có nút nổi; tìm kiếm và chuông vẫn báo "Sắp ra mắt".
- **FR-113** Nút Back hệ thống trên Kudos về Home, cùng quy tắc với Awards và Profile (D017); dropdown lọc của Kudos đang mở thì tự nhận Back trước (đóng dropdown, chưa rời Kudos — phần này thuộc F005_KudosBoard); Back trên Home thoát app.
- **FR-114** Trạng thái đang xem của Kudos — vị trí cuộn, bộ lọc đang chọn và trang carousel — sống suốt phiên: chuyển qua lại Home, Awards, Kudos, Profile không làm mất; đăng xuất, bấm OK ở hộp thoại phiên hết hạn (phiên kết thúc) hoặc khởi động lại app thì đặt lại về không bộ lọc, trang đầu, đầu trang. Tab Kudos không lưu: mọi phiên vẫn bắt đầu ở Home. F001 chỉ sở hữu vòng đời; ý nghĩa của bộ lọc và trang carousel, cùng việc tải dữ liệu Kudos (riêng, ở lần mở đầu tiên của tab trong phiên), thuộc F005_KudosBoard; F001 không tải gì.
- **FR-115** Các lối vào Kudos ngoài thanh tab — nút nổi "S" và nút "Chi tiết" của khối Kudos trên Home, nút ABOUT KUDOS ở phần đầu Home, nút "Chi tiết" của khối Kudos trên Awards — đều mở tab Kudos, cuộn lên đầu trang và giữ nguyên bộ lọc đang chọn và trang carousel Highlight (D018); toast đang hiện khi chuyển sang Kudos không bị ẩn mà tự mất theo thời gian của nó. Các nút này thuộc F003_HomeEventOverview và F004_AwardCatalog; F001 chỉ cung cấp một thao tác mở Kudos cho chúng. Kudos không có nút nổi.

### Login (2xx)

- **FR-201** Màn Login hiển thị logo Sun* Annual Awards, dòng "ROOT FURTHER", mô tả giới thiệu, nút đăng nhập và dòng bản quyền; mô tả và bản quyền đổi theo ngôn ngữ đang chọn, nhãn "LOGIN With Google" cố định ở mọi ngôn ngữ, header chừa chỗ cho ô chọn ngôn ngữ của F002_DisplayLanguage.
- **FR-202** Nút "LOGIN With Google" luôn bấm được; bấm thì mở bộ chọn tài khoản Google trên máy, liệt kê mọi tài khoản Google đang có (không lọc domain).
- **FR-203** Khi đang đăng nhập, biểu tượng spinner hiện ở bên trái bên trong nút, nhãn và biểu tượng Google vẫn hiện; nút không nhận thêm lần bấm nào (chống bấm đúp).
- **FR-204** Khi đăng nhập lỗi, hiện một dòng chữ màu cam (theo token màu của thiết kế) dưới nút, theo hai loại: lỗi mạng, lỗi chung (loại sai domain đã gỡ); người dùng tự huỷ bộ chọn tài khoản thì không báo lỗi.

### Profile tạm (3xx)

- **FR-301** Profile tạm hiển thị email của tài khoản đang đăng nhập; phiên không có email thì hiện dấu gạch.
- **FR-302** Profile tạm có nút Logout.
- **FR-303** Chữ trên Profile tạm (gồm hộp thoại xác nhận đăng xuất) hiển thị theo ngôn ngữ VN/EN/JA đang chọn.
- **FR-304** Bấm Logout hiện hộp thoại xác nhận; xác nhận thì mới đăng xuất, Huỷ thì đóng hộp thoại và ở lại Profile.
- **FR-305** Profile dùng chung header (logo SAA, ô chọn ngôn ngữ, tìm kiếm, chuông) và thanh tab dưới với Home, tab Profile đang chọn, nhãn tab giữ tiếng Anh ở mọi ngôn ngữ, không có nút nổi; bấm tìm kiếm hoặc chuông thì hiện toast "Sắp ra mắt" và ở lại Profile; bấm tab Awards thì mở Awards (FR-109); bấm tab Kudos thì mở Kudos (FR-112).
- **FR-306** Nút Back hệ thống trên Profile về Home (D009); Back trên Home thoát app.

### Interaction (4xx)

- **FR-401** Vỏ có đúng một chỗ hiện toast, dùng chung cho "Sắp ra mắt" (mọi đích chưa có), xác nhận Copy Link ("Link copied — ready to share!") và lỗi thả tim; chữ toast chốt theo ngôn ngữ đang chọn lúc yêu cầu; toast hiện trên mọi tab và biến mất cùng vỏ khi đăng xuất; khi nhiều yêu cầu đến sát nhau thì theo BR-007 (D019). Chữ của từng toast thuộc feature kích hoạt nó (F003, F005, F006).

### Security (6xx)

- ~~**FR-601** Chỉ tài khoản có email `@sun-asterisk.com` VÀ claim `hd` = `sun-asterisk.com` được phép đăng nhập; app gợi ý domain này ngay ở bộ chọn tài khoản.~~ **Đã gỡ** (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"). Mã FR-601 không dùng lại.
- ~~**FR-602** Máy chủ chặn tài khoản có email ngoài domain hoặc thiếu/sai claim `hd` dù app có bỏ qua gợi ý; app hiển thị lỗi sai domain.~~ **Đã gỡ** cùng FR-601 (hook server đã xoá). Mã FR-602 không dùng lại.

## 5. Business Rules

- ~~Chỉ tài khoản có email đuôi `@sun-asterisk.com` VÀ claim `hd` = `sun-asterisk.com` được vào hệ thống (BR-001)~~ **Đã gỡ** (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"): mọi tài khoản Google đều vào được; mã BR-001 không dùng lại
- Người dùng tự huỷ bộ chọn tài khoản không phải lỗi: không báo gì, màn hình về trạng thái ban đầu (BR-002)
- Trong lúc đang đăng nhập, mọi lần bấm nút bị bỏ qua để không gửi hai yêu cầu cùng lúc (BR-003)
- Khi phiên đã bị từ chối thì chỉ hộp thoại phiên hết hạn hiện, hộp thoại xác nhận đăng xuất bị che (BR-004)
- Lỗi do không có mạng thì hiện thông báo lỗi mạng (DEC-001)
- ~~Tài khoản ngoài domain bị từ chối thì hiện thông báo sai domain (DEC-002)~~ **Đã gỡ** cùng BR-001; mã DEC-002 không dùng lại
- Mọi lỗi còn lại thì hiện thông báo lỗi chung (DEC-003)
- Mở app: có phiên đã lưu thì vào Home (kể cả khi không có mạng), không có thì vào Login (DEC-004)
- Đang dùng app mà máy chủ từ chối phiên thì hiện hộp thoại thông báo đè lên Home, Awards, Kudos hoặc Profile; bấm OK thì xoá phiên và về Login (DEC-005)
- Máy chủ nêu rõ phiên bị thu hồi hoặc từ chối cả hai loại token thì coi là bị từ chối (DEC-006)
- Mất mạng, lỗi máy chủ hoặc không kết luận được thì giữ phiên và im lặng, kiểm lại lần sau (DEC-007)
- Ở Home, bấm tab Profile thì mở Profile (DEC-008)
- Ở Profile, bấm SAA 2025 thì về Home; Awards thì mở Awards (DEC-012); Kudos thì mở Kudos (DEC-013); tìm kiếm, chuông thì hiện toast "Sắp ra mắt" và ở lại; tab Profile đang chọn thì không làm gì (DEC-009)
- Ở Home hoặc Profile, bấm tab Awards thì mở Awards và tab Awards sáng; bấm lại khi đang ở Awards thì không làm gì *(đã chốt ở D016)* (DEC-012)
- Ở Home, Awards hoặc Profile, bấm tab Kudos, hoặc dùng nút nổi "S", ABOUT KUDOS, "Chi tiết" của khối Kudos (Home, Awards) thì mở Kudos và tab Kudos sáng, không còn toast; qua thanh tab thì giữ cuộn, bộ lọc, trang carousel, qua các lối vào thì cuộn lên đầu và giữ bộ lọc; bấm lại tab Kudos khi đang ở Kudos thì không làm gì *(đã chốt ở D017)* (DEC-013)
- Máy chủ trả 401 khi Home, Awards (hoặc Kudos) tải dữ liệu thì hiện hộp thoại phiên hết hạn, khối dữ liệu không báo lỗi riêng (DEC-011)
- Màn Login đi qua các trạng thái: nghỉ, đang xử lý, rồi thành công, lỗi hoặc huỷ (SM-001)
- Thanh tab dưới của lớp vỏ đã đăng nhập chỉ có bốn trạng thái đổi màn: Home, Awards, Kudos và Profile; mỗi lần vào lớp vỏ đều bắt đầu ở Home, không lưu (SM-002)
- Chỗ hiện toast chung ở một trong hai trạng thái: nghỉ hoặc đang hiện một toast; yêu cầu mới khác nội dung thì thay toast đang hiện, cùng nội dung thì bị bỏ qua, hết giờ hoặc vỏ rời màn thì về nghỉ (SM-003)
- Back: ở Profile, Awards hoặc Kudos về Home, ở Home thoát app (DEC-010)
- Giải đang chọn và vị trí cuộn của Awards sống suốt phiên: qua lại các tab không mất, đặt lại khi phiên kết thúc hoặc mở lại app (BR-005)
- Trạng thái đang xem của Kudos (vị trí cuộn, bộ lọc, trang carousel) sống suốt phiên: qua lại các tab không mất, đặt lại khi phiên kết thúc hoặc mở lại app; lối vào từ Home/Awards chỉ cuộn lên đầu, giữ bộ lọc (BR-006)
- Mỗi yêu cầu toast đều được hiện, không bị bỏ rơi: toast mới có nội dung khác thì thay toast đang hiện (mới nhất thắng); cùng nội dung với toast đang hiện thì bỏ qua, không chồng lên (đã chốt ở D019) (BR-007)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Login (SCR001_Login) | SCR001_Login | Ảnh nền, logo Sun* Annual Awards, ô chọn ngôn ngữ (do F002_DisplayLanguage đặc tả), "ROOT FURTHER", mô tả giới thiệu, nút "LOGIN With Google", dòng lỗi chữ cam khi có lỗi, dòng bản quyền | Bấm "LOGIN With Google" (nhãn cố định) để đăng nhập |
| Profile tạm | SCR003_Profile | Header dùng chung với Home (logo SAA, ô chọn ngôn ngữ, tìm kiếm, chuông), email của tài khoản đang đăng nhập, nút Logout, thanh tab dưới với tab Profile đang chọn; màn tạm, chưa có thiết kế riêng | Bấm Logout rồi xác nhận ở hộp thoại để đăng xuất; bấm tab SAA 2025 để về Home; bấm tab Awards để mở Awards; bấm tab Kudos để mở Kudos; bấm tìm kiếm, chuông để thấy toast "Sắp ra mắt" |

Home (SCR002_Home) không thuộc F001; F001 chỉ điều hướng tới đó. Khung màn Home do F003_HomeEventOverview đặc tả. SCR004_Awards cũng không thuộc F001: F001 chỉ có tab Awards, Back và vòng đời giữ lựa chọn; khung màn, bộ chọn giải và nội dung do F004_AwardCatalog đặc tả. SCR005_Kudos cũng không thuộc F001: F001 chỉ có tab Kudos, Back, thao tác mở tab cho các lối vào và vòng đời giữ trạng thái đang xem; khung màn, bộ lọc và nội dung do F005_KudosBoard đặc tả, nút tim do F006_KudosHeart.

### User Journey

1. Sunner mở app lần đầu (hoặc sau khi đăng xuất) và thấy màn Login với nút "LOGIN With Google".
2. Sunner bấm nút — spinner hiện bên trái trong nút (nhãn và biểu tượng Google vẫn còn), bộ chọn tài khoản Google của máy mở ra.
3. Sunner chọn một tài khoản Google — hệ thống xác minh rồi đưa Sunner tới Home.
4. Lần mở app sau, nếu có phiên đã lưu (kể cả khi không có mạng), Sunner vào thẳng Home mà không thấy màn Login. Nút Back trên Home thoát app, không đưa Sunner về Login.
5. Sunner bấm tab Profile trên thanh tab dưới của Home — màn Profile hiện ra với email đang đăng nhập và nút Logout. Bấm tab SAA 2025 hoặc nút Back thì về Home; Back lần nữa ở Home thì thoát app.
6. Sunner bấm Logout trên Profile — hộp thoại xác nhận hiện ra; xác nhận thì phiên bị xoá và Sunner quay về màn Login, Huỷ thì ở lại Profile. Nút Back không đưa Sunner về Profile.
7. Mỗi lần Sunner quay lại app, phiên được kiểm lại ngầm. Nếu máy chủ từ chối phiên (hết hạn hoặc bị thu hồi) — khi kiểm lại phiên, hoặc khi Home tải dữ liệu mà nhận 401 — một hộp thoại thông báo hiện ra trên màn Sunner đang mở (Home, Awards, Kudos hoặc Profile) với một nút OK; Sunner bấm OK thì phiên bị xoá và Sunner được đưa về màn Login.
8. Sunner bấm tab Awards trên thanh tab dưới — màn Awards hiện ra, tab Awards sáng. Sunner chọn một giải rồi cuộn xuống, sang Home hoặc Profile, rồi quay lại Awards: giải và vị trí cuộn vẫn như cũ. Back trên Awards về Home. Sau khi đăng xuất và đăng nhập lại (hoặc mở lại app), Sunner vào Home và Awards bắt đầu lại ở giải đầu tiên.
9. Sunner bấm tab Kudos trên thanh tab dưới (hoặc nút nổi "S", ABOUT KUDOS, "Chi tiết" của khối Kudos ở Home hoặc Awards) — màn Kudos hiện ra, tab Kudos sáng. Sunner lọc theo một hashtag rồi cuộn xuống, sang Home hoặc Profile, rồi quay lại Kudos bằng thanh tab: bộ lọc, trang carousel và vị trí cuộn vẫn như cũ; vào bằng nút nổi hoặc "Chi tiết" thì Kudos ở đầu trang, bộ lọc vẫn giữ. Back trên Kudos về Home. Sau khi đăng xuất và đăng nhập lại (hoặc mở lại app), Sunner vào Home và Kudos bắt đầu lại không bộ lọc, ở đầu trang. Bấm tìm kiếm hoặc chuông ở bất kỳ tab nào thì toast "Sắp ra mắt" hiện ở chỗ chung của vỏ.

## 7. User Stories

### US001_SignInWithGoogle — Đăng nhập bằng tài khoản Google công ty

**Actor:** Sunner
**Goal:** Đăng nhập vào app bằng một tài khoản Google bất kỳ chỉ với một lần bấm và một lần chọn tài khoản.
**Business value:** Sunner vào app nhanh, không cần mật khẩu riêng; không giới hạn domain (thay thế yêu cầu cũ, 2026-12-01).

**Acceptance Criteria:**
- [ ] Bấm "LOGIN With Google" mở bộ chọn tài khoản Google, liệt kê mọi tài khoản Google trên máy (không gợi ý hay lọc domain).
- [ ] Chọn một tài khoản Google bất kỳ (kể cả Gmail cá nhân hay Workspace khác) thì chuyển sang Home; nút Back không quay về Login.

### US002_SeeSignInError — Thấy rõ lý do đăng nhập thất bại

**Actor:** Sunner
**Goal:** Biết ngay vì sao đăng nhập không thành công để tự xử lý (bật mạng, đổi tài khoản, thử lại).
**Business value:** Giảm thắc mắc và yêu cầu hỗ trợ khi đăng nhập lỗi.

**Acceptance Criteria:**
- [ ] Lỗi hiện thành một dòng chữ màu cam dưới nút, thuộc một trong hai loại: mạng, chung.
- [ ] Trong lúc đang đăng nhập, spinner hiện bên trái trong nút (nhãn và biểu tượng Google vẫn hiện) và nút không bấm được thêm.
- [ ] Huỷ bộ chọn tài khoản thì không hiện lỗi.

### US003_ResumeSession — Mở app vào thẳng Home khi phiên còn hợp lệ

**Actor:** Sunner
**Goal:** Mở lại app mà không phải đăng nhập lại khi phiên vẫn còn hiệu lực, và được báo rõ khi phiên không còn hiệu lực.
**Business value:** Tiết kiệm thao tác mỗi lần mở app, mà không để người dùng ở lại trong một phiên đã bị máy chủ thu hồi.

**Acceptance Criteria:**
- [ ] Có phiên đã lưu thì mở app là thấy Home, không thấy Login — kể cả khi không có mạng.
- [ ] Không có phiên thì mở app thấy Login.
- [ ] Máy chủ từ chối phiên khi đang dùng app (ở Home, Awards, Kudos hoặc Profile) thì hiện hộp thoại thông báo (một nút OK) trên màn đang mở; bấm OK thì phiên bị xoá và thấy Login.
- [ ] Quay lại app trong lúc không có mạng thì không hiện gì và vẫn giữ phiên.
- [ ] Home, Awards (hoặc Kudos) tải dữ liệu mà máy chủ trả 401 thì hiện đúng hộp thoại phiên hết hạn (không có popup lỗi dữ liệu); bấm OK thì phiên bị xoá và thấy Login.

### US004_SignOut — Đăng xuất khỏi app

**Actor:** Sunner
**Goal:** Thoát khỏi tài khoản đang đăng nhập, ví dụ để dùng tài khoản khác.
**Business value:** Người dùng kiểm soát được phiên của mình trên thiết bị.

**Acceptance Criteria:**
- [ ] Profile có nút Logout.
- [ ] Bấm Logout hiện hộp thoại xác nhận; xác nhận thì về Login (mở lại app vẫn thấy Login, Back không quay về Profile), Huỷ thì ở lại Profile.

### US005_OpenProfile — Mở màn Profile và xem tài khoản đang đăng nhập

**Actor:** Sunner
**Goal:** Từ Home mở màn Profile để xem mình đang đăng nhập bằng email nào, rồi quay lại Home.
**Business value:** Cho Sunner một chỗ rõ ràng để kiểm tra tài khoản và đăng xuất, thay cho Home vốn đã dành chỗ cho nội dung sự kiện.

**Acceptance Criteria:**
- [ ] Bấm tab Profile trên Home mở Profile với email đang đăng nhập (dấu gạch nếu phiên không có email).
- [ ] Bấm tab SAA 2025 trên Profile, hoặc bấm Back, thì về Home; Back trên Home thoát app.
- [ ] Bấm tìm kiếm hoặc chuông trên Profile hiện toast "Sắp ra mắt" và ở lại Profile; bấm tab Kudos mở Kudos (US007).

### US006_OpenAwardsTab — Mở tab Awards và giữ chỗ đang xem

**Actor:** Sunner
**Goal:** Mở Awards từ thanh tab dưới, đi sang tab khác rồi quay lại mà vẫn thấy giải và vị trí cuộn đang xem.
**Business value:** Sunner không phải chọn lại giải sau mỗi lần xem Home hoặc Profile; vào phiên mới thì bắt đầu sạch ở Home và giải đầu tiên.

**Acceptance Criteria:**
- [ ] Bấm tab Awards (ở Home hoặc Profile) mở Awards, tab Awards sáng, không còn "Sắp ra mắt".
- [ ] Chuyển Awards → Home hoặc Profile → Awards giữ giải đang chọn và vị trí cuộn.
- [ ] Back trên Awards về Home; Back trên Home thoát app.
- [ ] Sau khi đăng xuất (hoặc bấm OK ở hộp thoại phiên hết hạn) rồi đăng nhập lại, hoặc mở lại app: vào Home; mở Awards thì thấy giải đầu tiên, đầu trang.
- [ ] Quay lại app và hộp thoại phiên hết hạn hoạt động như ở Home khi Awards đang mở.

### US007_OpenKudosTab — Mở tab Kudos và giữ chỗ đang xem

**Actor:** Sunner
**Goal:** Mở Kudos từ thanh tab dưới hoặc từ các lối vào ở Home và Awards, đi sang tab khác rồi quay lại mà vẫn thấy bộ lọc, trang carousel và vị trí cuộn đang xem.
**Business value:** Sunner không phải chọn lại bộ lọc sau mỗi lần xem Home hoặc Profile; vào phiên mới thì bắt đầu sạch ở Home và Kudos không bộ lọc.

**Acceptance Criteria:**
- [ ] Bấm tab Kudos (ở Home, Awards hoặc Profile) mở Kudos, tab Kudos sáng, không còn "Sắp ra mắt"; bấm lại tab Kudos khi đang ở Kudos không làm gì.
- [ ] Chuyển Kudos → Home, Awards hoặc Profile → Kudos (bằng thanh tab) giữ bộ lọc, trang carousel và vị trí cuộn.
- [ ] Nút nổi "S", ABOUT KUDOS, "Chi tiết" của khối Kudos (Home) và "Chi tiết" của khối Kudos (Awards) mở Kudos ở đầu trang, bộ lọc giữ nguyên.
- [ ] Back trên Kudos về Home; Back trên Home thoát app.
- [ ] Sau khi đăng xuất (hoặc bấm OK ở hộp thoại phiên hết hạn) rồi đăng nhập lại, hoặc mở lại app: vào Home; mở Kudos thì không bộ lọc, trang đầu, đầu trang.
- [ ] Quay lại app và hộp thoại phiên hết hạn hoạt động như ở Home khi Kudos đang mở.

### US008_SeeShellToast — Thấy toast phản hồi ở một chỗ chung

**Actor:** Sunner
**Goal:** Nhận một thông báo ngắn rõ ràng sau thao tác vừa làm ("Sắp ra mắt", xác nhận Copy Link, lỗi thả tim), kể cả khi một toast khác đang hiện.
**Business value:** Sunner luôn biết thao tác vừa rồi có hiệu lực hay chưa, kể cả khi bấm liên tiếp nhiều nút.

**Acceptance Criteria:**
- [ ] Bấm một đích chưa có (tìm kiếm, chuông, các nút dẫn tới màn chưa làm) hiện toast "Sắp ra mắt".
- [ ] Toast khác nội dung đến khi một toast đang hiện thì thay toast đó ngay; toast cùng nội dung thì không chồng lên (D019).
- [ ] Toast tự mất sau thời gian ngắn, hoặc mất cùng vỏ khi đăng xuất.

## 8. Scenarios

### US001_SignInWithGoogle — Happy Path

**Given** Sunner đang ở màn Login và đã có client ID cấu hình, **When** Sunner bấm "LOGIN With Google" rồi chọn một tài khoản Google bất kỳ (kể cả Gmail cá nhân), **Then** Sunner được đưa tới Home.

### US001_SignInWithGoogle — Error: tài khoản ngoài domain

**Đã gỡ** (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"): không còn tài khoản nào bị từ chối vì domain, nên không còn thông báo sai domain. Kịch bản thay thế: chọn tài khoản ngoài `@sun-asterisk.com` thì đăng nhập thành công như Happy Path.

### US002_SeeSignInError — Happy Path

**Given** thiết bị không có mạng, **When** Sunner bấm "LOGIN With Google", **Then** dưới nút hiện dòng chữ cam "Không có kết nối mạng. Vui lòng kiểm tra mạng và thử lại." và nút dùng lại được.

### US002_SeeSignInError — Error: người dùng huỷ bộ chọn tài khoản

**Given** bộ chọn tài khoản Google đang mở, **When** Sunner đóng bộ chọn mà không chọn tài khoản, **Then** màn Login quay về trạng thái ban đầu và không hiện lỗi nào.

### US003_ResumeSession — Happy Path

**Given** Sunner đã đăng nhập trước đó và phiên còn hợp lệ, **When** Sunner mở app, **Then** Home hiện ra ngay, không qua màn Login.

### US003_ResumeSession — Error: mở app khi không có mạng

**Given** Sunner có phiên đã lưu nhưng thiết bị không có mạng, **When** Sunner mở app, **Then** Home hiện ra bằng phiên đã lưu (theo D003).

### US003_ResumeSession — Error: phiên bị máy chủ từ chối khi đang dùng

**Given** Sunner đang ở Home (hoặc Awards, Kudos, Profile), **When** máy chủ từ chối phiên (hết hạn hoặc bị thu hồi), **Then** hộp thoại thông báo hiện ra trên màn đang mở với một nút OK, chưa chuyển màn; **When** Sunner bấm OK, **Then** phiên bị xoá và màn Login hiện ra (theo FR-104).

### US003_ResumeSession — Error: Home tải dữ liệu bị máy chủ từ chối phiên (401)

**Given** Sunner vừa vào Home và Home đang tải sự kiện hoặc giải thưởng, **When** máy chủ trả 401, **Then** hộp thoại phiên hết hạn hiện ra với một nút OK, khối dữ liệu không hiện popup lỗi riêng; **When** Sunner bấm OK, **Then** phiên bị xoá và màn Login hiện ra (theo FR-108).

### US003_ResumeSession — Error: quay lại app khi không có mạng

**Given** Sunner đang ở Profile, rời app rồi quay lại trong lúc thiết bị không có mạng, **When** app trở lại foreground, **Then** không hiện hộp thoại hay lỗi nào và Sunner vẫn ở Profile với phiên nguyên vẹn (theo FR-107).

### US003_ResumeSession — Error: không có phiên

**Given** Sunner chưa đăng nhập hoặc đã đăng xuất, **When** Sunner mở app, **Then** màn Login hiện ra.

### US004_SignOut — Happy Path

**Given** Sunner đang ở Profile, **When** Sunner bấm Logout rồi xác nhận ở hộp thoại, **Then** phiên bị xoá và màn Login hiện ra.

### US004_SignOut — Error: Huỷ ở hộp thoại xác nhận

**Given** hộp thoại xác nhận đăng xuất đang hiện, **When** Sunner bấm Huỷ, **Then** hộp thoại đóng, phiên giữ nguyên và Sunner ở lại Profile.

### US004_SignOut — Error: đăng xuất khi mất mạng

**Given** Sunner đang ở Profile và thiết bị không có mạng, **When** Sunner bấm Logout rồi xác nhận, **Then** phiên trên thiết bị vẫn bị xoá và màn Login hiện ra (theo D007).

### US004_SignOut — Error: phiên bị từ chối khi hộp thoại xác nhận đang mở

**Given** hộp thoại xác nhận đăng xuất đang hiện, **When** máy chủ từ chối phiên, **Then** chỉ hộp thoại phiên hết hạn hiện ra (theo BR-004); bấm OK thì phiên bị xoá và màn Login hiện ra.

### US005_OpenProfile — Happy Path

**Given** Sunner đang ở Home, **When** Sunner bấm tab Profile, **Then** Profile hiện ra với email đang đăng nhập và nút Logout; **When** Sunner bấm tab SAA 2025 (hoặc nút Back), **Then** Home hiện ra; **When** Sunner bấm Back ở Home, **Then** app thoát.

### US005_OpenProfile — Error: bấm đích chưa có

**Given** Sunner đang ở Profile, **When** Sunner bấm tìm kiếm (hoặc chuông), **Then** toast "Sắp ra mắt" hiện ra và Sunner ở lại Profile; bấm lặp không xếp chồng toast (BR-007).

### US006_OpenAwardsTab — Happy Path

**Given** Sunner đang ở Home hoặc Profile, **When** Sunner bấm tab Awards, **Then** Awards hiện ra với tab Awards sáng và không có toast; **When** Sunner chọn một giải, cuộn xuống rồi sang Home hoặc Profile và quay lại Awards, **Then** giải và vị trí cuộn vẫn như cũ.

### US006_OpenAwardsTab — Error: Back trên Awards

**Given** Sunner đang ở Awards, **When** Sunner bấm Back hệ thống, **Then** Home hiện ra; **When** Sunner bấm Back ở Home, **Then** app thoát.

### US006_OpenAwardsTab — Error: phiên kết thúc rồi vào lại

**Given** Sunner đã chọn một giải khác giải đầu tiên, **When** Sunner đăng xuất (hoặc bấm OK ở hộp thoại phiên hết hạn) rồi đăng nhập lại và mở tab Awards, **Then** Awards ở giải đầu tiên, đầu trang; mở lại app cũng vào Home chứ không vào Awards (theo FR-111).

### US006_OpenAwardsTab — Error: phiên bị từ chối khi đang ở Awards

**Given** Sunner đang ở Awards, **When** máy chủ từ chối phiên, **Then** hộp thoại phiên hết hạn hiện đè lên Awards với một nút OK; **When** Sunner bấm OK, **Then** phiên bị xoá và màn Login hiện ra (theo FR-104).

### US007_OpenKudosTab — Happy Path

**Given** Sunner đang ở Home, Awards hoặc Profile, **When** Sunner bấm tab Kudos, **Then** Kudos hiện ra với tab Kudos sáng và không có toast; **When** Sunner chọn một bộ lọc, cuộn xuống rồi sang Home hoặc Profile và quay lại Kudos bằng thanh tab, **Then** bộ lọc, trang carousel và vị trí cuộn vẫn như cũ.

### US007_OpenKudosTab — Error: Back trên Kudos

**Given** Sunner đang ở Kudos, **When** Sunner bấm Back hệ thống, **Then** Home hiện ra; **When** Sunner bấm Back ở Home, **Then** app thoát (theo FR-113).

### US007_OpenKudosTab — Error: vào từ nút nổi hoặc "Chi tiết"

**Given** Sunner đã chọn một bộ lọc rồi cuộn xuống ở Kudos, rồi sang Home, **When** Sunner bấm nút nổi "S" (hoặc "Chi tiết" của khối Kudos), **Then** Kudos hiện ra ở đầu trang với bộ lọc vẫn như cũ (theo FR-115).

### US007_OpenKudosTab — Error: phiên kết thúc rồi vào lại

**Given** Sunner đã chọn một bộ lọc ở Kudos, **When** Sunner đăng xuất (hoặc bấm OK ở hộp thoại phiên hết hạn) rồi đăng nhập lại và mở tab Kudos, **Then** Kudos không có bộ lọc, ở trang đầu, đầu trang; mở lại app cũng vào Home chứ không vào Kudos (theo FR-114).

### US007_OpenKudosTab — Error: phiên bị từ chối khi đang ở Kudos

**Given** Sunner đang ở Kudos, **When** máy chủ từ chối phiên, **Then** hộp thoại phiên hết hạn hiện đè lên Kudos với một nút OK; **When** Sunner bấm OK, **Then** phiên bị xoá và màn Login hiện ra (theo FR-104).

### US008_SeeShellToast — Happy Path

**Given** Sunner đang ở bất kỳ tab nào, **When** Sunner bấm tìm kiếm, **Then** toast "Sắp ra mắt" hiện ra ở chỗ chung của vỏ và tự mất sau thời gian ngắn.

### US008_SeeShellToast — Error: toast khác nội dung đến khi toast đang hiện

**Given** toast "Sắp ra mắt" đang hiện, **When** một thao tác khác sinh toast có nội dung khác (ví dụ xác nhận Copy Link), **Then** toast mới thay toast cũ ngay và không bị bỏ rơi (theo BR-007, D019); **When** Sunner bấm lặp một nút cho cùng một nội dung, **Then** không có toast thứ hai chồng lên.

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Bấm nút hai lần liên tiếp | Lần bấm thứ hai bị bỏ qua; chỉ một lần đăng nhập chạy | "None — silent handling" |
| Mất mạng khi đăng nhập | Hiện lỗi mạng; nút dùng lại được | "Không có kết nối mạng. Vui lòng kiểm tra mạng và thử lại." |
| Chọn tài khoản ngoài `@sun-asterisk.com` (Gmail cá nhân hoặc Workspace khác) | Đăng nhập bình thường, vào Home; không có kiểm tra domain (thay thế quy tắc cũ, 2026-12-01) | "None — silent handling" |
| Lỗi đăng nhập không rõ nguyên nhân | Hiện lỗi chung; nút dùng lại được | "Đăng nhập không thành công. Vui lòng thử lại." |
| Huỷ bộ chọn tài khoản | Về trạng thái ban đầu | "None — silent handling" |
| Mở app khi có phiên đã lưu nhưng không làm mới được vì mất mạng | Vào Home bằng phiên đã lưu (đã chốt, D003) | "None — silent handling" |
| Máy chủ từ chối phiên khi đang dùng app ở Home (hết hạn hoặc bị thu hồi) | Hiện hộp thoại thông báo đè lên Home, bấm OK mới xoá phiên và về Login (FR-104) | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." |
| Máy chủ từ chối phiên khi đang dùng app ở Profile | Hiện hộp thoại thông báo đè lên Profile, bấm OK mới xoá phiên và về Login; lần đăng nhập sau mở ở Home | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." |
| Máy chủ từ chối phiên khi đang dùng app ở Kudos | Hiện hộp thoại thông báo đè lên Kudos, bấm OK mới xoá phiên và về Login; trạng thái Kudos đặt lại (BR-006); lần đăng nhập sau mở ở Home | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." |
| Máy chủ từ chối phiên khi đang dùng app ở Awards | Hiện hộp thoại thông báo đè lên Awards, bấm OK mới xoá phiên và về Login; giải đang chọn đặt lại (BR-005); lần đăng nhập sau mở ở Home | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." |
| Phiên bị từ chối khi hộp thoại xác nhận đăng xuất đang mở | Chỉ hộp thoại phiên hết hạn hiện (BR-004); bấm OK thì về Login | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." |
| Quay lại app khi không có mạng | Không kết luận được: giữ phiên, không hiện gì, kiểm lại lần sau (DEC-007) | "None — silent handling" |
| Chuyển qua lại Home, Awards, Kudos và Profile khi app ở foreground | Không kiểm phiên lại; chỉ lần quay lại app mới kiểm (đã chốt) | "None — silent handling" |
| Bấm Back sau khi đăng nhập hoặc đăng xuất | Không quay về màn trước (FR-105) | "None — silent handling" |
| Bấm Back khi đang ở Profile | Về Home (D009 đã chốt); Back tiếp ở Home thì thoát app | "None — silent handling" |
| Bấm Back khi đang ở Awards | Về Home (FR-110, D014); Back tiếp ở Home thì thoát app | "None — silent handling" |
| Home tải dữ liệu mà máy chủ trả 401 | Không popup lỗi dữ liệu; hiện hộp thoại phiên hết hạn, bấm OK mới xoá phiên và về Login (FR-108) | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." |
| Kết quả 401 của Home về tới khi Sunner đã chuyển sang Profile, Awards hoặc Kudos | Hộp thoại phiên hết hạn hiện đè lên tab đang mở | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." |
| Tắt app khi đang ở Profile, Awards (hoặc Kudos) rồi mở lại | Vào Home, không phải tab trước đó (DEC-004); Awards bắt đầu ở giải đầu tiên (BR-005), Kudos không bộ lọc, ở đầu trang (BR-006) | "None — silent handling" |
| Bấm tìm kiếm hoặc chuông (ở bất kỳ tab nào) | Hiện toast, ở lại tab đang mở; bấm lặp khi toast đang hiện thì bỏ qua, không xếp chồng (DEC-009, BR-007) | "Sắp ra mắt" |
| Bấm tab Awards ở Home hoặc Profile | Mở Awards, tab Awards sáng, không có toast (DEC-012) | "None — silent handling" |
| Bấm lại tab Awards khi đang ở Awards | Không làm gì (đã chốt, D016) | "None — silent handling" |
| Chuyển Awards → Home hoặc Profile → Awards nhiều lần | Giữ giải đang chọn và vị trí cuộn; không kiểm phiên lại (BR-005) | "None — silent handling" |
| Đăng xuất rồi đăng nhập lại, rồi mở tab Awards | Vào Home; Awards hiện giải đầu tiên, đầu trang (BR-005) | "None — silent handling" |
| Quay lại app khi đang ở Awards | Kiểm phiên đúng một lần như ở Home; vẫn ở Awards nếu phiên còn hợp lệ | "None — silent handling" |
| Bấm tab Kudos ở Home, Awards hoặc Profile | Mở Kudos, tab Kudos sáng, không có toast; giữ cuộn, bộ lọc, trang carousel của lần xem trước (DEC-013, BR-006) | "None — silent handling" |
| Bấm lại tab Kudos khi đang ở Kudos | Không làm gì (đã chốt, D017) | "None — silent handling" |
| Bấm Back khi đang ở Kudos | Về Home (FR-113, DEC-010); Back tiếp ở Home thì thoát app; dropdown lọc đang mở thì Back đóng dropdown trước, chưa rời Kudos | "None — silent handling" |
| Nút nổi "S", ABOUT KUDOS hoặc "Chi tiết" của khối Kudos (Home, Awards) | Mở Kudos, cuộn lên đầu, giữ bộ lọc (FR-115, BR-006) | "None — silent handling" |
| Chuyển Kudos → Home, Awards hoặc Profile → Kudos nhiều lần | Giữ bộ lọc, trang carousel, vị trí cuộn; F001 không tải lại (F005 quyết định việc tải) (BR-006) | "None — silent handling" |
| Đăng xuất rồi đăng nhập lại, rồi mở tab Kudos | Vào Home; Kudos không bộ lọc, trang đầu, đầu trang (BR-006) | "None — silent handling" |
| Quay lại app khi đang ở Kudos | Kiểm phiên đúng một lần như ở Home; vẫn ở Kudos nếu phiên còn hợp lệ | "None — silent handling" |
| Hai toast khác nội dung đến sát nhau (ví dụ lỗi thả tim rồi Copy Link) | Toast mới thay toast đang hiện ngay; toast cũ không xếp hàng chờ (BR-007, D019) | Chữ của toast mới |
| Cùng một toast đến khi nó đang hiện (bấm lặp "Sắp ra mắt") | Bỏ qua, không chồng lên, không đặt lại thời gian hiện (BR-007) | "Sắp ra mắt" |
| Đổi ngôn ngữ khi toast đang hiện | Toast đang hiện giữ chữ cũ (chữ chốt lúc yêu cầu); toast sau dùng ngôn ngữ mới (FR-401) | "None — silent handling" |
| Đăng xuất hoặc vỏ rời màn khi toast đang hiện | Toast biến mất cùng vỏ (FR-401) | "None — silent handling" |
| Bấm tab Profile khi đang ở Profile | Không làm gì (DEC-009) | "None — silent handling" |
| Dữ liệu phiên lưu trên máy không đọc được hẳn (khoá mất, dữ liệu hỏng) | Coi như chưa có phiên: vào Login, không hiện hộp thoại phiên hết hạn | "None — silent handling" |
| Kho khoá của máy tạm thời không đọc được phiên khi mở app | Màn chờ giữ tối đa ~7,75 giây rồi vào Login; phiên không bị xoá nên lần mở sau còn phiên | "None — silent handling" |
| Bấm Huỷ ở hộp thoại xác nhận đăng xuất | Đóng hộp thoại, ở lại Profile, phiên giữ nguyên | "None — silent handling" |
| Bấm Logout liên tiếp khi đang đăng xuất | Chỉ chạy một lần; nút khoá trong lúc chạy | "None — silent handling" |
| Phiên không có email | Profile hiện dấu gạch ở chỗ email | "—" |
| Đổi ngôn ngữ khi dòng lỗi đang hiện | Dòng lỗi hiện lại bằng ngôn ngữ mới | "Nội dung lỗi cùng loại, theo ngôn ngữ vừa chọn" |
| Đăng xuất khi mất mạng | Vẫn xoá phiên trên thiết bị, về Login (mặc định D007) | "None — silent handling" |

## 10. Edge Behaviours to Verify

- **FR-101** → Có phiên hợp lệ: mở app thấy Home ngay; không có phiên: thấy Login.
- **FR-102** → Chọn một tài khoản Google xong thì Home hiện ra.
- **FR-103** → Xác nhận Logout trên Profile thì thấy Login, và mở lại app vẫn thấy Login.
- **FR-104** → Máy chủ từ chối phiên khi đang dùng thì hiện hộp thoại thông báo trên màn đang mở (Home, Awards, Kudos hoặc Profile) bằng ngôn ngữ đang chọn, bấm OK mới xoá phiên và thấy Login; chỉ mất mạng thì không bị đẩy ra.
- **FR-105** → Sau đăng nhập hoặc đăng xuất, Back không quay về màn trước; Back trên Home thoát app.
- **FR-106** → Tab Profile trên Home mở Profile; tab SAA 2025 trên Profile, Awards hoặc Kudos về Home; tắt app rồi mở lại luôn vào Home.
- **FR-107** → Rời app rồi quay lại: Home, Awards, Kudos hay Profile đều được kiểm phiên; không có mạng thì không hiện gì; chỉ đổi tab thì không kiểm.
- **FR-108** → Home, Awards (hoặc Kudos) tải dữ liệu mà máy chủ trả 401 thì thấy hộp thoại phiên hết hạn, không thấy popup lỗi dữ liệu; bấm OK mới thấy Login.
- **FR-109** → Bấm tab Awards ở Home hoặc Profile thì Awards hiện ra, tab Awards sáng, không có toast; tìm kiếm, chuông vẫn hiện toast "Sắp ra mắt".
- **FR-110** → Back trên Awards về Home; Back trên Home thoát app.
- **FR-111** → Chọn giải khác và cuộn xuống trong Awards, sang tab khác rồi quay lại: giải và vị trí cuộn không đổi; đăng xuất rồi đăng nhập lại (hoặc mở lại app) thì Awards ở giải đầu tiên, đầu trang.
- **FR-112** → Bấm tab Kudos ở Home, Awards hoặc Profile thì Kudos hiện ra, tab Kudos sáng, không có toast; bấm lại tab Kudos khi đang ở Kudos thì không có gì thay đổi; tìm kiếm, chuông vẫn hiện toast "Sắp ra mắt".
- **FR-113** → Back trên Kudos về Home; dropdown lọc đang mở thì Back đóng dropdown trước; Back trên Home thoát app.
- **FR-114** → Chọn bộ lọc và cuộn xuống trong Kudos, sang tab khác rồi quay lại bằng thanh tab: bộ lọc, trang carousel và vị trí cuộn không đổi; đăng xuất rồi đăng nhập lại (hoặc mở lại app) thì Kudos không bộ lọc, trang đầu, đầu trang.
- **FR-115** → Nút nổi "S", ABOUT KUDOS và "Chi tiết" của khối Kudos (Home) và "Chi tiết" của khối Kudos (Awards) mở Kudos ở đầu trang, bộ lọc giữ nguyên; Kudos không có nút nổi.
- **FR-201** → Đổi ngôn ngữ thì mô tả và bản quyền đổi theo, "ROOT FURTHER" và nhãn nút giữ nguyên.
- **FR-203** → Bấm nút liên tiếp khi đang xử lý chỉ chạy một lần đăng nhập; spinner hiện bên trái trong nút, nhãn và biểu tượng Google vẫn hiện.
- **FR-204** → Hai loại lỗi (mạng, chung) hiện đúng dòng chữ cam dưới nút; huỷ bộ chọn không hiện gì.
- **FR-301** → Email trên Profile khớp với tài khoản vừa chọn; phiên không có email thì hiện dấu gạch.
- **FR-302** → Profile có nút Logout.
- **FR-303** → Đổi ngôn ngữ thì chữ trên Profile đổi theo.
- **FR-304** → Bấm Logout hiện hộp thoại bằng ngôn ngữ đang chọn; Huỷ giữ nguyên phiên và ở lại Profile.
- **FR-305** → Header và thanh tab dưới trên Profile giống Home, tab Profile sáng, nhãn tab tiếng Anh ở cả ba ngôn ngữ, không có nút nổi; tìm kiếm, chuông hiện toast "Sắp ra mắt" và ở lại; tab Awards mở Awards; tab Kudos mở Kudos.
- **FR-306** → Back trên Profile về Home; Back trên Home thoát app.
- **FR-401** → Bấm tìm kiếm rồi ngay sau đó thao tác sinh toast khác nội dung: toast mới thay toast cũ; bấm lặp cùng một nút khi toast đang hiện thì không có toast thứ hai; đổi tab thì toast vẫn hiện; đăng xuất thì toast mất.
- *(Domain)* → Các hành vi liên quan giới hạn domain đã gỡ; kiểm lại bằng cách chọn Gmail cá nhân và thấy vào được Home.

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Đăng nhập thật phụ thuộc client ID Web và Android (kèm dấu vân tay chứng chỉ debug) do người dùng tạo trên Google Cloud; cấu hình sai thì mọi lần đăng nhập thất bại. | Dev không thử được luồng đăng nhập thật cho tới khi cấu hình đúng. | [INFERRED] |
| RISK-02 | risk | Không còn giới hạn domain (clarifications.md của plan 261130-2228-login-screen, "2026-12-01, requirement change by user"): mọi tài khoản Google đăng nhập được đều vào Home, Awards, Kudos và Profile. Từ plan kudos-screen, thả tim là lần ghi đầu tiên của app: route guard của vỏ không đổi (D020), quyền theo từng người dùng do RLS của F006_KudosHeart bảo đảm (mục còn mở về phân quyền theo từng người dùng, `docs/system/permissions.md`). | Chấp nhận được ở vỏ vì Kudos chỉ cần phiên hợp lệ; nếu RLS của F006 sai thì tài khoản Google bất kỳ có thể ghi dữ liệu — rủi ro nằm ở F006, F001 chỉ tham chiếu. | Đã chấp nhận (phần vỏ) |
| RISK-03 | risk | Profile không có thiết kế MoMorph; bố cục và giá trị hiển thị do bên triển khai chọn theo cùng bộ token của Home, không đặt giá trị riêng. | Không có bản thiết kế để đối chiếu ảnh chụp (visual-contract) cho phần thân Profile; chỉ kiểm được header và thanh tab dùng chung. | [EXPECTED] |
| RISK-04 | risk | Thêm tab thứ ba rồi thứ tư vào `SignedInShellRoute` (hiện 137 dòng) và `SignedInShellTabBody` (13 tham số, thêm Kudos và toast sẽ thành 16) có thể đẩy file vượt giới hạn 200 dòng hoặc danh sách tham số quá dài nếu không gom trạng thái cuộn của ba tab vào một đối tượng. | Vi phạm quy ước kích thước file; xử lý lúc implement bằng cách gom và tách. | [INFERRED] |
| RISK-05 | risk | Toast mới thay toast đang hiện (đã chốt ở D019): lỗi thả tim có thể bị toast Copy Link hoặc "Sắp ra mắt" thay đi trước khi Sunner kịp đọc. | Sunner bỏ lỡ một lỗi ngắn; lỗi vẫn thấy qua trạng thái nút tim không đổi. | [EXPECTED] |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F002_DisplayLanguage | feature | Cấp chuỗi theo ngôn ngữ (mô tả, bản quyền, thông báo lỗi, chữ Profile tạm, hộp thoại xác nhận đăng xuất) và ô chọn ngôn ngữ ở header Login và Profile | FR-201, FR-303, FR-305 |
| F003_HomeEventOverview | feature | Sở hữu khung màn Home (đích sau khi đăng nhập và khi mở app có phiên), header và thanh tab dưới dùng chung với Profile; bộ tải dữ liệu Home của F003 và F004 báo 401 cho lớp vỏ của F001; nút ABOUT AWARD của Home chuyển sang tab Awards; nút nổi "S", ABOUT KUDOS và "Chi tiết" của khối Kudos trên Home gọi thao tác mở Kudos của vỏ | FR-102, FR-106, FR-108, FR-111, FR-115, FR-305 |
| F004_AwardCatalog | feature | Sở hữu màn Awards, nghĩa của giải đang chọn, việc tải dữ liệu Awards (tải riêng, ở lần mở đầu tiên của tab) và báo 401 cho lớp vỏ của F001; điểm vào "Chi tiết" của thẻ giải mở tab Awards; "Chi tiết" của khối Kudos trên Awards gọi thao tác mở Kudos của vỏ | FR-108, FR-109, FR-111, FR-115 |
| F005_KudosBoard | feature | Sở hữu màn Kudos (SCR005_Kudos), bộ lọc, nội dung và việc tải dữ liệu Kudos (riêng, ở lần mở đầu tiên của tab trong phiên), báo 401 cho lớp vỏ của F001; sở hữu Copy Link phát toast qua chỗ hiện toast chung | FR-108, FR-112, FR-114, FR-401 |
| F006_KudosHeart | feature | Sở hữu nút tim, luật tim và RLS theo từng người dùng (mục còn mở về phân quyền theo từng người dùng trong `docs/system/permissions.md`; chỉ tham chiếu, F001 không đổi route guard); lỗi thả tim (kể cả 401) phát toast qua chỗ hiện toast chung, không hộp thoại phiên hết hạn | FR-401, D020, D021 |
| Google Cloud OAuth clients (Web + Android) | external-service | Cần client ID để mở bộ chọn tài khoản và để Supabase xác minh token Google | FR-001, RISK-01 |
| Supabase local (chạy trên Docker/OrbStack) | infrastructure | Xác thực ID token Google, cấp phiên và trả lời khi app kiểm phiên | FR-002, FR-107 |
| Bộ chọn tài khoản Google của Android | external-service | Nguồn lấy tài khoản Google để đăng nhập | FR-202 |

## 13. Configuration

```text
# Không còn cấu hình domain: ALLOWED_EMAIL_DOMAIN đã gỡ 2026-12-01 (clarifications.md của plan 261130-2228-login-screen, "requirement change by user")
```
