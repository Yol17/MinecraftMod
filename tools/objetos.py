"""Los objetos sueltos en 32 x 32: materiales, comida, herramientas, armaduras y piezas nuevas. Lo llama generar_recursos.py al final, y pisa los dibujos viejos de 16.
Cada función dibuja una cosa con volumen (ver pincel.py) y al final se pasa a píxeles. Pide numpy y scipy."""
from math import sin, cos, pi, tau, hypot
import numpy as np
from pincel import *

QUIT=rampa('2a0f0a','4a1c10','6e2c16','96401c','bd5a26','dc7f3c','f4b06a','ffdca0')
MAD =rampa('24160e','3a2415','553620','74502f','936b42','b08a5a','c9a878')
HIER=rampa('1d2028','343945','505866','707a89','969fac','bcc4cd','e4e9ee')
CUER=rampa('3a2a18','5b4226','7f6038','a5814f','c7a56e','e2c795')
SID =rampa('26150e','43261a','643a22','85522e','a46d3d','c08c54','d9b27c')
OXI =rampa('4a1a0c','74290f','9c3d14','c25a1e','de8136')
PIR =rampa('4a3410','765416','a47a1e','cda02c','ecc74a','fbe488','fffbd4')
BREA=rampa('050508','0d0d14','181822','272735','3d3f54','666c8a','aab4d2')
PIED=rampa('26262a','3d3d42','57575c','747478','929294','b2b2b0')
ALA =rampa('4a1e08','7a3810','ad5a16','d98424','f6ad44','ffd488','fff2cc')
VENA=rampa('22100a','3a1a0e','562812','74381a','8f4c26')
def quitina():
    c=Lienzo()   # tres placas encimadas, de atrás para adelante
    for i,(y,w) in enumerate(((24.5,8.2),(18,10.8),(11,12.2))):
        p=[(16-w,y+1.5),(16-w*.86,y-4.5),(16-w*.4,y-7),(16+w*.4,y-7),(16+w*.86,y-4.5),(16+w,y+1.5),(16+w*.93,y+4.6),(16+w*.62,y+3),(16,y+4.2),(16-w*.62,y+3),(16-w*.93,y+4.6)]
        c.poli(p,QUIT,borde=6,alto=4.5,z=i*3,tono=(ruido(1.6,i+3)-.5)*.1-.05+.1*np.cos((X-16)*.9)*(Y>y-4),brillo=.45,pot=26)
    return c
def gancho():
    c=Lienzo()
    # soga enroscada en el mango
    c.capsula((4.5,27.5),(19.5,12.5),1.5,1.5,MAD,tono=(ruido(1.2,4)-.5)*.2)
    for i in range(6):
        t=.14+i*.085; x,y=4.5+15*t,27.5-15*t; c.capsula((x-1.7,y-1.7),(x+1.7,y+1.7),.95,.95,CUER,z=1.4,tono=.06)
    c.tira([(4.6,27.4),(3,29.2),(5.6,30.3),(8.6,29.4),(10.4,30.2)],[.9]*5,CUER,z=.4)
    c.capsula((18,14),(21.5,10.5),2.3,2.1,HIER,z=1.5,brillo=.3)
    # tres uñas
    c.tira([(20.5,11.5),(17.5,6.5),(12.8,4.3),(9,6.6),(8.6,10.6)],[1.9,1.8,1.6,1.3,.45],HIER,z=1,brillo=.35)
    c.tira([(20.5,11.5),(25.5,14.5),(27.7,19.2),(25.4,23),(21.4,23.4)],[1.9,1.8,1.6,1.3,.45],HIER,z=1,brillo=.25,tono=-.05)
    c.tira([(20.5,11.5),(25,7),(28.4,3.6)],[2.2,1.7,.5],QUIT,z=2.2,brillo=.4)
    return c
def lanza():
    c=Lienzo()
    c.capsula((2.6,29.4),(20,12),1.25,1.25,MAD,tono=(ruido(1.2,5)-.5)*.22)
    c.poli([(18.2,16.8),(15.2,13.8),(19.4,7.2),(30.2,1.8),(24.8,12.6)],QUIT,borde=4.2,alto=3.6,z=1.5,brillo=.45,tono=.04)
    c.capsula((18.8,13.2),(28,4),.7,.3,QUIT,z=5,tono=.25)
    for x,y in((17.2,17.4),(16.2,18.4),(13.6,15.2),(14.6,14.2)): pass
    for i in range(3):
        x,y=16.9-i*1.7,15.1+i*1.7; c.capsula((x-1.9,y-1.9),(x+1.9,y+1.9),.95,.95,CUER,z=3,tono=.05)
    c.tira([(14.2,18.8),(16.2,21.6),(15.2,24.2)],[.8,.7,.4],CUER,z=1)
    return c
def boleadoras():
    c=Lienzo(); n=(16,14.5)
    for i,((x,y),q) in enumerate((((7,7.4),(11.5,8.3)),((25.6,8),(19.8,12.3)),((15.2,25.6),(18.6,20)))):
        c.tira([n,q,(x,y)],[1.0]*3,CUER,tono=.12*np.sin((X+Y)*2.6))
        c.capsula((x,y),(x+.01,y),5.2,5.2,PIED,z=2,tono=(ruido(1.5,i+8)-.5)*.3)
        a=[(x-5,y+1.2),(x-1.8,y+2.4),(x+2,y+1.8),(x+5,y-.4)] if i!=1 else [(x-5,y-.4),(x-2,y+1.6),(x+2,y+2.4),(x+5,y+1.2)]
        c.tira(a,[.85]*4,CUER,z=8,tono=-.02); 
    c.capsula(n,(16.6,15),1.9,1.9,CUER,z=2,tono=.05)
    return c
def siderita():
    c=Lienzo(); p=[(3.4,18.5),(4.6,12.4),(9.6,7),(17,4.6),(24.6,6.6),(29,12.6),(28.6,19.8),(24.4,25.4),(16,27.8),(8,25.4)]
    # corteza oxidada
    c.poli(p,OXI,borde=8,alto=6.5,tono=(ruido(2.4,2)-.5)*.5-.02)
    # fractura: caras planas de siderita fresca, cada una con su luz
    k=(16.8,16.4); b=[(9.2,12.2),(14.6,8.6),(22.2,9.6),(25.4,14.6),(23.6,20.8),(17.2,23.4),(10,20.6)]
    for i,v in enumerate((.86,.74,.5,.32,.24,.42,.66)): c.cara([k,b[i],b[(i+1)%7]],SID,v+(ruido(1.4,20+i)-.5)*.24,z=20)
    return c
def pirita():
    c=Lienzo()
    def cubo(x,y,a,sem):   # isométrico: la pirita cristaliza en cubos con la cara rayada
        h=a*.5; ray=.07*np.sign(np.sin(Y*3.0)); z=y+a
        c.cara([(x,y),(x+a*.95,y+h),(x,y+a),(x-a*.95,y+h)],PIR,.86+.12*((X-x)<-a*.1)*((Y-y)<h*1.0),z=z)
        c.cara([(x-a*.95,y+h),(x,y+a),(x,y+a*2.05),(x-a*.95,y+h+a*1.05)],PIR,.62+ray,z=z)
        c.cara([(x+a*.95,y+h),(x,y+a),(x,y+a*2.05),(x+a*.95,y+h+a*1.05)],PIR,.34+ray,z=z)
    cubo(18.5,2.5,8.6,1); cubo(9.4,12.4,6.8,2); cubo(22.6,16.4,6.2,3); cubo(14.6,20.6,4.4,4)
    return c
def brea():
    c=Lienzo(); k=dict(tono=-.12,brillo=.95,pot=30)
    # mancha espesa que se estira, con burbujas
    c.tira([(6.4,19),(12,14.4),(19.4,13.2),(25.6,17.4)],[4,6.4,6.8,4.4],BREA,**k)
    c.tira([(8,21),(16,20.6),(23.6,20)],[4.4,5.6,4.6],BREA,z=.6,**k)
    c.tira([(9.4,22),(9.2,28.4)],[2.5,1.7],BREA,z=1,**k)
    c.tira([(17.6,23),(17.8,26.4)],[2.6,1.7],BREA,z=1,**k)
    c.tira([(24.4,20),(24.6,29.6)],[2.4,1.6],BREA,z=1,**k)
    for x,y,r in((19.6,11.4,3.3),(11.4,17.4,2.5)): c.capsula((x,y),(x+.1,y),r,r,BREA,z=6,tono=.08,brillo=1.0,pot=22)
    return c
def ala():
    c=Lienzo(); p=[(2.4,29.6),(3.4,22),(8.4,13.4),(16.2,6),(24.4,2.2),(29,2.6),(30,6.6),(27,14),(20.6,21),(12.4,26.4),(6,28.8)]
    c.poli(p,ALA,borde=5,alto=1.6,tono=(ruido(3,3)-.5)*.16+.14+(16-Y+X-16)*.004)
    d=(X-2.4)+(29.6-Y); e=(X-2.4)-(29.6-Y)   # a lo largo y a lo ancho del ala
    q=c.m>=0; ven=((np.abs(e-d*.02)<.75)|(np.abs(e+7-np.abs(d-27)*.22)<.6)|(np.abs(e-7+np.abs(d-27)*.22)<.6)|((np.mod(d+np.abs(e)*.55,6.2)<1.15)&(d>7)))&q
    c.n+=1; c.v[ven]=.72; c.m[ven]=c.mat(VENA); 
    c.tira([(2,30),(3.2,21.6),(8.3,13),(16.1,5.4),(24.4,1.8),(27.4,2)],[1.5,1.3,1.2,1.1,1,.7],VENA,z=5,tono=.12)
    c.cara([(24.6,4),(27.6,3.4),(28,5.6),(25.4,6.4)],VENA,.3,z=9)
    return c

