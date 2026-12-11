"""Minimal RCON client for the dedicated-server smoke test: sends each argument as a command
and prints the server's reply."""
import socket
import struct
import sys


def packet(sock, req_id, kind, body):
    data = struct.pack('<ii', req_id, kind) + body.encode('utf-8') + b'\x00\x00'
    sock.sendall(struct.pack('<i', len(data)) + data)
    length = struct.unpack('<i', sock.recv(4))[0]
    payload = b''
    while len(payload) < length:
        payload += sock.recv(length - len(payload))
    return payload[8:-2].decode('utf-8', 'replace')


def main():
    sock = socket.create_connection(('127.0.0.1', 25575), timeout=30)
    packet(sock, 1, 3, 'test')
    for n, command in enumerate(sys.argv[1:], start=2):
        print(f'> {command}')
        print(packet(sock, n, 2, command))
    sock.close()


if __name__ == '__main__':
    main()
