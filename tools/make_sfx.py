import numpy as np, wave, sys
SR=44100
out=sys.argv[1]
def tone(f, d, amp=0.5, decay=6.0, harm=(1,0.35,0.12)):
    t=np.arange(int(SR*d))/SR
    s=sum(a*np.sin(2*np.pi*f*(k+1)*t) for k,a in enumerate(harm))
    env=np.exp(-decay*t)*np.minimum(1,t/0.006)
    return amp*s*env
def seq(notes, gap):
    total=int(SR*(gap*(len(notes)-1)+notes[-1][1]))+1
    y=np.zeros(total)
    for i,(f,d,a) in enumerate(notes):
        x=tone(f,d,a); st=int(SR*gap*i); y[st:st+len(x)]+=x
    return y
def save(name,y):
    y=y/max(1e-9,np.max(np.abs(y)))*0.85
    # fade out
    n=int(SR*0.02); y[-n:]*=np.linspace(1,0,n)
    d=(y*32767).astype(np.int16)
    with wave.open(f"{out}/{name}.wav","wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(d.tobytes())
C6,E6,G6,C7=1046.5,1318.5,1568.0,2093.0
save("success", seq([(C6,0.5,0.6),(E6,0.5,0.6),(G6,0.7,0.7)],0.09))
# wrong: soft descending boop
t=np.arange(int(SR*0.35))/SR
f=np.linspace(420,260,len(t)); ph=2*np.pi*np.cumsum(f)/SR
save("wrong", 0.5*np.sin(ph)*np.exp(-7*t)*np.minimum(1,t/0.01))
save("levelup", seq([(C6,0.4,0.5),(E6,0.4,0.5),(G6,0.4,0.5),(C7,1.0,0.7)],0.12))
save("pop", tone(880,0.12,0.6,decay=30))
save("chest", seq([(G6,0.3,0.4),(C7,0.3,0.5),(E6*2,0.9,0.6)],0.08))