NEGR=rampa('0a0709','170f13','251a1f','372830','4d3a43','6e5661','a08892','d2c0c8')
BRAS=rampa('5a1808','8f2a0a','c84a10','f07c1e','ffb53e','ffe28a','fffbe0')
HUES=rampa('3c2e1e','66523a','937c5a','bda680','dac8a2','efe3c6','fffaea')
CEN =rampa('1f1c1e','363134','544d50','767072','9a9492','c2bcb4','e6e0d4')
AMB =rampa('6a2c04','9a4a06','cc7410','f09c22','ffc04a','ffde8c','fff8dc')
RES =rampa('5c3a06','8e600e','bf8a1e','e2b23a','f6d468','ffeea6','fffbe2')
CARB=rampa('07080c','12141b','1e222c','2e3442','464f62','6e7a94','b4c2dc')
YESO=rampa('6e614c','96886e','bcae92','d8ccb2','eae2cc','f6f1e2','ffffff')
CARN=rampa('3e0a0e','6e141a','9c2226','c23a38','da5c54','ec8a7c','fcc4b4')
ASAD=rampa('24100a','42200f','643418','8a4d24','ae6c36','cc9052','e8bc84')
VERD=rampa('0c1c16','17342a','244e3e','346b54','4c8a6c','76b092','bfe2cc')
CUER_P=rampa('14180e','262e1a','3a4628','54623a','72804e','98a26c','cad09c')
NACR=rampa('4a3038','7c5660','b08e98','d6bcc8','e8dcec','f4f2fc','ffffff')
VIDR=rampa('4a6a78','7a9caa','a2c2ce','c4dee6','deeff4','f0f9fc','ffffff')
VGAS=rampa('3e5212','5e781e','84a22e','a8c648','c8e06c','e4f2a2','fafde0')
SUER=rampa('2a5a1a','3f8226','62aa34','8ace4c','b4e878','d8f8ac','f8ffe8')
SANG=rampa('2e0408','560810','840e18','ae1c22','d03a36','ec746a','ffc4ba')
AGUA=rampa('123644','1d5668','2e7c92','48a2b6','74c6d2','aee4e8','eafcfc')
COBR=rampa('3c1a10','66301c','96492a','c0683e','de8e5c','f2b488','ffe2c8')
OBSI=rampa('08060e','140f20','221a36','352a52','4e4074','7462a2','b8a8de')
MADE=MAD
LILA=rampa('2c0a4a','541a86','8630c0','b456e4','da8af6','f2c4fe','ffffff')
ROJO=rampa('4a0c0c','7c1614','ac2620','d2443a')
PAPE=rampa('8a7450','b49c72','d4c096','e8dab6','f6eed6')
TAPA=rampa('1e0f08','36190c','522a14','70401f','8e5a30','ae7c4a','d2a672')

def bola(c,x,y,r,m,**k): c.capsula((x,y),(x+.01,y),r,r,m,**k)
def grano(e,s,f=.2): return (ruido(e,s)-.5)*f
def grietas(c,m,puntos,ancho=.7,v=.8,z=None):
    """líneas encendidas sobre lo ya dibujado"""
    q=np.zeros((R,R),bool)
    for a,b in zip(puntos,puntos[1:]):
        a,b=np.array(a,float),np.array(b,float); d=b-a; t=np.clip(((X-a[0])*d[0]+(Y-a[1])*d[1])/(d@d+1e-9),0,1); q|=np.hypot(X-a[0]-t*d[0],Y-a[1]-t*d[1])<ancho
    q&=c.m>=0; c.n+=1; c.m[q]=c.mat(m); c.v[q]=v; c.id[q]=c.n
def mango(c,a,b,r=1.25,m=None,sem=5): c.capsula(a,b,r,r,MADE if m is None else m,tono=grano(1.2,sem,.22))
def ataduras(c,x,y,n,m=CUER,l=1.9,z=3):
    for i in range(n): c.capsula((x-l-i*1.7,y-l+i*1.7),(x+l-i*1.7,y+l+i*1.7),.95,.95,m,z=z,tono=.05)

def lingote_resina():
    c=Lienzo(); c.tira([(16,5),(16.4,11),(16.6,18.6),(16.2,21.4)],[1.6,4.4,8.4,8.6],RES,brillo=.7,pot=22,tono=.02)
    c.tira([(23.6,20),(25.4,25)],[2.6,2.2],RES,z=1,brillo=.6); bola(c,18.4,20,2.0,RES,z=9,tono=-.22,brillo=.4); return c
def ambar():
    c=Lienzo(); c.poli([(16,2.6),(22.4,5),(27,11),(27.4,19),(23.6,26),(16.6,29.4),(9.4,27),(5,20.6),(4.8,12),(9.2,5.4)],AMB,borde=9,alto=7.5,tono=grano(5,3,.18),brillo=.75,pot=24)
    # un mosquito adentro
    c.n+=1
    for a,b,w in (((15,14),(18.6,19.6),1.15),((15,14),(13.6,11.8),.95),((15.6,15.2),(10,13.8),.42),((16,16),(10.8,18.6),.42),((16.6,16.4),(21.4,13.2),.42),((17.2,17.6),(22.2,18.4),.42),((13.4,11.6),(11.4,9.8),.4),((17.4,18.6),(16.4,23.4),.42)): grietas(c,rampa('3a1602','4a1e04','5a2806'),[a,b],w,.6)
    return c
def ambar_grieta():
    c=Lienzo(); c.poli([(16,2.6),(22.4,5),(27,11),(27.4,19),(23.6,26),(16.6,29.4),(9.4,27),(5,20.6),(4.8,12),(9.2,5.4)],AMB,borde=9,alto=7.5,tono=grano(5,3,.18)-.04,brillo=.6,pot=24)
    p=[(20,6.4),(16.4,11.6),(19,14.6),(13.6,18.6),(16.4,21),(12.4,25.8)]
    grietas(c,LILA,p,2.1,.36); grietas(c,LILA,p,1.25,.66); grietas(c,LILA,p,.55,1.); grietas(c,LILA,[(19,14.6),(23,16.2)],.6,.7); grietas(c,LILA,[(13.6,18.6),(9.6,17)],.6,.7); return c
def roca(m,sem,tono=0,caras=((.86,.74,.5,.32,.24,.42,.66)),borde=None,p=None,k=(16.8,16)):
    c=Lienzo(); p=p or [(4,18.5),(6,11),(12.4,6),(20,4.8),(26.4,9.2),(28.6,16.6),(25.4,24),(17.4,27.6),(8.6,25.6)]
    if borde is not None: c.poli(p,borde,borde=8,alto=6.5,tono=grano(2.4,sem,.5)); p=[(k[0]+(x-k[0])*.72,k[1]+(y-k[1])*.72) for x,y in p]
    for i in range(len(p)): c.cara([k,p[i],p[(i+1)%len(p)]],m,caras[i%len(caras)]+tono+grano(1.4,sem+20+i,.2),z=20)
    return c
def antracita():
    c=roca(CARB,3,caras=(.5,.74,.9,.6,.36,.2,.28,.16,.42),k=(14.6,14)); grietas(c,CARB,[(14.6,14),(9.4,10.4)],.55,.98); grietas(c,CARB,[(17,8.4),(21.4,10.6)],.5,1.); return c
def siderita_tostada(): 
    c=roca(rampa('2a0806','4a100c','741c14','9c2e1e','c04a2e','dc7248','f4a878'),5,borde=rampa('1c0c0c','321212','4c1c18','68281e','8a3a26')); grietas(c,BRAS,[(10.6,13),(14.6,16.2),(13.6,21)],.6,.6); grietas(c,BRAS,[(19.4,10.6),(20.4,15),(24,17)],.55,.5); return c
def balde_brea():
    c=Lienzo(); c.poli([(5,8),(27,8),(23.8,29),(8.2,29)],HIER,borde=9,alto=6,tono=.05+.05*np.cos((Y-8)*.9),brillo=.3)
    c.cara([(4,9.4),(5,6.4),(9,4.6),(16,4),(23,4.6),(27,6.4),(28,9.4),(26.4,11),(16,12.2),(5.6,11)],HIER,.92,z=9)
    c.cara([(6.4,8.4),(9.6,6.6),(16,6),(22.4,6.6),(25.6,8.4),(22.6,9.8),(16,10.4),(9.4,9.8)],BREA,.25,z=10)
    c.tira([(20.6,9.6),(20.8,17.4)],[2.1,1.4],BREA,z=12,brillo=.9); c.tira([(12,10),(12,13.4)],[1.7,1.2],BREA,z=12,brillo=.9); bola(c,12.8,7.8,1.3,BREA,z=14,brillo=1.,tono=.2); return c
def carne(m,sem):
    c=Lienzo(); c.tira([(21.6,10.4),(27,5)],[1.9,1.5],HUES,brillo=.2); bola(c,26.4,3.8,2.1,HUES,z=.5); bola(c,28.4,6,2.1,HUES,z=.4)
    c.tira([(11.6,20.4),(18.6,13.6)],[9.2,6.2],m,z=2,tono=grano(2.2,sem,.3),brillo=.45,pot=18); return c
def carne_cruda():
    c=carne(CARN,4)
    for a in (((6.4,17),(10.4,20),(9.8,24.4)),((11,13.8),(14.2,17.6),(14.6,22.8)),((16.4,10.6),(18.8,14),(19,17.4))): grietas(c,rampa('e8a89a','f4c8ba','fce6dc'),a,.55,.6)
    return c
def carne_asada():
    c=carne(ASAD,6)
    for a in (((5.6,17),(12,24.8)),((9.6,13.6),(16.4,21.8)),((14,10.4),(20.2,17.4))): grietas(c,ASAD,a,.85,.12)
    return c
