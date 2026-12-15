import base64
import json
import os
import re
from pathlib import Path
import socket
import struct
import subprocess
import sys
import time
import uuid

BASE = 'http://localhost:' + (sys.argv[1] if len(sys.argv) > 1 else '8080')
RESULTS = []
Path('target').mkdir(exist_ok=True)

def api(method, path, body=None, token=None, expected=200):
    """Run an authenticated JSON request through curl and assert its HTTP status."""
    name = uuid.uuid4().hex
    response_path = Path('target/' + name + '-response.json')
    command = ['curl.exe' if os.name == 'nt' else 'curl', '-L', '-sS', '--max-time', '15', '-X', method, BASE + path,
               '-o', str(response_path), '-w', '%{http_code}']
    if token:
        command += ['-H', 'Authorization: Bearer ' + token]
    if body is not None:
        request_path = Path('target/' + name + '-request.json')
        request_path.write_text(json.dumps(body, ensure_ascii=False), encoding='utf-8')
        command += ['-H', 'Content-Type: application/json', '--data-binary', '@' + str(request_path)]
    status = int(subprocess.check_output(command, text=True))
    raw = response_path.read_text(encoding='utf-8')
    data = json.loads(raw) if raw.strip().startswith('{') else raw
    RESULTS.append({'method': method, 'path': path, 'http': status})
    assert status == expected, (method, path, status, data)
    return data.get('data') if isinstance(data, dict) and 'code' in data else data

class WebSocketClient:
    def __init__(self, token):
        port = int(BASE.rsplit(':', 1)[1])
        self.sock = socket.create_connection(('localhost', port), timeout=10)
        key = base64.b64encode(os.urandom(16)).decode()
        request = (f'GET /api/ws?token={token} HTTP/1.1\r\nHost: localhost:{port}\r\n'
                   f'Upgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: {key}\r\n'
                   'Sec-WebSocket-Version: 13\r\nOrigin: http://localhost:5173\r\n\r\n')
        self.sock.sendall(request.encode())
        header = b''
        while not header.endswith(b'\r\n\r\n'):
            header += self.sock.recv(1)
        assert b' 101 ' in header, header

    def exact(self, count):
        data = b''
        while len(data) < count:
            chunk = self.sock.recv(count - len(data))
            if not chunk:
                raise EOFError('WebSocket closed')
            data += chunk
        return data

    def receive(self):
        first, second = self.exact(2)
        length = second & 127
        if length == 126:
            length = struct.unpack('!H', self.exact(2))[0]
        elif length == 127:
            length = struct.unpack('!Q', self.exact(8))[0]
        payload = self.exact(length)
        return json.loads(payload.decode())

    def until(self, kind, timeout=10):
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            self.sock.settimeout(max(0.1, deadline - time.monotonic()))
            result = self.receive()
            if result['type'] == kind:
                return result
        raise TimeoutError(kind)

    def send(self, data):
        payload = json.dumps(data).encode()
        mask = os.urandom(4)
        self.sock.sendall(bytes([129, 128 | len(payload)]) + mask
                          + bytes(value ^ mask[index % 4] for index, value in enumerate(payload)))

    def close(self):
        self.sock.close()

def setup():
    suffix = uuid.uuid4().hex[:10]
    api('POST', '/api/auth/register', {'username': 'verify' + suffix, 'password': '123456', 'nickname': '测试成员'})
    owner = api('POST', '/api/auth/login', {'username': 'admin', 'password': '123456'})
    member = api('POST', '/api/auth/login', {'username': 'verify' + suffix, 'password': '123456'})
    team = api('POST', '/api/teams', {'teamName': '验收团队' + suffix}, owner['token'])
    api('POST', '/api/teams/join', {'inviteCode': team['inviteCode']}, member['token'])
    project = api('POST', '/api/projects', {'teamId': team['id'], 'projectName': '验收项目', 'description': ''}, owner['token'])
    return owner, member, team, project


