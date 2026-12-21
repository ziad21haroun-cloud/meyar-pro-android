create table if not exists public.app_licenses (
    user_id uuid primary key references auth.users (id) on delete cascade,
    device_id text not null unique
        check (device_id ~ '^[A-Za-z0-9._:-]{1,128}$'),
    status text not null default 'trial'
        check (status in ('trial', 'active', 'expired', 'revoked')),
    trial_used integer not null default 0 check (trial_used >= 0),
    trial_limit integer not null default 250 check (trial_limit > 0),
    valid_until timestamptz,
    offline_valid_until timestamptz not null default (now() + interval '72 hours'),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    check (trial_used <= trial_limit)
);

create table if not exists public.app_license_operations (
    user_id uuid not null references public.app_licenses (user_id) on delete cascade,
    operation_id text not null,
    recorded_at timestamptz not null default now(),
    primary key (user_id, operation_id)
);

create table if not exists public.app_license_admins (
    user_id uuid primary key references auth.users (id) on delete cascade,
    created_at timestamptz not null default now()
);

create table if not exists public.sync_records (
    user_id uuid not null references auth.users (id) on delete cascade,
    entity_type text not null,
    record_id text not null,
    payload jsonb not null,
    updated_at bigint not null,
    deleted boolean not null default false,
    device_id text not null,
    operation_id text not null,
    primary key (user_id, entity_type, record_id),
    check (entity_type in (
        'accounts', 'cash_boxes', 'ledger_entries', 'journal_headers',
        'journal_lines', 'items', 'warehouses', 'stock_movements',
        'invoices', 'invoice_lines', 'branches', 'staff_roles'
    ))
);
create index if not exists sync_records_user_updated_idx
    on public.sync_records (user_id, updated_at);

alter table public.app_licenses enable row level security;
alter table public.app_license_operations enable row level security;
alter table public.app_license_admins enable row level security;
alter table public.sync_records enable row level security;

drop policy if exists sync_records_read_own on public.sync_records;
create policy sync_records_read_own
    on public.sync_records
    for select
    to authenticated
    using (user_id = (select auth.uid()));

create or replace function public.activation_license(
    p_device_id text,
    p_operation_id uuid default null
)
returns table (
    device_id text,
    status text,
    trial_used integer,
    trial_limit integer,
    valid_until timestamptz,
    offline_valid_until timestamptz
)
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_user_id uuid := auth.uid();
    v_license public.app_licenses%rowtype;
    v_inserted integer;
begin
    if v_user_id is null then
        raise exception using errcode = '28000', message = 'Authentication required';
    end if;
    if p_device_id is null or p_device_id !~ '^[A-Za-z0-9._:-]{1,128}$' then
        raise exception using errcode = '22023', message = 'Invalid device id';
    end if;

    insert into public.app_licenses (user_id, device_id)
    values (v_user_id, p_device_id)
    on conflict (user_id) do nothing;

    select license.*
      into v_license
      from public.app_licenses as license
     where license.user_id = v_user_id
     for update;

    if v_license.device_id <> p_device_id then
        raise exception using errcode = '42501', message = 'This account is bound to another device';
    end if;

    if v_license.status in ('trial', 'active')
       and v_license.valid_until is not null
       and v_license.valid_until <= now() then
        update public.app_licenses
           set status = 'expired',
               offline_valid_until = now(),
               updated_at = now()
         where user_id = v_user_id
         returning * into v_license;
    end if;

    if p_operation_id is not null
       and v_license.status = 'trial'
       and v_license.trial_used < v_license.trial_limit then
        insert into public.app_license_operations (user_id, operation_id)
        values (v_user_id, p_operation_id::text)
        on conflict (user_id, operation_id) do nothing;
        get diagnostics v_inserted = row_count;

        if v_inserted = 1 then
            update public.app_licenses as license
               set trial_used = license.trial_used + 1,
                   updated_at = now()
             where license.user_id = v_user_id
               and license.status = 'trial'
               and license.trial_used < license.trial_limit
             returning * into v_license;
        end if;
    end if;

    update public.app_licenses as license
       set offline_valid_until = case
               when license.status in ('trial', 'active')
                    and license.trial_used < license.trial_limit
                   then now() + interval '72 hours'
               when license.status = 'active'
                   then now() + interval '72 hours'
               else now()
           end,
           updated_at = now()
     where license.user_id = v_user_id
     returning * into v_license;

    return query
    select v_license.device_id,
           v_license.status,
           v_license.trial_used,
           v_license.trial_limit,
           v_license.valid_until,
           v_license.offline_valid_until;