def pedacitos():
    c=Lienzo()
    c.tira([(5.4,10),(11.6,6.6)],[2.6,2],HUES,tono=grano(1.5,1)); bola(c,4.4,8.2,2,HUES,z=.3); bola(c,5.8,11.8,2,HUES,z=.2)
    c.poli([(17.4,4.6),(24.6,5.6),(28,10.6),(23.4,13.6),(18.6,11.4)],HUES,borde=3.4,alto=2.6,tono=grano(1.5,2,.3))
    c.poli([(3.6,20.6),(9,17),(14,20),(12.6,26.6),(6.6,27.4)],HUES,borde=3.4,alto=2.6,tono=grano(1.5,3,.3)-.05)
    c.tira([(18.6,24.6),(26,18.6)],[2.2,1.7],HUES,tono=grano(1.5,4)); bola(c,27.4,19.4,1.9,HUES,z=.4); bola(c,25.6,16.8,1.9,HUES,z=.3)
    c.poli([(20,27.6),(24.4,25),(27.6,28),(23,30)],HUES,borde=2,alto=1.6); grietas(c,HUES,[(20.6,6),(22.4,9),(21.4,11.6)],.42,.1); grietas(c,HUES,[(6.6,20.6),(8.8,23),(8,26)],.42,.1); return c
def perlas():
    c=Lienzo(); m=rampa('5c5650','8a847a','b2aca0','d0cabe','e6e2d8','f6f4ee','ffffff')
    for i,(x,y,r) in enumerate(((8,9.6,4.4),(18.4,7.6,3.7),(25.8,13,3.9),(14.8,17,5),(6.6,21.2,3.6),(23.8,22.8,4.6),(14.4,26.2,3.1))): bola(c,x,y,r,m,z=i*.2,brillo=.5,tono=grano(1.6,i,.12)-.02)
    return c
def estalactitas():
    c=Lienzo(); m=rampa('4e3e28','7a6444','a48a62','c6ae84','dfcca4','f2e6c8','fffbee')
    c.poli([(2.6,2.4),(29.4,2.4),(28.4,6.6),(22,8),(14,7.2),(8,8.2),(3.4,6.4)],m,borde=4,alto=3,tono=grano(2,1,.3))
    for i,(x,l,r) in enumerate(((5.8,16,2.1),(11,29.6,2.9),(16.4,20,2.2),(20.8,26,2.6),(26,14,2))): c.tira([(x,5.4),(x+.2,5.4+(l-5.4)*.5),(x+.1,l)],[r,r*.72,.45],m,z=1+i*.1,tono=.06*np.cos(Y*1.4)+grano(1.6,i),brillo=.35)
    return c
def huellas():
    c=Lienzo(); m=rampa('2c2826','443e3a','5e5650','7a7068','948a80','aca298'); 
    c.poli([(2.6,11),(9,4),(20,3),(29,8),(29.6,19),(24,28),(12,29.4),(4,23)],m,borde=5,alto=2.4,tono=grano(2.4,2,.3))
    for x,y,k in ((10.6,20.2,1),(20.6,12,1.05)):
        for dx in (-3.2,0,3.2): grietas(c,m,[(x,y+1.6*k),(x+dx*k,y-4.6*k+abs(dx)*.4)],.95*k,.06)
        grietas(c,m,[(x-1.2,y+2.2),(x+1.2,y+2.2)],1.9*k,.02); grietas(c,m,[(x-2.8,y+4.8),(x+2.8,y+4.8)],.45,.95)
    return c
def gastrolitos():
    c=Lienzo()
    for i,(x,y,a,b,m) in enumerate(((10.6,10.6,6.6,5.2,rampa('3c1c18','6a332a','96503f','ba7058','d6967a','eec0a8','fff0e6')),(22,16.6,6.8,5,rampa('1c262a','334248','50646c','728a92','98aeb4','c2d2d6','f4fafa')),(11.4,23,5.6,4.4,rampa('3e3524','6a5c42','948466','b8a886','d4c8a8','ece4cc','ffffff')))):
        q=(((X-x)/a)**2+((Y-y)/b)**2); c.pon(np.sqrt(np.clip(1-q,0,None))*b*.9,q<1,m,z=i,brillo=.75,pot=26,tono=grano(2.5,i+3,.18))
    return c
def puas():
    c=Lienzo(); m=rampa('2a1208','4e2410','7c3e18','aa6228','d29044','f0c070','fff0c0')
    c.tira([(4.4,27.6),(12,20),(21,11),(28.4,3.4)],[2.9,2.3,1.5,.35],m,brillo=.5,tono=.08*np.sign(np.sin((X-Y)*1.1))*((X-Y)<6)); bola(c,5,27,3.3,m,z=1,tono=-.12)
    c.tira([(15.6,16.6),(20.6,17.4),(24.8,16)],[1.4,1,.3],m,z=.5,brillo=.4); c.tira([(11.4,20.8),(11,15.6),(12.6,11.4)],[1.4,1,.3],m,z=.5,brillo=.4); return c
def escama():
    c=Lienzo(); p=[(16,2),(29.4,14.8),(17,30),(2.8,16.4)]; c.poli(p,VERD,borde=7,alto=4.6,brillo=.55,pot=26,tono=grano(2,2,.1)-.03)
    d=np.abs(X-16)/13.4+np.abs(Y-16)/14; q=(c.m>=0)&(d<.8); c.v[q]+=(.07*np.sign(np.sin(d*24)))[q]
    grietas(c,VERD,[(9.4,14.6),(15,8.4)],.75,1.); return c
def concha():
    c=Lienzo(); q=np.zeros((R,R)); x0,y0=15,16.4; a=np.arctan2(Y-y0,X-x0); r=np.hypot(X-x0,Y-y0)
    v=np.zeros((R,R)); m=np.zeros((R,R),bool)
    for k in range(4):   # espiral que se abre: una vuelta por paso
        ab=(a%tau)/tau+k; ext=1.75*np.exp(ab*.62); inn=1.75*np.exp((ab-1)*.62); w=(r<=ext)&(r>inn)&(ab<3.42)
        u=(r-inn)/(ext-inn+1e-6); h=np.sqrt(np.clip(1-(2*u-1)**2,0,None))*(ext-inn)*.55; q=np.where(w,h,q); v=np.where(w,.09*np.sin(a*15-r*.3),v); m|=w
    c.pon(q,m,NACR,brillo=.55,tono=v-.08); irid=(c.m>=0)&(np.sin(a*3+r*.5)>.55); 
    c.m[irid]=c.mat(rampa('3a3a5c','5c6a98','8aa2cc','aecae8','cee6f6','eafaff','ffffff')); return c
def yeso():
    c=Lienzo(); c.poli([(5.6,9),(8,6.4),(24,6.4),(26.4,9),(27.4,26),(24.6,29.4),(7.4,29.4),(4.6,26)],CUER,borde=6,alto=4.5,tono=grano(1.4,3,.22)+.03*np.sign(np.sin(X*2.2)*np.sin(Y*2.2)))
    c.tira([(7.4,8.4),(12,5.4),(17,4),(22,5.2),(25,8)],[2.8,3.4,3.8,3.2,2.6],YESO,z=4,tono=grano(1.6,5,.25)); c.tira([(5.6,10.2),(16,11.4),(26.4,10.2)],[1.2,1.2,1.2],CUER,z=8,tono=.08)
    c.poli([(11,16.4),(21,16.4),(21,24.4),(11,24.4)],YESO,borde=1.4,alto=.8,z=6); grietas(c,HUES,[(13,20.4),(18.8,20.4)],.7,.2)
    for x,y in ((12.8,19.4),(12.8,21.4),(19.2,19.4),(19.2,21.4)): grietas(c,HUES,[(x,y),(x+.1,y)],.75,.2)
    return c
def enyesado():
    c=Lienzo(); c.poli([(3.4,15),(7.4,8),(15,5),(23.4,6.6),(28.6,13),(28,20.6),(22,26.4),(12.4,27.4),(5.4,22.6)],YESO,borde=9,alto=7,tono=grano(1.7,8,.2)-.06)
    for a in (((3.6,17),(13,12.6),(27,8.4)),((5,22),(15,19.6),(28.6,17)),((12,5.6),(15.4,16),(14,27.4)),((21.6,6),(22.8,16),(20.4,26.6))): grietas(c,YESO,a,.45,.18)
    c.tira([(9,11.4),(7.4,12.4)],[1.9,1.5],HUES,z=8,tono=-.25); return c
def bochon():
    """un nódulo abierto por la mitad, con el helecho adentro"""
    c=Lienzo(); c.poli([(3,17),(5.6,9.4),(12.4,4.6),(21,4.4),(27.8,9.8),(29.4,18),(25,25.6),(15.8,28.4),(7,25)],OXI,borde=6,alto=5,tono=grano(2.2,3,.45)-.1)
    q=(((X-16.4)/10.6)**2+((Y-16.4)/9.2)**2)<1; c.n+=1; c.m[q]=c.mat(SID); c.v[q]=(.72+grano(1.4,4,.22)-(Y-16)*.012)[q]; c.id[q]=c.n; c.z[q]=12
    h=rampa('1c120c','2a1a10','3a2616'); grietas(c,h,[(9.4,22.6),(16.4,16.4),(23.4,10.6)],.65,.5)
    for t in np.linspace(.12,.9,7):
        x,y=9.4+14*t,22.6-12*t; l=4.6*sin(pi*(t*.8+.15)); grietas(c,h,[(x,y),(x-l*.35,y-l)],.5,.6); grietas(c,h,[(x,y),(x+l,y+l*.3)],.5,.6)
    return c
def cuero_pholi():
    c=Lienzo(); c.poli([(15.4,2.6),(20,5),(22.6,3.4),(25.6,9.8),(29.6,14),(27.4,19),(29.4,26),(23,25.4),(18.4,29.6),(13,27),(6.4,29),(6,22.6),(2.4,18),(6,13),(6.4,6.4),(11.6,7)],CUER_P,borde=6,alto=3.2,tono=grano(1.8,2,.34),brillo=.4)
    for x,y in ((12,11.4),(19,10.6),(9.8,17),(16,17.4),(22.4,16.6),(13,23),(20,22.6)): c.poli([(x-2.3,y),(x,y-2.4),(x+2.3,y),(x,y+2.4)],rampa('4a4430','6e6648','988e66','c0b688','ded6ac','f4eed0'),borde=1.7,alto=1.3,z=3,brillo=.3)
    return c
