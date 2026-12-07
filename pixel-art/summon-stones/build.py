"""Overlay Dui/Xun trigrams on vanilla base materials. Never writes Gen/Kun assets."""
from pathlib import Path
import io
import sys
import zipfile
sys.path.insert(0,'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite
from PIL import Image

ROOT=Path(__file__).resolve().parents[2]
OUT=ROOT/'src/main/resources/assets/adventure_long/textures/block'
HERE=Path(__file__).resolve().parent

def main():
    with zipfile.ZipFile(ROOT.parent/'.gradle/caches/fabric-loom/26.2/minecraft-client.jar') as jar:
        for name,material,broken,ink,light in [
            ('dui','prismarine',0,'#173f40','#b7e0cf'),
            ('xun','sandstone_top',2,'#6a452a','#f9e5b2')]:
            image=Image.open(io.BytesIO(jar.read('assets/minecraft/textures/block/'+material+'.png'))).convert('RGBA')
            image=image.crop((0,0,image.width,image.width)).resize((32,32),Image.Resampling.NEAREST)
            s=Sprite(32,32,snap=False)
            # Copy the native base pixels without interpolation.
            for y in range(32):
                for x in range(32):s.px(x,y,image.getpixel((x,y)))
            for row,y in enumerate([7,14,21]):
                spans=[(6,13),(18,25)] if row==broken else [(6,25)]
                for lo,hi in spans:
                    s.rect(lo,y,hi,y+3,ink,fill=True)
                    s.line(lo+1,y+2,hi-1,y+2,light)
            s.save_png(str(OUT/(name+'_stone_top.png')))
            s.save_png(str(HERE/(name+'_stone_top-preview.png')),scale=8)
    print('Dui: prismarine + broken top line. Xun: sandstone + broken bottom line. Gen/Kun untouched.')

if __name__=='__main__':main()
