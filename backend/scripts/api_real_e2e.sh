#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8084/api/v1}"
TMP_DIR="$(mktemp -d)"
HTTP_CODE=""
HTTP_BODY=""

cleanup() {
  rm -rf "$TMP_DIR"
}
trap cleanup EXIT

log() {
  printf '\n[%s] %s\n' "$(date '+%H:%M:%S')" "$1"
}

fail() {
  echo ""
  echo "FAILED: $1"
  if [[ -n "$HTTP_CODE" ]]; then
    echo "HTTP status: $HTTP_CODE"
  fi
  if [[ -n "$HTTP_BODY" ]]; then
    echo "Response body:"
    echo "$HTTP_BODY"
  fi
  exit 1
}

request() {
  local method="$1"
  local path="$2"
  local token="${3:-}"
  shift 3

  local response_file="$TMP_DIR/resp.json"
  local -a cmd=(curl -sS -o "$response_file" -w "%{http_code}" -X "$method" "$BASE_URL$path" -H "Accept: application/json")
  if [[ -n "$token" ]]; then
    cmd+=(-H "Authorization: Bearer $token")
  fi
  cmd+=("$@")

  HTTP_CODE="$("${cmd[@]}")"
  HTTP_BODY="$(cat "$response_file")"
}

request_json() {
  local method="$1"
  local path="$2"
  local token="$3"
  local json_payload="$4"
  request "$method" "$path" "$token" -H "Content-Type: application/json" --data "$json_payload"
}

request_multipart() {
  local method="$1"
  local path="$2"
  local token="$3"
  shift 3
  request "$method" "$path" "$token" "$@"
}

request_binary() {
  local method="$1"
  local path="$2"
  local token="$3"
  local out_file="$4"

  local -a cmd=(curl -sS -o "$out_file" -w "%{http_code}" -X "$method" "$BASE_URL$path")
  if [[ -n "$token" ]]; then
    cmd+=(-H "Authorization: Bearer $token")
  fi
  HTTP_CODE="$("${cmd[@]}")"
  HTTP_BODY=""
}

assert_status() {
  local expected="$1"
  if [[ "$HTTP_CODE" != "$expected" ]]; then
    fail "Expected HTTP $expected"
  fi
}

assert_jq() {
  local expr="$1"
  if ! jq -e "$expr" >/dev/null 2>&1 <<<"$HTTP_BODY"; then
    fail "JSON assertion failed: $expr"
  fi
}

json_get() {
  local expr="$1"
  jq -r "$expr" <<<"$HTTP_BODY"
}

assert_file_non_empty() {
  local file="$1"
  if [[ ! -s "$file" ]]; then
    fail "Expected non-empty file: $file"
  fi
}

RUN_ID="$(date +%s)"
TODAY="$(date +%F)"
RV1_DATE="$(date -d '+2 day' +%F)"
RV2_DATE="$(date -d '+3 day' +%F)"

TEACHER_EMAIL="teacher.${RUN_ID}@example.test"
TEACHER_PASS="Teacher!${RUN_ID}"
PARENT1_EMAIL="parent1.${RUN_ID}@example.test"
PARENT1_PASS="Parent1!${RUN_ID}"
PARENT2_EMAIL="parent2.${RUN_ID}@example.test"
PARENT2_PASS="Parent2!${RUN_ID}"

log "AUTH: admin login"
admin_login_payload="$(jq -n --arg email "admin@gmail.com" --arg pass "admin" '{email:$email,motDePasse:$pass}')"
request_json POST /auth/login "" "$admin_login_payload"
assert_status 200
ADMIN_TOKEN="$(json_get '.token')"
[[ -n "$ADMIN_TOKEN" && "$ADMIN_TOKEN" != "null" ]] || fail "Missing admin token"

log "AUTH: forgot-password generic response"
forgot_payload="$(jq -n --arg email "missing.${RUN_ID}@example.test" '{email:$email}')"
request_json POST /auth/forgot-password "" "$forgot_payload"
assert_status 200