end;
$$;

create or replace function public.apply_sync_operation(
    p_device text,
    p_operation text,
    p_records jsonb
)
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_user_id uuid := auth.uid();
    v_license public.app_licenses%rowtype;
    v_operation_already_counted boolean;
    v_row_count integer;
begin
    if v_user_id is null then
        raise exception using errcode = '28000', message = 'Authentication required';
    end if;
    if p_device is null or p_device !~ '^[A-Za-z0-9._:-]{1,128}$'
       or p_operation is null or length(p_operation) not between 1 and 128 then
        raise exception using errcode = '22023', message = 'Invalid sync operation identity';
    end if;
    if p_records is null or jsonb_typeof(p_records) is distinct from 'array' then
        raise exception using errcode = '22023', message = 'Sync records must be a JSON array';
    end if;
    if jsonb_array_length(p_records) = 0 or jsonb_array_length(p_records) > 5000 then
        raise exception using errcode = '22023', message = 'Invalid sync operation records';
    end if;

    select license.*
      into v_license
      from public.app_licenses as license
     where license.user_id = v_user_id
     for update;
    if not found or v_license.device_id <> p_device then
        raise exception using errcode = '42501', message = 'Device is not activated for this account';
    end if;
    if v_license.status = 'active' then
        if v_license.valid_until is not null and v_license.valid_until <= now() then
            raise exception using errcode = '42501', message = 'License has expired';
        end if;
    elsif v_license.status = 'trial' then
        if v_license.valid_until is not null and v_license.valid_until <= now() then
            raise exception using errcode = '42501', message = 'Trial has expired';
        end if;
        select exists (
            select 1
              from public.app_license_operations as operation
             where operation.user_id = v_user_id
               and operation.operation_id = p_operation
        ) into v_operation_already_counted;
        if not v_operation_already_counted then
            if v_license.trial_used >= v_license.trial_limit then
                raise exception using errcode = '42501', message = 'Trial operation limit reached';
            end if;
            insert into public.app_license_operations (user_id, operation_id)
            values (v_user_id, p_operation)
            on conflict (user_id, operation_id) do nothing;
            get diagnostics v_row_count = row_count;
            if v_row_count = 1 then
                update public.app_licenses
                   set trial_used = trial_used + 1,
                       updated_at = now()
                 where user_id = v_user_id
                   and status = 'trial'
                   and trial_used < trial_limit
                 returning * into v_license;
                if not found then
                    raise exception using errcode = '42501', message = 'Trial operation limit reached';
                end if;
            end if;
        end if;
    else
        raise exception using errcode = '42501', message = 'License is not active';
    end if;

    if exists (
        select 1
          from jsonb_array_elements(p_records) as sync_item(value)
         where jsonb_typeof(sync_item.value) is distinct from 'object'
            or sync_item.value ->> 'entity_type' is null
            or sync_item.value ->> 'entity_type' not in (
                'accounts', 'cash_boxes', 'ledger_entries', 'journal_headers',
                'journal_lines', 'items', 'warehouses', 'stock_movements',
                'invoices', 'invoice_lines', 'branches', 'staff_roles'
            )
            or nullif(sync_item.value ->> 'record_id', '') is null
            or jsonb_typeof(sync_item.value -> 'payload') is distinct from 'object'
            or sync_item.value ->> 'device_id' is distinct from p_device
            or sync_item.value ->> 'operation_id' is distinct from p_operation
            or jsonb_typeof(sync_item.value -> 'deleted') is distinct from 'boolean'
            or coalesce(sync_item.value ->> 'updated_at', '') !~ '^[0-9]{1,19}$'
    ) then
        raise exception using errcode = '22023', message = 'Sync records do not match the operation';
    end if;
    if exists (
        select 1
          from jsonb_to_recordset(p_records) as sync_item(entity_type text, record_id text)
         group by sync_item.entity_type, sync_item.record_id
        having count(*) > 1
    ) then
        raise exception using errcode = '22023', message = 'A sync operation contains duplicate records';
    end if;

    insert into public.sync_records (
        user_id, entity_type, record_id, payload, updated_at,
        deleted, device_id, operation_id
    )
    select v_user_id,
           sync_item.entity_type,
           sync_item.record_id,
           sync_item.payload,
           sync_item.updated_at,
           sync_item.deleted,
           sync_item.device_id,
           sync_item.operation_id
      from jsonb_to_recordset(p_records) as sync_item(
          entity_type text,
          record_id text,
          payload jsonb,
          updated_at bigint,
          deleted boolean,
          device_id text,
          operation_id text
      )
    on conflict (user_id, entity_type, record_id) do update
       set payload = excluded.payload,
           updated_at = excluded.updated_at,
           deleted = excluded.deleted,
           device_id = excluded.device_id,
           operation_id = excluded.operation_id
     where excluded.updated_at > public.sync_records.updated_at;

    get diagnostics v_row_count = row_count;
    update public.app_licenses
       set offline_valid_until = now() + interval '72 hours',
           updated_at = now()
     where user_id = v_user_id;
    return v_row_count;
