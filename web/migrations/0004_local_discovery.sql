DROP TABLE IF EXISTS tv_presence;
DELETE FROM rate_limits WHERE key LIKE 'discovery:%';
