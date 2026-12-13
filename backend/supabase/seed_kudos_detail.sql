-- Seed content for the Kudo detail screen (F005 FR-011): one anonymous Kudos and the image rows, on Kudos that
-- seed_kudos.sql already inserted. `supabase db reset` loads it after seed_kudos.sql (config.jsonc seed.sql_paths
-- order), as the table owner. It inserts no Kudos (the board total stays 388) and only touches the three newest, so the
-- detail cases are reachable without scrolling (first cards of ALL KUDOS and of All Kudos):
--   n=1 (newest, sender Huỳnh Dương Xuân Nhật = the E2E account's sunner): 5 images
--   n=2 (sender Huỳnh Dương Xuân; kudos_hearts_rls.test.sql's own-Kudos row): 1 image
--   n=3 (sender Lê Kiều Trang): no image, anonymous as "Anh Hùng Xạ Điêu" (Figma [iOS] Sun*Kudos_View kudo ẩn danh,
--       node 6885:10194). The sender identity of n=1 and n=2 is relied on by on-device E2E and pgTAP; n=3's is not.
-- Image FILES: supabase/seed-storage/kudos-images/<kudos_id>/<position>.jpg, uploaded into the private bucket
-- kudos-images by the Supabase CLI from config.jsonc storage.buckets.kudos-images.objects_path (see backend/README.md,
-- "Kudo images"). They are the design's own image fill: Figma [iOS] Sun*Kudos_View kudo (6885:10128), image strip
-- instances 6885:10169..6885:10173 (all five carry the same photo), exported at 32x, the tile's stroke and rounded
-- corners cropped off, 800x800 JPEG. Never invented content.
-- Ids are md5('kudos-seed:kudos:<n>')::uuid as in seed_kudos.sql, so the object paths below are stable across resets.

update public.kudos
   set is_anonymous = true,
       anonymous_name = 'Anh Hùng Xạ Điêu'
 where id = md5('kudos-seed:kudos:3')::uuid;

insert into public.kudos_images (kudos_id, position, storage_path)
select md5('kudos-seed:kudos:' || v.n)::uuid, p.position, md5('kudos-seed:kudos:' || v.n)::uuid::text || '/' || p.position || '.jpg'
  from (values (1, 5), (2, 1)) as v (n, images)
  cross join lateral generate_series(1, v.images) as p (position);
