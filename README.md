# ZTrust — Risk-Adaptive Zero Trust για Cloud-Native Μικροϋπηρεσίες (Java EE)

**Δυναμική εξουσιοδότηση πάνω σε ταυτότητες SPIFFE και mTLS.**

---

## Γιατί υπάρχει αυτό το έργο

Η κλασική υπόθεση του Zero Trust είναι απλή: κάθε αίτημα επαληθεύεται βάσει ταυτότητας,
ανεξάρτητα από το δίκτυο. Στην πράξη, το service mesh (Istio) και οι κρυπτογραφικές
ταυτότητες (SPIFFE/SPIRE) απαντούν με βεβαιότητα σε **μία** ερώτηση: *«ποιος είναι ο καλών;»*.
Δεν απαντούν σε μια δεύτερη, εξίσου κρίσιμη: *«αυτός που καλεί είναι ακόμη αξιόπιστος;»*.

Ένας παραβιασμένος φόρτος εργασίας — ή ένα κλεμμένο πιστοποιητικό — παρουσιάζει μια
**απολύτως έγκυρη** mTLS ταυτότητα. Περνά όλες τις στατικές allow-lists. Το τείχος
της «επαληθευμένης ταυτότητας» είναι, τη στιγμή της επίθεσης, ένα ανοιχτό παράθυρο.

Αυτό το έργο υλοποιεί το κενό: **σήματα χρόνου εκτέλεσης** (Falco/Tetragon, ευπάθειες)
παράγουν ένα **δυναμικό επίπεδο κινδύνου ανά υπηρεσία**, το οποίο τροφοδοτεί σε
πραγματικό χρόνο την απόφαση εξουσιοδότησης μέσω **OPA** και **Envoy**. Με απλά λόγια:
η ίδια έγκυρη ταυτότητα μπορεί τη μία στιγμή να έχει πρόσβαση και την επόμενη να
αποκλείεται — χωρίς νέα πιστοποιητικά, χωρίς αλλαγή στατικής πολιτικής.

> Η εργασία εκπονήθηκε πάνω στην Αρχιτεκτονική Zero-Trust (NIST SP 800-207) και
> αξιολογείται πειραματικά σε σενάρια παραβιασμένου pod, πλευρικής κίνησης και
> κλεμμένου πιστοποιητικού.

---

## Πίνακας περιεχομένων

