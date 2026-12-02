"""Offline unit checks of fixtures and integration harness, NOT system tests."""
import unittest
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).resolve().parent / 'integration'))
import smoke


class FixtureTests(unittest.TestCase):
    def test_select(self):
        b = bytes.fromhex(smoke.V['commands']['select'])
        self.assertEqual(b[:5], bytes.fromhex('00A4040006'))
        self.assertEqual(b[5:-1].hex().upper(), smoke.V['aid_hex'])
        self.assertEqual(b[-1], 0)

    def test_echo_vector(self):
        c = smoke.V['challenge_hex']
        self.assertEqual(smoke.hex_bytes(c, 32), bytes(range(32)))
        self.assertEqual(smoke.echo_apdu(c), smoke.V['commands']['echo'])
        self.assertEqual(smoke.parse_response(smoke.V['expected']['echo_response']), (c, '9000'))

    def test_version(self):
        self.assertEqual(smoke.parse_response(smoke.V['expected']['version_response']), ('010000', '9000'))

    def test_id(self):
        data, sw = smoke.parse_response(smoke.V['expected']['example_card_id_response'])
        self.assertEqual(len(smoke.hex_bytes(data)), 8)
        self.assertEqual(sw, '9000')

    def test_reject_bad_hex(self):
        for x in ('Z1', 'aabb', '00 11', '1', '', None):
            with self.subTest(x=x), self.assertRaises(smoke.CheckError):
                smoke.hex_bytes(x)

    def test_reject_short_response(self):
        with self.assertRaises(smoke.CheckError):
            smoke.parse_response('90')

    def test_reject_bad_challenge_length(self):
        with self.assertRaises(smoke.CheckError):
            smoke.echo_apdu('AA' * 31)

    def test_invalid_echo_vector_is_well_formed_short_apdu(self):
        b = bytes.fromhex(smoke.V['negative']['bad_echo_length']['command'])
        self.assertEqual(b[4], 31)
        self.assertEqual(len(b[5:-1]), 31)

    def test_uuid(self):
        self.assertEqual(smoke.uuid_value('550e8400-e29b-41d4-a716-446655440000'), '550e8400-e29b-41d4-a716-446655440000')
        with self.assertRaises(smoke.CheckError):
            smoke.uuid_value('demo')


class TestClientIntegration(unittest.TestCase):
    """Scripted test doubles check harness wiring, not service implementations."""
    class BridgeDouble:
        def __init__(self, wrong_echo=False):
            self.closed = False
            self.wrong_echo = wrong_echo
        def request(self, method, path, payload=None, status=None):
            if method == 'DELETE':
                self.closed = True
                return None
            if path == '/card-sessions':
                return {'card_session_id':'550e8400-e29b-41d4-a716-446655440001'}
            c = payload['command_hex']
            known = {'select':'9000', 'version':'0100009000', 'card_id':'01020304050607089000'}
            for name, resp in known.items():
                if c == smoke.V['commands'][name]:
                    return {'response_hex': resp}
            assert c == smoke.V['commands']['echo'], c
            return {'response_hex': ('FF'*32 if self.wrong_echo else c[10:-2])+'9000'}
    class BackendDouble:
        def __init__(self):
            self.complete_calls = []
        def request(self, method, path, payload=None, status=None):
            s = '550e8400-e29b-41d4-a716-446655440000'
            if path == smoke.START:
                assert payload == {'card_id_hex':smoke.V['example_card_id_hex'], 'applet_version':'1.0.0'}
                return {'session_id':s, 'challenge_hex':smoke.V['challenge_hex'], 'status':'PENDING'}
            assert path == smoke.COMPLETE
            assert payload == {'session_id':s, 'echo_hex':smoke.V['challenge_hex'], 'sw':'9000'}
            self.complete_calls.append(status)
            return {'session_id':s, 'status':'TRANSPORT_OK'} if status == 200 else {'detail':'duplicate'}
    def test_round(self):
        bridge, backend = self.BridgeDouble(), self.BackendDouble()
        result = smoke.integration_round(bridge, backend)
        self.assertEqual(result['status'], 'TRANSPORT_OK')
        self.assertEqual(backend.complete_calls, [200,409])
        self.assertTrue(bridge.closed)
    def test_wrong_echo_aborts_and_closes(self):
        bridge, backend = self.BridgeDouble(True), self.BackendDouble()
        with self.assertRaises(smoke.CheckError):
            smoke.integration_round(bridge, backend)
        self.assertEqual(backend.complete_calls, [])
        self.assertTrue(bridge.closed)

if __name__ == '__main__':
    unittest.main()
