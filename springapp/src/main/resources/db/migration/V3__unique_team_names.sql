-- Bids and history show only a team's name, so two teams cannot share one.
-- If some already do, the newer ones get their number added, such as "RCB (7)".
update team
set name = left(name, 80) || ' (' || id || ')'
where exists (select 1 from team older where lower(older.name) = lower(team.name) and older.id < team.id);

create unique index team_name_key on team (lower(name));
