---
status: draft
authored_by: takumi
created: 2026-12-01
lang: vi
---

**Priority**: P0
**Type**: mixed

**See also:** [`technical-spec.md`](./technical-spec.md) — chi tiết kỹ thuật (action, luồng gọi, tích hợp, kiểm thử) cho Dev/QA/SA.

## 1. Overview

**Problem:** Người dùng cần vào app SAA bằng tài khoản Google sẵn có mà không phải nhớ thêm mật khẩu. Yêu cầu giới hạn chỉ tài khoản Sun* đã bị gỡ (clarifications.md, "2026-12-01, requirement change by user"): đăng nhập tài khoản Workspace công ty vào máy buộc phải cài công cụ quản lý thiết bị của Google, điều không chấp nhận được.
**Solution:** Màn Login có một nút "LOGIN With Google". Người dùng chọn một tài khoản Google bất kỳ, máy chủ xác minh ID token rồi mở Home. Phiên đăng nhập được giữ lại nên lần mở sau vào thẳng Home; Home tạm có nút Logout.
**Scope:** Đăng nhập bằng Google (mọi tài khoản Google, không giới hạn domain), khôi phục phiên khi mở app, đăng xuất, khung màn Login (logo, "ROOT FURTHER", mô tả, bản quyền) và Home tạm (email + nút Logout).
**Non-Scope:** Giới hạn domain `@sun-asterisk.com` (đã gỡ 2026-12-01); đăng nhập bằng email/mật khẩu, quên mật khẩu, đăng ký (provider email tắt, chỉ đăng nhập Google); chọn và lưu ngôn ngữ (thuộc F002_DisplayLanguage); Home chính thức (chưa có thiết kế); phân quyền theo vai trò.

**Actors**

| Actor | Description | Primary goal |
|-------|--------------|---------------|
| Sunner | Người dùng app SAA trên Android; mọi tài khoản Google đều đăng nhập được (không kiểm tra thuộc Sun* hay không) | Đăng nhập bằng tài khoản Google, vào Home và đăng xuất khi cần |

## 2. Functional Capabilities

| ID | Capability | What the user can do | User Stories | Requirements | Business Rules | Screens |
|----|------------|------------------------|-----------------|---------------|-------------------|---------|
| CAP-01 | Đăng nhập bằng Google @sun-asterisk.com *(tên cũ; không còn giới hạn domain)* | Đăng nhập bằng tài khoản Google bất kỳ, thấy trạng thái đang xử lý và lỗi rõ ràng khi thất bại | US001, US002 | FR-001, FR-002, FR-102, FR-201, FR-202, FR-203, FR-204 | BR-002, BR-003, DEC-001, DEC-003, SM-001 | SCR001_Login |
| CAP-02 | Khôi phục phiên khi mở app | Mở lại app khi có phiên đã lưu thì vào thẳng Home (kể cả khi không có mạng), không đăng nhập lại; phiên bị máy chủ từ chối lúc đang dùng thì hiện thông báo, bấm OK rồi về Login | US003 | FR-101, FR-104, FR-105 | DEC-004, DEC-005 | — |
| CAP-03 | Home tạm và đăng xuất | Thấy mình đang đăng nhập bằng email nào và đăng xuất khỏi app sau khi xác nhận ở hộp thoại | US004 | FR-103, FR-301, FR-302, FR-303, FR-304 | — | SCR002_Home |

## 3. Open Decisions

