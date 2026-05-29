import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter, Trend } from 'k6/metrics';

const BASE_URL = (__ENV.BASE_URL || 'http://localhost:8081').replace(/\/$/, '');
const CHAT_ID_START = parseInt(__ENV.CHAT_ID_START || '900000000', 10);
const CHATS_COUNT = parseInt(__ENV.CHATS_COUNT || '1000', 10);
const VUS = parseInt(__ENV.VUS || '16', 10);
const RAMP_UP = __ENV.RAMP_UP || '1m';
const DURATION = __ENV.DURATION || '5m';
const READS_PER_MUTATION = parseInt(__ENV.READS_PER_MUTATION || '100', 10);
const SLEEP_SECONDS = parseFloat(__ENV.SLEEP_SECONDS || '0');

const getLinksDuration = new Trend('get_links_duration', true);
const postLinksDuration = new Trend('post_links_duration', true);
const deleteLinksDuration = new Trend('delete_links_duration', true);

const getLinks200 = new Counter('get_links_200');
const postLinks200 = new Counter('post_links_200');
const deleteLinks200 = new Counter('delete_links_200');
const status4xx = new Counter('status_4xx');
const status500 = new Counter('status_500');
const status502504 = new Counter('status_502_504');
const requestErrors = new Counter('request_errors');

export const options = {
  scenarios: {
    mixed_links_load: {
      executor: 'ramping-vus',
      stages: [
        { duration: RAMP_UP, target: VUS },
        { duration: DURATION, target: VUS },
        { duration: '30s', target: 0 },
      ],
      gracefulRampDown: '30s',
    },
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(50)', 'p(90)', 'p(95)', 'p(99)', 'max'],
  thresholds: {
    http_req_failed: ['rate<0.05'],
    get_links_duration: ['p(99)<2000'],
  },
};

export default function () {
  const chatId = CHAT_ID_START + ((__VU + __ITER) % CHATS_COUNT);

  if (__ITER > 0 && __ITER % READS_PER_MUTATION === 0) {
    mutateLink(chatId);
  } else {
    getLinks(chatId);
  }

  if (SLEEP_SECONDS > 0) {
    sleep(SLEEP_SECONDS);
  }
}

function getLinks(chatId) {
  const response = http.get(`${BASE_URL}/links`, {
    headers: chatHeaders(chatId),
    tags: { endpoint: 'GET /links' },
  });

  getLinksDuration.add(response.timings.duration);
  recordStatus(response, getLinks200);

  check(response, {
    'GET /links returns 200': (r) => r.status === 200,
    'GET /links returns list response': (r) => r.status !== 200 || hasLinksResponseShape(r),
  });
}

function mutateLink(chatId) {
  const link = `https://load-test.local/mutation/chat-${chatId}/vu-${__VU}/iter-${__ITER}`;

  const postResponse = http.post(
    `${BASE_URL}/links`,
    JSON.stringify({ link, tags: [] }),
    {
      headers: jsonHeaders(chatId),
      tags: { endpoint: 'POST /links' },
    },
  );
  postLinksDuration.add(postResponse.timings.duration);
  recordStatus(postResponse, postLinks200);

  check(postResponse, {
    'POST /links returns 200': (r) => r.status === 200,
  });

  if (postResponse.status !== 200) {
    return;
  }

  const deleteResponse = http.del(
    `${BASE_URL}/links`,
    JSON.stringify({ link }),
    {
      headers: jsonHeaders(chatId),
      tags: { endpoint: 'DELETE /links' },
    },
  );
  deleteLinksDuration.add(deleteResponse.timings.duration);
  recordStatus(deleteResponse, deleteLinks200);

  check(deleteResponse, {
    'DELETE /links returns 200': (r) => r.status === 200,
  });
}

function chatHeaders(chatId) {
  return {
    'Tg-Chat-Id': String(chatId),
  };
}

function jsonHeaders(chatId) {
  return {
    ...chatHeaders(chatId),
    'Content-Type': 'application/json',
  };
}

function recordStatus(response, successCounter) {
  if (response.status === 200) {
    successCounter.add(1);
    return;
  }

  requestErrors.add(1);

  if (response.status >= 400 && response.status < 500) {
    status4xx.add(1);
  }
  if (response.status === 500) {
    status500.add(1);
  }
  if (response.status === 502 || response.status === 504) {
    status502504.add(1);
  }
}

function hasLinksResponseShape(response) {
  try {
    const body = response.json();
    return Array.isArray(body.links) && Number.isInteger(body.size);
  } catch (_) {
    return false;
  }
}