log "ENSEIGNANT: create"
teacher_create_payload="$(jq -n \
  --arg nom "Teacher${RUN_ID}" \
  --arg prenom "One" \
  --arg email "$TEACHER_EMAIL" \
  --arg tel "111111111" \
  --arg pass "$TEACHER_PASS" \
  --arg specialite "Math" \
  --arg matricule "ENS-${RUN_ID}" \
  --arg grade "Titulaire" \
  '{nom:$nom,prenom:$prenom,email:$email,telephone:$tel,motDePasse:$pass,specialite:$specialite,matricule:$matricule,grade:$grade}')"
request_json POST /enseignants "$ADMIN_TOKEN" "$teacher_create_payload"
assert_status 201
TEACHER_ID="$(json_get '.id')"

log "ENSEIGNANT: read/list/update/status"
request GET /enseignants "$ADMIN_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${TEACHER_ID})) | length == 1"

request GET "/enseignants/${TEACHER_ID}" "$ADMIN_TOKEN"
assert_status 200

teacher_update_payload="$(jq -n \
  --arg nom "Teacher${RUN_ID}" \
  --arg prenom "OneUpdated" \
  --arg email "$TEACHER_EMAIL" \
  --arg tel "222222222" \
  --arg specialite "Math" \
  --arg matricule "ENS-${RUN_ID}" \
  --arg grade "Senior" \
  '{nom:$nom,prenom:$prenom,email:$email,telephone:$tel,specialite:$specialite,matricule:$matricule,grade:$grade}')"
request_json PUT "/enseignants/${TEACHER_ID}" "$ADMIN_TOKEN" "$teacher_update_payload"
assert_status 200

request_json PATCH "/enseignants/${TEACHER_ID}/status" "$ADMIN_TOKEN" '{"active":false}'
assert_status 200
request_json PATCH "/enseignants/${TEACHER_ID}/status" "$ADMIN_TOKEN" '{"active":true}'
assert_status 200

log "PARENT: create x2"
parent1_create_payload="$(jq -n \
  --arg nom "Parent${RUN_ID}" \
  --arg prenom "One" \
  --arg email "$PARENT1_EMAIL" \
  --arg tel "333333333" \
  --arg pass "$PARENT1_PASS" \
  '{nom:$nom,prenom:$prenom,email:$email,telephone:$tel,motDePasse:$pass}')"
request_json POST /parents "$ADMIN_TOKEN" "$parent1_create_payload"
assert_status 201
PARENT1_ID="$(json_get '.id')"

parent2_create_payload="$(jq -n \
  --arg nom "Parent${RUN_ID}" \
  --arg prenom "Two" \
  --arg email "$PARENT2_EMAIL" \
  --arg tel "444444444" \
  --arg pass "$PARENT2_PASS" \
  '{nom:$nom,prenom:$prenom,email:$email,telephone:$tel,motDePasse:$pass}')"
request_json POST /parents "$ADMIN_TOKEN" "$parent2_create_payload"
assert_status 201
PARENT2_ID="$(json_get '.id')"

log "PARENT: read/update/status"
request GET /parents "$ADMIN_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${PARENT1_ID})) | length == 1"

request GET "/parents/${PARENT1_ID}" "$ADMIN_TOKEN"
assert_status 200

parent1_update_payload="$(jq -n \
  --arg nom "Parent${RUN_ID}" \
  --arg prenom "OneUpdated" \
  --arg email "$PARENT1_EMAIL" \
  --arg tel "555555555" \
  '{nom:$nom,prenom:$prenom,email:$email,telephone:$tel}')"
request_json PUT "/parents/${PARENT1_ID}" "$ADMIN_TOKEN" "$parent1_update_payload"
assert_status 200

request_json PATCH "/parents/${PARENT1_ID}/status" "$ADMIN_TOKEN" '{"active":false}'
assert_status 200
request_json PATCH "/parents/${PARENT1_ID}/status" "$ADMIN_TOKEN" '{"active":true}'
assert_status 200

