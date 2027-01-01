"""El dibujo del menú creativo: un marco de cuero con remaches de ámbar y una placa de piedra, con un helecho repujado. Al doble de detalle.
Lo llama generar_recursos.py. Las secciones están en CreativeSection.java."""
from math import sin, cos, pi, tau, atan2, hypot, exp
import numpy as np
from PIL import Image
from scipy import ndimage as nd

CUERO=(74,46,26); PIEDRA=(206,184,146); HUECO=(152,130,100); COBRE=(178,98,54); AMBAR=(240,156,34)
TEXTOS={"all":("Everything","Todo"),"news":("What's new","Novedades"),"gear":("Gear","Equipo y armas"),"materials":("Materials and food","Materiales y comida"),"fossils":("Bones and fossils","Huesos y fósiles"),
"cloning":("DNA and cloning","ADN y clonación"),"creatures":("Creatures","Criaturas"),"base":("Machine and base","Máquina y base"),"trees":("Trees and wood","Árboles y maderas"),"plants":("Plants","Plantas"),
"sea":("Sea and reef","Mar y arrecife"),"ground":("Soil and rock","Suelos y rocas"),"caves":("Minerals and caves","Minerales y cuevas"),"unsorted":("Unsorted","Sin ordenar"),
"several":("%s sections","%s secciones"),"nothing_new":("Nothing new for now","Por ahora, nada nuevo"),"hint":("Shift: add to the chosen ones","Shift: sumar a las elegidas"),
"news.hint":("What the last version added. Right click: mark all as seen","Lo que sumó la última versión. Clic derecho: marcar todo como visto"),
"unsorted.hint":("It still has no section","Todavía no tiene sección")}
TEXTOS={f"menu.finalera.{k}":v for k,v in TEXTOS.items()}

def ruido(h,w,esc,sem):
    g=np.random.default_rng(sem).random((int(h/esc)+3,int(w/esc)+3)); z=nd.zoom(g,esc,order=1); return z[:h,:w]-.5
class Hoja:
    def __init__(s,w,h): s.w,s.h=w,h; s.c=np.zeros((h,w,3)); s.a=np.zeros((h,w))
    def zona(s,x0,y0,x1,y1,col,grano=.0,sem=1,esc=3):
        r=ruido(s.h,s.w,esc,sem)*.6+ruido(s.h,s.w,1.01,sem+9)*.4; f=(1+grano*2*r)[y0:y1,x0:x1,None]; s.c[y0:y1,x0:x1]=np.array(col)*f; s.a[y0:y1,x0:x1]=255
    def luz(s,q,f): s.c[q]*=f
    def pinta(s,q,col,f=1.): s.c[q]=s.c[q]*(1-f)+np.array(col)*f; s.a[q]=255
    def marco(s,x0,y0,x1,y1,claro,oscuro,g=1):
        """bisel: claro arriba y a la izquierda, oscuro abajo y a la derecha (al revés queda hundido)"""
        s.c[y0:y0+g,x0:x1]*=claro; s.c[y0:y1,x0:x0+g]*=claro; s.c[y1-g:y1,x0:x1]*=oscuro; s.c[y0:y1,x1-g:x1]*=oscuro
    def redondea(s,x0,y0,x1,y1,r):
        for i in range(r):
            for j in range(r):
                if hypot(r-i-.5,r-j-.5)>r:
                    for x,y in ((x0+i,y0+j),(x1-1-i,y0+j),(x0+i,y1-1-j),(x1-1-i,y1-1-j)): s.a[y,x]=0
    def bola(s,cx,cy,r,col):
        Y,X=np.mgrid[0:s.h,0:s.w]; dx,dy=(X+.5-cx)/r,(Y+.5-cy)/r; q=dx**2+dy**2<1; z=np.sqrt(np.clip(1-dx**2-dy**2,0,1)); v=.45+.75*np.clip(-.5*dx-.6*dy+.6*z,0,1)
        s.c[q]=np.array(col)*v[q][:,None]; s.a[q]=255; b=(dx+.35)**2+(dy+.4)**2<.07; s.pinta(b&q,(255,240,200),.85)
        o=((X+.5-cx)**2+(Y+.5-cy)**2<(r+1.2)**2)&~q; s.luz(o,.55)
    def trazo(s,ps,g,f):
        """grabado en la piedra: surco oscuro con el borde de abajo claro"""
        Y,X=np.mgrid[0:s.h,0:s.w]; d=np.full((s.h,s.w),1e9); e=d.copy()
        for (ax,ay),(bx,by) in zip(ps,ps[1:]):
            vx,vy=bx-ax,by-ay; n=vx*vx+vy*vy+1e-9
            for D,o in ((d,0),(e,1)):
                t=np.clip(((X+.5-ax)*vx+(Y+.5-o-ay)*vy)/n,0,1); np.minimum(D,np.hypot(X+.5-ax-t*vx,Y+.5-o-ay-t*vy),out=D)
        s.luz((e<g)&(d>=g),1+(1-f)*.45); s.luz(d<g,f)
    def sale(s): return Image.fromarray(np.dstack([np.clip(s.c,0,255),s.a]).astype(np.uint8),"RGBA")

