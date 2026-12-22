create table users (
  id            bigserial primary key,
  email         text unique not null,
  password_hash text not null,
  created_at    timestamptz not null default now()
);

create table surveys (
  id          bigserial primary key,
  owner_id    bigint not null references users(id) on delete cascade,
  slug        text unique not null,
  title       text not null,
  description text not null default '',
  status      text not null default 'draft',   -- draft | published | closed
  created_at  timestamptz not null default now()
);

create table questions (
  id        bigserial primary key,
  survey_id bigint not null references surveys(id) on delete cascade,
  pos       int  not null,
  kind      text not null,                      -- single | multiple | scale | text
  body      text not null,
  required  boolean not null default false,
  options   text not null default '[]'          -- JSON-массив строк
);

create table responses (
  id            bigserial primary key,
  survey_id     bigint not null references surveys(id) on delete cascade,
  respondent_id bigint,
  submitted_at  timestamptz not null default now()
);

create table answers (
  id          bigserial primary key,
  response_id bigint not null references responses(id) on delete cascade,
  question_id bigint not null references questions(id) on delete cascade,
  value       text not null
);

create table push_subscriptions (
  id       bigserial primary key,
  user_id  bigint not null references users(id) on delete cascade,
  endpoint text unique not null,
  p256dh   text not null,
  auth     text not null
);

create table notifications (
  id         bigserial primary key,
  user_id    bigint not null references users(id) on delete cascade,
  message    text not null,
  url        text not null,
  is_read    boolean not null default false,
  created_at timestamptz not null default now()
);

create index idx_responses_survey on responses(survey_id);
create index idx_answers_question on answers(question_id);
create index idx_answers_response on answers(response_id);
create index idx_notifications_user on notifications(user_id);
