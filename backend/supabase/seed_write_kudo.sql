-- Extra sunners for the Write Kudo recipient picker (F007): people to pick and search for, beyond the nine in
-- seed_kudos.sql. They have no Kudos, so Spotlight, the board and the stats are unchanged.
-- Emails are @example.invalid only: never a real account. Ids come from md5 of a fixed key: the same on every reset.
-- To pick recipients from your own signed-in account, link it to a sunner with
-- snippets/link-signed-in-accounts-to-sunners.sql (the picker only answers sunners).

insert into public.sunners (id, full_name, department_code, title_badge, email)
select md5('write-kudo-seed:sunner:' || v.seed_key)::uuid, v.full_name, v.department_code, null, v.email
  from (values
    ('tran_minh_khoa', 'Trần Minh Khoa', 'CEVC1', 'tran.minh.khoa@example.invalid'),
    ('pham_thu_ha', 'Phạm Thu Hà', 'CEVC2', 'pham.thu.ha@example.invalid'),
    ('vu_duc_anh', 'Vũ Đức Anh', 'CEVC3', 'vu.duc.anh@example.invalid'),
    ('hoang_ngoc_mai', 'Hoàng Ngọc Mai', 'CEVC4', 'hoang.ngoc.mai@example.invalid'),
    ('bui_quang_huy', 'Bùi Quang Huy', 'CECV10', 'bui.quang.huy@example.invalid'),
    ('dang_thi_lan', 'Đặng Thị Lan', 'OPD', 'dang.thi.lan@example.invalid'),
    ('ngo_thanh_tung', 'Ngô Thanh Tùng', 'Infra', 'ngo.thanh.tung@example.invalid'),
    ('ly_bao_ngoc', 'Lý Bảo Ngọc', 'CEVC1', 'ly.bao.ngoc@example.invalid'),
    ('dinh_van_nam', 'Đinh Văn Nam', 'CEVC2', 'dinh.van.nam@example.invalid'),
    ('to_my_linh', 'Tô Mỹ Linh', 'CEVC3', 'to.my.linh@example.invalid')
  ) as v (seed_key, full_name, department_code, email)
on conflict do nothing;
