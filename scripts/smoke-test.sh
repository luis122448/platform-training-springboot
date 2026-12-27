#!/usr/bin/env bash
# End-to-end smoke test for the Platform Training API.
# Requires: curl, jq. Best run against a freshly seeded database (exam attempts are limited).
#   BASE_URL=http://localhost:8082/app-project ./scripts/smoke-test.sh
set -uo pipefail

BASE_URL="${BASE_URL:-http://localhost:8082/app-project}"
COMPANY="${COMPANY:-0000000001}"
PASSWORD="${PASSWORD:-1073741824}"
ORIGIN="${ORIGIN:-http://localhost:4200}"

PASS=0
FAIL=0
ok()   { PASS=$((PASS + 1)); printf '  \033[32mOK\033[0m   %s\n' "$1"; }
ko()   { FAIL=$((FAIL + 1)); printf '  \033[31mFAIL\033[0m %s\n' "$1"; [ -n "${2:-}" ] && printf '       %s\n' "$(echo "$2" | cut -c1-400)"; }
step() { printf '\n== %s\n' "$1"; }
# check "<description>" "<jq boolean expression>" "<json>"
check() { if echo "$3" | jq -e "$2" >/dev/null 2>&1; then ok "$1"; else ko "$1" "$3"; fi; }

TOKEN=""
api() { # api METHOD PATH [JSON_BODY]
  local method="$1" path="$2" body="${3:-}"
  if [ -n "$body" ]; then
    curl -s -X "$method" "$BASE_URL$path" -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d "$body"
  else
    curl -s -X "$method" "$BASE_URL$path" -H "Authorization: Bearer $TOKEN"
  fi
}

login() { # login USER -> sets TOKEN / REFRESH
  local user="$1" res code
  res=$(curl -s "$BASE_URL/auth/login" -H 'Content-Type: application/json' \
    -d "{\"company\":\"$COMPANY\",\"username\":\"$user\",\"password\":\"$PASSWORD\"}")
  check "login $user returns status 1 + verifyCode" '.status == 1 and (.object.verifyCode | length) == 6' "$res"
  code=$(echo "$res" | jq -r '.object.verifyCode')
  res=$(curl -s "$BASE_URL/auth/verify-code" -H 'Content-Type: application/json' \
    -d "{\"company\":\"$COMPANY\",\"username\":\"$user\",\"verifyCode\":\"$code\"}")
  check "verify-code $user returns tokens + metadata" \
    '.status == 1 and (.object.token | length) > 0 and (.object.refreshToken | length) > 0 and .metadata.user.username != null and (.metadata.modules | length) >= 1' "$res"
  check "metadata.user does not leak encode/secretCode" '.metadata.user | has("encode") or has("secretCode") | not' "$res"
  TOKEN=$(echo "$res" | jq -r '.object.token')
  REFRESH=$(echo "$res" | jq -r '.object.refreshToken')
}

step "Health probes (no auth)"
check "liveness UP"  '.status == "UP"' "$(curl -s "$BASE_URL/actuator/health/liveness")"
check "readiness UP" '.status == "UP"' "$(curl -s "$BASE_URL/actuator/health/readiness")"

step "Auth errors"
res=$(curl -s "$BASE_URL/auth/login" -H 'Content-Type: application/json' \
  -d "{\"company\":\"$COMPANY\",\"username\":\"TEST\",\"password\":\"wrong\"}")
check "wrong password -> status -1 with friendly message" '.status == -1 and .message == "Usuario o contraseña incorrectos"' "$res"
res=$(curl -s "$BASE_URL/auth/verify-code" -H 'Content-Type: application/json' \
  -d "{\"company\":\"$COMPANY\",\"username\":\"TEST\",\"verifyCode\":\"000000\"}")
check "wrong verify code -> status -1" '.status == -1 and (.message | test("código"))' "$res"
res=$(curl -s "$BASE_URL/module/by-user")
check "protected endpoint without token -> -401" '.status == -401' "$res"

step "CORS preflight"
hdr=$(curl -s -o /dev/null -D - -X OPTIONS "$BASE_URL/module/by-user" -H "Origin: $ORIGIN" -H 'Access-Control-Request-Method: GET' -H 'Access-Control-Request-Headers: authorization')
if echo "$hdr" | grep -qi "access-control-allow-origin: $ORIGIN"; then ok "preflight allows $ORIGIN"; else ko "preflight allows $ORIGIN" "$hdr"; fi

