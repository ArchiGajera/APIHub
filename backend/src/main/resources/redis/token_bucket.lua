-- KEYS[1] bucket, ARGV[1] requests per minute. Returns 1 if allowed, else 0. Runs atomically.
local rate = tonumber(ARGV[1])
local t = redis.call('TIME')
local now = t[1] * 1000 + math.floor(t[2] / 1000)
local b = redis.call('HMGET', KEYS[1], 'tokens', 'at')
local tokens = tonumber(b[1]) or rate
tokens = math.min(rate, tokens + (now - (tonumber(b[2]) or now)) * rate / 60000)
local allowed = 0
if tokens >= 1 then tokens = tokens - 1; allowed = 1 end
redis.call('HSET', KEYS[1], 'tokens', tokens, 'at', now)
redis.call('PEXPIRE', KEYS[1], 120000)
return allowed
