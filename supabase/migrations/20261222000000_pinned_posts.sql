-- The posts pinned on the Instagram profile, one row per grid, so every device and Slides show the same ones.
-- Instagram's API doesn't say which are pinned: the user pastes their links in one of the apps.
create table public.pinned_posts (
    -- The Gridline ID, like in images
    user_id text primary key,
    -- [{"shortcode": "ABC123", "mediaId": "1789…"}], in the order of the profile
    posts jsonb not null default '[]'
);

-- Only for sign-ins linked to the grid (see gridline_devices)
alter table public.pinned_posts enable row level security;
revoke all on public.pinned_posts from anon, authenticated;
grant select, insert, update on public.pinned_posts to authenticated;

create policy "Own pinned posts" on public.pinned_posts for all to authenticated
    using (user_id = (select public.my_gridline_id()))
    with check (user_id = (select public.my_gridline_id()));
