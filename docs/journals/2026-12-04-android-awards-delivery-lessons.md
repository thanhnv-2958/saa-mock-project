# Awards screen: cold start gửi request anon (C-1), E2E click trước khi load xong, và backfill migration khớp theo thứ tự

**Date**: 2026-12-04 10:27
**Severity**: high
**Component**: Android Awards screen, Home cold start (`SupabaseAuthRepository`, `BlockLoader`), Supabase `award_prizes` migration, on-device E2E (Samsung A22)
**Status**: ongoing

## What Happened

Plan `261203-0945-awards-screen` đi từ spec tới delivery trong hai ngày: 8 phase, 8 commit trên `feat/home-awards` (`bb79fbd..48e4e15`), đã push. Lúc đầu commit nhầm lên `feat/home-saa` (đã merge qua PR #2) rồi chuyển sang `feat/home-awards`; `feat/home-saa` được trả về `24668f1`. Màn Awards có selector chọn giải, số lượng và giải thưởng lấy từ bảng `award_prizes` mới, tab Awards trong shell, và pinned header cho cả Home lẫn Awards.

Giữa chừng lộ ra một lỗi có sẵn, không thuộc plan (C-1): cold start có session lưu thì Home bật popup "Không tải được dữ liệu". Nếu không sửa, Awards sẽ hiện "Chưa có giải thưởng" như dữ liệu thật. Sửa bằng `awaitSessionReady()` và cổng chờ trong `BlockLoader`.

Diễn biến chính: phase 07 chạy visual round 1 trên A22 (12-03), lộ ABOUT AWARD bị cắt còn "ABOUT AWA…". Phase 08 viết E2E, đỏ đúng chỗ nhưng do test, không do sản phẩm. Temper round 1 (12-04) đỏ một test selector. Review ba nhóm ra 0 critical, 8 warning. Temper round 3 xanh hết, Inspection SEALED, và user ký duyệt human gate cho phần auth và migration.

## The Brutal Truth

Điều khó chịu nhất: C-1 nằm trong code đã commit từ trước, và E2E của chính plan này không bắt được nó. Gỡ gate, `am instrument` vẫn xanh 18/18 cold start (M-C1). Chỉ JVM `ColdStartContentRequestTest` là owner thật. Nhóm đã chấp nhận, nhưng phải ghi rõ là E2E "cold start" chỉ là smoke.

Lần sửa đầu cũng sai: `awaitSessionReady()` chờ 10 s rồi vẫn cho request đi anon. Review B-W1 bắt được. Tức là bản đầu gần như ship một cái sửa nửa vời.

Test đỏ đầu tiên bị đoán sai. Tester nghi finder cần `useUnmergedTree`. Thông báo Compose "However, the unmerged tree contains 1 node" làm người đọc tin là lỗi semantics. Thật ra là race với network.

## Technical Details

- **C-1 (log):** debug proxy, 9 trên 10 cold start gửi `/rest/v1/event` bằng publishable key, trả `200` 2 B (`[]`). `awards` cùng lúc trả 15079 B bằng JWT. Logcat: `IllegalArgumentException` từ `require(rows.size == 1)` trong `SupabaseEventRepository`. Báo cáo debugger ghi tiêu đề "11 of 12" nhưng bảng tái hiện ghi 9/10, hai số chưa đối chiếu.
- **Fix (commit `988a428`):** `SupabaseAuthRepository.kt:97` `awaitSessionReady(): Boolean`, `SESSION_READY_WAIT = 3.seconds` (`:196`). Mọi trạng thái không Authenticated trả false, `BlockLoader` coi là Failure, không gửi request.
- **Temper T05 (đỏ):** `Failed to inject touch input. Reason: Expected exactly '1' node but could not find any node that satisfies: ((ContentDescription = 'Đang chọn Top Talent...')`, tại `AwardsScreenDriver.kt:34`. Freeze PostgREST 2 s: 3/3 đỏ. Sau khi thêm `pollUntil` vào `openSelector`: 2 s, 5 s và không freeze đều 3/3 xanh.
- **Migration:** backfill join theo `sort_order AND image_key` (`20261203071125_add_award_quantity_and_prizes.sql:57`, `:73`, `:113`). Đếm sai thì `raise exception` ở `:120`, abort nguyên tử.
- **Final tree:** pgTAP 108, JVM 286, instrumented 62, E2E 11 + 9 journey, `af14d8b3…dc6d82bb`.

## What We Tried

- **E2E cho C-1 bằng `am instrument`:** không tái hiện được. Dùng debug proxy với `force-stop` + `am start` thì tái hiện được. JVM test giữ vai owner.
- **Fix C-1 lần 1:** chờ 10 s rồi fallback anon. Review B-W1 bắt, đổi thành Boolean, false thì Failure ngay.
- **Selector E2E:** giả thuyết unmerged tree bị loại bởi freeze PostgREST. Đây là race. Sửa bằng poll trong `AwardsScreenDriver`, không nới assertion.
- **ABOUT AWARD:** bản đầu rút padding thẳng, làm đỏ `HomeActionButtonFontScaleTest.arrowKeepsItsRoomAtFontScaleTwo`. Sửa lại: chỉ rút padding khi việc đó tránh được ellipsis. Test không đổi.
- **Backfill:** join chỉ theo `sort_order`. Review A-W1 đổi sang thêm `image_key`.

## Root Cause Analysis

C-1: `SessionStateReducer` trả `SignedIn` ngay khi có session lưu lúc SDK còn `Initializing`. Việc này cố ý, để splash và offline mượt. `HomeViewModel.onSession` gọi `load()` ngay, lúc chưa có token. supabase-kt gửi publishable key, RLS `event` là `TO authenticated`, nên PostgREST trả `200 []`. Không có test nào đi qua "cold start có session, rồi xem nội dung" trước phase 08.

Vì sao E2E không bắt: `am instrument` chạy trong process đã restore xong session. Đây là giải thích làm việc, chưa có trace xác nhận.

Selector: test đọc được title (có sẵn trong trạng thái Loading) rồi click field (chỉ hiện sau khi load). Không có điểm chờ dữ liệu.

Process: phase 02 RED và phase 04 RED được ghi sau khi xong, từ báo cáo agent. Không có raw log trong `evidence/`. Phase 04 "RED" thực ra là lỗi compile (`Unresolved reference 'AwardDetailFormatter'`), không chứng minh được hành vi.

## Lessons Learned

- Node chỉ xuất hiện sau khi load phải được chờ trước khi click. Đã thêm một dòng vào `docs/guides/e2e-on-device.md` mục 4.
- Cold start phải test đúng đường launcher. `am instrument` không đủ.
- Gate chờ session phải trả kết quả. Trả `Unit` rồi fallback sang request anon là che lỗi.
- Ghi raw log RED ngay lúc chạy. Lỗi compile không phải RED hành vi.
- Commit được tạo sau khi review xong, nên lịch sử không có bản đầu của gate. `988a428` đã chứa dạng cuối. Các commit trung gian chưa được build riêng.
- Gradle đi qua `run-gradle-with-lock.sh`. E2E script vẫn gọi `./gradlew` ngoài wrapper, nên giữ lock dir suốt cả run để giảm rủi ro.

## Next Steps

- **Medium (defer):** `awaitSessionReady` trả false khi `RefreshFailure`, reducer coi như usable và hiện popup. Owner: implementer. Done khi chốt semantics và có test ghim lại.
- **3 s chưa đo trên máy chậm:** owner tester. Ghi 10 cold start trên A22; nếu vượt 3 s thì nâng constant kèm test.
- **Process death:** scroll được giữ nhưng selection reset về giải đầu. Owner: implementer.
- **EN/JA:** plan follow-up 23 ghi "sign-off recorded", nhưng clarifications và reviewer group C vẫn ghi draft. Cần xác nhận trước khi đóng. Owner: product.
- **Evidence thiếu:** raw log phase 02 pgTAP RED, dump migrate-up, curl anon. Owner: tester, hoặc ghi nhận là thiếu.
- **Plan header** từng ghi "not committed" sau khi đã push; đã sửa khi đóng plan (status: completed, bb79fbd..48e4e15).

Đầy đủ: `plans/261203-0945-awards-screen/plan.md`, mục Follow-ups.

**Status:** ongoing. File: `/Users/nguyen.van.thanhd/Documents/projects/saa-mock-project/docs/journals/2026-12-04-android-awards-delivery-lessons.md`