def helecho(h,x0,y0,x1,y1,l,n,f=.72):
    """una fronda grabada, del tallo a la punta"""
    a=atan2(y1-y0,x1-x0); h.trazo([(x0,y0),(x1,y1)],.8,f)
    for k in range(n):
        t=(k+.6)/n; x,y=x0+(x1-x0)*t,y0+(y1-y0)*t; m=l*(1-t*.8)
        for g in (1,-1): h.trazo([(x,y),(x+m*cos(a+g*1.0),y+m*sin(a+g*1.0))],.75,f)
def fondo():
    h=Hoja(512,512); W,H=390,272
    h.zona(0,0,W,H,CUERO,.28,3); h.marco(0,0,W,H,.45,.35); h.marco(1,1,W-1,H-1,1.5,.62)
    for x in range(8,W-8,8):      # costura
        for y in (5,H-7): h.pinta(np.s_[y:y+1,x:x+5],(206,164,104),.8); h.luz(np.s_[y+1:y+2,x:x+5],.6)
    for y in range(12,H-10,8):
        for x in (5,W-6): h.pinta(np.s_[y:y+5,x:x+1],(206,164,104),.8)
    # la franja del título: cuero más oscuro con un helecho repujado
    h.zona(12,8,W-12,32,(52,32,20),.25,8); h.marco(12,8,W-12,32,.5,1.4)
    helecho(h,372,20,268,20,9,15,1.55)
    # placa de piedra donde van los objetos
    h.zona(12,34,344,220,PIEDRA,.13,5,4); h.marco(12,34,344,220,1.18,.7)
    h.zona(12,222,344,262,PIEDRA,.13,6,4); h.marco(12,222,344,262,1.18,.7)
    for (x0,y0) in [(8+18*i,17+18*j) for i in range(9) for j in range(5)]+[(8+18*i,111) for i in range(9)]:
        x,y=x0*2,y0*2; h.zona(x+1,y+1,x+35,y+35,HUECO,.14,x*7+y,4); h.marco(x+1,y+1,x+35,y+35,.62,1.32); h.luz(np.s_[y+2:y+3,x+2:x+34],.8); h.luz(np.s_[y+2:y+34,x+2:x+3],.8)
    # la ranura de la barra
    h.zona(348,34,374,262,(44,28,18),.2,11); h.marco(348,34,374,262,.5,1.5); h.marco(349,35,373,261,.7,1.2)
    for x,y in ((9,9),(W-9,9),(9,H-9),(W-9,H-9)): h.bola(x,y,5.5,COBRE); h.bola(x,y,3.2,AMBAR)
    h.redondea(0,0,W,H,5)
    return h.sale()