| D### | Decision | Default proposal | Rationale | Blocks work |
|------|----------|-------------------|-----------|--------------|
| D001 | Nội dung thông báo lỗi (mạng / chung), chữ trên Home tạm và hộp thoại xác nhận đăng xuất và hộp thoại thông báo phiên hết hạn bằng VN/EN/JA do agent soạn — cần product xác nhận; bản JA chờ người bản ngữ duyệt. | Dùng bản agent soạn (xem SCR001_Login § 6 và SCR002_Home § 3). Còn mở. | Thiết kế ghi rõ "nội dung chính xác sẽ xác nhận sau". | no |
| D002 | Sau khi đăng nhập thành công hoặc đăng xuất, nút Back có quay về màn trước không? | **Đã chốt** (clarifications.md, Session 2026-12-01): Không — Login và Home thay thế nhau trong lịch sử màn hình; Back sau khi đăng nhập hoặc đăng xuất không quay về màn trước (FR-105). | Tránh quay lại màn đã không còn đúng với trạng thái phiên. | no |
| D003 | Mở app khi có phiên đã lưu nhưng không làm mới được vì mất mạng thì đi đâu? | **Đã chốt** (clarifications.md, Session 2026-12-01): Vào Home bằng phiên đã lưu; chỉ về Login khi máy chủ từ chối phiên (FR-104). | Home tạm không cần mạng; không nên đuổi người dùng ra chỉ vì mất sóng. | no |
| D004 | Spinner trong nút lúc đang đăng nhập có thay nhãn không? | **Đã chốt** (clarifications.md, Session 2026-12-01): Biểu tượng spinner hiện ở bên TRÁI trong nút; nhãn và biểu tượng Google vẫn hiện; nút không bấm được khi đang xử lý (FR-203). | Thiết kế chỉ ghi "spinner hoặc trạng thái khoá, sẽ xác nhận". | no |
| D005 | Nhãn nút "LOGIN With Google" có đổi theo ngôn ngữ không? | **Đã chốt** (clarifications.md, Session 2026-12-01): Không — "LOGIN With Google" là nhãn cố định ở mọi ngôn ngữ (FR-201). | Thiết kế chỉ liệt kê mô tả và bản quyền là chữ đổi theo ngôn ngữ. | no |
| D006 | Logout có hỏi xác nhận không? | **Đã chốt** (clarifications.md, Session 2026-12-01): Có — hiện hộp thoại xác nhận (VN/EN/JA) trước khi đăng xuất; Huỷ thì ở lại Home (FR-304). | Thiết kế không vẽ hộp thoại nên nội dung do agent soạn, chờ product xác nhận (D001). | no |
| D007 | Logout khi mất mạng thì sao? | Vẫn xoá phiên trên thiết bị và về Login. Còn mở (mặc định). | Người dùng muốn thoát được ngay cả khi không có mạng. | no |
| D008 | Giới hạn đăng nhập chỉ cho tài khoản Sun*? | **Đã chốt** (clarifications.md, "2026-12-01, requirement change by user"): Không — mọi tài khoản Google đều đăng nhập được; thay thế các quyết định domain trước đó (gợi ý `hd` ở client, hook server, lỗi sai domain, kiểm `hd`). Phần "sai domain" trong D001 không còn áp dụng. | Đăng nhập tài khoản Workspace công ty vào máy buộc cài công cụ quản lý thiết bị của Google, không chấp nhận được. Hệ quả: ai có tài khoản Google cũng vào được Home; cần lớp phân quyền khi app giữ dữ liệu thật. | no |

## 4. Requirements

### Foundation (0xx)

- **FR-001** Client ID Google do người dùng tạo trên Google Cloud và điền vào tệp cấu hình cục bộ không đưa lên git; app đọc giá trị này khi đăng nhập.
- **FR-002** Backend Supabase chạy local, bật đăng nhập Google và tắt đăng nhập/đăng ký bằng email và mật khẩu (chỉ đăng nhập Google); không có quy tắc chặn theo domain.

### Navigation (1xx)

- **FR-101** Mở app: có phiên đã lưu thì vào thẳng Home — kể cả khi không có mạng; không có thì hiện Login.
- **FR-102** Đăng nhập thành công thì chuyển sang Home.
- **FR-103** Đăng xuất (sau khi người dùng xác nhận, FR-304) xoá phiên trên thiết bị và đưa về Login; mở lại app vẫn thấy Login.
- **FR-104** Khi đang dùng app mà máy chủ từ chối phiên (token bị từ chối hoặc làm mới thất bại vì phiên không còn hợp lệ — hết hạn hoặc bị thu hồi), app KHÔNG chuyển màn ngay mà hiện hộp thoại thông báo (VN/EN/JA, chỉ một nút OK); người dùng bấm OK thì app xoá phiên trên thiết bị và đưa về Login. Mất mạng đơn thuần không tính là phiên bị từ chối.
- **FR-105** Login và Home thay thế nhau trong lịch sử màn hình: sau khi đăng nhập, đăng xuất hoặc bị đưa về Login do phiên bị từ chối (sau khi bấm OK), nút Back không quay về màn trước.

### Login (2xx)