log "MATIERE: create/update/list"
matiere_create_payload="$(jq -n --arg nom "MATH-${RUN_ID}" --arg niveau "CE2" '{nom:$nom,niveau:$niveau}')"
request_json POST /matieres "$ADMIN_TOKEN" "$matiere_create_payload"
assert_status 201
MATIERE_ID="$(json_get '.id')"

matiere_update_payload="$(jq -n --arg nom "MATH-${RUN_ID}-UPD" --arg niveau "CE2" '{nom:$nom,niveau:$niveau}')"
request_json PUT "/matieres/${MATIERE_ID}" "$ADMIN_TOKEN" "$matiere_update_payload"
assert_status 200

request GET /matieres "$ADMIN_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${MATIERE_ID})) | length == 1"

log "CLASSE: create x2 + assign + reads"
class1_payload="$(jq -n --arg nom "CE2-${RUN_ID}-A" --arg niveau "CE2" --arg annee "2026/2027" --argjson teacher "$TEACHER_ID" '{nom:$nom,niveau:$niveau,anneeScalaire:$annee,enseignantPrincipalId:$teacher}')"
request_json POST /classes "$ADMIN_TOKEN" "$class1_payload"
assert_status 201
CLASS1_ID="$(json_get '.id')"

class2_payload="$(jq -n --arg nom "CE2-${RUN_ID}-B" --arg niveau "CE2" --arg annee "2026/2027" '{nom:$nom,niveau:$niveau,anneeScalaire:$annee}')"
request_json POST /classes "$ADMIN_TOKEN" "$class2_payload"
assert_status 201
CLASS2_ID="$(json_get '.id')"

request_json PUT "/classes/${CLASS2_ID}/enseignant" "$ADMIN_TOKEN" "$(jq -n --argjson enseignantId "$TEACHER_ID" '{enseignantId:$enseignantId}')"
assert_status 200

request GET /classes "$ADMIN_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${CLASS1_ID})) | length == 1"

request GET "/classes/${CLASS1_ID}" "$ADMIN_TOKEN"
assert_status 200

log "ELEVE: create + full mutation path"
eleve_create_payload="$(jq -n \
  --arg nom "Eleve${RUN_ID}" \
  --arg prenom "Alpha" \
  --arg dob "2016-09-01" \
  --arg sexe "M" \
  --arg adresse "Rue Test ${RUN_ID}" \
  --arg matricule "ELV-${RUN_ID}" \
  --argjson classeId "$CLASS1_ID" \
  --argjson parent1 "$PARENT1_ID" \
  '{nom:$nom,prenom:$prenom,dateNaissance:$dob,sexe:$sexe,adresse:$adresse,matricule:$matricule,classeId:$classeId,parentIds:[$parent1]}')"
request_json POST /eleves "$ADMIN_TOKEN" "$eleve_create_payload"
assert_status 201
ELEVE_ID="$(json_get '.id')"

request GET "/eleves?classeId=${CLASS1_ID}" "$ADMIN_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${ELEVE_ID})) | length == 1"

request GET "/eleves/${ELEVE_ID}" "$ADMIN_TOKEN"
assert_status 200

request_json PUT "/eleves/${ELEVE_ID}" "$ADMIN_TOKEN" "$(jq -n \
  --arg nom "Eleve${RUN_ID}" \
  --arg prenom "Alpha" \
  --arg dob "2016-09-01" \
  --arg sexe "M" \
  --arg adresse "Rue Updated ${RUN_ID}" \
  --arg matricule "ELV-${RUN_ID}" \
  --argjson classeId "$CLASS1_ID" \
  '{nom:$nom,prenom:$prenom,dateNaissance:$dob,sexe:$sexe,adresse:$adresse,matricule:$matricule,classeId:$classeId}')"
assert_status 200

