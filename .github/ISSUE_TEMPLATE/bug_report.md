---
name: Bug report
about: Something did not work as expected
title: ""
labels: bug
---

**What I ran**

The exact command(s), e.g. `docker compose up --build` or `bash verify.sh`.

**What I expected**

**What happened**

Paste the output. If it is about a decision (allow/deny), include the output of:

```
curl -s -X POST localhost:8181/v1/data/envoy/authz/allow \
  -H 'content-type: application/json' -d @payload.json
```

**Environment**

- OS:
- Docker version (`docker version`):
- Full Kubernetes path or Docker-only?
