alter table users
    add column active        boolean not null default true,
    -- Part of every login token. Raising it ends all logins made before.
    add column login_version integer not null default 0;