def placa():
    c=Lienzo(); c.poli([(2.4,18.6),(5,9.6),(11,5),(21,5),(27,9.6),(29.6,18.6),(27.4,25),(22.4,22),(16,23.6),(9.6,22),(4.6,25)],NEGR,borde=7,alto=5,brillo=.5,tono=grano(1.6,7,.16))
    for a in (((5.4,20),(9.4,15.6),(8.8,11.4),(12.4,8)),((9.4,15.6),(14.6,17.4),(16.6,13),(21.4,11.8)),((14.6,17.4),(16,22.6)),((21.4,11.8),(23.4,16.4),(27,19)),((21.4,11.8),(22,7.4))): grietas(c,BRAS,a,1.15,.3); grietas(c,BRAS,a,.55,.72)
    return c

def frasco(liq,m,tapon=True):
    c=Lienzo(); c.cara([(12.4,6),(19.6,6),(19.6,12.6),(12.4,12.6)],VIDR,.5,z=1); c.poli([(12.6,11),(19.4,11),(25,15.4),(26,19),(26,26),(23,29.4),(9,29.4),(6,26),(6,19),(7,15.4)],VIDR,borde=4,alto=3,brillo=.4)
    c.poli([(9.4,liq),(22.6,liq),(24,liq+2),(24,25.4),(22,27.6),(10,27.6),(8,25.4),(8,liq+2)],m,borde=5,alto=4,z=3,tono=grano(3,2,.25),brillo=.3)
    c.capsula((11.6,10.4),(20.4,10.4),1.1,1.1,VIDR,z=4,tono=.1)
    if tapon: c.poli([(12.2,2.4),(19.8,2.4),(19.2,8),(12.8,8)],CUER,borde=2.4,alto=2,z=3)
    c.tira([(10,18.6),(9.8,24)],[.85,.7],VIDR,z=12,tono=.4); return c
def frasco_gas():
    c=frasco(15.4,VGAS)
    for x,y,r in ((13.6,23.4,1.7),(18.6,19.2,2.1),(20.4,24.6,1.2),(14.6,18,1.1)): bola(c,x,y,r,VGAS,z=9,tono=.18,brillo=.6)
    return c
def suero():
    c=Lienzo(); c.poli([(13,8),(19,8),(19.4,14),(27,24),(27,27),(24,29.6),(8,29.6),(5,27),(5,24),(12.6,14)],VIDR,borde=4,alto=3,brillo=.4); c.poli([(11.6,18),(20.4,18),(25,24.6),(24.6,26.6),(23,27.8),(9,27.8),(7.4,26.6),(7,24.6)],SUER,borde=5,alto=4,z=3,brillo=.35)
    c.poli([(12.4,3),(19.6,3),(19,9),(13,9)],CUER,borde=2.4,alto=2,z=3)
    for x,y,r in ((14,24,1.5),(18.6,21.6,1.2),(20,25.4,1.3)): bola(c,x,y,r,SUER,z=9,tono=.2,brillo=.6)
    c.tira([(11.4,20.6),(9.4,24)],[.8,.7],VIDR,z=12,tono=.4); return c
def tubo_adn():
    c=Lienzo(); c.tira([(16,7),(16,24.6)],[7,7],VIDR,brillo=.35); c.poli([(10.4,10.6),(21.6,10.6),(21.6,25),(19,29.4),(13,29.4),(10.4,25)],rampa('2a1404','4a2408','6e380c','965214','c07a22','e6aa4c','ffe0a0'),borde=5,alto=4,z=3,tono=-.22)
    o=rampa('8a5a1c','c89038','f0c468','ffe6a4','fffadc'); f=lambda k:(3.9*cos(k/30*tau*1.0),12.2+15*k/30)
    for k in (0,4,11,15,19,26,30): x,y=f(k); grietas(c,o,[(16-x,y),(16+x,y)],.45,.3)
    for g,v in ((-1,.55),(1,.95)): grietas(c,o,[(16+g*f(k)[0],f(k)[1]) for k in range(31)],.85,v)
    c.poli([(8,2),(24,2),(24,8.4),(8,8.4)],CUER,borde=2.4,alto=2,z=9); c.tira([(10.8,12),(10.8,21)],[.65,.55],VIDR,z=14,tono=.4); return c

def cincel():
    c=Lienzo(); c.tira([(3.6,28.4),(13.6,18.4)],[2.7,2.1],MADE,tono=grano(1.3,3)); c.capsula((11.4,16.4),(15.6,20.6),1.5,1.5,HIER,z=2.5); bola(c,4.4,27.6,3,MADE,z=.6,tono=-.05)
    c.poli([(13.2,17),(24,5.4),(28.6,2.6),(29.6,3.6),(26.8,8.2),(15.2,19)],COBR,borde=3,alto=2.4,z=1,brillo=.6); c.capsula((25.8,4.6),(28,6.8),.6,.6,COBR,z=5,tono=.35); return c
def escafandra():
    c=Lienzo(); c.capsula((16,13.6),(16,17),12.4,12.4,NACR,brillo=.45,tono=grano(3,4,.16)-.08)
    for a in range(6): t=a/6*tau+.3; bola(c,16+10.6*cos(t),15.2+10.4*sin(t),1.3,COBR,z=9,brillo=.6)
    c.capsula((16,14.6),(16,15.6),8.6,8.6,COBR,z=7,brillo=.4); c.pon(np.sqrt(np.clip(46-(X-16)**2-(Y-15)**2,0,None))*.4,((X-16)**2+(Y-15)**2)<44,AGUA,z=15.5,brillo=.35,tono=.05+(16-Y)*.018)
    c.capsula((11.6,14),(14,10.6),.95,.95,AGUA,z=20,tono=.5); c.poli([(4.4,25.4),(27.6,25.4),(29,30.4),(3,30.4)],COBR,borde=3,alto=2.6,z=16,brillo=.35)
    for x in (7,13,19,25): bola(c,x,28,.9,COBR,z=20,tono=.25)
    return c
def cuaderno():
    c=Lienzo(); c.cara([(7,4),(27,4),(27.6,28.4),(7,28.4)],PAPE,.75+.1*np.sign(np.sin(Y*3.2)),z=0); c.poli([(4,3),(23.6,3),(24.6,4),(24.6,28),(23.6,29.4),(4,29.4)],TAPA,borde=2,alto=1.5,z=2,tono=grano(1.6,3,.2)+.02)
    c.cara([(4,3),(7.4,3),(7.4,29.4),(4,29.4)],TAPA,.22,z=5)
    for y in (7,16,25): c.capsula((3.6,y),(7.6,y),.8,.8,COBR,z=6,brillo=.4)
    f=[(16+(.6+5.8*k/46)*cos(k/46*tau*2.4),14.6+(.6+5.8*k/46)*sin(k/46*tau*2.4)) for k in range(47)]; grietas(c,AMB,f,.75,.68)
    for k in range(20,46,4): x,y=f[k]; grietas(c,AMB,[(x,y),(16+(x-16)*1.22,14.6+(y-14.6)*1.22)],.4,.5)
    c.tira([(20.4,27),(20.4,31.4)],[1.3,1.1],ROJO,z=1,tono=.1); c.capsula((23.4,12.6),(26,12.6),1,1,CUER,z=6); return c
def hacha():
    c=Lienzo(); c.tira([(3.4,28.8),(11,20.4),(25,5.4)],[1.7,1.4,1.5],HUES,tono=grano(1.4,3)); bola(c,3,27.2,1.9,HUES,z=.3); bola(c,5,29.4,1.9,HUES,z=.2)
    # hoja de obsidiana tallada: angosta en el mango, ancha y curva en el filo
    c.poli([(24.4,10.4),(19.4,5.2),(14.6,5.6),(9.6,2.4),(5.4,6.4),(4.6,12),(7,17),(11.6,18.6),(15.4,18),(15.2,13.8),(19,14.6)],OBSI,borde=5,alto=3.6,z=2,brillo=.75,tono=grano(2.6,5,.34)+.04)
    grietas(c,BRAS,[(9.4,3.4),(6.4,6.8),(5.6,12),(7.8,16.2),(11.6,17.6)],1.15,.36); grietas(c,BRAS,[(9,3.8),(6.4,7),(5.8,12),(8,16)],.5,.8)
    grietas(c,OBSI,[(17.6,7.4),(12.6,9.4),(9.4,7.4)],.45,.95); grietas(c,OBSI,[(12.6,9.4),(11.8,14.4)],.45,.9); ataduras(c,22.4,8.2,3,CUER,2.3,5); return c
def pico():
    """dos mandíbulas de quitina atadas a un mango"""
    c=Lienzo(); mango(c,(3.4,28.6),(21.6,10.4),1.45)
    c.tira([(21.4,10.6),(15.6,5.4),(9.6,4),(4,6.4),(2.6,9)],[2.9,2.7,2.1,1.2,.4],QUIT,z=1.4,brillo=.5,tono=grano(1.6,3,.12)+.03)
    c.tira([(21.4,10.6),(26.6,16.4),(28,22.4),(25.6,28),(23,29.4)],[2.9,2.7,2.1,1.2,.4],QUIT,z=1.4,brillo=.4,tono=grano(1.6,4,.12)-.03)
    c.capsula((18.4,10.4),(21.6,13.6),1.05,1.05,COBR,z=5,brillo=.5); c.capsula((20.2,8.6),(23.4,11.8),1.05,1.05,COBR,z=5,brillo=.5); ataduras(c,16.6,15.4,2,CUER,1.8,2.4); return c
