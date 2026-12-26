#!/bin/sh
# Usage (from backend/, migrated scratch database): PSQL="psql ..." sh src/test/sql/analytics_test.sh
python3 -c 'q=open("src/main/resources/sql/analytics.sql").read().rstrip()+"\n"
print(open("src/test/sql/analytics_test.psql").read().replace("\\i :file\n",q))' | $PSQL -v ON_ERROR_STOP=1 -At -q | grep -E 'PASS|FAIL'