request_json POST "/eleves/${ELEVE_ID}/parents" "$ADMIN_TOKEN" "$(jq -n --argjson p1 "$PARENT1_ID" --argjson p2 "$PARENT2_ID" '{parentIds:[$p1,$p2]}')"
assert_status 200

request_json PUT "/eleves/${ELEVE_ID}/classe" "$ADMIN_TOKEN" "$(jq -n --argjson classeId "$CLASS2_ID" '{classeId:$classeId}')"
assert_status 200
request_json PUT "/eleves/${ELEVE_ID}/classe" "$ADMIN_TOKEN" "$(jq -n --argjson classeId "$CLASS1_ID" '{classeId:$classeId}')"
assert_status 200

request DELETE "/classes/${CLASS1_ID}/eleves/${ELEVE_ID}" "$ADMIN_TOKEN"
assert_status 204
request_json POST "/classes/${CLASS1_ID}/eleves" "$ADMIN_TOKEN" "$(jq -n --argjson eleveId "$ELEVE_ID" '{eleveIds:[$eleveId]}')"
assert_status 200

request POST "/parents/${PARENT1_ID}/affecter-eleve/${ELEVE_ID}" "$ADMIN_TOKEN"
assert_status 200

request GET "/parents/${PARENT1_ID}/enfants" "$ADMIN_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${ELEVE_ID})) | length >= 1"

log "EMPLOI DU TEMPS: create/update/read"
slot_create_payload="$(jq -n \
  --arg jour "LUNDI" \
  --arg hd "08:00" \
  --arg hf "09:00" \
  --arg salle "S-101" \
  --argjson classeId "$CLASS1_ID" \
  --argjson matiereId "$MATIERE_ID" \
  --argjson enseignantId "$TEACHER_ID" \
  '{jour:$jour,heureDebut:$hd,heureFin:$hf,salle:$salle,classeId:$classeId,matiereId:$matiereId,enseignantId:$enseignantId}')"
request_json POST /emploi-du-temps "$ADMIN_TOKEN" "$slot_create_payload"
assert_status 201
SLOT_ID="$(json_get '.id')"

request GET "/emploi-du-temps?classeId=${CLASS1_ID}" "$ADMIN_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${SLOT_ID})) | length == 1"

slot_update_payload="$(jq -n \
  --arg jour "LUNDI" \
  --arg hd "08:00" \
  --arg hf "09:00" \
  --arg salle "S-102" \
  --argjson classeId "$CLASS1_ID" \
  --argjson matiereId "$MATIERE_ID" \
  --argjson enseignantId "$TEACHER_ID" \
  '{jour:$jour,heureDebut:$hd,heureFin:$hf,salle:$salle,classeId:$classeId,matiereId:$matiereId,enseignantId:$enseignantId}')"
request_json PUT "/emploi-du-temps/${SLOT_ID}" "$ADMIN_TOKEN" "$slot_update_payload"
assert_status 200

log "AUTH: teacher login"
teacher_login_payload="$(jq -n --arg email "$TEACHER_EMAIL" --arg pass "$TEACHER_PASS" '{email:$email,motDePasse:$pass}')"
request_json POST /auth/login "" "$teacher_login_payload"
assert_status 200
TEACHER_TOKEN="$(json_get '.token')"
[[ -n "$TEACHER_TOKEN" && "$TEACHER_TOKEN" != "null" ]] || fail "Missing teacher token"

log "ROLE GUARD: teacher cannot create class"
request_json POST /classes "$TEACHER_TOKEN" '{"nom":"X"}'
assert_status 403

log "TEACHER: own timetable"
request GET "/emploi-du-temps?enseignantId=${TEACHER_ID}" "$TEACHER_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${SLOT_ID})) | length == 1"