def dardo(sangre):
    c=Lienzo(); P=rampa('2a1208','4e2410','7c3e18','aa6228','d29044','f0c070','fff0c0'); G=rampa('28361a','44582a','68823e','94ac5c','c0d08a','e6eebc')
    c.tira([(17.6,14.4),(23.8,8.2),(30,2)],[1.8,1.2,.3],P,z=1,brillo=.5)
    c.tira([(9.4,22.6),(18,14)],[3.3,3.3],VIDR,brillo=.35)
    if sangre: c.tira([(10,22),(16.6,15.4)],[2.4,2.4],SANG,z=2.6,brillo=.4,tono=.06)
    c.capsula((15.6,11.8),(20.2,16.4),1.3,1.3,COBR,z=3.4,brillo=.5); c.capsula((7.2,20.2),(11.8,24.8),1.3,1.3,COBR,z=3.4,brillo=.5)
    c.poli([(9,21.6),(3,21),(1.6,26),(6.4,25.6)],G,borde=2,alto=1.4,z=.5,tono=.05); c.poli([(10.4,23),(11,29),(6,30.4),(6.4,25.6)],G,borde=2,alto=1.4,z=.4,tono=-.12); c.tira([(9,23),(3.6,28.4)],[1.1,.7],G,z=2.4,tono=.12)
    c.tira([(9.8,19.8),(14.8,14.8)],[.7,.6],VIDR,z=9,tono=.45); return c
def planeador():
    c=Lienzo()
    for sx in (1,-1):
        e=lambda x:16+sx*x
        for ps,z,t in (([(e(1),10.6),(e(6),4.6),(e(12),3),(e(15.4),5),(e(13.6),9.6),(e(7),12.8)],1,.12),([(e(1),14.6),(e(8),13.6),(e(13.4),16),(e(13),20.4),(e(8),22),(e(2),18.6)],0,-.02)):
            c.poli(ps,ALA,borde=3,alto=1.2,z=z,tono=t-.08*(sx>0)+grano(2.4,4,.16)); 
        for a in ([(e(1),10.4),(e(6),4.8),(e(12),3.4)],[(e(1),11.4),(e(7),8),(e(14.4),6)],[(e(6),5),(e(7.6),12)],[(e(10.6),4),(e(11.4),10)],[(e(1),14.6),(e(7),14),(e(13),16.4)],[(e(2),17),(e(7),18),(e(12.4),19.4)],[(e(7),14),(e(8),21.4)]): grietas(c,VENA,a,.55,.7)
    c.tira([(16,5),(16,28)],[1.5,1.2],QUIT,z=4,brillo=.5); c.capsula((10,27.6),(22,27.6),1.2,1.2,QUIT,z=4.5,brillo=.4); c.tira([(16,18),(10.4,27)],[.6,.6],CUER,z=3); c.tira([(16,18),(21.6,27)],[.6,.6],CUER,z=3); return c
def escudo_escamas():
    c=Lienzo(); p=[(16,.8),(25.6,5),(28,14),(24.6,24),(16,31.2),(7.4,24),(4,14),(6.4,5)]; c.poli(p,COBR,borde=2.6,alto=3,brillo=.45)
    p2=[(16+(x-16)*.82,15.6+(y-15.6)*.84) for x,y in p]; I=Image.new('L',(R,R)); ImageDraw.Draw(I).polygon([(x*SS,y*SS) for x,y in p2],fill=1); den=np.array(I)>0
    k=0
    for j in range(8,-1,-1):
        for i in range(-3,4):
            x=16+i*5.4+(2.7 if j%2 else 0); y=3+j*3.4; q=den&((np.abs(X-x)/3.1+np.abs(Y-y)/3.9)<1); h=(1-(np.abs(X-x)/3.1+np.abs(Y-y)/3.9))*2.2; k+=1; c.pon(h,q,VERD,z=4+(8-j)*.25,brillo=.5,tono=.04-(X-16)*.008)
    bola(c,16,15,3.4,COBR,z=8,brillo=.6); bola(c,16,15,1.6,HUES,z=12,brillo=.4); return c

# ---------- armaduras: la misma forma con el dibujo de cada material ----------
ARM={"chitin":(QUIT,None),"black_chitin":(NEGR,BRAS),"volcanic":(CEN,BRAS)}
def tela(t):
    if t=="volcanic": return grano(2.2,9,.45)
    return .07*np.cos(Y*1.45)+grano(1.8,5,.1)
def marcas(c,t,lineas):
    if ARM[t][1] is None: return
    for a in lineas: grietas(c,BRAS,a,1.0 if t=="black_chitin" else .8,.3); grietas(c,BRAS,a,.48,.74)
def casco(t):
    m=ARM[t][0]; c=Lienzo(); k=dict(tono=tela(t),brillo=.5)
    c.poli([(4,19),(4.4,12),(8.4,6.4),(16,4.2),(23.6,6.4),(27.6,12),(28,19),(27.4,26.4),(22,27.6),(21.6,19.4),(10.4,19.4),(10,27.6),(4.6,26.4)],m,borde=6,alto=5,**k)
    if t!="volcanic":
        c.tira([(5,17.4),(16,15.4),(27,17.4)],[1.5,1.9,1.5],m,z=4,brillo=.6,tono=.08)
        for s in (-1,1): c.tira([(16+s*6,8),(16+s*9.4,3.8),(16+s*13.4,1.8)],[1.3,.9,.35],m,z=3,brillo=.4)   # antenas
        c.tira([(16,4.6),(16,14)],[1.3,1.6],m,z=4,tono=.1,brillo=.5)
    else:
        c.poli([(13,3),(16,1.2),(19,3),(18,17),(14,17)],HUES,borde=2,alto=1.8,z=5,brillo=.3)
        for s in (-1,1): c.tira([(16+s*10.4,9),(16+s*13.4,5),(16+s*13,1.8)],[2,1.4,.4],HUES,z=3)
    marcas(c,t,(((7,12.6),(9.6,10),(9,7.4)),((22,8),(23.6,11.4),(26.2,13)),((6.4,22),(8,24.6)),((25.4,21),(24,24.4)))); return c
def peto(t):
    m=ARM[t][0]; c=Lienzo(); f=tela(t)
    c.poli([(7,8),(11,8.4),(13,10.6),(19,10.6),(21,8.4),(25,8),(25.4,18),(24,29),(16,30.4),(8,29),(6.6,18)],m,borde=6,alto=4.5,tono=f,brillo=.45)
    for s in (-1,1): c.poli([(16+s*5,5),(16+s*10,3.6),(16+s*14.4,7),(16+s*14.6,13.4),(16+s*10.6,15),(16+s*8,10)],m,borde=4,alto=3.8,z=3,tono=f+.03,brillo=.55)
    if t=="volcanic":
        for y in (14.6,18.4,22.2): 
            for s in (-1,1): c.tira([(16+s*1.4,y),(16+s*5,y-.8),(16+s*7.4,y+1.4)],[.95,1,.6],HUES,z=5)
        c.tira([(16,12.6),(16,25)],[1.3,1],HUES,z=6)
    else:
        for i,y in enumerate((25.6,20.6,15.6)): w=7.6+i*.7; c.poli([(16-w,y-2.6),(16,y-4),(16+w,y-2.6),(16+w*.9,y+1.8),(16,y+3.4),(16-w*.9,y+1.8)],m,borde=3.4,alto=2.6,z=3+i,brillo=.55,tono=.03)
    marcas(c,t,(((10,14),(13,16.4),(12,20)),((19.6,13.6),(18.4,17.6),(21.6,20.6)),((14,22.6),(17,25.4),(15.6,29)),((4.4,8.4),(6.4,11.4)),((27.4,7.6),(26,11.4)))); return c
def grebas(t):
    m=ARM[t][0]; c=Lienzo(); f=tela(t); c.poli([(6.4,3),(25.6,3),(26.4,12),(25.4,29),(18.4,29),(17.4,14.6),(14.6,14.6),(13.6,29),(6.6,29),(5.6,12)],m,borde=5,alto=4,tono=f,brillo=.45)
    q=COBR if t=="chitin" else HUES if t=="volcanic" else NEGR; c.capsula((6.8,5),(25.2,5),1.7,1.7,q,z=4,brillo=.4); bola(c,16,5,2.2,q,z=5,brillo=.6)
    for s in (-1,1): c.poli([(16+s*3,16.6),(16+s*6,14.6),(16+s*9.6,16.6),(16+s*9.2,21.4),(16+s*6,23.4),(16+s*3.4,21.4)],HUES if t=="volcanic" else m,borde=3,alto=2.4,z=3,brillo=.55,tono=.04)
    marcas(c,t,(((9,8.4),(11,11),(9.6,13.4)),((23,8),(21,11.4)),((8.4,25),(10.8,27)),((22.6,24.4),(21,27.4)),((7.6,18),(9.6,19.6)),((23,17.6),(22,20.6)))); return c
def botas(t,m=None,puno=None):
    m0=ARM[t][0] if t else m; c=Lienzo(); f=tela(t) if t else grano(1.8,3,.34)
    for s in (-1,1):
        x=16+s*8; c.poli([(x-4.2,7),(x+4.2,7),(x+4.4,18),(x+4.6+max(s,0)*1.6,23),(x+4.6+max(s,0)*1.6,27.4),(x-4.6+min(s,0)*1.6,27.4),(x-4.6+min(s,0)*1.6,23),(x-4.4,18)],m0,borde=4,alto=4,tono=f,brillo=.45)
        c.capsula((x-3.6,7.4),(x+3.6,7.4),1.6,1.6,puno if puno is not None else COBR if t=="chitin" else HUES if t=="volcanic" else NEGR,z=3,brillo=.4,tono=.05)
        c.capsula((x-4.6+min(s,0)*1.4,27.6),(x+4.6+max(s,0)*1.4,27.6),1.2,1.2,CUER if t=="chitin" else m0,z=2,tono=-.18)
        if t in ("chitin","black_chitin"): c.poli([(x-3.4,14),(x,11.6),(x+3.4,14),(x+3,20),(x,22),(x-3,20)],m0,borde=3,alto=2.4,z=3,brillo=.6,tono=.04)
    if t: marcas(c,t,(((6,14),(8.4,17),(7,21)),((25.6,13.6),(23.6,17),(25,21)),((4.6,25),(8,24.4)),((27.4,25),(24,24.4))))
    return c
