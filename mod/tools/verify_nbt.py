#!/usr/bin/env python3
"""回读校验结构 NBT：结构完整、索引不越界、无未注册方块。"""
import os, glob, struct, sys, re, zipfile

BAD = {"ultramarine:roof_tile"}
# 已注册方块（原版 + ultramarine 已注册屋瓦）
def registered():
    reg = set()
    base = "/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0"
    for jar in os.listdir(f"{base}/mods"):
        if not jar.endswith(".jar"): continue
        try: z = zipfile.ZipFile(f"{base}/mods/{jar}")
        except Exception: continue
        for n in z.namelist():
            if "/blockstates/" in n:
                reg.add(n.split("/")[1] + ":" + os.path.basename(n)[:-5])
    return reg

REG = registered()
BASE_NS = {"minecraft"}

class R:
    def __init__(self, b): self.b=b; self.o=0
    def u8(self): v=self.b[self.o]; self.o+=1; return v
    def i16(self): v=struct.unpack(">h",self.b[self.o:self.o+2])[0]; self.o+=2; return v
    def u16(self): v=struct.unpack(">H",self.b[self.o:self.o+2])[0]; self.o+=2; return v
    def i32(self): v=struct.unpack(">i",self.b[self.o:self.o+4])[0]; self.o+=4; return v
    def s(self): l=self.u16(); v=self.b[self.o:self.o+l].decode("utf-8"); self.o+=l; return v

def skip(r,t):
    if t in (1,): r.o+=1
    elif t==2: r.o+=2
    elif t==3: r.o+=4
    elif t==4: r.o+=8
    elif t in (5,): r.o+=4
    elif t==6: r.o+=8
    elif t==7: r.o+=r.i32()
    elif t==8: r.s()
    elif t==9:
        et=r.u8(); c=r.i32()
        for _ in range(c): skip(r,et)
    elif t==10:
        while True:
            tt=r.u8()
            if tt==0: break
            r.s(); skip(r,tt)
    elif t==11:
        c=r.i32(); r.o+=4*c
    elif t==12:
        c=r.i32(); r.o+=8*c

def parse(path):
    b=open(path,'rb').read(); r=R(b)
    root=r.u8(); r.s()
    pal=[]; blocks=[]; size=None
    while True:
        tt=r.u8()
        if tt==0: break
        nm=r.s()
        if nm=="size":
            et=r.u8(); c=r.i32(); size=[r.i32() for _ in range(c)]
        elif nm=="palette":
            et=r.u8(); c=r.i32()
            for _ in range(c):
                r.u8(); r.s()  # compound 头 + 空名
                ft=r.u8(); fn=r.s(); pal.append(r.s())
                r.u8()  # END
        elif nm=="blocks":
            et=r.u8(); c=r.i32()
            for _ in range(c):
                r.u8(); r.s()  # compound 头 + 空名
                while True:
                    ft=r.u8()
                    if ft==0: break
                    fn=r.s()
                    if fn=="Pos":
                        pet=r.u8(); pc=r.i32(); pos=[r.i32() for _ in range(pc)]
                    elif fn=="State":
                        state=r.i32()
                    else: skip(r,ft)
                blocks.append((pos,state))
        else:
            skip(r,tt)
    return size,pal,blocks,r.o,len(b)

def main():
    sdir=sys.argv[1]; problems=0
    for nbt in sorted(glob.glob(sdir+"/*.nbt")):
        size,pal,blocks,off,ln=parse(nbt)
        errs=[]
        if off!=ln: errs.append(f"解析结束偏移{off}!=文件{ln}")
        for _,st in blocks:
            if st<0 or st>=len(pal): errs.append(f"索引越界{st}")
        for n in pal:
            ns=n.split(":")[0]
            if n in BAD: errs.append(f"未注册方块{n}")
            if ns not in BASE_NS and n not in REG: errs.append(f"未在jar注册{n}")
        tag="OK" if not errs else "ERR"
        if errs: problems+=1
        print(f"[{tag}] {os.path.basename(nbt)} size={size} pal={len(pal)} blocks={len(blocks)} {'; '.join(errs)}")
    print("\n问题数:",problems)

if __name__=="__main__": main()
