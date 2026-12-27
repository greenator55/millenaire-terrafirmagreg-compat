import gzip,struct,glob,collections,sys,os
def parse(b):
    p=[0]
    def u(f,n):
        v=struct.unpack_from('>'+f,b,p[0])[0]; p[0]+=n; return v
    def s():
        n=u('H',2); v=b[p[0]:p[0]+n].decode('utf8','replace'); p[0]+=n; return v
    def r(t):
        if t in(1,2,3,4,5,6): return u(' bhiqfd'[t],[0,1,2,4,8,4,8][t])
        if t==7: n=u('i',4); p[0]+=n; return n
        if t==8: return s()
        if t==9:
            k=u('b',1); n=u('i',4); return [r(k) for _ in range(n)]
        if t==10:
            d={}
            while True:
                k=u('b',1)
                if k==0: return d
                nm=s(); d[nm]=r(k)
        if t==11: n=u('i',4); p[0]+=4*n; return n
        if t==12: n=u('i',4); p[0]+=8*n; return n
    t=u('b',1); s(); return r(t)