end;
$$;

create or replace function public.admin_list_licenses()
returns table (
    user_id uuid,
    device_id text,
    status text,
    trial_used integer,
    trial_limit integer,
    valid_until timestamptz,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = ''
as $$
begin
    if auth.uid() is null or not exists (
        select 1
          from public.app_license_admins as admin
         where admin.user_id = auth.uid()
    ) then
        raise exception using errcode = '42501', message = 'Administrator access required';
    end if;

    return query
    select license.user_id,
           license.device_id,
           license.status,
           license.trial_used,
           license.trial_limit,
           license.valid_until,
           license.updated_at
      from public.app_licenses as license
     order by license.updated_at desc;
end;
$$;

create or replace function public.admin_set_license_by_device(
    p_device_id text,
    p_status text,
    p_valid_until timestamptz default null,
    p_trial_limit integer default 250,
    p_trial_used integer default 0
)
returns table (
    user_id uuid,
    device_id text,
    status text,
    trial_used integer,
    trial_limit integer,
    valid_until timestamptz,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_license public.app_licenses%rowtype;
begin
    if auth.uid() is null or not exists (
        select 1
          from public.app_license_admins as admin
         where admin.user_id = auth.uid()
    ) then
        raise exception using errcode = '42501', message = 'Administrator access required';
    end if;
    if p_status not in ('trial', 'active', 'expired', 'revoked') then
        raise exception using errcode = '22023', message = 'Invalid license status';
    end if;
    if p_trial_limit <= 0 or p_trial_used < 0
       or (p_status = 'trial' and p_trial_used > p_trial_limit) then
        raise exception using errcode = '22023', message = 'Invalid trial counters';
    end if;
    if p_status = 'active' and p_valid_until is not null and p_valid_until <= now() then
        raise exception using errcode = '22023', message = 'Active license expiry must be in the future';
    end if;

    update public.app_licenses as license
       set status = p_status,
           valid_until = p_valid_until,
           trial_limit = case
               when p_status = 'trial' then p_trial_limit
               else greatest(p_trial_limit, license.trial_used)
           end,
           trial_used = case when p_status = 'trial' then p_trial_used else license.trial_used end,
           offline_valid_until = case
               when p_status in ('trial', 'active') then now() + interval '72 hours'
               else now()
           end,
           updated_at = now()
     where license.device_id = p_device_id
     returning * into v_license;

    if not found then
        raise exception using errcode = 'P0002', message = 'No activation record exists for this device';
    end if;

    return query
    select v_license.user_id,
           v_license.device_id,
           v_license.status,
           v_license.trial_used,
           v_license.trial_limit,
           v_license.valid_until,
           v_license.updated_at;
end;
$$;

revoke all on public.app_licenses from anon, authenticated;
revoke all on public.app_license_operations from anon, authenticated;
revoke all on public.app_license_admins from anon, authenticated;
revoke all on public.sync_records from anon, authenticated;
grant select on public.sync_records to authenticated;

revoke all on function public.activation_license(text, uuid) from public, anon;
revoke all on function public.apply_sync_operation(text, text, jsonb) from public, anon;
revoke all on function public.admin_list_licenses() from public, anon;
revoke all on function public.admin_set_license_by_device(text, text, timestamptz, integer, integer)
    from public, anon;

grant execute on function public.activation_license(text, uuid) to authenticated;
grant execute on function public.apply_sync_operation(text, text, jsonb) to authenticated;
grant execute on function public.admin_list_licenses() to authenticated;
grant execute on function public.admin_set_license_by_device(text, text, timestamptz, integer, integer)
    to authenticated;

comment on table public.app_licenses is
    'Server-authoritative activation and trial state, bound to one authenticated user and Android device.';
comment on table public.app_license_operations is
    'Idempotency records for trial operations reported after successful cloud synchronization.';
comment on table public.app_license_admins is
    'Allow-listed Supabase Auth users permitted to manage application licenses.';
comment on table public.sync_records is
    'Private per-user cloud sync log; writes are accepted only through apply_sync_operation.';