def botas_barro():
    c=botas(None,CUER_P,CUER)
    for s in (-1,1):
        x=16+s*8
        for y in (13,18.4): c.poli([(x-2.2,y),(x,y-2.2),(x+2.2,y),(x,y+2.2)],rampa('4a4430','6e6648','988e66','c0b688','ded6ac'),borde=1.6,alto=1.2,z=5)
        for d in (-3,0,3): c.tira([(x+d,25.4),(x+d*1.3,29.4)],[1.3,1.1],CUER_P,z=4,tono=.05)
    return c

HELE=rampa('0e1c0a','1c3412','30521c','47742a','66983c','90bc58','c6e08e')
MUSG=rampa('161e0a','2a3812','42561c','5e762a','80983c','a8bc5c','d4e094')
def hoja(c,a,b,ancho,z=0,tono=0,n=7):
    """una fronda de helecho: el tallo y foliolos que se achican hacia la punta"""
    a,b=np.array(a,float),np.array(b,float); d=(b-a)/hypot(*(b-a)); q=np.array([-d[1],d[0]])
    for k in range(n):
        t=.1+.86*k/n; o=a+(b-a)*t; l=ancho*sin(pi*min(1,.3+.72*t))**.8*(1-.45*t)
        for s in (1,-1): c.tira([tuple(o),tuple(o+q*s*l+d*l*.55)],[1.25*(1-.35*t),.45],HELE,z=z+k*.02,tono=tono+(.08 if s<0 else -.05),brillo=.25)
    c.tira([tuple(a),tuple(b)],[.75,.4],HELE,z=z+1.2,tono=tono-.18)
def capa_helecho():
    c=Lienzo(); c.poli([(9,6),(23,6),(27,24),(16,28),(5,24)],HELE,borde=6,alto=3,tono=grano(2,3,.3)-.2)
    for x0,x1,y,t in ((10,2.6,27,-.12),(22,29.4,27,-.14),(12.4,7.4,30,-.02),(19.6,24.6,30,-.04),(16,16,31,.06)): hoja(c,(x0,8),(x1,y),4.2,z=3+(t+.2)*4,tono=t)
    for x0,x1,y in ((11,4,12.6),(21,28,12.6)): hoja(c,(x0,6.6),(x1,y+2),3.4,z=6,tono=.05,n=5)
    c.tira([(8.6,6.4),(12,3.6),(16,2.8),(20,3.6),(23.4,6.4)],[1.7]*5,MUSG,z=8,tono=grano(1.4,2,.3)); bola(c,16,7.6,1.9,AMB,z=11,brillo=.7); return c
def mascara():
    c=Lienzo(); c.tira([(2.6,9.4),(8,12.6)],[1.4,1.4],CUER,z=0); c.tira([(29.4,9.4),(24,12.6)],[1.4,1.4],CUER,z=0); c.tira([(3.4,20.6),(8,18.6)],[1.2,1.2],CUER,z=0,tono=-.08); c.tira([(28.6,20.6),(24,18.6)],[1.2,1.2],CUER,z=0,tono=-.08)
    c.poli([(8,9.4),(13,7.4),(16,5),(19,7.4),(24,9.4),(26,16),(23.6,24),(16,29),(8.4,24),(6,16)],MUSG,borde=7,alto=6,tono=grano(1.3,4,.5)-.02,brillo=.2)
    bola(c,16,20.4,6.4,COBR,z=6,brillo=.4); bola(c,16,20.4,4.8,CARB,z=10,brillo=.2,tono=grano(1.2,6,.4)-.05)
    for dx,dy in ((-2,-1.6),(0,-2.4),(2,-1.6),(-2.4,.8),(2.4,.8),(0,0),(-1,2.6),(1.2,2.6)): grietas(c,CARB,[(16+dx,20.4+dy),(16+dx+.1,20.4+dy)],.62,1.)
    c.tira([(16,8),(16,15)],[1.1,1.5],MUSG,z=7,tono=.1); return c
def carnada():
    c=Lienzo(); c.poli([(5,13),(9.6,6.4),(17,4.6),(24.6,7.4),(28,14),(26,22),(19,26.4),(10,25),(5,19.6)],CARN,borde=8,alto=7,tono=grano(2.4,5,.36),brillo=.4)
    for a in (((8,11),(13,15),(12,22)),((15,7),(19.6,11),(24.6,11.4))): grietas(c,rampa('e8a89a','f4c8ba','fce6dc'),a,.7,.6)
    # resina que chorrea y una cuerda que la ata
    c.tira([(9.6,8.4),(16,6),(23,8.6)],[2.2,2.8,2.2],RES,z=6,brillo=.8,tono=.04)
    for x,y in ((10.4,17),(15.6,13.6),(20.4,19.4),(24,13)): c.tira([(x,8.4),(x,y)],[1.5,1.15],RES,z=6.4,brillo=.7,tono=.04)
    c.tira([(4.6,17.4),(16,20.6),(28,17)],[1.1]*3,CUER,z=9,tono=.08*np.sin(X*2.4)); c.tira([(16,20.4),(14,25.4),(15.4,30)],[1.1,.9,.6],CUER,z=9); c.tira([(16.4,20.4),(19.6,25),(19,28.6)],[1.1,.9,.6],CUER,z=9); return c
def silbato():
    c=Lienzo(); c.tira([(5.4,24.4),(14,17),(25.4,8)],[3.4,3,2.9],HUES,tono=grano(1.6,4,.18),brillo=.3); bola(c,3.8,23,2.6,HUES,z=.6); bola(c,6.4,27.2,2.6,HUES,z=.5)
    c.poli([(23,5.4),(27.4,3.4),(30,6),(28,10.6)],HUES,borde=2.4,alto=2.2,z=1.4,tono=.06)
    for t in (.3,.46,.62): x,y=5.4+20*t,24.4-16.4*t; grietas(c,BREA,[(x,y),(x+.1,y)],1.3,.2)
    grietas(c,BREA,[(22.8,8.4),(25,11.2)],.95,.2); ataduras(c,11.6,19.6,2,CUER,2.6,4); c.tira([(9.6,22.4),(12.4,27),(17.6,28.6),(22,26.4)],[.75,.7,.7,.6],CUER,z=1); hoja(c,(21.6,26),(28.6,28.4),2.4,z=2,n=4); return c
def bomba():
    c=Lienzo(); V=rampa('2a120a','4c2414','743a20','9c5430','c27446','de9c6a','f6cca0')
    c.capsula((15.4,19),(16.6,19),10.2,10.2,V,tono=grano(2.4,4,.22)-.02,brillo=.5); c.tira([(6.4,15.4),(16,17.6),(25.6,15.4)],[.9]*3,V,z=9.6,tono=-.24)
    c.capsula((11.4,9.4),(20.6,9.4),2.6,2.6,V,z=6,brillo=.4,tono=.04); c.capsula((12,8.6),(20,8.6),1.7,1.7,BREA,z=9.4,brillo=.9)
    for x,y,r in ((11.6,19.4,1.9),(20.4,22.6,1.7),(16,14.6,1.5)): c.tira([(x,9),(x,y)],[r,r*.8],BREA,z=11,brillo=.95)
    hoja(c,(17,8),(25.4,1.6),2.6,z=12,n=5,tono=.04); bola(c,26,1.9,1.5,BRAS,z=15,brillo=.6); return c

def huevas():
    from random import Random
    r=Random(5); c=Lienzo(); GEL=rampa('2c3a22','4c5f38','748a58','9db183','c4d4ac','e6f0d4','fbfff2'); N=rampa('0a0c08','161a10','262c1c')
    for i,(x,y,t) in enumerate(((9,10,5),(17,7.4,5.2),(24,11.6,4.8),(7.4,18.6,4.8),(25,20.4,5),(11,25,4.8),(19.4,26,4.8),(15.6,16.6,6))):
        c.n+=1; c.capsula((x,y),(x+.01,y),t,t,GEL,z=i*1.5,brillo=.7,pot=22,tono=.04)
        x+=r.uniform(-.8,.8); y+=r.uniform(-.2,1); c.capsula((x-.7,y),(x+.7,y+.5),1.5,1.2,N,z=i*1.5+9)
    return c
DIBUJOS={"amphibian_eggs":huevas,"amber":ambar,"rift_amber":ambar_grieta,"resin":lingote_resina,"chitin":quitina,"hook":gancho,"chitin_spear":lanza,"bolas":boleadoras,"siderite":siderita,"roasted_siderite":siderita_tostada,"pyrite":pirita,"tar":brea,
"tar_bucket":balde_brea,"anthracite":antracita,"meganeura_wing":ala,"raw_meat":carne_cruda,"cooked_meat":carne_asada,"bone_fragment":pedacitos,"cave_pearls":perlas,"stalactite":estalactitas,"footprints":huellas,"gastrolith":gastrolitos,
"millipede_spine":puas,"hard_scale":escama,"nacre_shell":concha,"plaster":yeso,"plastered_fossil":enyesado,"perfect_fossil":bochon,"pholiderpeton_hide":cuero_pholi,"arthropleura_plate":placa,"gas_bottle":frasco_gas,"growth_serum":suero,
"ancient_dna":tubo_adn,"chisel":cincel,"diver_helmet":escafandra,"field_notebook":cuaderno,"volcanic_axe":hacha,"chitin_pickaxe":pico,"dna_dart":lambda:dardo(False),"blood_dart":lambda:dardo(True),"glider":planeador,"scale_shield":escudo_escamas,"fern_cape":capa_helecho,"moss_mask":mascara,"bait":carnada,"bone_whistle":silbato,"tar_bomb":bomba,"mud_boots":botas_barro,
**{f"{t}_{n}":(lambda f=f,t=t:f(t)) for t in ARM for n,f in (("helmet",casco),("chestplate",peto),("leggings",grebas),("boots",botas))}}