- **FR-201** Màn Login hiển thị logo Sun* Annual Awards, dòng "ROOT FURTHER", mô tả giới thiệu, nút đăng nhập và dòng bản quyền; mô tả và bản quyền đổi theo ngôn ngữ đang chọn, nhãn "LOGIN With Google" cố định ở mọi ngôn ngữ, header chừa chỗ cho ô chọn ngôn ngữ của F002_DisplayLanguage.
- **FR-202** Nút "LOGIN With Google" luôn bấm được; bấm thì mở bộ chọn tài khoản Google trên máy, liệt kê mọi tài khoản Google đang có (không lọc domain).
- **FR-203** Khi đang đăng nhập, biểu tượng spinner hiện ở bên trái bên trong nút, nhãn và biểu tượng Google vẫn hiện; nút không nhận thêm lần bấm nào (chống bấm đúp).
- **FR-204** Khi đăng nhập lỗi, hiện một dòng chữ màu cam (theo token màu của thiết kế) dưới nút, theo hai loại: lỗi mạng, lỗi chung (loại sai domain đã gỡ); người dùng tự huỷ bộ chọn tài khoản thì không báo lỗi.

### Home tạm (3xx)

- **FR-301** Home tạm hiển thị email của tài khoản đang đăng nhập.
- **FR-302** Home tạm có nút Logout.
- **FR-303** Chữ trên Home tạm (gồm hộp thoại xác nhận đăng xuất) hiển thị theo ngôn ngữ VN/EN/JA đang chọn.
- **FR-304** Bấm Logout hiện hộp thoại xác nhận; xác nhận thì mới đăng xuất, Huỷ thì đóng hộp thoại và ở lại Home.

### Security (6xx)

- ~~**FR-601** Chỉ tài khoản có email `@sun-asterisk.com` VÀ claim `hd` = `sun-asterisk.com` được phép đăng nhập; app gợi ý domain này ngay ở bộ chọn tài khoản.~~ **Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"). Mã FR-601 không dùng lại.
- ~~**FR-602** Máy chủ chặn tài khoản có email ngoài domain hoặc thiếu/sai claim `hd` dù app có bỏ qua gợi ý; app hiển thị lỗi sai domain.~~ **Đã gỡ** cùng FR-601 (hook server đã xoá). Mã FR-602 không dùng lại.

## 5. Business Rules

- ~~Chỉ tài khoản có email đuôi `@sun-asterisk.com` VÀ claim `hd` = `sun-asterisk.com` được vào hệ thống (BR-001)~~ **Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"): mọi tài khoản Google đều vào được; mã BR-001 không dùng lại
- Người dùng tự huỷ bộ chọn tài khoản không phải lỗi: không báo gì, màn hình về trạng thái ban đầu (BR-002)
- Trong lúc đang đăng nhập, mọi lần bấm nút bị bỏ qua để không gửi hai yêu cầu cùng lúc (BR-003)
- Lỗi do không có mạng thì hiện thông báo lỗi mạng (DEC-001)
- ~~Tài khoản ngoài domain bị từ chối thì hiện thông báo sai domain (DEC-002)~~ **Đã gỡ** cùng BR-001; mã DEC-002 không dùng lại
- Mọi lỗi còn lại thì hiện thông báo lỗi chung (DEC-003)
- Mở app: có phiên đã lưu thì vào Home (kể cả khi không có mạng), không có thì vào Login (DEC-004)
- Đang dùng app mà máy chủ từ chối phiên thì hiện hộp thoại thông báo; bấm OK thì xoá phiên và về Login (DEC-005)
- Màn Login đi qua các trạng thái: nghỉ, đang xử lý, rồi thành công, lỗi hoặc huỷ (SM-001)

## 6. Screens

| Screen Name | SCR### | What User Sees | What User Can Do |
|-------------|--------|-----------------|-------------------|
| Login (SCR001_Login) | SCR001_Login | Ảnh nền, logo Sun* Annual Awards, ô chọn ngôn ngữ (do F002_DisplayLanguage đặc tả), "ROOT FURTHER", mô tả giới thiệu, nút "LOGIN With Google", dòng lỗi chữ cam khi có lỗi, dòng bản quyền | Bấm "LOGIN With Google" (nhãn cố định) để đăng nhập |
| Home tạm (SCR002_Home) | SCR002_Home | Email của tài khoản đang đăng nhập và nút Logout; màn tạm, sẽ thay khi có thiết kế Home | Bấm Logout, rồi xác nhận ở hộp thoại để đăng xuất |

