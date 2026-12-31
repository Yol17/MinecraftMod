"""Dibuja objetos con volumen y luz de arriba a la izquierda, y los pasa a pixel art de N x N. Coordenadas de 0 a 32."""
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as nd
SS=8; R=32*SS
Y,X=np.mgrid[0:R,0:R]; X=(X+.5)/SS; Y=(Y+.5)/SS
L=np.array([-.55,-.65,.62]); L=L/np.linalg.norm(L)
def rampa(*h): return np.array([[int(c[i:i+2],16) for i in (0,2,4)] for c in h],float)
def ruido(esc,sem):
    g=np.random.default_rng(sem).random((int(32/esc)+3,)*2)
    return nd.zoom(g,R/(g.shape[0]-1)*1.0,order=1)[:R,:R]
class Lienzo:
    def __init__(s): s.z=np.full((R,R),-1e9); s.v=np.zeros((R,R)); s.m=np.full((R,R),-1); s.id=np.zeros((R,R),int); s.r=[]; s.n=0
    def mat(s,r):
        for i,q in enumerate(s.r):
            if q is r: return i
        s.r.append(r); return len(s.r)-1
    def pon(s,h,masc,r,z=0,tono=0,rug=1.,brillo=.0,pot=20):
        """h: altura; masc: dónde; tono: suma al valor (número o mapa)"""
        h=np.where(masc,h,0); gy,gx=np.gradient(h,1/SS); nn=np.sqrt(gx**2*rug**2+gy**2*rug**2+1)
        n=np.stack([-gx*rug/nn,-gy*rug/nn,1/nn],-1); d=(n@L)
        v=.12+.68*np.clip(d,0,1)+tono
        H=L+np.array([0,0,1.]); H/=np.linalg.norm(H); v=v+brillo*np.clip(n@H,0,1)**pot
        q=masc&(h+z>s.z); s.n+=1
        s.z[q]=(h+z)[q]; s.v[q]=v[q]; s.m[q]=s.mat(r); s.id[q]=s.n
    def capsula(s,a,b,ra,rb,r,**k):
        a,b=np.array(a,float),np.array(b,float); d=b-a; t=np.clip(((X-a[0])*d[0]+(Y-a[1])*d[1])/(d@d+1e-9),0,1)
        D=np.hypot(X-a[0]-t*d[0],Y-a[1]-t*d[1]); ra=ra+(rb-ra)*t
        s.pon(np.sqrt(np.clip(ra**2-D**2,0,None)),D<ra,r,**k)
    def tira(s,ps,rs,r,**k):
        """varias cápsulas fundidas en una sola forma"""
        h=np.zeros((R,R)); q=np.zeros((R,R),bool)
        for (a,b,ra,rb) in zip(ps,ps[1:],rs,rs[1:]):
            a,b=np.array(a,float),np.array(b,float); d=b-a; t=np.clip(((X-a[0])*d[0]+(Y-a[1])*d[1])/(d@d+1e-9),0,1)
            D=np.hypot(X-a[0]-t*d[0],Y-a[1]-t*d[1]); rr=ra+(rb-ra)*t; h=np.maximum(h,np.sqrt(np.clip(rr**2-D**2,0,None))); q|=D<rr
        s.pon(h,q,r,**k)
    def poli(s,p,r,borde=4,alto=None,**k):
        I=Image.new("L",(R,R)); ImageDraw.Draw(I).polygon([(x*SS,y*SS) for x,y in p],fill=1); q=np.array(I)>0
        d=nd.distance_transform_edt(q)/SS; u=np.clip(d/borde,0,1); h=np.sqrt(1-(1-u)**2)*(alto or borde); s.pon(nd.gaussian_filter(h,SS*.35),q,r,**k)
    def cara(s,p,r,v,z=0):
        I=Image.new("L",(R,R)); ImageDraw.Draw(I).polygon([(x*SS,y*SS) for x,y in p],fill=1); q=(np.array(I)>0)&(z>=s.z); s.n+=1
        s.z[q]=z; s.v[q]=v if np.isscalar(v) else v[q]; s.m[q]=s.mat(r); s.id[q]=s.n
    def sale(s,N,alfa=None,contorno=True):
        k=R//N; B=lambda a:a.reshape(N,k,N,k).swapaxes(1,2).reshape(N,N,-1)
        m=B(s.m); ids=B(s.id); v=B(s.v); o=np.zeros((N,N,4),np.uint8); lleno=(m>=0).mean(-1)>=.45
        dom=np.zeros((N,N),int); zz=np.zeros((N,N)); Z=B(s.z)
        for y in range(N):
            for x in range(N):
                if lleno[y,x]:
                    c=ids[y,x][m[y,x]>=0]; dom[y,x]=np.bincount(c).argmax()
        for y in range(N):
            for x in range(N):
                if not lleno[y,x]: continue
                q=ids[y,x]==dom[y,x]; r=s.r[m[y,x][q][0]]; val=v[y,x][q].mean(); zz[y,x]=Z[y,x][q].mean()
                i=int(np.clip(np.floor(val*(len(r)-1)+.5),1,len(r)-1))
                if contorno:
                    ab=lambda a,b: not(0<=a<N and 0<=b<N) or not lleno[a,b]
                    if ab(y+1,x) or ab(y,x+1): i=0
                    elif ab(y-1,x) or ab(y,x-1): i=min(i,1) 
                o[y,x,:3]=r[i]; o[y,x,3]=255 if alfa is None else alfa(r)
        # sombra donde una pieza pasa por encima de otra
        for y in range(1,N):
            for x in range(1,N):
                if lleno[y,x]:
                    for a,b in((y-1,x),(y,x-1)):
                        if lleno[a,b] and dom[a,b]!=dom[y,x] and zz[a,b]>zz[y,x]+.8:
                            o[y,x,:3]=(o[y,x,:3]*.72).astype(np.uint8); break
        return Image.fromarray(o)