def puesta(t):
    """Una armadura puesta, al doble de detalle: placas encimadas, o ceniza con costillas de hueso la volcánica. Con brasas, si lleva."""
    from random import Random
    r=Random(77); capas=[]; m=ARM[t][0]; cuantas=0 if ARM[t][1] is None else 46 if t=="black_chitin" else 26
    zonas=([(0,8,32,16),(8,0,16,8),(16,20,40,32),(20,16,28,20),(40,20,56,27),(44,16,48,20),(0,26,16,32),(8,16,12,20)],[(0,20,16,30),(4,16,8,20),(16,27,40,32)])
    for n,zs in enumerate(zonas):
        im=Image.new("RGBA",(128,64)); brasa={}
        for _ in range(cuantas):     # rajaduras que caminan
            x,y=r.randrange(128),r.randrange(64)
            for _ in range(r.randint(4,9)): brasa[(x,y)]=r.random(); x+=r.choice((-1,0,1)); y+=r.choice((0,1,1))
        for x0,y0,x1,y1 in zs:
            for y in range(y0*2,y1*2):
                for x in range(x0*2,x1*2):
                    if n==0 and 16<=y<32 and x<64:      # el casco: abierto en la cara
                        if 18<=x<30 and 23<=y<32 or y>=30 and not 32<=x<64 and 16<=x<32: continue
                        if y>=30: continue
                    f=y%8; i=5 if f==0 else 4 if f==1 else 3 if f<4 else 2 if f<6 else 1; i+=(x%16 in (5,6,7) and f<3)-(x%16 in (0,15)); c=m[max(1,min(6,i))]*r.uniform(.94,1.06)
                    if t=="volcanic":
                        i=2+(r.random()<.45)+(r.random()<.25); c=m[i]*r.uniform(.94,1.06)
                        if y%10 in (2,3,4) and x%16 not in (0,15) and y%10!=2+(x%16 in (7,8)): c=HUES[5 if y%10==2 else 4 if y%10==3 else 2]*r.uniform(.95,1.05)
                    if (x,y) in brasa: c=BRAS[2+int(brasa[(x,y)]*3)]
                    im.putpixel((x,y),(*(int(min(255,v)) for v in c),255))
        capas.append(im)
    return capas