def main():
    api('GET', '/swagger-ui.html')
    docs = api('GET', '/v3/api-docs')
    assert 'bearerAuth' in docs['components']['securitySchemes']
    api('GET', '/api/auth/info', expected=401)
    owner, member, team, project = setup()
    owner_token, member_token = owner['token'], member['token']
    info = api('GET', '/api/auth/info', token=owner_token)
    assert len(info['permCodes']) == 18
    api('GET', '/api/users', token=member_token, expected=403)
    api('GET', '/api/logs', token=member_token, expected=403)
    api('GET', '/api/users?keyword=verify&pageNum=1&pageSize=10', token=owner_token)
    api('PUT', f"/api/users/{member['userId']}/status", {'status': 0}, owner_token)
    api('POST', '/api/auth/login', {'username': member['username'], 'password': '123456'}, expected=401)
    api('PUT', f"/api/users/{member['userId']}/status", {'status': 1}, owner_token)
    api('PUT', '/api/auth/password', {'oldPassword': '123456', 'newPassword': '654321'}, member_token)
    api('POST', '/api/auth/login', {'username': member['username'], 'password': '654321'})
    api('PUT', '/api/auth/password', {'oldPassword': '654321', 'newPassword': '123456'}, member_token)
    roles = api('GET', '/api/roles', token=owner_token)
    user_role = next(role for role in roles if role['roleCode'] == 'USER')
    permissions = api('GET', '/api/permissions', token=owner_token)
    role = api('POST', '/api/roles', {'roleCode': 'TEST' + uuid.uuid4().hex[:8], 'roleName': '验收角色'}, owner_token)
    api('PUT', f"/api/roles/{role['id']}", {'roleName': '验收角色已改名'}, owner_token)
    for ids in ([permissions[0]['id']], [permissions[0]['id'], permissions[1]['id']], []):
        api('PUT', f"/api/roles/{role['id']}/permissions", {'permIds': ids}, owner_token)
        actual = next(item for item in api('GET', '/api/roles', token=owner_token) if item['id'] == role['id'])
        assert len(actual['permCodes']) == len(ids)
    for role_id in (role['id'], user_role['id'], role['id'], user_role['id']):
        api('PUT', f"/api/users/{member['userId']}/role", {'roleId': role_id}, owner_token)
    assert api('GET', '/api/auth/info', token=member_token)['roles'] == ['USER']
    api('GET', '/api/teams/my', token=member_token)
    api('PUT', f"/api/teams/{team['id']}", {'teamName': '全量验收团队'}, owner_token)
    new_code = api('POST', f"/api/teams/{team['id']}/invite-code/regenerate", token=owner_token)['inviteCode']
    api('GET', f"/api/teams/{team['id']}/members", token=member_token)
    api('DELETE', f"/api/teams/{team['id']}/members/{member['userId']}", token=owner_token)
    api('POST', '/api/teams/join', {'inviteCode': new_code}, member_token)
    for level in ('MANAGER', 'MEMBER'):
        api('PUT', f"/api/teams/{team['id']}/members/{member['userId']}/level", {'level': level}, owner_token)
    api('POST', '/api/projects', {'teamId': team['id'], 'projectName': '无权限项目'}, member_token, 403)
    api('PUT', f"/api/projects/{project['id']}", {'projectName': '全量验收项目', 'description': None}, owner_token)
    api('GET', f"/api/projects?teamId={team['id']}", token=member_token)
    detail = api('GET', f"/api/projects/{project['id']}", token=member_token)
    assert detail['id'] == project['id'] and detail['description'] is None
    task_body = {'projectId': project['id'], 'title': '最终验收任务', 'description': '任务内容',
                 'assigneeId': member['userId'], 'priority': 2, 'dueTime': '2026-01-01T00:00:00'}
    owner_socket, member_socket, second_member_socket = WebSocketClient(owner_token), WebSocketClient(member_token), WebSocketClient(member_token)
    member_socket.send({'type': 'PING'})
    assert member_socket.until('PONG')['type'] == 'PONG'
    task = api('POST', '/api/tasks', task_body, owner_token)
    assert member_socket.until('TASK_ASSIGNED')['data']['taskId'] == task['id']
    assert second_member_socket.until('TASK_ASSIGNED')['data']['taskId'] == task['id']
    task_body.update(title='最终验收任务已编辑', description=None, dueTime=None)
    updated = api('PUT', f"/api/tasks/{task['id']}", task_body, member_token)
    assert updated['dueTime'] is None and updated['description'] is None
    api('GET', f"/api/tasks?projectId={project['id']}&mine=true&status=TODO", token=member_token)
    api('PUT', f"/api/tasks/{task['id']}/status", {'status': 'DONE'}, member_token, 400)
    for state in ('DOING', 'TODO', 'DOING'):
        api('PUT', f"/api/tasks/{task['id']}/status", {'status': state}, member_token)
    focus = api('POST', '/api/focus/start', {'taskId': task['id'], 'planMinutes': 1}, member_token)
    assert owner_socket.until('FOCUS_STARTED')['data']['userId'] == member['userId']
    api('POST', '/api/focus/start', {'taskId': task['id'], 'planMinutes': 1}, member_token, 400)
    assert api('GET', '/api/focus/my', token=member_token)['ongoing']['id'] == focus['id']
    online = api('GET', f"/api/stats/online?teamId={team['id']}", token=owner_token)
    assert next(item for item in online if item['userId'] == member['userId'])['taskTitle'] == task_body['title']
    assert owner_socket.until('FOCUS_UPDATED', timeout=65)['data']['userId'] == member['userId']
    time.sleep(2)
    ended = api('POST', '/api/focus/finish', {'focusId': focus['id'], 'isCompleted': 1}, member_token)
    assert owner_socket.until('FOCUS_ENDED')['data']['durationSec'] == ended['durationSec']
    api('POST', '/api/focus/finish', {'focusId': focus['id'], 'isCompleted': 1}, member_token)
    api('PUT', f"/api/tasks/{task['id']}/status", {'status': 'DONE'}, member_token)
    assert api('GET', f"/api/tasks?projectId={project['id']}&mine=true&status=DONE", token=member_token)['total'] == 1
    deadline = time.monotonic() + 65
    while True:
        stats = api('GET', f"/api/stats/team?teamId={team['id']}", token=owner_token)
        if sum(item['taskDone'] for item in stats['completionTrend']) == 1:
            break
        assert time.monotonic() < deadline, stats
        time.sleep(1)
    assert stats['completionRate'] == 100 and stats['overdueTasks'] == 0
    rank = api('GET', f"/api/stats/leaderboard?projectId={project['id']}", token=owner_token)
    assert rank[0]['focusSec'] == ended['durationSec']
    # A completed task reassignment must refresh both users' totals.
    task_body['assigneeId'] = owner['userId']
    api('PUT', f"/api/tasks/{task['id']}", task_body, member_token)
    time.sleep(1)
    stats_after_reassign = api('GET', f"/api/stats/team?teamId={team['id']}", token=owner_token)
    assert sum(item['taskDone'] for item in stats_after_reassign['completionTrend']) == 1
    task_body['assigneeId'] = member['userId']
    api('PUT', f"/api/tasks/{task['id']}", task_body, owner_token)
    mine = api('GET', '/api/tasks/mine?status=DONE', token=member_token)
    assert any(item['id'] == task['id'] for item in mine['records'])
    assert api('GET', '/api/notifications/unread-count', token=member_token) > 0
    notices = api('GET', '/api/notifications?unread=true', token=member_token)
    notice_id = notices['records'][0]['id']
    api('PUT', f'/api/notifications/{notice_id}/read', token=member_token)
    api('PUT', '/api/notifications/read-all', token=member_token)
    assert api('GET', '/api/notifications?unread=true', token=member_token)['total'] == 0
    api('GET', '/api/notifications?unread=false', token=member_token)
    logs = api('GET', f"/api/logs?userId={member['userId']}&pageNum=1&pageSize=100", token=owner_token)
    assert logs['total'] > 0 and all(item['userId'] == member['userId'] for item in logs['records'])
    for path in ('/api/tasks', '/api/tasks?projectId=invalid', '/api/tasks?projectId=1&pageNum=0',
                 '/api/stats/team?teamId=invalid', '/api/logs?pageSize=0'):
        api('GET', path, token=owner_token, expected=400)
    member_socket.close()
    members = api('GET', f"/api/teams/{team['id']}/members", token=owner_token)
    assert next(item for item in members if item['userId'] == member['userId'])['online'] is True
    second_member_socket.close()
    assert owner_socket.until('ONLINE_STATUS')['data']['online'] is False
    owner_socket.close()
    api('PUT', f"/api/teams/{team['id']}/transfer", {'userId': member['userId']}, owner_token)
    after_transfer = api('GET', f"/api/teams/{team['id']}/members", token=member_token)
    assert next(item for item in after_transfer if item['userId'] == owner['userId'])['level'] == 'MANAGER'
    archive = api('POST', '/api/projects', {'teamId': team['id'], 'projectName': '归档验收项目'}, member_token)
    api('PUT', f"/api/projects/{archive['id']}/archive", token=member_token)
    assert all(item['id'] != archive['id'] for item in api('GET', f"/api/projects?teamId={team['id']}", token=member_token))
    operations = [(method.upper(), path) for path, definitions in docs['paths'].items()
                  for method in definitions if method in ('get', 'post', 'put', 'delete')]
    for method, path in operations:
        pattern = re.sub(r'\{[^}]+\}', '[^/]+', path)
        covered = any(result['method'] == method
                      and re.fullmatch(pattern, result['path'].split('?')[0]) for result in RESULTS)
        assert covered, ('Missing API coverage', method, path)
    Path('target/final-http-results.json').write_text(json.dumps(RESULTS, ensure_ascii=False, indent=2), encoding='utf-8')
    summary = {'checks': len(RESULTS), 'coveredApiOperations': len(operations), 'teamId': team['id'], 'projectId': project['id'], 'taskId': task['id'],
               'memberId': member['userId'], 'focusSec': ended['durationSec'], 'completionRate': stats['completionRate'],
               'trendDone': 1, 'result': 'passed'}
    Path('target/final-results.json').write_text(json.dumps(summary), encoding='utf-8')
    print(json.dumps(summary, ensure_ascii=False))


if __name__ == '__main__':
    main()
