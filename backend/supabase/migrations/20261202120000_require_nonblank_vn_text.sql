-- F003 / F004: the `_vn` text columns are the fallback language, so the app treats a blank value as invalid data
-- and the whole block fails to load. NOT NULL alone still accepts '' or whitespace; require at least one
-- non-whitespace character so bad content is rejected when it is written, not shown as a load error to every user.
-- `\S` in a POSIX regex matches any non-whitespace character (spaces, tabs and newlines all count as blank).

alter table public.event
  add constraint event_venue_vn_not_blank check (venue_vn ~ '\S'),
  add constraint event_livestream_note_vn_not_blank check (livestream_note_vn ~ '\S');

alter table public.awards
  add constraint awards_name_vn_not_blank check (name_vn ~ '\S'),
  add constraint awards_description_vn_not_blank check (description_vn ~ '\S');
