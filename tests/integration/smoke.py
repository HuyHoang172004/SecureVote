"""Foundation contract checks; Python test client, NOT Android or DB verification."""
import argparse
import datetime as dt
import json
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from contextlib import contextmanager
from pathlib import Path

FIXTURE = Path(__file__).resolve().parents[1] / 'fixtures' / 'apdu_vectors.json'
V = json.loads(FIXTURE.read_text(encoding='utf-8'))

class CheckError(Exception):
    pass


def require(condition, message):
    if not condition:
        raise CheckError(message)


def hex_bytes(value, size=None):
    require(isinstance(value, str) and bool(re.fullmatch(r'(?:[0-9A-F]{2})+', value)),
            'Expected nonempty uppercase, even-length hex without spaces')
    result = bytes.fromhex(value)
    require(size is None or len(result) == size, f'Expected {size} bytes, got {len(result)}')
    return result


def parse_response(value):
    b = hex_bytes(value)
    require(len(b) >= 2, 'Response missing status word')
    return b[:-2].hex().upper(), b[-2:].hex().upper()


def echo_apdu(challenge):
    hex_bytes(challenge, 32)
    return '8071000020' + challenge + '20'


def uuid_value(value):
    try:
        uuid.UUID(str(value))
    except (ValueError, TypeError, AttributeError) as exc:
        raise CheckError('Expected a UUID') from exc
    return str(value)


class Client:
    def __init__(self, base, timeout, trace, service):
        parsed = urllib.parse.urlsplit(base)
        require(parsed.scheme in ('http', 'https') and parsed.hostname and not parsed.username
                and not parsed.password and not parsed.query and not parsed.fragment,
                'Base URL must be an HTTP(S) URL without credentials, query or fragment')
        self.base = base.rstrip('/')
        self.timeout = timeout
        self.trace = trace
        self.service = service

    def request(self, method, path, payload=None, status=None):
        request = urllib.request.Request(self.base + path,
            data=None if payload is None else json.dumps(payload).encode(),
            headers={'Accept': 'application/json', 'Content-Type': 'application/json'}, method=method)
        start = time.monotonic()
        try:
            with urllib.request.urlopen(request, timeout=self.timeout) as r:
                code, raw = r.status, r.read(65536)
        except urllib.error.HTTPError as e:
            code, raw = e.code, e.read(65536)
        except (OSError, urllib.error.URLError) as e:
            self.trace.append({'service': self.service, 'method': method, 'path': path,
                               'error': str(e), 'duration_ms': round((time.monotonic()-start)*1000, 2)})
            raise CheckError(f'{self.service} {method} {path}: {e}') from e
        try:
            body = json.loads(raw) if raw else None
        except (ValueError, UnicodeDecodeError):
            body = None
        # This trace is only for the documented DEV endpoints with synthetic data.
        self.trace.append({'service': self.service, 'method': method, 'path': path,
                           'http_status': code, 'duration_ms': round((time.monotonic()-start)*1000, 2),
                           'request': payload, 'response': body})
        good = 200 <= code < 300 if status is None else code == status
        require(good, f'{self.service} {method} {path}: HTTP {code}, expected {status or "2xx"}')
        return body


def field(body, key):
    require(isinstance(body, dict) and key in body, f'Missing JSON field: {key}')
    return body[key]


def path_for(session):
    return '/card-sessions/' + urllib.parse.quote(session, safe='')


@contextmanager
def card_session(bridge):
    s = field(bridge.request('POST', '/card-sessions', {'card_ref': V['card_ref']}), 'card_session_id')
    s = uuid_value(s)
    try:
        yield s
    finally:
        bridge.request('DELETE', path_for(s))


def transmit(bridge, s, command):
    body = bridge.request('POST', path_for(s)+'/apdu', {'command_hex': command})
    return parse_response(field(body, 'response_hex'))


def select_and_read(bridge, s):
    _, sw = transmit(bridge, s, V['commands']['select'])
    require(sw == '9000', f'SELECT SW={sw}')
    data, sw = transmit(bridge, s, V['commands']['version'])
    require((data, sw) == (V['version_hex'], '9000'), f'GET_VERSION: {data}{sw}')
    card_id, sw = transmit(bridge, s, V['commands']['card_id'])
    hex_bytes(card_id, 8)
    require(sw == '9000', f'GET_DEMO_CARD_ID SW={sw}')
    version = '.'.join(str(v) for v in bytes.fromhex(data))
    return card_id, version


def bridge_checks(bridge):
    bridge.request('GET', '/health')
    with card_session(bridge) as s:
        _, sw = transmit(bridge, s, V['negative']['bad_aid']['command'])
        require(sw != '9000', 'Incorrect AID accepted')
        select_and_read(bridge, s)
        data, sw = transmit(bridge, s, V['commands']['echo'])
        require((data, sw) == (V['challenge_hex'], '9000'), 'Fixed ECHO vector mismatch')
        for name, test in V['negative'].items():
            if 'sw' in test:
                _, sw = transmit(bridge, s, test['command'])
                require(sw == test['sw'], f'{name}: SW={sw}, expected {test["sw"]}')
        bridge.request('POST', path_for(s)+'/apdu', {'command_hex': 'NOT_HEX'}, status=422)
        bridge.request('POST', '/card-sessions', {'card_ref': V['card_ref']}, status=409)
    bridge.request('POST', path_for(str(uuid.uuid4()))+'/apdu', {'command_hex': V['commands']['version']}, status=404)


