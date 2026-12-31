-- Cuentas de Launcher Master. Todo exige doble paso (aal2), menos pedir la recuperación.
create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  username text not null check (username ~ '^[A-Za-z0-9_]{3,16}$'),
  created_at timestamptz not null default now()
);
create unique index profiles_username_key on public.profiles (lower(username));

create table public.user_saves (
  user_id uuid primary key references auth.users (id) on delete cascade,
  data jsonb not null default '{}' check (jsonb_typeof(data) = 'object' and pg_column_size(data) < 65536),
  updated_at timestamptz not null default now()
);

create table public.known_devices (
  user_id uuid not null references auth.users (id) on delete cascade,
  device_id text not null check (length(device_id) between 16 and 64),
  name text not null check (length(name) between 1 and 60),
  last_seen timestamptz not null default now(),
  primary key (user_id, device_id)
);

create table public.app_owners (
  user_id uuid primary key references auth.users (id) on delete cascade
);

create table public.recovery_requests (
  id bigint generated always as identity primary key,
  user_id uuid not null references auth.users (id) on delete cascade,
  device_name text not null check (length(device_name) between 1 and 60),
  known_device boolean not null,
  lost_two_step boolean not null default false,
  status text not null default 'pending' check (status in ('pending', 'approved', 'rejected', 'used')),
  created_at timestamptz not null default now(),
  decided_at timestamptz,
  decided_by uuid references auth.users (id) on delete set null
);
create unique index recovery_one_pending on public.recovery_requests (user_id) where status = 'pending';
create index recovery_by_status on public.recovery_requests (status, created_at desc);

create schema if not exists private;
revoke all on schema private from public;
grant usage on schema private to authenticated;

create function private.has_two_step() returns boolean
language sql stable set search_path = '' as $$ select coalesce(auth.jwt() ->> 'aal', '') = 'aal2' $$;

create function private.is_owner() returns boolean
language sql stable security definer set search_path = '' as $$
  select coalesce(auth.jwt() ->> 'aal', '') = 'aal2'
    and exists (select 1 from public.app_owners o where o.user_id = (select auth.uid()))
$$;

-- El perfil nace con la cuenta; si el usuario ya existe o no es válido, la cuenta no se crea
create function private.new_account() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  insert into public.profiles (id, username) values (new.id, new.raw_user_meta_data ->> 'username');
  return new;
end $$;
create trigger launcher_new_account after insert on auth.users for each row execute function private.new_account();

-- La persona ya confirmó el código de su correo: por eso tiene sesión, aunque sin doble paso
create function public.request_recovery(p_device_id text, p_device_name text, p_lost_two_step boolean default false)
returns bigint language plpgsql security definer set search_path = '' as $$
declare
  me uuid := auth.uid();
  result bigint;
begin
  if me is null then raise exception 'sin sesion' using errcode = '42501'; end if;
  select id into result from public.recovery_requests where user_id = me and status = 'pending';
  if result is not null then return result; end if;
  if (select count(*) from public.recovery_requests where user_id = me and created_at > now() - interval '1 day') >= 3 then
    raise exception 'demasiadas solicitudes' using errcode = 'P0001';
  end if;
  insert into public.recovery_requests (user_id, device_name, known_device, lost_two_step)
  values (me, left(coalesce(nullif(trim(p_device_name), ''), 'Desconocido'), 60),
    exists (select 1 from public.known_devices d where d.user_id = me and d.device_id = p_device_id),
    coalesce(p_lost_two_step, false))
  returning id into result;
  return result;
end $$;

-- Solo la dueña o el dueño, con doble paso, aprueba o rechaza
create function public.decide_recovery(p_id bigint, p_approve boolean) returns void
language plpgsql security definer set search_path = '' as $$
begin
  if not private.is_owner() then raise exception 'sin permiso' using errcode = '42501'; end if;
  if p_approve is null then raise exception 'falta decidir' using errcode = '22004'; end if;
  update public.recovery_requests
  set status = case when p_approve then 'approved' else 'rejected' end, decided_at = now(), decided_by = auth.uid()
  where id = p_id and status = 'pending';
  if not found then raise exception 'la solicitud ya no esta pendiente' using errcode = 'P0002'; end if;
end $$;

create function public.list_recoveries()
returns table (id bigint, username text, device_name text, known_device boolean, lost_two_step boolean, status text, created_at timestamptz)
language plpgsql stable security definer set search_path = '' as $$
begin
  if not private.is_owner() then raise exception 'sin permiso' using errcode = '42501'; end if;
  return query select r.id, p.username, r.device_name, r.known_device, r.lost_two_step, r.status, r.created_at
    from public.recovery_requests r join public.profiles p on p.id = r.user_id
    order by (r.status = 'pending') desc, r.created_at desc limit 100;
end $$;

-- La función del servidor la llama justo antes de cambiar la contraseña. Sirve una vez y dura un día
create function public.use_recovery(p_user uuid) returns boolean
language plpgsql security definer set search_path = '' as $$
declare lost boolean;
begin
  update public.recovery_requests set status = 'used'
  where id = (select r.id from public.recovery_requests r where r.user_id = p_user and r.status = 'approved'
      and r.decided_at > now() - interval '1 day' order by r.decided_at desc limit 1 for update)
  returning lost_two_step into lost;
  return lost;
end $$;

alter table public.profiles enable row level security;
alter table public.user_saves enable row level security;
alter table public.known_devices enable row level security;
alter table public.app_owners enable row level security;
alter table public.recovery_requests enable row level security;

create policy own_profile on public.profiles for select to authenticated
  using (id = (select auth.uid()) and (select private.has_two_step()));
create policy own_saves on public.user_saves for all to authenticated
  using (user_id = (select auth.uid()) and (select private.has_two_step()))
  with check (user_id = (select auth.uid()) and (select private.has_two_step()));
create policy own_devices on public.known_devices for all to authenticated
  using (user_id = (select auth.uid()) and (select private.has_two_step()))
  with check (user_id = (select auth.uid()) and (select private.has_two_step()));
create policy own_recovery on public.recovery_requests for select to authenticated using (user_id = (select auth.uid()));

revoke all on public.profiles, public.user_saves, public.known_devices, public.app_owners, public.recovery_requests from anon, authenticated;
grant select on public.profiles, public.recovery_requests to authenticated;
grant select, insert, update, delete on public.user_saves, public.known_devices to authenticated;

revoke execute on all functions in schema private from public, anon, authenticated;
grant execute on function private.has_two_step(), private.is_owner() to authenticated;
revoke execute on function public.request_recovery(text, text, boolean), public.decide_recovery(bigint, boolean), public.list_recoveries(), public.use_recovery(uuid) from public, anon, authenticated;
grant execute on function public.request_recovery(text, text, boolean), public.decide_recovery(bigint, boolean), public.list_recoveries() to authenticated;
grant execute on function public.use_recovery(uuid) to service_role;