step "Login TEST (2FA)"
login TEST
TEST_TOKEN="$TOKEN"
TEST_REFRESH="$REFRESH"

step "Modules / courses / classes"
res=$(api GET /module/by-user)
check "module/by-user lists modules" '.status == 1 and (.list | length) >= 1' "$res"
ID_MODULE=$(echo "$res" | jq -r '.list[0].idModule')

res=$(api GET "/module/by-module?idModule=$ID_MODULE")
check "module/by-module returns module + userCourseModelList" \
  '.status == 1 and .object.idModule != null and .object.idUser == 1 and (.object.userCourseModelList | length) >= 1 and (.object | has("advance") and has("finalized"))' "$res"

res=$(api GET "/users-course/by-module?idModule=$ID_MODULE")
check "users-course/by-module has no duplicated courses" '.status == 1 and (.list | length) >= 1 and ((.list | map(.idCourse) | unique | length) == (.list | length))' "$res"
ID_COURSE=$(echo "$res" | jq -r '.list[0].idCourse')

res=$(api GET "/users-course/by-course?idCourse=$ID_COURSE")
check "users-course/by-course returns course detail with classes" '.status == 1 and (.object.userClassModelList | length) > 0' "$res"

res=$(api GET "/users-class/by-course?idCourse=$ID_COURSE")
check "users-class/by-course lists classes ordered by position" '.status == 1 and (.list | length) > 0 and ((.list | map(.position)) == (.list | map(.position) | sort))' "$res"
check "users-class/by-course items include idCourse" "(.list | all(.idCourse == $ID_COURSE))" "$res"
check "users-class/by-course exposes duration (class 3 = 265s)" '([.list[] | select(.idClass == 3)][0].duration == 265) and ([.list[] | select(.typeClass == "TAG")] | all(.duration == null))' "$res"
check "users-class/by-class exposes duration" '.object.duration == 265' "$(api GET '/users-class/by-class?idClass=3')"
ID_CLASS=$(echo "$res" | jq -r '[.list[] | select(.typeClass == "CLASS")][0].idClass')
CLASS_JSON=$(echo "$res" | jq -c "[.list[] | select(.idClass == $ID_CLASS)][0]")

step "Progress update (PUT /users-class): partial watch + resume position"
res=$(api PUT "/users-class?idClass=$ID_CLASS" "{\"idClass\":$ID_CLASS,\"locked\":false,\"begin\":true,\"progress\":true,\"finalized\":false,\"advance\":40,\"requiredTime\":125}")
check "PUT saves advance=40 and requiredTime=125" '.status == 1 and .object.advance == 40 and .object.requiredTime == 125 and .object.finalized == false' "$res"
res=$(api PUT "/users-class?idClass=$ID_CLASS" "{\"idClass\":$ID_CLASS,\"locked\":false,\"begin\":true,\"progress\":true,\"finalized\":false,\"advance\":20,\"requiredTime\":60}")
check "advance never decreases, resume position follows player" '.object.advance == 40 and .object.requiredTime == 60' "$res"
res=$(api GET "/users-class/by-class?idClass=$ID_CLASS")
check "GET by-class returns resume data + idCourse" ".status == 1 and .object.advance == 40 and .object.requiredTime == 60 and .object.idCourse == $ID_COURSE" "$res"

step "Progress update (PUT /users-class) video end + extra frontend fields"
body=$(echo "$CLASS_JSON" | jq -c '. + {isShow: true, isComplete: true, currentTimeVideo: "0", commentModelList: [], teacherModel: null, unknownField: 1}')
res=$(api PUT "/users-class?idClass=$ID_CLASS" "$body")
check "PUT users-class persists begin/progress/finalized, advance=100" '.status == 1 and .object.begin == true and .object.progress == true and .object.finalized == true and .object.advance == 100' "$res"
res=$(api GET "/users-class/by-class?idClass=$ID_CLASS")
check "users-class/by-class reflects saved progress" '.status == 1 and .object.finalized == true and .object.teacherModel != null' "$res"
res=$(api GET "/users-course/by-module?idModule=$ID_MODULE")
check "course advance recalculated (> 0)" "[.list[] | select(.idCourse == $ID_COURSE)][0].advance > 0" "$res"