def puesta_helecho():
    """Tres hileras de frondas sobre el pecho, la espalda y los brazos, con los bordes calados."""
    from random import Random
    r=Random(12); im=Image.new("RGBA",(128,64))
    for x0,y0,x1,y1 in ((16,20,40,32),(20,16,36,20),(40,20,56,27),(44,16,52,20)):
        for y in range(y0*2,y1*2):
            for x in range(x0*2,x1*2):
                k=(y-y0*2)%8; u=(x+(y-y0*2)//8*4)%8; tallo=u in (3,4); punta=abs(u-3.5)*1.6>8.5-k
                if y>=y1*2-4 and y1>=27 and punta: continue
                i=1 if tallo else 5 if k==0 else 4 if (u+k)%3 else 3; i-=punta and not tallo; i+=(r.random()<.12)-(r.random()<.2)
                im.putpixel((x,y),(*(int(v*r.uniform(.94,1.05)) for v in HELE[max(0,min(6,i))]),255))
    return im

def puesta_musgo():
    """Solo la mitad de abajo de la cara, con los dos filtros, y la correa alrededor."""
    from random import Random
    r=Random(31); im=Image.new("RGBA",(128,64)); p=lambda x,y,m,i:im.putpixel((x,y),(*(int(v*r.uniform(.93,1.05)) for v in m[i]),255))
    for y in range(24,32):
        for x in range(64):
            frente=16<=x<32
            if frente and (y>24 or 21<=x<27): p(x,y,MUSG,r.choice((2,3,3,4,4,5)))
            elif not frente and y in (26,27): p(x,y,CUER,3 if y==26 else 2)
            elif not frente and (12<=x<16 or 32<=x<36) and y>25: p(x,y,MUSG,r.choice((2,3,4)))
    for y in range(26,32):
        for x in range(21,27):
            borde=x in (21,26) or y in (26,31); p(x,y,COBR if borde else CARB,4 if borde else 1 if (x+y)%2 else 3)
    return im

def charco(sem=5):
    """El centro, con borde irregular, y la tira que lo une con el charco de al norte."""
    c=Lienzo(); n=ruido(6,sem)+.5*ruido(2.6,sem+1); c.cara([(0,0),(32,0),(32,32),(0,32)],BREA,np.clip(.16+(n-.7)*.5,0,1)); c.n+=1
    for x,y,k in ((11,12,2.6),(21,20,2)): c.pon(np.sqrt(np.clip(k*k-(X-x)**2-(Y-y)**2,0,None))*.6,(X-x)**2+(Y-y)**2<k*k,BREA,z=2,brillo=.5)
    im=c.sale(32,contorno=False); centro,tira=im.copy(),im.copy(); f=lambda t,q:3.2+1.7*sin(t*tau/32*2+q)+1.1*sin(t*tau/32*5+q*2)
    for y in range(32):
        for x in range(32):
            if x<f(y,0) or 31-x<f(y,2) or y<f(x,4) or 31-y<f(x,1): centro.putpixel((x,y),(0,0,0,0))
            if y>7 or x<f(y+20,0)*(.35+.65*y/8) or 31-x<f(y+20,2)*(.35+.65*y/8): tira.putpixel((x,y),(0,0,0,0))
    return centro,tira

def lamina_escudo():
    """64 x 64: a la izquierda el frente (24 x 44), al lado el dorso, y abajo el cobre."""
    im=Image.new("RGBA",(64,64)); c=Lienzo()
    for k,(j,i) in enumerate((j,i) for j in range(9,-2,-1) for i in range(-1,5)):
        x,y=i*8+(4 if j%2 else 0),j*4.2; h=(1-(np.abs(X-x)/4.7+np.abs(Y-y)/4.9))*3; c.pon(h,h>0,VERD,z=4+(9-j)*.3,brillo=.5,tono=.03)
    f=c.sale(32,contorno=False).resize((24,44),0); im.paste(f,(0,0)); d=Lienzo(); d.cara([(0,0),(32,0),(32,32),(0,32)],MADE,.45+grano(1.5,3,.3)+.08*np.sign(np.sin(X*1.2))); im.paste(d.sale(32,contorno=False).resize((24,44),0),(24,0))
    d=Lienzo(); d.cara([(0,0),(32,0),(32,32),(0,32)],COBR,.6+grano(2,4,.3)); im.paste(d.sale(32,contorno=False).crop((0,0,16,16)).resize((64,20),0),(0,44)); return im

TEXTOS={
"item.fern_cape":("Fern Cape","Capa de helecho"),"item.moss_mask":("Moss Mask","Máscara de musgo"),"item.bait":("Bait","Carnada"),"item.bone_whistle":("Bone Whistle","Silbato de hueso"),"item.tar_bomb":("Tar Bomb","Bomba de brea"),"entity.tar_bomb":("Tar Bomb","Bomba de brea"),"block.tar_puddle":("Tar Puddle","Charco de brea"),
"tooltip.fern_cape":("Walk among animals as if you were crouching. It doesn't work if you run, and it burns easily.","Caminás entre los animales como si fueras agachado. Corriendo no sirve, y se quema fácil."),
"tooltip.moss_mask":("In cave smoke, air lasts eight times longer. It wears out as it filters.","En el humo de las cuevas el aire dura ocho veces más. Se gasta mientras filtra."),
"tooltip.bait":("Throw it: hunters go and eat it, and pay attention to nothing else.","Tirala: los cazadores van a comerla y no le prestan atención a nada más."),
"tooltip.bone_whistle":("Your clones that obey come to you. Crouching, they stay where they are.","Tus clones que obedecen vienen. Agachado, se quedan donde están."),
"tooltip.tar_bomb":("Leaves a sticky puddle. With a flame nearby, it catches fire.","Deja un charco pegajoso. Con una llama cerca, se prende fuego."),
"message.whistle_none":("No clone that obeys you hears it","No te oye ningún clon que te obedezca"),"message.whistle_come":("Coming to you: %s","Vienen con vos: %s"),"message.whistle_stay":("Staying put: %s","Se quedan quietos: %s"),
"item.black_chitin_helmet":("Black Chitin Helmet","Casco de quitina negra"),"item.black_chitin_chestplate":("Black Chitin Chestplate","Peto de quitina negra"),"item.black_chitin_leggings":("Black Chitin Leggings","Grebas de quitina negra"),"item.black_chitin_boots":("Black Chitin Boots","Botas de quitina negra"),
"item.chitin_pickaxe":("Chitin Pickaxe","Pico de quitina"),"item.scale_shield":("Scale Shield","Escudo de escamas"),"item.dna_dart":("DNA Dart","Dardo de ADN"),"item.blood_dart":("Dart with Blood","Dardo con sangre"),"entity.dna_dart":("DNA Dart","Dardo de ADN"),
"tooltip.set_black_chitin":("Like chitin, and whoever hits you up close catches fire.","Lo mismo que la quitina, y el que te pega de cerca se prende fuego."),
"tooltip.dna_dart":("By hand it takes much more blood than thrown.","A mano saca mucha más sangre que tirado."),"tooltip.blood_dart":("Blood: %s%%","Sangre: %s%%"),
"tooltip.scale_shield":("Animals that hit it bounce back.","El animal que lo choca sale rebotado."),
"message.dart_wrong":("The needle is no use on this animal","La aguja no sirve con este animal"),"message.dart_titan":("The needle can't get through","La aguja no lo atraviesa"),"message.dart_clone":("It is a clone: its blood adds nothing new","Es un clon: su sangre no aporta nada nuevo"),
"message.dart_dry":("You already took its blood today. Look for another","Hoy ya le sacaste sangre. Buscá otro"),"message.dart_done":("Blood from %s: %s%%","Sangre de %s: %s%%"),
**{f"craft.black_chitin_{p}":("Upgrades your chitin and keeps its enchantments. Full set: burns whoever hits you.","Mejora la tuya de quitina y conserva los encantamientos. Completa, quema al que te pega.") for p in ("helmet","chestplate","leggings","boots")},
"craft.chitin_pickaxe":("The only one that breaks anthracite out.","El único que saca la antracita."),"craft.scale_shield":("Animals that hit it bounce back. Against a titan it stops half.","El animal que lo choca rebota. A un titán le frena la mitad."),
}

def generar(g):
    import json
    g=type("G",(),g); js,m=g.js,lambda n:f"{g.MOD}:{n}"
    for n,f in DIBUJOS.items(): g.save(f().sale(32),f"item/{n}")
    for n in ("black_chitin_helmet","black_chitin_chestplate","black_chitin_leggings","black_chitin_boots","dna_dart","blood_dart"): js(g.ASSETS/f"models/item/{n}.json",{"parent":"minecraft:item/generated","textures":{"layer0":m(f"item/{n}")}})
    js(g.ASSETS/"models/item/chitin_pickaxe.json",{"parent":"minecraft:item/handheld","textures":{"layer0":m("item/chitin_pickaxe")}})
    for t in ARM:
        for i,im in enumerate(puesta(t)): g.save(im,f"models/armor/{t}_layer_{i+1}")
    for n in ("fern_cape","moss_mask","bait","tar_bomb"): js(g.ASSETS/f"models/item/{n}.json",{"parent":"minecraft:item/generated","textures":{"layer0":m(f"item/{n}")}})
    js(g.ASSETS/"models/item/bone_whistle.json",{"parent":"minecraft:item/handheld","textures":{"layer0":m("item/bone_whistle")}})
    vacia=Image.new("RGBA",(64,32)); g.save(puesta_helecho(),"models/armor/fern_layer_1"); g.save(vacia,"models/armor/fern_layer_2"); g.save(puesta_musgo(),"models/armor/moss_layer_1"); g.save(vacia,"models/armor/moss_layer_2")
    # Charco de brea: una lámina en el piso, y prendido, las mismas llamas que el fuego que avanza.
    for n,im,h in zip(("tar_puddle","tar_puddle_side"),charco(),(.5,.4)):
        g.save(im,f"block/{n}")
        js(g.ASSETS/f"models/block/{n}.json",{"ambientocclusion":False,"render_type":"minecraft:cutout","textures":{"t":m(f"block/{n}"),"particle":m("block/tar_puddle")},"elements":[{"from":[0,h,0],"to":[16,h,16],"faces":{"up":{"uv":[0,0,16,16],"texture":"#t"}}}]})
    llama=lambda *ps,**giro:[{"model":m(f"block/wildfire_{p}{i}"),**giro} for p in ps for i in (0,1)]
    js(g.ASSETS/"blockstates/tar_puddle.json",{"multipart":[{"apply":[{"model":m("block/tar_puddle"),**({"y":a} if a else {})} for a in (0,90,180,270)]},*({"when":{l:"true"},"apply":{"model":m("block/tar_puddle_side"),**({"y":a} if a else {})}} for l,a in (("north",0),("east",90),("south",180),("west",270))),{"when":{"lit":"true"},"apply":llama("floor")},*({"when":{"lit":"true"},"apply":llama("side","side_alt",**({"y":a} if a else {}))} for a in (0,90,180,270))]})
    # El escudo: en la mano es un modelo, puesto en el mismo lugar que el del juego; en el inventario, el dibujo.
    g.save(lamina_escudo(),"item/scale_shield_plate")
    def caja(a,b,cob=False):
        w,h=b[0]-a[0],b[1]-a[1]; u,v=(a[0]+7)/14*6,(11-b[1])/22*11; cu={"uv":[0,11.5,4,15.5],"texture":"#t"}
        return {"from":list(a),"to":list(b),"faces":{"south":cu if cob else {"uv":[u,v,u+w/14*6,v+h/22*11],"texture":"#t"},"north":cu if cob else {"uv":[6+u,v,6+u+w/14*6,v+h/22*11],"texture":"#t"},**{k:cu for k in ("up","down","east","west")}}}
    piezas=[caja((-5,-7,1),(5,8,2)),caja((-4,8,1),(4,10,2)),caja((-4,-9,1),(4,-7,2)),caja((-2,-11,1),(2,-9,2)),
        caja((-6,-6,.8),(-5,9,2.4),1),caja((5,-6,.8),(6,9,2.4),1),caja((-5,8,.8),(-4,10,2.4),1),caja((4,8,.8),(5,10,2.4),1),caja((-4,10,.8),(4,11,2.4),1),caja((-5,-8.5,.8),(-4,-6,2.4),1),caja((4,-8.5,.8),(5,-6,2.4),1),
        caja((-4,-10,.8),(-2,-8.5,2.4),1),caja((2,-10,.8),(4,-8.5,2.4),1),caja((-2,-12,.8),(2,-10.5,2.4),1),caja((-2,-1.5,2),(2,2.5,3.4),1),caja((-1,-3,-5),(1,3,1),1)]
    t=lambda r,p,s: {"rotation":r,"translation":p,"scale":[s]*3}
    quieto={"thirdperson_righthand":t([0,90,0],[10,6,-4],1),"thirdperson_lefthand":t([0,90,0],[10,6,12],1),"firstperson_righthand":t([0,180,5],[-10,2,-10],1.25),"firstperson_lefthand":t([0,180,5],[10,0,-10],1.25)}
    arriba={"thirdperson_righthand":t([45,155,0],[-3.49,11,-2],1),"thirdperson_lefthand":t([45,155,0],[11.51,7,2.5],1),"firstperson_righthand":t([0,180,-5],[-15,5,-11],1.25),"firstperson_lefthand":t([0,180,-5],[5,5,-11],1.25)}
    plano={"parent":"minecraft:item/generated","textures":{"layer0":m("item/scale_shield")}}
    for n,poses in (("scale_shield",quieto),("scale_shield_blocking",arriba)):
        js(g.ASSETS/f"models/item/{n}.json",{"loader":"neoforge:separate_transforms","gui_light":"front","textures":{"particle":m("item/scale_shield")},
            "base":{"gui_light":"front","textures":{"t":m("item/scale_shield_plate"),"particle":m("item/scale_shield")},"elements":piezas,"display":poses},"perspectives":{k:plano for k in ("gui","ground","fixed")},
            **({"overrides":[{"predicate":{m("blocking"):1},"model":m("item/scale_shield_blocking")}]} if n=="scale_shield" else {})})
    # Etiquetas, sumadas a las que ya escribieron los demás.
    def suma(ruta,*xs):
        p=g.DATA.parent/ruta; d=json.loads(p.read_text()) if p.exists() else {"values":[]}; d["values"]+=[x for x in xs if x not in d["values"]]; js(p,d)
    # La lanza, el pico y la quitina negras salen de los dibujos nuevos de 32, para que hagan juego.
    for n in ("chitin","chitin_spear","chitin_pickaxe"):
        im=Image.open(g.ASSETS/f"textures/item/{n}.png").convert("RGBA")
        for x in range(im.width):
            for y in range(im.height):
                R,V,B,a=im.getpixel((x,y))
                if a: k=((R*.5+V*.35+B*.15)/190)**1.35; im.putpixel((x,y),(*(max(0,min(255,int(q+(w-q)*k))) for q,w in zip((20,18,28),(128,138,172))),a))
        im.save(g.ASSETS/f"textures/item/black_{n}.png")
    for pieza,e in (("helmet","head"),("chestplate","chest"),("leggings","leg"),("boots","foot")): suma(f"minecraft/tags/item/{e}_armor.json",m(f"black_chitin_{pieza}"))
    suma("minecraft/tags/item/pickaxes.json",m("chitin_pickaxe")); suma("finalera/tags/item/mines_anthracite.json",m("chitin_pickaxe")); suma("minecraft/tags/item/enchantable/durability.json",m("scale_shield")); suma("c/tags/item/tools/shield.json",m("scale_shield"))
    suma("minecraft/tags/item/chest_armor.json",m("fern_cape")); suma("minecraft/tags/item/head_armor.json",m("moss_mask")); suma("finalera/tags/block/open_flames.json",m("tar_puddle"))
    js(g.DATA/"tags/entity_type/takes_bait.json",{"values":[m(n) for n in ("ophiacodon","limnoscelis","carbonodraco","ianthodon","archaeothyris","pholiderpeton","orthacanthus","strepsodus","megalichthys","edestus","dracopristis","carnotaurus","buitreraptor")]})
    def mesa(n,cuantos,patron,**k): js(g.DATA/f"recipe/{n}.json",{"type":"minecraft:crafting_shaped","category":"equipment","pattern":patron,"key":{a:{"item":b if ":" in b else m(b)} for a,b in k.items()},"result":{"id":m(n),"count":cuantos}})
    mesa("fern_cape",1,["F F","FRF","FFF"],F="tree_fern",R="resin"); mesa("moss_mask",1,["MMM","CRC"],M="clubmoss",C="minecraft:charcoal",R="resin")
    mesa("bait",2,["R","M"],R="resin",M="raw_meat"); mesa("bone_whistle",1,["BB","R "],B="bone_fragment",R="resin"); mesa("tar_bomb",2,[" F ","CTC"," C "],F="dry_fern",C="minecraft:clay_ball",T="tar")
    js(g.DATA/"recipe/dna_dart.json",{"type":"minecraft:crafting_shaped","category":"equipment","pattern":["P","F","C"],"key":{"P":{"item":m("millipede_spine")},"F":{"item":"minecraft:glass_bottle"},"C":{"item":m("calamites")}},"result":{"id":m("dna_dart"),"count":2}})

if __name__=="__main__":     # hoja para mirarlos todos juntos
    import sys; ns=[n for n in DIBUJOS if len(sys.argv)<3 or any(a in n for a in sys.argv[2:])]; W=9; c=170; I=Image.new("RGB",(W*c,(len(ns)+W-1)//W*(c+14)),(139,139,139)); D=ImageDraw.Draw(I)
    for i,n in enumerate(ns):
        p=DIBUJOS[n]().sale(32).resize((160,160),0); x,y=i%W*c,i//W*(c+14); D.rectangle((x+2,y+2,x+c-3,y+c-3),fill=(122,122,122)); I.paste(p,(x+5,y+5),p); D.text((x+5,y+c),n,fill=(0,0,0))
    I.save(sys.argv[1])
