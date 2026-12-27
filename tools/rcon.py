import socket,struct,sys,time
import os
def run(cmds,host='127.0.0.1',port=int(os.environ.get('RPORT','25598')),pw='localtest',timeout=60):
    s=socket.create_connection((host,port),timeout=timeout); out=[]
    def send(i,t,b): p=struct.pack('<ii',i,t)+b.encode()+b'\0\0'; s.sendall(struct.pack('<i',len(p))+p)
    def recv():
        def n(k):
            b=b''
            while len(b)<k:
                c=s.recv(k-len(b))
                if not c: raise IOError('closed')
                b+=c
            return b
        l=struct.unpack('<i',n(4))[0]; d=n(l); return struct.unpack('<ii',d[:8])[0],d[8:-2].decode('utf8','replace')
    send(1,3,pw)
    if recv()[0]==-1: raise SystemExit('bad password')
    for i,c in enumerate(cmds): send(10+i,2,c); out.append(recv()[1])
    s.close(); return out
if __name__=='__main__':
    for c,o in zip(sys.argv[1:],run(sys.argv[1:])): print('>',c); print(o)
