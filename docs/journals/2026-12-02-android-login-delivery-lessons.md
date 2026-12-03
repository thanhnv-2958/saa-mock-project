# Login Android: đổi yêu cầu giữa chừng, E2E trên máy thật, và PR chưa mở được

**Date**: 2026-12-02 09:27
**Severity**: high
**Component**: Android Login (Google sign-in, session gate), on-device E2E, delivery sync
**Status**: ongoing

## What Happened

Feature login Android đi từ plan tới "completed" trong hai ngày, 01/12 đến 02/12. Sáu chuyện đáng ghi lại:

1. **Đổi yêu cầu giữa chừng (01/12).** Ban đầu chỉ cho tài khoản `@sun-asterisk.com`, chặn ở ba chỗ: `hd` hint phía client, auth hook phía server, và lỗi riêng cho domain. Đến 01/12 người dùng bỏ hẳn giới hạn, vì đăng nhập tài khoản Workspace công ty vào máy kéo theo work profile mà họ không chấp nhận. Hook, bộ lọc `hd` và lỗi Domain đều bị gỡ.
2. **Phase 08: E2E on-device.** UI Automator trong `androidTest`, chạy trên Samsung A22 (`R58T12ZVAMD`, Android 13), app thật, Supabase local thật, tài khoản Google thật.
3. **Orchestrator kết luận bug từ screenshot.** Thấy Home trống phía sau dialog hết hạn, chúng ta ghi nhận đó là bug. Planner bác bằng đo pixel và đọc code.
4. **Rebuild-spec không có stack Android.** Gate 6.a-pre bị user bỏ qua, và tài liệu F001 còn heading cũ.
5. **Secret scan chặn chính placeholder.** Luật cấm cả mẫu `apps.googleusercontent.com`, nên mọi file hướng dẫn đều bị đánh dấu.
6. **Push được, PR thì không.**

## The Brutal Truth

Điều bực nhất là lần đổi yêu cầu. Cái hook đã viết, test đã xanh, pgTAP 19/19, mà chỉ cần một câu "không giới hạn domain" là phải lật cả bốn lớp. Làm xong không ai muốn nhìn lại, và tài liệu, `temper-results.json`, guide vẫn còn nói về hook đã xoá cho tới lúc bàn giao mới dọn hết.

Về phase 08, tôi không tự tin được là mình đã làm đúng từ đầu. 45 dòng mutation log nghe rất đẹp, nhưng lần chạy E2E đầu tiên trên máy thật đỏ hết vì lý do không liên quan logic app: Compose test không đọc được màn hình sau picker của Google. Mất cả buổi để nhận ra điều đó.

Phần khó nuốt nhất là vụ blank Home. Chúng ta đã nói có bug khi chưa đối chiếu layout. Warning đã có sẵn trong code: `HomeRoute` luôn compose `HomeScreen`, dialog là con của nó. Đọc kỹ thì đó chỉ là dialog che.

## Technical Details

- Dialog che Home: nền dim (0,16,26) → (0,6,10). Email ở y≈717, Logout y≈786–860, card dialog y≈633–933. Card che đúng hai thứ đó.
- `No compose hierarchies found` (E1): đọc ngay sau khi chạm thì thua race với picker. Picker làm app PAUSED, Compose chỉ đọc RESUMED.
- `FileNotFoundException` (J3): thư mục files của APK test không tạo được từ uid của app.
- `UsbFfs: connection terminated` (adbd): USB reset giữa bước. Script từng coi máy mất là "signed out" nên bỏ qua khôi phục. Đã sửa: máy không tới được = "unknown".
- `[28404] Failed to retrieve an ID token` (Play services): 1 lần trên 16 lần đăng nhập, không phải lỗi app.
- Privacy: UI Automator và adbd ghi selector và dòng lệnh shell vào logcat. Tài khoản E2E xuất hiện 6 lần, sau khi đổi sang stdin và chạm theo toạ độ còn 0.
- Mutation: 45 dòng. Sống sót: M11 (tương đương, `onDismissRequest = {}`), D1d (`trim()`, F-4), D3b (tương đương theo probe), D4a/D4b (guard hợp đồng SDK, miễn trừ).
- Chạy xanh liên tiếp: 15:46:54Z và 15:49:55Z trên A22.
- Secret scan: `grep -rIl "apps.googleusercontent.com\|GOCSPX" ...` trả 4 hit, đều là placeholder. Điều kiện "không in gì" không đạt.
- PR: `GraphQL: must be a collaborator (createPullRequest)`. Remote là SSH alias `github-thanhnv` tới repo của tài khoản cá nhân. `gh` đang đăng nhập bằng tài khoản công ty.