def partes():
    h=Hoja(256,256)
    for k,(col,cl,os) in enumerate((((92,62,38),1.35,.55),((120,84,50),1.4,.6),(PIEDRA,1.2,.72))):     # botón: quieto, con el ratón encima, elegido
        x=k*48; h.zona(x,0,x+46,40,col,.2,20+k); h.marco(x,0,x+46,40,.3,.3); h.marco(x+1,1,x+45,39,cl,os); h.redondea(x,0,x+46,40,4)
        h.zona(x+6,3,x+42,37,tuple(v*(.78 if k<2 else .84) for v in col),.15,30+k); h.marco(x+6,3,x+42,37,.68,1.25)
        if k==2:
            h.marco(x+1,1,x+45,39,1,1); q=np.zeros((256,256),bool); q[2:38,x+2:x+5]=True; h.pinta(q,AMBAR,.95); h.luz(np.s_[2:38,x+4:x+5],.7)
    # Todo: amonite. Novedades: ámbar que brilla.
    Y,X=np.mgrid[0:256,0:256]
    d=np.hypot(X+.5-16,Y+.5-64); a=np.arctan2(Y+.5-64,X+.5-16); v=np.zeros((256,256)); m=np.zeros((256,256),bool)
    for k in range(4):
        u=(a%tau)/tau+k; e=1.5*np.exp(u*.64); i=1.5*np.exp((u-1)*.64); w=(d<=e)&(d>i)&(u<3.62); t=(d-i)/(e-i+1e-6); v=np.where(w,.5+.55*np.sqrt(np.clip(1-(2*t-1)**2,0,1))+.1*np.sin(a*17),v); m|=w
    q=m; h.c[q]=np.array((214,170,116))*v[q][:,None]; h.a[q]=255; b=nd.binary_dilation(m)&~m; h.c[b]=(58,36,22); h.a[b]=255
    cx,cy=48,64
    for g in range(8):
        t=g*tau/8+.2; L=14.5 if g%2==0 else 10.5; dd=np.abs((X+.5-cx)*sin(t)-(Y+.5-cy)*cos(t)); al=(X+.5-cx)*cos(t)+(Y+.5-cy)*sin(t); q=(al>0)&(al<L)&(dd<2.2*(1-al/L)+.3); h.pinta(q,(255,214,110)); 
    h.bola(cx,cy,7.5,AMBAR)
    # perilla de la barra, prendida y apagada
    for x0,viva in ((72,1),(100,0)):
        h.zona(x0,48,x0+24,78,COBRE if viva else (96,74,58),.2,50); h.marco(x0,48,x0+24,78,.35,.35); h.marco(x0+1,49,x0+23,77,1.4,.6); h.redondea(x0,48,x0+24,78,3); h.bola(x0+12,63,6,AMBAR if viva else (110,92,74))
    h.bola(134,54,4.4,(255,176,44))
    # pestaña de arriba: sin elegir y elegida, que se une con la franja del título
    for x,col in ((0,(66,42,24)),(56,CUERO)):
        h.zona(x,88,x+52,152,col,.26,60+x); h.marco(x,88,x+52,156,.4,.4); h.marco(x+1,89,x+51,156,1.5,.6); h.redondea(x,88,x+52,160,5)
        for y in range(98,146,8): h.pinta(np.s_[y:y+5,x+4:x+5],(206,164,104),.75); h.pinta(np.s_[y:y+5,x+47:x+48],(206,164,104),.75)
        for k in range(x+9,x+42,8): h.pinta(np.s_[92:93,k:k+5],(206,164,104),.75)
    h.a[146:152,0:52]=0
    return h.sale()

def generar(g):
    (g["save"])(fondo(),"gui/creative_menu"); (g["save"])(partes(),"gui/creative_parts")
    for k,(en,es) in TEXTOS.items(): g["EN"][k]=en; g["ES"][k]=es
