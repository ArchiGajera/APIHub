-- KEYS[1] bucket key, ARGV[1] max attempts, ARGV[2] window in seconds.
-- Returns 1 if allowed, 0 if limit exceeded. Runs atomically.
local limit = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local count = redis.call('INCR', KEYS[1])
if count == 1 then
  redis.call('EXPIRE', KEYS[1], window)
end
if count > limit then
  return 0
end
return 1
