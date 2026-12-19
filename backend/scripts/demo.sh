#!/usr/bin/env bash
set -euo pipefail

BASE_URL="http://127.0.0.1:8080"

json_id() {
  python3 -c 'import sys,json; print(json.load(sys.stdin)["id"])'
}

echo "== health =="
curl -s "$BASE_URL/health"
echo

echo "== create V1 =="
V1=$(curl -s -X POST "$BASE_URL/api/v1/vacancies" \
  -H "Content-Type: application/json" \
  -H "X-Role: COMPANY" \
  -H "X-Company-Id: 1" \
  -d '{"title":"Java-разработчик","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000}' | json_id)
echo "V1=$V1"

echo "== create V2 =="
V2=$(curl -s -X POST "$BASE_URL/api/v1/vacancies" \
  -H "Content-Type: application/json" \
  -H "X-Role: COMPANY" \
  -H "X-Company-Id: 2" \
  -d '{"title":"QA-инженер","specialization":"QA","minExperienceYears":2,"salaryBudgetMax":150000}' | json_id)
echo "V2=$V2"

echo "== create K1, K2, K3 =="
K1=$(curl -s -X POST "$BASE_URL/api/v1/candidates" \
  -H "Content-Type: application/json" \
  -H "X-Role: RECRUITER" \
  -d '{"name":"Иван","specialization":"Java","experienceYears":4,"salaryExpectation":180000}' | json_id)
K2=$(curl -s -X POST "$BASE_URL/api/v1/candidates" \
  -H "Content-Type: application/json" \
  -H "X-Role: RECRUITER" \
  -d '{"name":"Анна","specialization":"Java","experienceYears":1,"salaryExpectation":190000}' | json_id)
K3=$(curl -s -X POST "$BASE_URL/api/v1/candidates" \
  -H "Content-Type: application/json" \
  -H "X-Role: RECRUITER" \
  -d '{"name":"Олег","specialization":"QA","experienceYears":1,"salaryExpectation":230000}' | json_id)
echo "K1=$K1 K2=$K2 K3=$K3"

echo "== matches V1 =="
curl -s "$BASE_URL/api/v1/vacancies/$V1/matches" -H "X-Role: RECRUITER"
echo

echo "== propose K1 =="
A1=$(curl -s -X POST "$BASE_URL/api/v1/applications" \
  -H "Content-Type: application/json" \
  -H "X-Role: RECRUITER" \
  -d "{\"vacancyId\":$V1,\"candidateId\":$K1}" | json_id)
echo "A1=$A1"

echo "== accept =="
curl -s -X POST "$BASE_URL/api/v1/applications/$A1/accept" \
  -H "X-Role: COMPANY" -H "X-Company-Id: 1"
echo

echo "== confirm offer =="
curl -s -X POST "$BASE_URL/api/v1/applications/$A1/confirm-offer" \
  -H "X-Role: COMPANY" -H "X-Company-Id: 1"
echo

echo "== relocation =="
curl -s "$BASE_URL/api/v1/applications/$A1/relocation" -H "X-Role: RECRUITER"
echo

echo "== start =="
curl -s -X POST "$BASE_URL/api/v1/applications/$A1/start" -H "X-Role: RECRUITER"
echo

echo "== close vacancy =="
curl -s -X POST "$BASE_URL/api/v1/vacancies/$V1/close" -H "X-Role: RECRUITER"
echo

echo "== history =="
curl -s "$BASE_URL/api/v1/applications/$A1/history" -H "X-Role: RECRUITER"
echo

echo "== analytics =="
curl -s "$BASE_URL/api/v1/analytics/summary" -H "X-Role: RECRUITER"
echo