1. [Η ιδέα σε μία εικόνα](#η-ιδέα-σε-μία-εικόνα)
2. [Αρχιτεκτονική](#αρχιτεκτονική)
3. [Το μοντέλο κινδύνου](#το-μοντέλο-κινδύνου)
4. [Πώς παίρνεται η απόφαση](#πώς-παίρνεται-η-απόφαση)
5. [Συστατικά & δομή του κώδικα](#συστατικά--δομή-του-κώδικα)
6. [Απαιτήσεις εργαλείων](#απαιτήσεις-εργαλείων)
7. [Portable εκτέλεση (παντού)](#portable-εκτέλεση-παντού)
8. [Πλήρες end-to-end (Kubernetes)](#πλήρες-end-to-end-kubernetes)
9. [Διαδραστικό Command Center](#διαδραστικό-command-center)
10. [Σενάρια επίθεσης](#σενάρια-επίθεσης)
11. [Αξιολόγηση & μετρικές](#αξιολόγηση--μετρικές)
12. [Αισθητήρες runtime (Falco/Tetragon)](#αισθητήρες-runtime-falcotetragon)
13. [API του risk engine](#api-του-risk-engine)
14. [Αποτελέσματα επαλήθευσης](#αποτελέσματα-επαλήθευσης)
15. [Συχνές ερωτήσεις / troubleshooting](#συχνές-ερωτήσεις--troubleshooting)
16. [Αναφορές](#αναφορές)

---

## Η ιδέα σε μία εικόνα

```
                    ΣΤΑΤΙΚΟ Zero Trust                    RISK-ADAPTIVE (εδώ)
              ─────────────────────────────      ────────────────────────────────
  απόφαση  =  f(ταυτότητα, πόρος)                 απόφαση = f(ταυτότητα, πόρος, κίνδυνος(t))

  ✓ έγκυρη mTLS  → πάντα 200                        ✓ έγκυρη mTLS & LOW  → 200
  ✗ άγνωστη      → πάντα 403                        ⚠ έγκυρη mTLS & HIGH → 403  ← η διαφορά
                                                    ⚠ έγκυρη & MEDIUM    → μόνο reads
```

Το κρίσιμο σημείο: στο αριστερό μοντέλο ο επιτιθέμενος «δανείζεται» μια έγκυρη
ταυτότητα και περνά. Στο δεξί, η ταυτότητα παραμένει η ίδια, αλλά η **εμπιστοσύνη
επαναξιολογείται συνεχώς** με βάση τη συμπεριφορά του φόρτου.

---

## Αρχιτεκτονική

```
   Falco / Tetragon ─┐
   (runtime alerts)  │        ┌───────────────────────────────┐
   Trivy / Grype  ───┼──────► │   ZTrust Risk Engine          │
   (ευπάθειες)       │        │   (Jakarta EE 10 / WildFly)   │
   manual signals ───┘        │   score 0–100 ανά SPIFFE ID   │
                              └───────────────┬───────────────┘
                                              │ PUT data.ztrust.risk_state  (push)
                                              │ ή GET /v1/risk  (pull, fail-closed)
                                              ▼
   client ──mTLS──► [ Envoy sidecar ] ──ext_authz gRPC──► [ OPA (Rego) ] ──► allow/deny
      (Istio)          PEP (:9191)                    PDP
                                              ▲
                                              │ GET /v1/risk?spiffe_id=... (1η φορά / cache miss)
```

Τρία ξεχωριστά επίπεδα:

- **Data plane** — Envoy sidecars (Istio). Κάθε east-west αίτημα περνά από mTLS και
  από το `ext_authz` filter. Το Envoy είναι ο **PEP** (Policy Enforcement Point).
- **Control plane** — Istiod (διανομή policy/πιστοποιητικών), **SPIRE** (έκδοση SVIDs)
  και **OPA** (ο **PDP** που αξιολογεί το Rego).
- **Risk plane** — το Java EE app. Καταναλώνει σήματα, συνθέτει σκορ, και ενημερώνει
  τον PDP είτε με *push* (`PUT /v1/data/ztrust/risk_state`) είτε αφήνοντας το OPA να
  κάνει *pull*. Αν το risk engine δεν απαντήσει, η απόφαση γίνεται **fail-closed**: HIGH.

Εδώ αξίζει μια διευκρίνιση που συχνά μπερδεύει: το OPA **δεν** καλείται για κάθε
αίτημα στο risk engine. Η ροή είναι: το OPA κοιτά πρώτα το τοπικό `data.ztrust.risk_state`
(το οποίο γεμίζει με push από το risk engine), και **μόνο** αν λείπει κάνει `http.send`
pull με μικρό timeout (150ms) και cache. Έτσι η απόφαση μένει τοπική, γρήγορη, και δεν
μπαίνει το risk engine στο κρίσιμο μονοπάτι κάθε κλήσης.

---

## Το μοντέλο κινδύνου

Το σκορ μιας ταυτότητας εξελίσσεται στον χρόνο με **χρονική απομείωση (decay)** — το
πρόσφατο μετρά περισσότερο:

```
score(t) = clamp( baseRisk + Σ wᵢ · sᵢ · 2^( -(t - tᵢ) / halfLifeᵢ ) , 0, 100 )
```

Συστατικά του μοντέλου (πραγματικά από τον κώδικα, πακέτο `model`/`engine`):

- **`SignalDefaults`** — κατάλογος σημάτων με βάρος/severity ανά τύπο.
- **Per-type half-life** μέσω `RiskProfile`: π.χ. το `credential_theft` «σβήνει» πιο αργά
  από ένα `recon_scan`, γιατί υποδηλώνει σοβαρότερη παραβίαση.
- **`AggregationMode`** — `SUM` (αθροιστικό) ή **`SATURATING`** (φθίνουσες αποδόσεις,
  ώστε πολλά ήπια σήματα να μην κορεσουν τεχνητά το σκορ).
- **Mitigation signals** (αρνητικό βάρος) — μειώνουν τον κίνδυνο (π.χ. μετά από
  επιτυχημένο scan/rotation).
- **`AnomalyDetector`** (EWMA) και **`SignalCorrelator`** (burst correlation) — ενισχύουν
  σήματα που εμφανίζονται μαζί σ' ένα παράθυρο.
- **Quarantine** με cooldown — προσωρινός αποκλεισμός ταυτότητας.

Όρια απόφασης:

| Επίπεδο  | Εύρος σκορ   | Αποτέλεσμα                          |
|----------|--------------|-------------------------------------|
| `LOW`    | `score < 40` | allow (πλήρης πρόσβαση με βάση allow-list) |
| `MEDIUM` | `40 ≤ s < 70`| allow **μόνο reads**· writes → deny |
| `HIGH`   | `score ≥ 70` | deny (fail-closed)                  |

---

## Πώς παίρνεται η απόφαση

Ο πυρήνας ζει στο `authz/AuthzCore.java` και είναι σκόπιμα μικρός και ευανάγνωστος:

```java
public static AuthzDecision decide(String principal, String method, String path,
                                   String level, double score, String sensitivity,
                                   PolicyService policy) {
    if (principal == null || principal.isBlank())
        return AuthzDecision.deny("no workload identity", sensitivity, level, score);
    if (!policy.allows(principal, method, path))
        return AuthzDecision.deny("principal/method/path not allowed", sensitivity, level, score);
    if ("HIGH".equalsIgnoreCase(level))
        return AuthzDecision.deny("risk HIGH", sensitivity, level, score);
    if ("MEDIUM".equalsIgnoreCase(level) && isWrite(method))
        return AuthzDecision.deny("risk MEDIUM: writes denied", sensitivity, level, score);
    return AuthzDecision.allow(sensitivity, level, score);
}
```

Η ίδια λογική υπάρχει και σε **Rego** (`k8s/opa/policy.rego`) για το Envoy ext_authz,
ώστε ο έλεγχος να γίνεται στο mesh χωρίς να αγγίξει ο κώδικας της εφαρμογής. Οι δύο
υλοποιήσεις (Java για live lookup/API) και (Rego για το data plane) μένουν σκόπιμα
σε συμφωνία — και οι δύο καλύπτονται από tests.

---

## Συστατικά & δομή του κώδικα

**110 αρχεία Java**, 15 test classes. Ο risk engine είναι ένα Maven **WAR** (Jakarta EE 10)
που τρέχει σε WildFly 31.

```
src/main/java/org/ztrust/risk/
├─ api/           23 JAX-RS resources (REST endpoints + filters + dashboard + mappers)
├─ authz/         6  AuthzCore, AuthzOptions, CircuitBreaker, risk lookup (cached, short TTL)
├─ engine/        5  RiskEngine, RiskProfiles, AnomalyDetector, SignalCorrelator, RiskExplainer
├─ eval/          5  EvalService (Monte-Carlo), EvalParams, EvalResult, SweepPoint
├─ model/         13 RiskSignal, RiskAssessment, RiskLevel, RiskProfile, VulnerabilityFinding, ...
├─ persistence/   8  Entities + repositories (audit, findings, policy, decisions)
├─ policy/        2  PolicyService, Rule (data-driven allow-list)
├─ schedule/      2  SnapshotTimer (EJB @Schedule)
├─ telecom/       8  SIP, Diameter, MQTT, RTP/SRTP/RTCP, VoLTE state machine, 5G slices
└─ telemetry/     2  gRPC telemetry server
```

### Τι κάνει το κάθε κομμάτι (με λίγα λόγια)

- **`engine`** — Η καρδιά. Κρατά την κατάσταση κινδύνου ανά SPIFFE ID, δέχεται σήματα,
  εφαρμόζει decay/aggregation/anomaly, και παράγει `RiskAssessment` (score + level +
  εξήγηση). Το `RiskExplainer` δίνει **επεξηγησιμότητα**: ποια σήματα και με ποια
  συμβολή διαμόρφωσαν το σκορ.
- **`authz`** — Αποφάσεις. Περιλαμβάνει `CircuitBreaker` και έναν **cached lookup** με
  μικρό TTL: αν το risk engine είναι αργό ή κάτω, ο circuit breaker ανοίγει και η
  απόφαση γίνεται fail-closed αντί να μπλοκάρει το σύστημα.
- **`eval`** — Το πειραματικό κομμάτι: Monte-Carlo προσομοίωση με benign θόρυβο και
  attack bursts, που υπολογίζει containment, MTTD, FPR και κάνει **threshold sweep**.
- **`persistence` + `schedule`** — Durability: JPA entities για audit/decisions/findings,
  και EJB `@Schedule` snapshot. Υπάρχει `StateBootstrap` που επαναφορτώνει την κατάσταση
  στην εκκίνηση.
- **`telecom`** — Το «προστατευόμενο» workload δεν είναι ένα toy. Περιλαμβάνει parsers
  και state machines για SIP, Diameter, MQTT, RTP/SRTP/RTCP, VoLTE και 5G slices — για
  να δείξει ότι το risk plane δουλεύει πάνω σε ένα ρεαλιστικό, multi-protocol backend.
- **`api`** — Όλα τα REST endpoints, security filters (headers, rate limit, API key, CORS),
  το HTML dashboard, και οι mappers που μετατρέπουν Falco/Tetragon events σε σήματα.

```
k8s/                     23 manifests (δες παρακάτω)
telecom/                 ξεχωριστό workload (TelecomServer.java, plain JDK httpserver)
eval/                    run-evaluation, run-simulation (.ps1/.sh)
bench/                   k6 script + run-benchmark
tools/                   ZtrustCtl.java (+ ctl.bat) — CLI
menu.bat / menu.ps1      διαδραστικό Command Center (Windows)
menu.sh                  διαδραστικό Command Center (Linux/macOS/WSL)
Makefile                 ενιαίο entrypoint (cross-platform)
.devcontainer/           μηδέν-εγκατάσταση dev environment
```

---

## Απαιτήσεις εργαλείων

| Εργαλείο | Για τι | Υποχρεωτικό |
|---|---|---|
| Docker | build images / local stack | ✅ |
| kind | τοπικό Kubernetes cluster | ✅ (για k8s mode) |
| kubectl | έλεγχος cluster | ✅ |
| helm | SPIRE, Falco, Tetragon | ✅ |
| istioctl | εγκατάσταση Istio | ✅ |
| JDK 17+ | build | ✅ |
| Maven | build/tests (ή μέσω Docker) | ✅ |
| OPA CLI | policy tests | προαιρετικό |
| k6 | benchmark | προαιρετικό |
| Python 3 | manifest validation | προαιρετικό |

Όλα ελέγχονται/εγκαθίστανται αυτόματα από τα `bootstrap.sh` / `bootstrap.ps1`.

---

## Portable εκτέλεση (παντού)

Το έργο τρέχει σε **Windows / Linux / macOS / WSL / Codespaces** χωρίς αλλαγές.

### 0) Bootstrap — έλεγχος & εγκατάσταση εργαλείων

```bash
bash bootstrap.sh              # Linux / macOS / WSL: ελέγχει και εγκαθιστά ό,τι λείπει
```
```powershell
.\bootstrap.ps1                # Windows: μόνο έλεγχος
.\bootstrap.ps1 -Install       # Windows: auto-install μέσω winget
```

### 1) Χωρίς Kubernetes — μόνο Docker (το πιο γρήγορο)

Σηκώνει **risk engine + OPA + telecom** τοπικά. Ιδανικό για να δεις τη λογική απόφασης
χωρίς cluster. **Απαιτεί μόνο Docker** — τίποτε άλλο:

```bash
run.bat            # Windows
bash run.sh        # Linux / macOS / WSL
# ή χειροκίνητα:
docker compose up --build
```

Αυτό:
- χτίζει και ξεκινά και τα τρία services (με healthcheck-ordered εκκίνηση),
- τρέχει **αυτόματα το demo** των 4 σεναρίων μέσα σε container (δεν χρειάζεται kubectl),
- δείχνει την απόδειξη: η παραβιασμένη ταυτότητα → `403`, η καθαρή → `200`.

Καταλήγει σε:
- Risk engine → `http://localhost:8080/healthz` (dashboard: `/dashboard`)
- OPA → `http://localhost:8181/health`
- Telecom → `http://localhost:5001/healthz`

Αν οι θύρες είναι πιασμένες, το `run.bat`/`run.sh` τις επιλέγει αυτόματα· ή όρισέ τες:
```bash
RISK_PORT=18080 OPA_PORT=18181 TELECOM_PORT=15001 docker compose up --build
```

Το demo είναι επίσης διαθέσιμο ξεχωριστά:
```bash
docker compose --profile demo up --abort-on-container-exit demo
```

### 2) Devcontainer / Codespaces — μηδέν εγκατάσταση

Άνοιξε τον φάκελο σε VS Code → **«Reopen in Container»**, ή άνοιξε GitHub Codespace.
Το `.devcontainer` εγκαθιστά JDK, Maven, Docker-in-Docker, kubectl, helm, kind, istioctl,
OPA και k6 αυτόματα. Μετά: `make kind-up`.

### 3) Πλήρες Kubernetes — ένα entrypoint

```bash
make kind-up      # kind cluster + Istio + SPIRE + images + manifests
make verify       # end-to-end acceptance (14 checks)
make sensors      # Falco (TETRAGON=1 για και Tetragon)
make demo         # 4 σενάρια επίθεσης
make menu         # διαδραστικό Command Center
make clean        # καθαρισμός
```

Σε Windows χωρίς `make`: χρησιμοποίησε `deploy-kind.ps1`, `verify.ps1`, `menu.bat` — ή
`make` μέσα από Git Bash/WSL.

---

## Πλήρες end-to-end (Kubernetes)

```powershell
# Windows
.\deploy-kind.ps1                                        # cluster + Istio + SPIRE + images + manifests
kubectl -n risk port-forward svc/ztrust-risk-java 8090:8080
.\verify.ps1                                             # 14 checks
.\k8s\attacks\run-scenarios.ps1 -Inject
.\eval\run-evaluation.ps1
.\bench\run-benchmark.ps1
```
```bash
# Linux / macOS / WSL
bash deploy-kind.sh
bash verify.sh
bash k8s/attacks/run-scenarios.sh --inject
bash eval/run-evaluation.sh
bash bench/run-benchmark.sh
```

Χωρίς SPIRE/Falco: `.\verify.ps1 -SkipSpire -SkipFalco` ή `SKIP_SPIRE=1 SKIP_FALCO=1 bash verify.sh`.

**Τι στήνει το `deploy-kind`**: φτιάχνει το kind cluster, εγκαθιστά Istio (με τον
ext_authz provider), SPIRE (με trust domain `example.org`), χτίζει και φορτώνει τα
images, και εφαρμόζει όλα τα manifests με τη σειρά.

---

## Διαδραστικό Command Center

Ένα μενού 18 επιλογών με χρώματα, ζωντανό status cluster, risk dashboard με μπάρες και
σενάρια «ένα-προς-ένα»:

```
menu.bat        (Windows)
menu.sh         (Linux/macOS/WSL)
```

Περιλαμβάνει:

- **CLUSTER STATUS** με dots για Risk Engine / Telecom / SPIRE / Falco
- **RISK DASHBOARD** με οπτικές μπάρες (πράσινο/κίτρινο/κόκκινο ανά level)
- **Σενάρια 1–4** ξεχωριστά, ή όλα μαζί, ή **ένα-προς-ένα (DEMO)**
- **FULL SHOW [18]** — εκτελεί αυτόματα ολόκληρη την αφήγηση: reset → 4 σενάρια →
  σκορ που ανεβαίνει βήμα-βήμα → η τελική απόδειξη (attacker 403 vs legit 200)

Το `[18] FULL SHOW` είναι η πιο εύγλωττη επίδειξη: βλέπεις το risk bar να γεμίζει
0 → 86 → 100 καθώς τρέχουν τα σενάρια, και στο τέλος την ίδια ταυτότητα να αποκλείεται
ενώ μια καθαρή ταυτότητα συνεχίζει να περνά.

---

## Σενάρια επίθεσης

Τρέχουν από το pod του «παραβιασμένου» workload (`zt-attacker`), το οποίο χρησιμοποιεί
**έγκυρη** ταυτότητα (`frontend-sa`) — γι' αυτό μόνο το risk-adaptive gate μπορεί να το
σταματήσει.

| # | Σενάριο | ATT&CK | Παρατηρήσιμο | Σήμα |
|---|---------|--------|--------------|------|
| 1 | Παραβιασμένο pod | T1548 | `nsenter`, `capsh` | `privilege_escalation` |
| 2 | Πλευρική κίνηση | T1021/T1570 | `nc`, `socat` | `lateral_movement` |
| 3 | Κλεμμένο πιστοποιητικό | T1552/T1555 | read `/run/secrets` | `credential_theft` |
| 4 | Αναγνώριση | T1046 | `nmap` | `recon_scan` |

Δύο τρόποι:

- **Falco mode** (προεπιλογή) — τρέχουν οι πραγματικές εντολές και ο sensor τις πιάνει.
- **`-Inject` / `--inject`** — επιπλέον POST του σήματος απευθείας, για ντετερμινιστική
  αναπαραγωγή χωρίς τον sensor.

```powershell
.\k8s\attacks\run-scenarios.ps1 -Inject            # όλα
.\k8s\attacks\run-scenarios.ps1 -Inject -Only 2    # μόνο το 2ο
```
```bash
bash k8s/attacks/run-scenarios.sh --inject
bash k8s/attacks/run-scenarios.sh --inject --only 2
```

---

## Αξιολόγηση & μετρικές

Το `EvalService` εκτελεί Monte-Carlo προσομοίωση (benign θόρυβος + attack bursts):

```bash
curl -s -X POST localhost:8080/v1/eval/run -H 'content-type: application/json' \
  -d '{"benign":200,"attack":100,"duration":90,"aggregation":"saturating","quarantine":300}'
```

Παράγει τα τέσσερα ζητούμενα μεγέθη:

- **Containment rate** — ποσοστό επιθέσεων που απορρίπτονται.
- **MTTD / MTTR** — χρόνος από το σήμα έως την πρώτη άρνηση.
- **FPR / FNR** — ψευδώς θετικά/αρνητικά, με **threshold sweep** (containment vs FPR).
- **Overhead** — επιπλέον latency έναντι στατικού Zero Trust (k6: static vs adaptive).

Ενδεικτικά (από πραγματική εκτέλεση, in-cluster): `containment = 1.0`, `mttdMean = 0.0`,
`fpr ≈ 0.20 @ threshold 70` με sweep έως `~0.015 @ threshold 90` (το containment
παραμένει στο 1.0). Αυτό δείχνει ακριβώς το trade-off: ανεβάζοντας το κατώφλι, τα
ψευδώς θετικά πέφτουν χωρίς απώλεια περιορισμού.

---

## Αισθητήρες runtime (Falco/Tetragon)

Η αρχιτεκτονική είναι ανοιχτή σε παραπάνω από έναν sensor· και οι δύο καταλήγουν στο
ίδιο μοντέλο σκορ.

### Falco (ενεργό)
- Εγκατάσταση: helm chart `falcosecurity/falco` (modern_ebpf) + Falcosidekick.
- Custom rules (`k8s/falco/falco-values.yaml`): privilege escalation, lateral movement,
  reconnaissance, SPIFFE credential access.
- Ροή: Falco → Falcosidekick webhook → `POST /v1/signals/falco` → `FalcoMapper`.

Ένα παραδοτέο σημείο που αξίζει προσοχή στην υλοποίηση: το Falco εκπέμπει το label ως
`k8s.pod.label[zt-spiffe]` (bracket syntax). Ο `FalcoMapper` το χειρίζεται **και** με
dot **και** με bracket, ώστε το σήμα να αποδίδεται σωστά στο SPIFFE ID και όχι στο
`.../sa/unknown`.

### Tetragon (εναλλακτικός)
- Εγκατάσταση: helm chart `cilium/tetragon` + `TracingPolicyNamespaced` (`k8s/tetragon/`).
- eBPF policies: `sys_enter_setuid`, `security_capable`, `fd_install`, `tcp_connect`.
- Ροή: Tetragon event → `POST /v1/signals/tetragon` → `TetragonMapper`.

Και οι δύο mappers αποδίδουν το σήμα σε SPIFFE ταυτότητα μέσω του `zt-spiffe` label.

---

## API του risk engine

| Μέθοδος | Διαδρομή | Σκοπός |
|---|---|---|
| `GET` | `/healthz`, `/ready`, `/healthz/detail` | probes / υγεία |
| `GET` | `/v1/risk?spiffe_id=&profile=` | αξιολόγηση (μία ή όλες) |
| `GET` | `/v1/risk/explain`, `/v1/risk/history` | επεξηγησιμότητα / χρονοσειρά |
| `GET` | `/v1/risk/summary`, `POST /v1/risk/batch` | συγκεντρωτικά |
| `POST` | `/v1/signals`, `/v1/signals/batch` | εισαγωγή σημάτων |
| `POST` | `/v1/signals/falco`, `/v1/signals/tetragon` | webhooks αισθητήρων |
| `POST` | `/v1/findings`, `/v1/vulnerabilities` | ευπάθειες |
| `GET`/`DELETE` | `/v1/quarantine[?spiffe_id=]` | καραντίνα |
| `GET` | `/v1/audit`, `/v1/decisions`, `/v1/decision-log` | audit / decisions |
| `CRUD` | `/v1/policy`, `/v1/policy/opa-data` | allow-list + OPA export |
| `POST` | `/v1/authz/check` | Policy Decision API (live) |
| `POST` | `/v1/eval/run` | Monte-Carlo αξιολόγηση |
| `GET` | `/metrics` (Prometheus text), `/v1/metrics` (JSON) | τηλεμετρία |
| `GET` | `/dashboard` | HTML UI |

---

## Αποτελέσματα επαλήθευσης

Επαληθευμένα **live** στο `kind-ztrust-java` (Kubernetes):

| Έλεγχος | Αποτέλεσμα |
|---|---|
| `verify.ps1` / `verify.sh` | **14/14 PASS** (pods+sidecar, STRICT mTLS, SVIDs, OPA provider, Falco, δυναμική απόφαση, healthz) |
| Maven tests | **84/84 PASS** |
| OPA policy tests | **12/12 PASS** |
| YAML manifests | **28/28 parse OK** |
| Σενάρια επίθεσης | **4/4 → HTTP 403** |
| Δυναμική εξουσιοδότηση | legit `200 LOW` / attacker `403 HIGH` |
| Falco (πραγματικός sensor) | `nsenter` → Critical → webhook `POST OK (200)` |
| Monte-Carlo eval | containment **100%**, MTTD **0s**, FPR sweep έως **1.5%** |
| k6 (static vs adaptive) | in-cluster, p95 ≈ 207ms / p99 ≈ 713ms |

Το πιο σημαντικό: η **ίδια έγκυρη ταυτότητα** (`frontend-sa`) αποκλείεται (403) όταν το
σκορ της περάσει σε HIGH, ενώ η καθαρή ταυτότητα (`telecom-client`) συνεχίζει να περνά (200).

---

## Συχνές ερωτήσεις / troubleshooting

**Το `verify` δείχνει sidecar «FAIL» αλλά το pod είναι 2/2.**
Το Istio μερικές φορές εκθέτει τον proxy ως `initContainer`. Ο έλεγχος εξετάζει **και**
`containers` **και** `initContainers`, οπότε αν βλέπεις pass είσαι εντάξει. Η πραγματική
απόδειξη ότι ο proxy δουλεύει είναι τα Envoy access logs (`ext_authz_denied`).

**Το injection επιστρέφει 500 αντί για 200.**
Συνήθως είναι mangling του JSON από το shell (PowerShell/kubectl exec quoting). Τα scripts
στέλνουν το body μέσω base64 για να το αποφεύγουν. Αν δεις «Unexpected char», στείλε το
payload με `--data @file`.

**Δεν ανοίγει η θύρα 8080/8181.**
Κάποιο port-forward ή άλλο service τις κρατά. Χρησιμοποίησε τις μεταβλητές
`RISK_PORT/OPA_PORT/TELECOM_PORT` στο compose, ή άλλαξε τη θύρα του port-forward.

**Το SPIRE agent δείχνει 0/1 μετά από restart.**
Μετά από node restart το agent μπορεί να κρατά παλιό SVID. Περίμενε ~1 λεπτό να κάνει
re-attestation, ή κάνε restart το SPIRE server· το agent συνέρχεται μόνο του.

**Θέλω μόνο τη λογική απόφασης χωρίς cluster.**
`docker compose up` σηκώνει risk + OPA + telecom και μπορείς να κάνεις POST σήματα και
να δεις το OPA `allow:false, 403` — χωρίς Istio/SPIRE.

---

## Αναφορές

- NIST SP 800-207 — Zero Trust Architecture
- Istio (service mesh, mTLS, Envoy ext_authz)
- SPIFFE / SPIRE (workload identity, SVIDs)
- Open Policy Agent (Rego, PDP)
- Falco & Tetragon (runtime security, eBPF)
- Jakarta EE 10 / MicroProfile / WildFly 31

---

## Άδεια

Ακαδημαϊκή εργασία — βλ. το repository για όρους χρήσης.

**Συγγραφέας:** ΕΥΑΓΓΕΛΟΣ ΔΗΜΗΤΡΙΑΔΗΣ