### User Journey

1. Sunner mở app lần đầu (hoặc sau khi đăng xuất) và thấy màn Login với nút "LOGIN With Google".
2. Sunner bấm nút — spinner hiện bên trái trong nút (nhãn và biểu tượng Google vẫn còn), bộ chọn tài khoản Google của máy mở ra.
3. Sunner chọn một tài khoản Google — hệ thống xác minh rồi đưa Sunner tới Home tạm, nơi hiện email của mình.
4. Lần mở app sau, nếu có phiên đã lưu (kể cả khi không có mạng), Sunner vào thẳng Home tạm mà không thấy màn Login. Nút Back không đưa Sunner về Login.
5. Sunner bấm Logout trên Home tạm — hộp thoại xác nhận hiện ra; xác nhận thì phiên bị xoá và Sunner quay về màn Login, Huỷ thì ở lại Home. Nút Back không đưa Sunner về Home.
6. Nếu máy chủ từ chối phiên khi Sunner đang dùng app (hết hạn hoặc bị thu hồi), một hộp thoại thông báo hiện ra với một nút OK; Sunner bấm OK thì phiên bị xoá và Sunner được đưa về màn Login.

## 7. User Stories

### US001_SignInWithGoogle — Đăng nhập bằng tài khoản Google công ty

**Actor:** Sunner
**Goal:** Đăng nhập vào app bằng một tài khoản Google bất kỳ chỉ với một lần bấm và một lần chọn tài khoản.
**Business value:** Sunner vào app nhanh, không cần mật khẩu riêng; không giới hạn domain (thay thế yêu cầu cũ, 2026-12-01).

**Acceptance Criteria:**
- [ ] Bấm "LOGIN With Google" mở bộ chọn tài khoản Google, liệt kê mọi tài khoản Google trên máy (không gợi ý hay lọc domain).
- [ ] Chọn một tài khoản Google bất kỳ (kể cả Gmail cá nhân hay Workspace khác) thì chuyển sang Home tạm; nút Back không quay về Login.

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
**Goal:** Mở lại app mà không phải đăng nhập lại khi phiên vẫn còn hiệu lực.
**Business value:** Tiết kiệm thao tác mỗi lần mở app.

**Acceptance Criteria:**
- [ ] Có phiên đã lưu thì mở app là thấy Home, không thấy Login — kể cả khi không có mạng.
- [ ] Không có phiên thì mở app thấy Login.
- [ ] Máy chủ từ chối phiên khi đang dùng app thì hiện hộp thoại thông báo (một nút OK); bấm OK thì phiên bị xoá và thấy Login.

### US004_SignOut — Đăng xuất khỏi app

**Actor:** Sunner
**Goal:** Thoát khỏi tài khoản đang đăng nhập, ví dụ để dùng tài khoản khác.
**Business value:** Người dùng kiểm soát được phiên của mình trên thiết bị.

**Acceptance Criteria:**
- [ ] Home tạm hiện email đang đăng nhập và nút Logout.
- [ ] Bấm Logout hiện hộp thoại xác nhận; xác nhận thì về Login (mở lại app vẫn thấy Login, Back không quay về Home), Huỷ thì ở lại Home.

## 8. Scenarios

### US001_SignInWithGoogle — Happy Path

**Given** Sunner đang ở màn Login và đã có client ID cấu hình, **When** Sunner bấm "LOGIN With Google" rồi chọn một tài khoản Google bất kỳ (kể cả Gmail cá nhân), **Then** Sunner được đưa tới Home tạm.

### US001_SignInWithGoogle — Error: tài khoản ngoài domain

**Đã gỡ** (clarifications.md, "2026-12-01, requirement change by user"): không còn tài khoản nào bị từ chối vì domain, nên không còn thông báo sai domain. Kịch bản thay thế: chọn tài khoản ngoài `@sun-asterisk.com` thì đăng nhập thành công như Happy Path.

### US002_SeeSignInError — Happy Path

**Given** thiết bị không có mạng, **When** Sunner bấm "LOGIN With Google", **Then** dưới nút hiện dòng chữ cam "Không có kết nối mạng. Vui lòng kiểm tra mạng và thử lại." và nút dùng lại được.

