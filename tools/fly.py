# explores the way a player does: a moving circle of loaded land, nothing held open. fly.py <x0> <z0> <x1> <z1> <blocks per second> <view distance in chunks> <seconds to watch>
import sys,time; sys.path.insert(0,'tools'); import rcon
def q(c):
    try: return rcon.run([c],timeout=60)[0].strip()
    except Exception as e: return 'ERR '+str(e)
q('tfcv fly '+' '.join(sys.argv[1:7])); t0=time.time(); W=float(sys.argv[7])
while time.time()-t0<W: time.sleep(10); print(round(time.time()-t0),q('tfcv flight'),'|',q('millenaire dev sites').split('\n')[0][:190],flush=True)
print(q('millenaire villages')[:900])