## What We Tried

- **Blank Home:** đọc screenshot rồi kết luận bug. Planner đo pixel, thấy dialog che đúng vùng email và Logout. Rồi chọn nhánh B2b: ghi "không tái hiện, do che", giữ J2 làm guard, hỏi user. User chấp nhận.
- **E1 spinner:** thử đọc ngay sau khi chạm (race, đỏ), thử double-tap, cuối cùng đọc cây semantics của Login đang bị che (`CoveredLoginScreen`). Deterministic.
- **Privacy:** thử tìm nút theo text, bị log ghi. Chuyển sang `textContains("@")`, so trong code, chạm theo vị trí, đưa `am instrument` qua stdin.
- **Secret rule:** luật ban mẫu `apps.googleusercontent.com`, nên placeholder bị bắt. Đổi sang quét tiền tố giá trị thật.
- **PR:** push xong, PR lỗi. Chưa xử lý, đang mở.

## Root Cause Analysis

- **Đổi yêu cầu:** domain đã được cài vào bốn lớp (client, server, error, test) trước khi có quyết định bỏ. Chi phí đổi tăng theo số lớp đã dựng.
- **Kết luận bug sớm:** chúng ta nhìn ảnh thay vì đọc layout. Chỗ "Home trống" là sản phẩm của thứ tự z-order, không phải state.
- **Test UI:** giả định sai rằng Compose đọc được mọi màn. Picker của hệ thống làm app pause, và đó là giới hạn của công cụ.
- **Luật secret:** viết theo định dạng thay vì giá trị thật, nên cấm luôn cả mẫu vô hại.
- **PR:** `gh` và SSH dùng hai danh tính khác nhau. Push đi qua SSH alias nên được, còn `gh` dùng token trong keyring của tài khoản công ty. `gh auth status` xác nhận: chỉ có tài khoản công ty `svn-nguyen-van-thanh-d` đăng nhập, repo thuộc `thanhnv-2958`.

## Lessons Learned

- Trước khi bỏ một quyết định, liệt kê mọi lớp đã động tới. Làm vậy trước khi viết hook, không phải sau.
- Trước khi gọi là bug, đo pixel và đọc layout. Screenshot chỉ là bằng chứng gợi ý.
- Test UI qua picker hệ thống chỉ đọc được màn đang RESUMED. Ghi giới hạn này vào guide để người sau khỏi tốn một buổi.
- Luật secret viết theo tiền tố giá trị thật. Mẫu rỗng và placeholder thì để yên.
- Mutation "sống sót" phải kèm lý do bằng chữ. Không ghi lý do thì nó chỉ là pass giả.
- Kiểm `gh auth status` và tài khoản chủ repo ngay đầu việc, đừng chờ tới lúc push.

## Next Steps

- **PR (chặn việc chia sẻ branch):** user đổi `gh` sang tài khoản chủ repo rồi mở PR, hoặc thêm tài khoản công ty làm collaborator. Owner: user. Làm trước khi báo cáo cho team.
- **F-13 authorization (RLS, role hoặc allow-list):** owner product và backend. Phải xong trước khi app có dữ liệu thật.
- **F-10 consent screen đang Testing:** user publish lên In production, doc-writer đã thêm ghi chú publish vào guide (Medium a, xong 02/12); còn chờ user publish.
- **F-2:** chạy lại E2E trên A22 sau khi sửa script (export `ANDROID_SERIAL`, bỏ `pkill screenrecord`). Owner: tester.
- **Tài liệu cũ:** các dòng hook trong `temper-results.json` đã đánh dấu SUPERSEDED (Medium b, xong 02/12). Heading F001 "tài khoản Google công ty" và CAP-01 "@sun-asterisk.com" sửa khi có rebuild-spec. Owner: implementer và doc-writer.

**Status:** ongoing. File: `/Users/nguyen.van.thanhd/Documents/projects/saa-mock-project/docs/journals/2026-12-02-android-login-delivery-lessons.md`