log "NOTES: teacher create/read/update/moyenne/bulletin"
note_create_payload="$(jq -n --argjson eleveId "$ELEVE_ID" --argjson matiereId "$MATIERE_ID" --argjson valeur 15 --argjson coefficient 1 --arg type "CONTROLE" --arg date "$TODAY" '{eleveId:$eleveId,matiereId:$matiereId,valeur:$valeur,coefficient:$coefficient,type:$type,date:$date}')"
request_json POST /notes "$TEACHER_TOKEN" "$note_create_payload"
assert_status 201
NOTE_ID="$(json_get '.id')"

request GET "/notes?classeId=${CLASS1_ID}&matiereId=${MATIERE_ID}" "$TEACHER_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${NOTE_ID})) | length == 1"

note_update_payload="$(jq -n --argjson eleveId "$ELEVE_ID" --argjson matiereId "$MATIERE_ID" --argjson valeur 16 --argjson coefficient 1 --arg type "DEVOIR" --arg date "$TODAY" '{eleveId:$eleveId,matiereId:$matiereId,valeur:$valeur,coefficient:$coefficient,type:$type,date:$date}')"
request_json PUT "/notes/${NOTE_ID}" "$TEACHER_TOKEN" "$note_update_payload"
assert_status 200

request GET "/notes/moyenne/${ELEVE_ID}" "$TEACHER_TOKEN"
assert_status 200
assert_jq '.moyenneGenerale >= 0'

request_binary GET "/notes/bulletin/${ELEVE_ID}" "$TEACHER_TOKEN" "$TMP_DIR/bulletin_teacher.pdf"
assert_status 200
assert_file_non_empty "$TMP_DIR/bulletin_teacher.pdf"

log "ABSENCES: teacher bulkUpsert/read/update/delete + recreate"
absence_create_payload="$(jq -n --argjson classeId "$CLASS1_ID" --arg date "$TODAY" --arg seance "MATIN" --argjson eleveId "$ELEVE_ID" --arg motif "Maladie" '{classeId:$classeId,date:$date,seance:$seance,absents:[{eleveId:$eleveId,motif:$motif}]}')"
request_json POST /absences "$TEACHER_TOKEN" "$absence_create_payload"
assert_status 201
ABSENCE_ID_1="$(json_get '.[0].id')"

request GET "/absences/existing?classeId=${CLASS1_ID}&date=${TODAY}&seance=MATIN" "$TEACHER_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${ABSENCE_ID_1})) | length == 1"

request GET "/absences?classeId=${CLASS1_ID}" "$TEACHER_TOKEN"
assert_status 200

request_json PUT "/absences/${ABSENCE_ID_1}" "$TEACHER_TOKEN" '{"motif":"Raison familiale","seance":"MATIN"}'
assert_status 200

request DELETE "/absences/${ABSENCE_ID_1}" "$TEACHER_TOKEN"
assert_status 204

request_json POST /absences "$TEACHER_TOKEN" "$absence_create_payload"
assert_status 201
ABSENCE_ID_2="$(json_get '.[0].id')"

log "DEVOIRS: teacher create/read/update"
echo "Devoir e2e ${RUN_ID}" > "$TMP_DIR/devoir.txt"
request_multipart POST /devoirs "$TEACHER_TOKEN" \
  -F "titre=Devoir ${RUN_ID}" \
  -F "description=Description ${RUN_ID}" \
  -F "dateRemise=${RV1_DATE}" \
  -F "classeId=${CLASS1_ID}" \
  -F "matiereId=${MATIERE_ID}" \
  -F "fichier=@${TMP_DIR}/devoir.txt"
assert_status 201
DEVOIR_ID="$(json_get '.id')"

request GET /devoirs "$TEACHER_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${DEVOIR_ID})) | length == 1"

request_multipart PUT "/devoirs/${DEVOIR_ID}" "$TEACHER_TOKEN" \
  -F "titre=Devoir ${RUN_ID} MAJ" \
  -F "description=Description mise a jour" \
  -F "dateRemise=${RV2_DATE}" \
  -F "classeId=${CLASS1_ID}" \
  -F "matiereId=${MATIERE_ID}"
