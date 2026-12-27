"""Where things are on this computer. Set them in tools/local.env (see local.env.example), which is not shared."""
import os
_f=os.path.join(os.path.dirname(os.path.abspath(__file__)),'local.env')
_v=dict(l.strip().split('=',1) for l in open(_f,encoding='utf8') if '=' in l and not l.startswith('#')) if os.path.exists(_f) else {}
_g=lambda k: os.environ.get(k) or _v.get(k,'').strip('"') or k+'_IS_NOT_SET'
WORK,PACK,INSTALL=_g('TFCV_WORK'),_g('TFCV_PACK'),_g('TFCV_INSTALL')