res=$(api POST /users-class/generate-by-course "{\"idCourse\":$ID_COURSE,\"idUser\":1}")
check "POST generate-by-course (JSON body) works" '.status == 1 and (.list | length) > 0' "$res"
res=$(api GET "/users-class/by-class?idClass=$ID_CLASS")
check "generate-by-course is idempotent (progress kept)" '.object.finalized == true' "$res"

step "Friendly not-found messages"
check "module/by-module?idModule=999 -> Spanish message" '.status == -2 and .message == "El módulo solicitado no existe"' "$(api GET '/module/by-module?idModule=999')"
check "users-course/by-course?idCourse=999 -> Spanish message" '.status == -2 and .message == "El curso solicitado no existe"' "$(api GET '/users-course/by-course?idCourse=999')"
check "users-class/by-class?idClass=999 -> Spanish message" '.status == -2 and .message == "La clase solicitada no existe"' "$(api GET '/users-class/by-class?idClass=999')"
check "exam?idExam=999 -> Spanish message" '.status == -2 and .message == "El examen solicitado no existe"' "$(api GET '/exam?idExam=999')"

step "Comments"
res=$(api GET "/class-comment/by-class?idClass=$ID_CLASS")
check "class-comment/by-class lists comments" '.status == 1 and (.list | type) == "array"' "$res"
res=$(api POST "/comment?idCommentRef=0" "{\"idClass\":$ID_CLASS,\"typeComment\":\"QUEST\",\"markdownContent\":\"Smoke test question\"}")
check "POST comment creates it (sequence id returned)" '.status == 1 and .object.idComment > 0' "$res"
check "new comment registerDate has a time part" '(.object.registerDate | type) == "array" and (.object.registerDate | length) >= 5' "$res"
COMMENT_DATE=$(echo "$res" | jq -c '.object.registerDate')
ID_COMMENT=$(echo "$res" | jq -r '.object.idComment')
res=$(api POST "/comment?idCommentRef=$ID_COMMENT" "{\"idClass\":$ID_CLASS,\"typeComment\":\"RESPONSE\",\"markdownContent\":\"Smoke test reply\"}")
check "POST reply" '.status == 1 and .object.idComment > 0' "$res"
res=$(api PUT "/comment?idComment=$ID_COMMENT&likeComment=1&dislikeComment=0" '{}')
check "PUT like" '.status == 1 and .object.likeComment == 1' "$res"
res=$(api PUT "/comment?idComment=$ID_COMMENT" '{"markdownContent":"Smoke test question (edited)"}')
check "PUT edit own comment" '.status == 1 and .object.markdownContent == "Smoke test question (edited)"' "$res"
res=$(api GET "/class-comment/by-class?idClass=$ID_CLASS")
check "comment + reply listed" "[.list[] | select(.idComment == $ID_COMMENT)][0].commentModelList | length == 1" "$res"
res=$(api GET "/class-comment/by-class?idClass=$ID_CLASS")
check "listed comment keeps the same timestamp after reload (needs timestamp column)" "[.list[] | select(.idComment == $ID_COMMENT)][0].registerDate == $COMMENT_DATE" "$res"
res=$(api DELETE "/comment?idComment=$ID_COMMENT")
DELETE_RES="$res"
check "DELETE own comment" '.status == 1' "$DELETE_RES"

