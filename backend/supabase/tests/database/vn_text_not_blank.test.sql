-- F003 / F004: the VN fallback text columns reject blank values (empty or whitespace only).
-- Needs the seed rows: run `supabase db reset && supabase test db` from backend/.
begin;
create extension if not exists pgtap with schema extensions;

select plan(16);

select has_check('public', 'event', 'event has CHECK constraints');
select has_check('public', 'awards', 'awards has CHECK constraints');
select has_check('public', 'award_prizes', 'award_prizes has CHECK constraints');

-- event is a singleton, so blank values are tried on the seeded row (an insert would hit the unique index first).
select throws_ok($$ update public.event set venue_vn = '' $$,
  '23514', null, 'event.venue_vn rejects an empty string');
select throws_ok($$ update public.event set livestream_note_vn = E' \t\n' $$,
  '23514', null, 'event.livestream_note_vn rejects whitespace only');

-- Award inserts carry a valid quantity and unit, so the blank column under test is the only violation.
select throws_ok(
  $$ insert into public.awards (sort_order, image_key, name_vn, description_vn, quantity, quantity_unit_vn)
     values (900, 'x', '', 'ok', 1, 'Cá nhân') $$,
  '23514', null, 'awards.name_vn rejects an empty string');
select throws_ok(
  $$ insert into public.awards (sort_order, image_key, name_vn, description_vn, quantity, quantity_unit_vn)
     values (901, 'x', 'ok', '   ', 1, 'Cá nhân') $$,
  '23514', null, 'awards.description_vn rejects whitespace only');
select throws_ok(
  $$ insert into public.awards (sort_order, image_key, name_vn, description_vn, quantity, quantity_unit_vn)
     values (904, 'x', 'ok', 'ok', 1, '') $$,
  '23514', null, 'awards.quantity_unit_vn rejects an empty string');
select throws_ok(
  $$ insert into public.awards (sort_order, image_key, name_vn, description_vn, quantity, quantity_unit_vn)
     values (905, 'x', 'ok', 'ok', 1, E' \t\n') $$,
  '23514', null, 'awards.quantity_unit_vn rejects whitespace only');

select throws_ok(
  $$ insert into public.award_prizes (award_id, sort_order, amount_vnd, note_vn)
     values ((select id from public.awards where sort_order = 1), 900, 1, '') $$,
  '23514', null, 'award_prizes.note_vn rejects an empty string');
select throws_ok(
  $$ insert into public.award_prizes (award_id, sort_order, amount_vnd, note_vn)
     values ((select id from public.awards where sort_order = 1), 901, 1, E' \t\n') $$,
  '23514', null, 'award_prizes.note_vn rejects whitespace only');

-- Non-blank text, including text with surrounding spaces, is still accepted.
select lives_ok(
  $$ insert into public.awards (sort_order, image_key, name_vn, description_vn, quantity, quantity_unit_vn)
     values (902, 'x', ' Giải ', 'Mô tả', 1, ' Cá nhân ') $$,
  'awards accepts non-blank VN text');
select lives_ok($$ update public.event set venue_vn = ' Hà Nội ' $$, 'event accepts non-blank VN text');
select lives_ok(
  $$ insert into public.award_prizes (award_id, sort_order, amount_vnd, note_vn)
     values ((select id from public.awards where sort_order = 1), 902, 1, ' cho mỗi giải ') $$,
  'award_prizes accepts a non-blank VN note');

-- EN / JA stay optional: null and blank are allowed (the app falls back to VN per field).
select lives_ok(
  $$ insert into public.awards (sort_order, image_key, name_vn, description_vn, name_en, description_ja,
                                quantity, quantity_unit_vn, quantity_unit_en, quantity_unit_ja)
     values (903, 'x', 'Giải', 'Mô tả', null, '', 1, 'Cá nhân', null, '') $$,
  'EN / JA columns stay optional');
select lives_ok(
  $$ insert into public.award_prizes (award_id, sort_order, amount_vnd, note_vn, note_en, note_ja)
     values ((select id from public.awards where sort_order = 1), 903, 1, 'cho mỗi giải', null, '') $$,
  'award_prizes EN / JA notes stay optional');

select * from finish();
rollback;
