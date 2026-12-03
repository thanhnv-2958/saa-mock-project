# Home SAA 2025: Gradle chung build dir, QEMU treo giữa T04, và baseline ghi lệch

**Date**: 2026-12-02 17:46
**Severity**: medium
**Component**: Android Home (countdown, awards, shell Home/Profile), Supabase RLS, on-device E2E
**Status**: ongoing

## What Happened

Feature Home đi từ plan tới reviewer SEALED trong một ngày: 8 phase, 10 commit local trên `feat/home-saa` (`9b29451..f2e9249`). Chưa push, vì branch chưa có upstream (`git rev-parse @{u}` báo `no upstream configured`).

Giữa chừng user tạm dừng (~16:50). Khi tiếp tục, tôi bỏ hướng chạy E2E trên emulator (~17:00): tài khoản Google trên đó không phải OAuth test user. A22 là máy chính. Visual check mất 3 vòng mới PASS. Gen gate bỏ qua vì không có profile Android/Kotlin, giống Login.

Có bốn chuyện cần ghi:
1. Hai agent chạy Gradle song song trong cùng worktree, `android/app/build` hỏng.
2. Emulator treo QEMU giữa T04.
3. Baseline vòng 2 ghi "đo + 13dp", làm Temper báo lệch giả.
4. Bước commit: theo báo cáo bàn giao, git-manager trả report rỗng và để lại 2 nhóm commit. Nó giữ 6 file test vì secret scan báo fixture email đã có trên main. Log này không còn, nên chi tiết đó chưa kiểm được.

## The Brutal Truth

Chuyện Gradle song song là lỗi đoán trước được. Note của phase 03 viết "concurrent Gradle runs corrupt the shared build", nhưng mới viết sau khi đã hỏng.

Baseline vòng 2 là chỗ chúng ta tự làm mình tin nhầm. Số "đo + 13" được chấp nhận theo quy ước mà không ai đối chiếu raw. Temper chỉ bắt được vì đọc raw và thấy trùng nhau tới từng pixel. Nếu không, một số đúng đã bị coi là sai 13dp trong báo cáo.

Và phải nói thật: Kudos vẫn lệch +3.4dp ở CTA, và phần giải thích được (2.4dp) cũng chỉ là giải thích sau khi đo.

## Technical Details

- Gradle (theo bàn giao): `EOFException` / `NoSuchFileException` trên `in-progress-results-generic.bin` trong `android/app/build`.
- QEMU: `hanging thread QEMU2 main loop`. T04 dừng ở test 25/35 (`cancelDismissesWithoutLoggingOut`), exit 255, emulator-5554 mất khỏi `adb devices` (`temper-raw-runs.json`, dòng 59). Sau cold boot: `OK (35 tests)`, `INSTRUMENTATION_CODE -1`.
- Baseline: round 2 ghi tiles top 313.3. T06 đo raw 300.3, đúng bằng raw round 2. Pixel shift 0, mean diff 0.54/255. Lệch −13.0 là do cách ghi, không phải do render.
- Text: `HomeTextStyles.kt` dùng `LineHeightStyle(trim = Trim.None)`. Với `Trim.Both`, dòng 14/20 chỉ còn 17.3dp. M1 lệch −3..−11dp, M2 −20..−31dp, M3 "Chi tiết" bị cắt ở mép 168.0dp.
- Kudos: `aspectRatio` làm banner thành 149.3dp trên A22 384dp (theo bàn giao). Sửa: cố định 145dp + `ContentScale.Crop` (`KudosSection.kt:64`). Đo còn: CTA 453.4 so với 450 (+3.4). Khoảng note→CTA +2.4dp do 37.5px/dòng bị snap lên 38px × 9 dòng. Phần 1dp còn lại nằm ở note top 247.0 so với 246.
- E2E: M1–M8 RED đúng assertion. M9 (`onRefresh = {}`) PASS, nên sống sót.

## What We Tried

- **Gradle song song:** chạy đồng thời, hỏng. Sửa: serialize full run, phase 03 verify trên bản copy riêng.
- **QEMU:** chạy tiếp thì treo. Sửa: dừng Gradle daemon rảnh, cold boot, rerun xanh.
- **Baseline:** chấp nhận quy ước "đo + offset". Chỉ bị bắt sau khi đọc raw ở T06.
- **Kudos:** `aspectRatio` → cố định 145dp + Crop. Còn +3.4 ở CTA, chấp nhận làm deviation.
- **Trim:** bỏ `Trim.Both` theo từng composable. Button chỉ padding ngang, vì padding dọc làm label bị cắt.
- **Emulator:** thử làm đường E2E thứ hai. Bỏ vì sai tài khoản OAuth.
- **M9:** không làm yếu test. Chuyển refresh semantics sang `HomeViewModelRefreshTest` và ghi follow-up W1.

## Root Cause Analysis

- **Gradle:** plan phân quyền file theo agent, nhưng `build/` không nằm trong phân quyền đó. Build output là tài nguyên dùng chung mà không ai sở hữu.
- **Baseline:** một ô ghi hai loại số (đo thô và offset đã cộng), nên người đọc sau không tách được.
- **Trim:** giả định line box Compose bằng line box Figma. Compose mặc định bỏ leading, nên chỉ lộ ra khi đo trên máy thật.
- **M9:** test chỉ khẳng định "cards còn hiện". Một refresh không làm gì cũng cho đúng kết quả đó, nên test không có tín hiệu để phân biệt.

## Lessons Learned

- `build/` là tài nguyên dùng chung. Chạy Gradle full suite tuần tự, hoặc mỗi phase một worktree.
- Ghi raw value và offset ở hai cột riêng. Offset là phép cộng lúc đọc, không bao giờ là số đo.
- Trước khi chạy theo lệch dưới 3dp, kiểm density. A22 là 300 dpi (1.875 px/dp), phần lớn lệch nhỏ là pixel snapping.
- Banner có chiều cao thiết kế cố định không dùng `aspectRatio`.
- Có máy thật đang cắm thì dùng `adb -s <serial> am instrument`, đừng chạy `connected*`: task đó gỡ app khỏi mọi thiết bị.
- Mutation sống sót khi không có tín hiệu để quan sát. Thêm tín hiệu trước, rồi mới viết test.
- Sau delivery commit, tự chạy `git status` và build HEAD. Commit trung gian có thể không compile test riêng, nên "đã commit" chưa có nghĩa là "xanh".

## Next Steps

- **M9 / W1 (đã đóng khi review nhánh):** `SignedInShellRouteTest` có test vuốt-xuống đếm mỗi repository được gọi đúng 2 lần, xanh trên A22, đỏ khi áp patch M9 (`onRefresh = {}`).
- **F-13 (RLS):** mọi user đăng nhập đọc được Home data. Chặn dữ liệu thật. Owner: product và backend.
- **EN/JA:** chờ native review. Owner: product.
- **Push/PR:** remote là tài khoản cá nhân, `gh` đăng nhập tài khoản công ty, như Login. Kiểm `gh auth status` trước khi mở PR. Owner: user.
- **Flakes run 2, 6, 8:** plan ghi xong, nhưng root cause chưa có trong bằng chứng đã đọc. Owner: tester.

**Status:** ongoing. File: `/Users/nguyen.van.thanhd/Documents/projects/saa-mock-project/docs/journals/2026-12-02-android-home-delivery-lessons.md`