### US002_SeeSignInError — Error: người dùng huỷ bộ chọn tài khoản

**Given** bộ chọn tài khoản Google đang mở, **When** Sunner đóng bộ chọn mà không chọn tài khoản, **Then** màn Login quay về trạng thái ban đầu và không hiện lỗi nào.

### US003_ResumeSession — Happy Path

**Given** Sunner đã đăng nhập trước đó và phiên còn hợp lệ, **When** Sunner mở app, **Then** Home tạm hiện ra ngay, không qua màn Login.

### US003_ResumeSession — Error: mở app khi không có mạng

**Given** Sunner có phiên đã lưu nhưng thiết bị không có mạng, **When** Sunner mở app, **Then** Home tạm hiện ra bằng phiên đã lưu (theo D003).

### US003_ResumeSession — Error: phiên bị máy chủ từ chối khi đang dùng

**Given** Sunner đang ở Home tạm, **When** máy chủ từ chối phiên (hết hạn hoặc bị thu hồi), **Then** hộp thoại thông báo hiện ra với một nút OK, chưa chuyển màn; **When** Sunner bấm OK, **Then** phiên bị xoá và màn Login hiện ra (theo FR-104).

### US003_ResumeSession — Error: không có phiên

**Given** Sunner chưa đăng nhập hoặc đã đăng xuất, **When** Sunner mở app, **Then** màn Login hiện ra.

### US004_SignOut — Happy Path

**Given** Sunner đang ở Home tạm, **When** Sunner bấm Logout rồi xác nhận ở hộp thoại, **Then** phiên bị xoá và màn Login hiện ra.

### US004_SignOut — Error: Huỷ ở hộp thoại xác nhận

**Given** hộp thoại xác nhận đăng xuất đang hiện, **When** Sunner bấm Huỷ, **Then** hộp thoại đóng, phiên giữ nguyên và Sunner ở lại Home tạm.

### US004_SignOut — Error: đăng xuất khi mất mạng

**Given** Sunner đang ở Home tạm và thiết bị không có mạng, **When** Sunner bấm Logout rồi xác nhận, **Then** phiên trên thiết bị vẫn bị xoá và màn Login hiện ra (theo D007).

## 9. Edge Cases

| Scenario | What Happens | User-Facing Message |
|----------|--------------|----------------------|
| Bấm nút hai lần liên tiếp | Lần bấm thứ hai bị bỏ qua; chỉ một lần đăng nhập chạy | "None — silent handling" |
| Mất mạng khi đăng nhập | Hiện lỗi mạng; nút dùng lại được | "Không có kết nối mạng. Vui lòng kiểm tra mạng và thử lại." |
| Chọn tài khoản ngoài `@sun-asterisk.com` (Gmail cá nhân hoặc Workspace khác) | Đăng nhập bình thường, vào Home; không có kiểm tra domain (thay thế quy tắc cũ, 2026-12-01) | "None — silent handling" |
| Lỗi đăng nhập không rõ nguyên nhân | Hiện lỗi chung; nút dùng lại được | "Đăng nhập không thành công. Vui lòng thử lại." |
| Huỷ bộ chọn tài khoản | Về trạng thái ban đầu | "None — silent handling" |
| Mở app khi có phiên đã lưu nhưng không làm mới được vì mất mạng | Vào Home bằng phiên đã lưu (đã chốt, D003) | "None — silent handling" |
| Máy chủ từ chối phiên khi đang dùng app (hết hạn hoặc bị thu hồi) | Hiện hộp thoại thông báo, bấm OK mới xoá phiên và về Login (FR-104) | "Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại." |
| Bấm Back sau khi đăng nhập hoặc đăng xuất | Không quay về màn trước (FR-105) | "None — silent handling" |
| Dữ liệu phiên lưu trên máy không đọc được hẳn (khoá mất, dữ liệu hỏng) | Coi như chưa có phiên: vào Login, không hiện hộp thoại phiên hết hạn | "None — silent handling" |
| Kho khoá của máy tạm thời không đọc được phiên khi mở app | Màn chờ giữ tối đa ~7,75 giây rồi vào Login; phiên không bị xoá nên lần mở sau còn phiên | "None — silent handling" |
| Bấm Huỷ ở hộp thoại xác nhận đăng xuất | Đóng hộp thoại, ở lại Home, phiên giữ nguyên | "None — silent handling" |
| Đổi ngôn ngữ khi dòng lỗi đang hiện | Dòng lỗi hiện lại bằng ngôn ngữ mới | "Nội dung lỗi cùng loại, theo ngôn ngữ vừa chọn" |
| Đăng xuất khi mất mạng | Vẫn xoá phiên trên thiết bị, về Login (mặc định D007) | "None — silent handling" |

