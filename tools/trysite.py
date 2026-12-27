import sys,time; sys.path.insert(0,'tools'); import rcon
t0=time.time(); lim=float(sys.argv[1]); typ=sys.argv[2]; comp=sys.argv[3]
for a in sys.argv[4:]:
    x,z=map(int,a.split(','))
    if time.time()-t0>lim: print('time up before',a); break
    rcon.run([f'forceload add {x-112} {z-112} {x+112} {z+112}'],timeout=100)
    o='';n=0
    while time.time()-t0<lim+25:
        time.sleep(2); o=rcon.run([f'tfcv site {x} {z}']+[f'tfcv site {x+a} {z+b}' for a in(-105,105) for b in(-105,105)],timeout=100)
        if all('void_air' not in q for q in o): break
    y=int(o[0].split()[0][2:]); r=rcon.run([f'millenaire spawn at {x} {y} {z} "{typ}" {comp}'],timeout=110)[0].strip()
    print(a,o[0][:90],'heights',[q.split()[0] for q in o[1:]],'=>',r[:160],round(time.time()-t0))
    if 'No valid' in r or 'fail' in r.lower(): rcon.run([f'forceload remove {x-112} {z-112} {x+112} {z+112}'])
    else: break