assert_status 200

log "ANNONCES: teacher create/read/update"
annonce_create_payload="$(jq -n --arg titre "Annonce ${RUN_ID}" --arg contenu "Contenu ${RUN_ID}" --arg audience "CLASS" --argjson classeId "$CLASS1_ID" '{titre:$titre,contenu:$contenu,audience:$audience,classeId:$classeId}')"
request_json POST /annonces "$TEACHER_TOKEN" "$annonce_create_payload"
assert_status 201
ANNONCE_ID="$(json_get '.id')"

request GET /annonces "$TEACHER_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${ANNONCE_ID})) | length == 1"

annonce_update_payload="$(jq -n --arg titre "Annonce ${RUN_ID} MAJ" --arg contenu "Contenu MAJ ${RUN_ID}" --arg audience "CLASS" --argjson classeId "$CLASS1_ID" '{titre:$titre,contenu:$contenu,audience:$audience,classeId:$classeId}')"
request_json PUT "/annonces/${ANNONCE_ID}" "$TEACHER_TOKEN" "$annonce_update_payload"
assert_status 200

log "MESSAGES: teacher broadcast"
broadcast_payload="$(jq -n --argjson classeId "$CLASS1_ID" --arg contenu "Message classe ${RUN_ID}" '{classeId:$classeId,contenu:$contenu}')"
request_json POST /messages/broadcast "$TEACHER_TOKEN" "$broadcast_payload"
assert_status 200
assert_jq '.sentCount >= 1'

log "AUTH: parent login"
parent_login_payload="$(jq -n --arg email "$PARENT1_EMAIL" --arg pass "$PARENT1_PASS" '{email:$email,motDePasse:$pass}')"
request_json POST /auth/login "" "$parent_login_payload"
assert_status 200
PARENT1_TOKEN="$(json_get '.token')"
[[ -n "$PARENT1_TOKEN" && "$PARENT1_TOKEN" != "null" ]] || fail "Missing parent token"

log "PARENT: role-scoped reads + negatives"
request GET "/parents/${PARENT1_ID}/enfants" "$PARENT1_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${ELEVE_ID})) | length >= 1"

request GET "/parents/${PARENT2_ID}/enfants" "$PARENT1_TOKEN"
assert_status 403

request GET /stats/overview "$PARENT1_TOKEN"
assert_status 403

request_json POST /notes "$PARENT1_TOKEN" "$note_create_payload"
assert_status 403

log "PARENT: notes/absences/devoirs/emploi/annonces"
request GET "/notes?eleveId=${ELEVE_ID}" "$PARENT1_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${NOTE_ID})) | length >= 1"

request GET "/notes/moyenne/${ELEVE_ID}" "$PARENT1_TOKEN"
assert_status 200

request_binary GET "/notes/bulletin/${ELEVE_ID}" "$PARENT1_TOKEN" "$TMP_DIR/bulletin_parent.pdf"
assert_status 200
assert_file_non_empty "$TMP_DIR/bulletin_parent.pdf"

request GET "/absences?eleveId=${ELEVE_ID}" "$PARENT1_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${ABSENCE_ID_2})) | length >= 1"

request GET /devoirs "$PARENT1_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${DEVOIR_ID})) | length >= 1"

request GET "/emploi-du-temps?classeId=${CLASS1_ID}" "$PARENT1_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${SLOT_ID})) | length >= 1"

request GET /annonces "$PARENT1_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${ANNONCE_ID})) | length >= 1"

log "MESSAGES: parent inbox/send/thread constraints"
request GET /messages/inbox "$PARENT1_TOKEN"
assert_status 200
PARENT_INBOX_FIRST_ID="$(json_get 'if length>0 then .[0].id else empty end')"
if [[ -n "$PARENT_INBOX_FIRST_ID" ]]; then
  request_json PATCH "/messages/${PARENT_INBOX_FIRST_ID}/read" "$PARENT1_TOKEN" '{}'
  assert_status 200
