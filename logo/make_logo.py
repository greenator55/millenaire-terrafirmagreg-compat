"""Draws the project's logo as pixel art: a timber-framed house and a grain field on layered rock. Original artwork, no mod textures."""
import math,os,random
from PIL import Image,ImageDraw
N=96; R=random.Random(7); im=Image.new('RGB',(N,N)); d=ImageDraw.Draw(im); px=im.load()
def c(h): return tuple(int(h[i:i+2],16) for i in(1,3,5))
def rect(x0,y0,x1,y1,col): d.rectangle((x0,y0,x1,y1),fill=c(col))
def shade(p,k): return tuple(max(0,min(255,int(v*k))) for v in p)
# sky in flat bands, sun, far hills
for i,col in enumerate(['#1f4e5f','#2b6777','#3f8287','#6fa08f','#a9bd8f','#dccf8f','#f2cf83','#f6bd74']): rect(0,i*8,N,i*8+8,col)
d.ellipse((63,20,81,38),fill=c('#ffe9a8')); d.ellipse((65,22,79,36),fill=c('#fff6d0'))
for x in range(N):
    a=int(46+5*math.sin(x/9.0)+3*math.sin(x/4.3+1)); d.line((x,a,x,64),fill=c('#5d8577'))
    b=int(53+3*math.sin(x/7.0+2)+2*math.sin(x/3.1)); d.line((x,b,x,64),fill=c('#3f6a57'))
# ground: layers of soil and rock with slanted, uneven borders
L=[(61,'#5f8f3e'),(64,'#7a5534'),(70,'#a3673f'),(76,'#8d8f92'),(83,'#6c7480'),(90,'#4b515e')]
for x in range(N):
    for i,(y,col) in enumerate(L):
        w=0 if i==0 else round(1.6*math.sin(x/(6.5+i)+i*1.7)+(x-48)*0.03*(i-1))
        e=N if i==len(L)-1 else L[i+1][0]+8
        for yy in range(y+w,min(N,e)): px[x,yy]=shade(c(col),1+R.choice([-.07,-.03,0,0,0,.03,.06]))
for x in range(0,N): 
    if R.random()<.5: px[x,60]=c('#6fa348')
    if R.random()<.45: px[x,64]=c('#4f7a34')
for x,y,col in((9,80,'#d98e4a'),(11,81,'#f0b06b'),(10,82,'#d98e4a'),(12,79,'#d98e4a'),(70,87,'#59c3a4'),(72,86,'#8fe0c6'),(71,88,'#59c3a4'),(73,88,'#59c3a4'),(43,86,'#e3c75a'),(45,85,'#f6e28d'),(44,87,'#e3c75a'),(85,79,'#d98e4a'),(87,80,'#f0b06b'),(86,81,'#d98e4a'),(27,87,'#59c3a4'),(28,88,'#8fe0c6')): rect(x,y,x+1,y+1,col)
# house: stone footing, plaster walls, timber frame
X0,X1=17,57; rect(X0,38,X1,57,'#eadfc3'); rect(X0,56,X1,60,'#8b8e93')
for x in range(X0,X1+1):
    for y in range(56,61):
        if (x+(y//2%2)*3)%6==0 or y in(58,): px[x,y]=c('#6d7076')
for x in range(X0+1,X1): 
    for y in range(39,56):
        if R.random()<.10: px[x,y]=c('#dccfae')
T='#5a3a22'; H='#7a5232'
for x in(X0,30,43,X1-1): rect(x,38,x+1,56,T); d.line((x,38,x,56),fill=c(H))
rect(X0,38,X1,39,T); rect(X0,47,X1,48,T); rect(X0,55,X1,56,T); d.line((X0,47,X1,47),fill=c(H))
for a,b,s in((19,29,1),(45,55,-1)):
    for i in range(7): x=(a+int(i*1.4)) if s==1 else (b-int(i*1.4)); rect(x,54-i,x+1,54-i,T)
rect(33,46,41,60,T); rect(34,47,40,60,'#8a5a34'); d.line((37,47,37,60),fill=c('#6f4627')); rect(39,54,39,54,'#f0c95b')
for x in(21,47): rect(x,41,x+6,46,T); rect(x+1,42,x+5,45,'#ffd977'); d.line((x+3,42,x+3,45),fill=c(T)); px[x+1,42]=c('#fff2c0'); px[x+4,42]=c('#fff2c0')
# thatched roof and chimney
rect(46,18,52,32,'#7d7f86'); 
for y in range(18,33):
    for x in range(46,53):
        if y%3==0 or (x+(y//3%2)*2)%4==0: px[x,y]=c('#62646b')
rect(45,16,53,18,'#54565d')
for y in range(17,39):
    k=(y-17)/21; l,r=round(37-k*25),round(37+k*25)
    for x in range(l,r+1):
        s=(x*3+y*2)%7; col='#d9a94e' if s<3 else '#c8953c' if s<5 else '#b27f2f'
        if (y-17)%6==5: col='#96682a'
        px[x,y]=c(col)
    for x in(l,l+1,r-1,r): px[x,y]=c('#8a5d25')
rect(35,16,39,17,'#8a5d25'); rect(34,18,40,18,'#6e481c'); rect(12,38,62,38,'#6e481c')
for x,y,r in((49,13,1),(51,11,2),(55,9,3),(61,8,3),(67,8,2),(71,9,1)): d.ellipse((x-r,y-r,x+r,y+r),fill=c('#cfdcd2')); d.ellipse((x-r,y-r,x+r-1,y+r-1),fill=c('#e6eee6') if r>1 else c('#cfdcd2'))
# grain
for back in(1,0):
    for i,x in enumerate(range(65+back*2,92,5)):
        h=13+(i*7+back*3)%5; lean=1 if (i+back)%3 else -1; top=60-h; k=.78 if back else 1
        q=lambda X,Y,col: px.__setitem__((min(X,91),Y),shade(c(col),k))
        for y in range(top,62): q(x+(lean if y<top+4 else 0),y,'#c9a043' if y%4 else '#a8812f')
        for y in range(3): q(x-lean*(2-y//2),56+y-back,'#8f9b3c')
        X=x+lean
        for n in range(7):
            y=top-n+1; q(X,y,'#f3c95a')
            if n<6: q(X-1,y,'#e0a93a' if n%2 else '#f7d774'); q(X+1,y,'#f7d774' if n%2 else '#e0a93a')
        q(X,top-7,'#f7d774'); q(X-1,top-8,'#e9c766'); q(X+1,top-8,'#e9c766')
# frame with cut corners
F=c('#2a1c12'); G=c('#c99a45')
for k,col in((0,F),(1,F),(2,G),(3,F)): d.rectangle((k,k,N-1-k,N-1-k),outline=col)
mask=Image.new('L',(N,N),255); m=ImageDraw.Draw(mask)
for (x,y) in((0,0),(1,0),(0,1),(N-1,0),(N-2,0),(N-1,1),(0,N-1),(1,N-1),(0,N-2),(N-1,N-1),(N-2,N-1),(N-1,N-2)): m.point((x,y),0)
im=im.convert('RGBA'); im.putalpha(mask); o=os.path.dirname(os.path.abspath(__file__))
im.resize((768,768),Image.NEAREST).save(o+'/logo.png')
