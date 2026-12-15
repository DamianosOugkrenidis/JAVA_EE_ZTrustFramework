# Contributing

Thanks for taking a look. This started as an academic project (a thesis on
risk-adaptive Zero Trust), so the code reflects that: pragmatic, test-heavy,
and documented for whoever reads it next. If you want to poke at it, here is
how I work on it.

## Getting set up

The fastest path is Docker only:

```bash
docker compose up --build
```

If you want the full Kubernetes path (Istio + SPIRE + OPA + Falco), run the
bootstrap first and then the deploy scripts:

```bash
bash bootstrap.sh        # checks/installs the tooling
bash deploy-kind.sh
bash verify.sh
```

On Windows the `.ps1`/`.bat` equivalents do the same thing.

## Running tests

```bash
mvn -B test                     # unit tests (engine, policy, authz, eval, ...)
opa test k8s/opa -v             # Rego policy tests
bash verify.sh                  # end-to-end acceptance (needs the cluster up)
```

Please run these before opening a PR. The OPA policy tests are the ones most
likely to catch a regression in the decision logic — they are cheap and fast.

## Code style

- Java: 4-space indent, no tabs. I keep comments sparse; the tests are meant
  to explain behaviour. Don't add a comment that just restates the code.
- Rego: keep the policy readable. If a rule gets complicated, split it.
- Scripts: both `.ps1` and `.sh` should stay in sync. If you change one,
  change the other.

## What I'd like help with

If you are looking for something to do, these are the things I know are still
rough (see `CHANGELOG.md` and the README for context):

- Pushing `RISK` into the decision path more aggressively so OPA does not have
  to fall back to a live pull as often.
- A real `Tetragon` end-to-end test (the manifests are there, the wiring is
  only exercised by hand right now).
- Grafana dashboards for the risk scores and decision logs.

## Reporting issues

Open an issue with what you ran, what you expected, and what happened. If it
is about the decision logic, include the `data.envoy.authz` query output — it
is the fastest way to see why a request was allowed or denied.

## Pull requests

Keep them focused. One change per PR is easier to review than five. If a
change touches the policy *and* the Java decision code, say so in the
description — those two paths are meant to stay in agreement, and that is the
kind of thing worth double-checking.