step "Comment votes (one per user, toggle)"
res=$(api GET "/class-comment/by-class?idClass=3")
check "every comment and reply carries userVote" '[.list[], .list[].commentModelList[]] | all(has("userVote"))' "$res"
VOTE_ID=$(echo "$res" | jq -r '.list[0].idComment')
LIKES0=$(echo "$res" | jq -r '.list[0].likeComment')
DISLIKES0=$(echo "$res" | jq -r '.list[0].dislikeComment')
res=$(api PUT "/comment/vote?idComment=$VOTE_ID&vote=1")
check "like -> likeComment+1, userVote 1" ".status == 1 and .object.likeComment == $((LIKES0 + 1)) and .object.userVote == 1 and .object.username != null" "$res"
res=$(api PUT "/comment/vote?idComment=$VOTE_ID&vote=1")
check "like again -> back to baseline, userVote 0" ".object.likeComment == $LIKES0 and .object.userVote == 0" "$res"
res=$(api PUT "/comment/vote?idComment=$VOTE_ID&vote=-1")
check "dislike -> dislikeComment+1, userVote -1" ".object.dislikeComment == $((DISLIKES0 + 1)) and .object.likeComment == $LIKES0 and .object.userVote == -1" "$res"
res=$(api PUT "/comment/vote?idComment=$VOTE_ID&vote=1")
check "switch to like -> like+1, dislike back, userVote 1" ".object.likeComment == $((LIKES0 + 1)) and .object.dislikeComment == $DISLIKES0 and .object.userVote == 1" "$res"
res=$(api PUT "/comment?idComment=$VOTE_ID&likeComment=1&dislikeComment=0" '{}')
check "legacy PUT /comment likeComment=1 toggles through the same logic" ".object.likeComment == $LIKES0 and .object.userVote == 0" "$res"
res=$(api PUT "/comment?idComment=$VOTE_ID&likeComment=1&dislikeComment=0" '{}')
check "legacy like again -> userVote 1" ".object.likeComment == $((LIKES0 + 1)) and .object.userVote == 1" "$res"
res=$(api PUT "/comment/vote?idComment=$VOTE_ID&vote=2")
check "invalid vote value rejected" '.status < 0' "$res"
res=$(api GET "/class-comment/by-class?idClass=3")
check "by-class shows TEST userVote 1" "[.list[] | select(.idComment == $VOTE_ID)][0].userVote == 1" "$res"
res=$(api GET "/class-comment/by-class?idClass=$ID_CLASS")
check "deleted comment no longer listed" "[.list[] | select(.idComment == $ID_COMMENT)] | length == 0" "$res"

step "Exam"
res=$(api GET "/exam/by-course?idCourse=$ID_COURSE")
check "exam/by-course" '.status == 1 and .object.idExam != null' "$res"
ID_EXAM=$(echo "$res" | jq -r '.object.idExam')
MAX_ATTEMPTS=$(echo "$res" | jq -r '.object.maxAttempts')
res=$(api GET "/exam?idExam=$ID_EXAM")
check "GET /exam?idExam returns exam metadata" ".status == 1 and .object.idExam == $ID_EXAM and .object.idCourse == $ID_COURSE and .object.courseTitle != null" "$res"

res=$(api GET "/exam/questions?idExam=$ID_EXAM")
check "exam/questions ordered, 5 alternatives, no answer leaked" \
  '.status == 1 and (.list | length) > 0 and ((.list | map(.position)) == (.list | map(.position) | sort)) and (.list | all(has("idAnswer") or has("answer") | not)) and (.list[0].alternatives | length == 5)' "$res"
QUESTIONS=$(echo "$res" | jq -c '.list')

USED=$(api GET "/exam/attempts?idExam=$ID_EXAM" | jq '.list | length')
if [ "$USED" -gt 0 ]; then echo "  (note: user already has $USED attempt(s); pass/fail checks need a fresh DB)"; fi

FAILED_RESULTS=""
if [ "$USED" -lt "$MAX_ATTEMPTS" ]; then
  # Answer everything with alternative 5 (never correct in the seed) -> fail
  wrong=$(echo "$QUESTIONS" | jq -c '{startAt: (now - 300 | todate), answers: map({idQuestion, idAnswer: 5})}')
  res=$(api POST "/exam/submit?idExam=$ID_EXAM" "$wrong")
  check "submit failing attempt -> approved=false with results" '.status == 1 and .object.approved == false and (.object.results | length) > 0 and .object.results[0].idCorrectAnswer != null' "$res"
  FAILED_RESULTS="$res"
  USED=$((USED + 1))
fi
if [ "$USED" -lt "$MAX_ATTEMPTS" ] && [ -n "$FAILED_RESULTS" ]; then
  right=$(echo "$FAILED_RESULTS" | jq -c '{startAt: (now - 120 | todate), answers: (.object.results | map({idQuestion, idAnswer: .idCorrectAnswer}))}')
  res=$(api POST "/exam/submit?idExam=$ID_EXAM" "$right")
  check "submit passing attempt -> approved=true, full score, idCourse" '.status == 1 and .object.idCourse != null and .object.approved == true and .object.score == .object.maxScore and .object.correctAnswers == .object.totalQuestions' "$res"
  USED=$((USED + 1))
fi
while [ "$USED" -lt "$MAX_ATTEMPTS" ]; do
  res=$(api POST "/exam/submit?idExam=$ID_EXAM" '{"answers":[]}')
  check "submit remaining attempt $((USED + 1))" '.status == 1' "$res"
  USED=$((USED + 1))
