from PIL import Image, ImageDraw, ImageFont
S=4; W=400*S
im=Image.new("RGBA",(W,W),(0,0,0,0)); d=ImageDraw.Draw(im)
# round background
d.ellipse([8*S,8*S,392*S,392*S],fill=(46,58,82),outline=(201,150,72),width=12*S)
# sky gradient-ish band
d.ellipse([40*S,40*S,360*S,360*S],fill=(70,104,150))
# airship envelope
d.ellipse([70*S,80*S,330*S,185*S],fill=(214,206,188),outline=(120,90,60),width=5*S)
rib=Image.new("RGBA",(W,W),(0,0,0,0)); rd=ImageDraw.Draw(rib)
for x in (140,200,260):
    rd.ellipse([x*S-35*S,80*S,x*S+35*S,185*S],outline=(170,160,140),width=3*S)
mask=Image.new("L",(W,W),0); ImageDraw.Draw(mask).ellipse([76*S,86*S,324*S,179*S],fill=255)
im.paste(rib,(0,0),Image.composite(rib.split()[3],Image.new("L",(W,W),0),mask))
d=ImageDraw.Draw(im)
# fins
d.polygon([(300*S,110*S),(345*S,85*S),(335*S,132*S)],fill=(150,110,70))
d.polygon([(300*S,155*S),(345*S,180*S),(335*S,135*S)],fill=(150,110,70))
# gondola
d.line([(160*S,180*S),(170*S,200*S)],fill=(90,70,50),width=4*S)
d.line([(240*S,180*S),(230*S,200*S)],fill=(90,70,50),width=4*S)
d.rounded_rectangle([155*S,198*S,245*S,222*S],radius=6*S,fill=(181,130,60),outline=(110,78,40),width=3*S)
# departure board (flap display)
d.rounded_rectangle([80*S,240*S,320*S,330*S],radius=10*S,fill=(30,30,34),outline=(201,150,72),width=6*S)
font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf",34*S)
def flaps(y,text):
    x=96*S
    for ch in text:
        d.rounded_rectangle([x,y,x+24*S,y+34*S],radius=3*S,fill=(52,52,58))
        d.line([(x,y+17*S),(x+24*S,y+17*S)],fill=(20,20,22),width=2*S)
        d.text((x+12*S,y+17*S),ch,font=font,fill=(240,220,160),anchor="mm")
        x+=26*S
flaps(250*S,"5 MIN >")
flaps(288*S,"PORT  ")
im=im.resize((400,400),Image.LANCZOS); im.save("/tmp/logo/logo.png")
