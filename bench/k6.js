import http from 'k6/http';
import { check } from 'k6';
import { Trend, Rate } from 'k6/metrics';

const latency = new Trend('ztrust_latency', true);
const denied = new Rate('ztrust_denied');

const TARGET = __ENV.TARGET || 'http://ztrust-telecom.default.svc.cluster.local:5001/api/nodes';
const MODE = __ENV.MODE || 'static';

export const options = {
  scenarios: {
    steady: {
      executor: 'constant-arrival-rate',
      rate: Number(__ENV.RATE || 50),
      timeUnit: '1s',
      duration: __ENV.DURATION || '60s',
      preAllocatedVUs: 20,
      maxVUs: 100,
    },
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

export default function () {
  const res = http.get(TARGET, { tags: { mode: MODE } });
  latency.add(res.timings.duration);
  denied.add(res.status === 403);
  check(res, {
    'status is 200 or 403': (r) => r.status === 200 || r.status === 403,
  });
}

export function handleSummary(data) {
  return {
    stdout: JSON.stringify({
      mode: MODE,
      latency: data.metrics.ztrust_latency,
      denied_rate: data.metrics.ztrust_denied ? data.metrics.ztrust_denied.values.rate : 0,
    }, null, 2),
  };
}