## 10. Edge Behaviours to Verify

- **FR-101** → Có phiên hợp lệ: mở app thấy Home ngay; không có phiên: thấy Login.
- **FR-102** → Chọn một tài khoản Google xong thì Home tạm hiện ra.
- **FR-103** → Xác nhận Logout thì thấy Login, và mở lại app vẫn thấy Login.
- **FR-104** → Máy chủ từ chối phiên khi đang dùng thì hiện hộp thoại thông báo bằng ngôn ngữ đang chọn, bấm OK mới xoá phiên và thấy Login; chỉ mất mạng thì không bị đẩy ra.
- **FR-105** → Sau đăng nhập hoặc đăng xuất, Back không quay về màn trước.
- **FR-201** → Đổi ngôn ngữ thì mô tả và bản quyền đổi theo, "ROOT FURTHER" và nhãn nút giữ nguyên.
- **FR-203** → Bấm nút liên tiếp khi đang xử lý chỉ chạy một lần đăng nhập; spinner hiện bên trái trong nút, nhãn và biểu tượng Google vẫn hiện.
- **FR-204** → Hai loại lỗi (mạng, chung) hiện đúng dòng chữ cam dưới nút; huỷ bộ chọn không hiện gì.
- **FR-301** → Email trên Home tạm khớp với tài khoản vừa chọn.
- **FR-304** → Bấm Logout hiện hộp thoại bằng ngôn ngữ đang chọn; Huỷ giữ nguyên phiên và ở lại Home.
- ~~**FR-601** → Bộ chọn tài khoản có gợi ý domain `sun-asterisk.com`.~~ Đã gỡ cùng FR-601.
- ~~**FR-602** → Tài khoản ngoài domain bị từ chối và thấy lỗi sai domain.~~ Đã gỡ cùng FR-602; kiểm lại bằng cách chọn Gmail cá nhân và thấy vào được Home.

## 11. Risks & Known Issues

| ID | Type | Description | Impact | Status |
|----|------|--------------|--------|--------|
| RISK-01 | risk | Đăng nhập thật phụ thuộc client ID Web và Android (kèm dấu vân tay chứng chỉ debug) do người dùng tạo trên Google Cloud; cấu hình sai thì mọi lần đăng nhập thất bại. | Dev không thử được luồng đăng nhập thật cho tới khi cấu hình đúng. | [INFERRED] |
| RISK-02 | risk | Không còn giới hạn domain (clarifications.md, "2026-12-01, requirement change by user"): mọi tài khoản Google đăng nhập được đều vào Home. | An toàn hiện chấp nhận được vì Home tạm chỉ hiện email; khi app giữ dữ liệu thật cần thêm lớp phân quyền (xem `docs/system/permissions.md`). | Đã chấp nhận |

## 12. Dependencies

| Dependency | Type | Why this feature needs it | Evidence |
|------------|------|-----------------------------|----------|
| F002_DisplayLanguage | feature | Cấp chuỗi theo ngôn ngữ (mô tả, bản quyền, thông báo lỗi, chữ Home tạm, hộp thoại xác nhận đăng xuất) và ô chọn ngôn ngữ ở header Login | FR-201, FR-303 |
| Google Cloud OAuth clients (Web + Android) | external-service | Cần client ID để mở bộ chọn tài khoản và để Supabase xác minh token Google | FR-001, RISK-01 |
| Supabase local (chạy trên Docker/OrbStack) | infrastructure | Xác thực ID token Google và cấp phiên | FR-002 |
| Bộ chọn tài khoản Google của Android | external-service | Nguồn lấy tài khoản Google để đăng nhập | FR-202 |

## 13. Configuration

```text
# Không còn cấu hình domain: ALLOWED_EMAIL_DOMAIN đã gỡ 2026-12-01 (clarifications.md, "requirement change by user")
```