fi

parent_to_teacher_payload="$(jq -n --argjson destinataireId "$TEACHER_ID" --arg contenu "Bonjour enseignant ${RUN_ID}" '{destinataireId:$destinataireId,contenu:$contenu}')"
request_json POST /messages "$PARENT1_TOKEN" "$parent_to_teacher_payload"
assert_status 201
PARENT_MESSAGE_ID="$(json_get '.id')"

parent_to_parent_payload="$(jq -n --argjson destinataireId "$PARENT2_ID" --arg contenu "Interdit ${RUN_ID}" '{destinataireId:$destinataireId,contenu:$contenu}')"
request_json POST /messages "$PARENT1_TOKEN" "$parent_to_parent_payload"
assert_status 403

request GET /messages/sent "$PARENT1_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${PARENT_MESSAGE_ID})) | length >= 1"

log "RENDEZVOUS: parent create/delete pending"
rv1_payload="$(jq -n --arg date "$RV1_DATE" --arg heure "10:30" --argjson enseignantId "$TEACHER_ID" '{date:$date,heure:$heure,enseignantId:$enseignantId}')"
request_json POST /rendezvous "$PARENT1_TOKEN" "$rv1_payload"
assert_status 201
RV1_ID="$(json_get '.id')"

request GET /rendezvous "$PARENT1_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${RV1_ID})) | length >= 1"

rv2_payload="$(jq -n --arg date "$RV2_DATE" --arg heure "11:30" --argjson enseignantId "$TEACHER_ID" '{date:$date,heure:$heure,enseignantId:$enseignantId}')"
request_json POST /rendezvous "$PARENT1_TOKEN" "$rv2_payload"
assert_status 201
RV2_ID="$(json_get '.id')"

request DELETE "/rendezvous/${RV2_ID}" "$PARENT1_TOKEN"
assert_status 204

log "TEACHER: message thread + rendezvous status"
request GET /messages/inbox "$TEACHER_TOKEN"
assert_status 200

request GET "/messages/thread/${PARENT1_ID}" "$TEACHER_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${PARENT_MESSAGE_ID})) | length >= 1"

request GET /rendezvous "$TEACHER_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${RV1_ID})) | length >= 1"

request_json PATCH "/rendezvous/${RV1_ID}/status" "$TEACHER_TOKEN" '{"statut":"CONFIRME"}'
assert_status 200

log "PARENT: cannot delete confirmed rendezvous"
request DELETE "/rendezvous/${RV1_ID}" "$PARENT1_TOKEN"
assert_status 409

request GET /rendezvous "$PARENT1_TOKEN"
assert_status 200
assert_jq "map(select(.id == ${RV1_ID} and .statut == \"CONFIRME\")) | length >= 1"

log "ADMIN: stats endpoints"
request GET /stats/overview "$ADMIN_TOKEN"
assert_status 200
assert_jq '.totalEleves >= 1'

request GET /stats/absences "$ADMIN_TOKEN"
assert_status 200
assert_jq '.byClasse != null'

request GET /stats/notes "$ADMIN_TOKEN"
assert_status 200
assert_jq '.distributionByClasse != null'

log "DELETE PATHS: note/devoir/absence/slot/annonce"
request DELETE "/notes/${NOTE_ID}" "$TEACHER_TOKEN"
assert_status 204

request DELETE "/devoirs/${DEVOIR_ID}" "$TEACHER_TOKEN"
assert_status 204

request DELETE "/absences/${ABSENCE_ID_2}" "$TEACHER_TOKEN"
assert_status 204

request DELETE "/emploi-du-temps/${SLOT_ID}" "$ADMIN_TOKEN"
assert_status 204

request DELETE "/annonces/${ANNONCE_ID}" "$TEACHER_TOKEN"
assert_status 204

log "SUCCESS: real API E2E workflow passed"
echo "Run ID: ${RUN_ID}"
echo "Base URL: ${BASE_URL}"