START = '/api/v1/dev/transport/start'
COMPLETE = '/api/v1/dev/transport/complete'


def start_backend(backend, card_id, version):
    response = backend.request('POST', START, {'card_id_hex': card_id, 'applet_version': version}, status=201)
    s = uuid_value(field(response, 'session_id'))
    challenge = field(response, 'challenge_hex')
    hex_bytes(challenge, 32)
    require(field(response, 'status') == 'PENDING', 'Expected PENDING')
    return s, challenge


def complete_backend(backend, s, echo, sw='9000', expected=200):
    response = backend.request('POST', COMPLETE, {'session_id': s, 'echo_hex': echo, 'sw': sw}, status=expected)
    if expected == 200:
        require(field(response, 'session_id') == s, 'Complete response session mismatch')
        require(field(response, 'status') == 'TRANSPORT_OK', 'Expected TRANSPORT_OK')


def backend_checks(backend):
    backend.request('GET', '/health')
    backend.request('POST', START, {'card_id_hex': 'XX', 'applet_version': '1.0.0'}, status=422)
    s, challenge = start_backend(backend, V['example_card_id_hex'], V['applet_version'])
    first = bytes.fromhex(challenge)[0] ^ 1
    wrong = f'{first:02X}' + challenge[2:]
    complete_backend(backend, s, wrong, expected=422)
    complete_backend(backend, s, challenge, sw='6982', expected=422)
    complete_backend(backend, str(uuid.uuid4()), challenge, expected=404)
    complete_backend(backend, s, challenge)
    complete_backend(backend, s, challenge, expected=409)


def integration_round(bridge, backend):
    with card_session(bridge) as cs:
        card_id, version = select_and_read(bridge, cs)
        session, challenge = start_backend(backend, card_id, version)
        echo, sw = transmit(bridge, cs, echo_apdu(challenge))
        require((echo, sw) == (challenge, '9000'), 'Dynamic ECHO mismatch')
        complete_backend(backend, session, echo, sw)
        complete_backend(backend, session, echo, sw, expected=409)
        return {'session_id': session, 'card_id_hex': card_id, 'applet_version': version,
                'challenge_hex': challenge, 'echo_hex': echo, 'status': 'TRANSPORT_OK'}


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--mode', choices=['bridge', 'backend', 'full'], default='full')
    parser.add_argument('--bridge-url', default='http://127.0.0.1:8081')
    parser.add_argument('--backend-url', default='http://127.0.0.1:8000')
    parser.add_argument('--rounds', type=int, default=3)
    parser.add_argument('--timeout', type=float, default=5.0)
    parser.add_argument('--report', type=Path)
    args = parser.parse_args(argv)
    if args.rounds < 1 or args.timeout <= 0:
        parser.error('rounds and timeout must be positive')
    report = {'mode': args.mode, 'created_at_utc': dt.datetime.now(dt.timezone.utc).isoformat(),
              'scope': 'HTTP/APDU contract via Python test client; Android, DB and Applet provenance require separate evidence',
              'backend_only_uses_synthetic_echo': args.mode in ('backend', 'full'), 'checks': [], 'rounds': [], 'trace': [],
              'manual_not_run': ['F-T13 Android', 'F-T14 Android failures', 'F-T15 DB persistence', 'F-T16 Applet provenance']}
    def check(label, fn):
        try:
            fn()
            result = {'test': label, 'result': 'PASS'}
        except (CheckError, OSError, ValueError, TypeError, KeyError) as e:
            result = {'test': label, 'result': 'FAIL', 'message': str(e)}
        report['checks'].append(result)
        print(f'{result["result"]}: {label}' + (f' - {result["message"]}' if 'message' in result else ''))
        return result['result'] == 'PASS'
    try:
        bridge = Client(args.bridge_url, args.timeout, report['trace'], 'bridge')
        backend = Client(args.backend_url, args.timeout, report['trace'], 'backend')
        b = args.mode not in ('bridge', 'full') or check('Bridge contract (F-T01–08)', lambda: bridge_checks(bridge))
        a = args.mode not in ('backend', 'full') or check('Backend contract (F-T09–11; test-client echo)', lambda: backend_checks(backend))
        if args.mode == 'full' and b and a:
            def rounds():
                seen = set()
                for i in range(args.rounds):
                    r = integration_round(bridge, backend)
                    require(r['challenge_hex'] not in seen, 'Challenge repeated across rounds')
                    seen.add(r['challenge_hex'])
                    report['rounds'].append(r)
                    print(f'  Round {i+1}: {r["session_id"]} TRANSPORT_OK')
            check(f'Bridge ↔ Backend via Python client ({args.rounds} rounds; F-T12)', rounds)
        elif args.mode == 'full':
            report['checks'].append({'test': 'F-T12', 'result': 'NOT_RUN', 'message': 'Prerequisite contract check failed'})
    except CheckError as e:
        report['checks'].append({'test':'Configuration','result':'FAIL','message':str(e)})
        print(f'FAIL: {e}')
    passed = bool(report['checks']) and all(c['result'] == 'PASS' for c in report['checks'])
    report['result'] = 'PASS' if passed else 'FAIL'
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(json.dumps(report, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
        print(f'Report: {args.report}')
    print(f'{report["result"]} (selected automated scope only). Android/DB/Applet provenance NOT verified.')
    return 0 if passed else 1


if __name__ == '__main__':
    sys.exit(main())