done
res=$(api POST "/exam/submit?idExam=$ID_EXAM" '{"answers":[]}')
check "attempt over maxAttempts rejected" '.status == -1 and .message == "Has alcanzado el número máximo de intentos"' "$res"
res=$(api GET "/exam/attempts?idExam=$ID_EXAM")
check "exam/attempts: $MAX_ATTEMPTS attempts, newest first, idCourse, no results detail" \
  ".status == 1 and (.list | all(.idCourse == $ID_COURSE)) and (.list | length) == $MAX_ATTEMPTS and (.list | map(.attempt)) == (.list | map(.attempt) | sort | reverse) and (.list | all(has(\"results\") | not))" "$res"

step "Per-user data isolation (ADMIN)"
login ADMIN
res=$(api GET "/users-class/by-class?idClass=$ID_CLASS")
check "ADMIN sees its own (untouched) class progress" '.status == 1 and .object.idUser == 0 and .object.finalized == false' "$res"
res=$(api GET "/exam/attempts?idExam=$ID_EXAM")
check "ADMIN has its own exam attempts" '.status == 1 and (.list | length) < '"$MAX_ATTEMPTS" "$res"
res=$(api GET "/class-comment/by-class?idClass=3")
check "ADMIN sees userVote 0 on TEST-liked comment" "[.list[] | select(.idComment == $VOTE_ID)][0].userVote == 0" "$res"
res=$(api PUT "/comment/vote?idComment=$VOTE_ID&vote=1")
check "ADMIN like counts separately (+1 more)" ".object.likeComment == $((LIKES0 + 2)) and .object.userVote == 1" "$res"
TOKEN="$TEST_TOKEN"
res=$(api GET "/users-class/by-class?idClass=$ID_CLASS")
check "TEST still sees its own progress" '.object.idUser == 1 and .object.finalized == true' "$res"
res=$(api GET "/class-comment/by-class?idClass=3")
check "TEST still sees its own userVote 1, total likes include ADMIN" "[.list[] | select(.idComment == $VOTE_ID)][0] | .userVote == 1 and .likeComment == $((LIKES0 + 2))" "$res"

step "Refresh token"
res=$(curl -s "$BASE_URL/auth/refreshtoken" -H 'Content-Type: application/json' -d "{\"refreshToken\":\"$TEST_REFRESH\"}")
check "POST /auth/refreshtoken returns new tokens" '.status == 1 and (.object.token | length) > 0 and (.object.refreshToken | length) > 0' "$res"
TOKEN=$(echo "$res" | jq -r '.object.token')
check "new access token works" '.status == 1' "$(api GET /module/by-user)"
res=$(curl -s "$BASE_URL/auth/refresh-token" -H 'Content-Type: application/json' -d "{\"refreshToken\":\"$TEST_REFRESH\"}")
check "POST /auth/refresh-token (alias) works" '.status == 1' "$res"
code=$(curl -s -o /tmp/smoke-ref.$$ -w '%{http_code}' "$BASE_URL/auth/refreshtoken" -H 'Content-Type: application/json' -d "{\"refreshToken\":\"$TOKEN\"}")
body=$(cat /tmp/smoke-ref.$$); rm -f /tmp/smoke-ref.$$
[ "$code" = "200" ] && ok "refresh error uses HTTP 200" || ko "refresh error uses HTTP 200" "HTTP $code"
check "access token rejected as refresh token (status < 0, Spanish message)" '.status < 0 and (.message | test("sesión"))' "$body"
res=$(curl -s "$BASE_URL/auth/refreshtoken" -H 'Content-Type: application/json' -d '{"refreshToken":"garbage"}')
check "garbage refresh token -> status < 0" '.status < 0' "$res"

step "Invalid tokens"
code=$(curl -s -o /tmp/smoke-body.$$ -w '%{http_code}' "$BASE_URL/module/by-user" -H 'Authorization: Bearer garbage.token.value')
body=$(cat /tmp/smoke-body.$$); rm -f /tmp/smoke-body.$$
[ "$code" = "401" ] && ok "garbage token -> HTTP 401" || ko "garbage token -> HTTP 401" "HTTP $code"
check "garbage token -> JSON body status -401" '.status == -401' "$body"
code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE_URL/module/by-user" -H "Authorization: Bearer $TEST_REFRESH")
[ "$code" = "401" ] && ok "refresh token rejected as access token (401)" || ko "refresh token rejected as access token (401)" "HTTP $code"

printf '\nPassed: %d  Failed: %d\n' "$PASS" "$FAIL"
[ "$FAIL" -eq 0 ]
