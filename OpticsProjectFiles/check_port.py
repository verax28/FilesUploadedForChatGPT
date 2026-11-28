import socket, time, sys
for attempt in range(40):
    try:
        s = socket.create_connection(("127.0.0.1", 57660), timeout=1)
        s.close()
        print("open")
        sys.exit(0)
    except Exception:
        time.sleep(0.5)
print("no")
