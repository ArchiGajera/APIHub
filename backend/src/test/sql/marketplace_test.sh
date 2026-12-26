#!/bin/sh
# Usage (from backend/, on a migrated scratch database): PSQL="psql ..." sh src/test/sql/marketplace_test.sh
Q=src/main/resources/sql/marketplace_list.sql
$PSQL -q -c "INSERT INTO organizations (name) VALUES ('MktOrg');
 INSERT INTO apis (organization_id,category_id,slug,name,description,status,deleted_at)
 SELECT id,2,v.s,v.n,'rain data',v.st,v.d::timestamptz FROM organizations,
 (VALUES ('m-pub','Alpha','PUBLISHED',NULL),('m-draft','Beta','DRAFT',NULL),('m-del','Gamma','PUBLISHED','2026-01-01')) v(s,n,st,d)
 WHERE organizations.name='MktOrg'"
check() { got=$($PSQL -At -F, -v q="'$2'" -v category=$3 -v sort="'name'" -v page=0 -f $Q | cut -d, -f2)
  [ "$got" = "$4" ] && echo "PASS $1" || echo "FAIL $1: $got"; }
check "only published" "" 0 Alpha
check "search description" RAIN 0 Alpha
check "other category" "" 3 ""
check "wildcard is literal" "%" 0 ""
