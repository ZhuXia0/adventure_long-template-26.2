"""128px hand-authored pixel materials, matching the actual Dai Gui icon size.
Regenerate only item art; no model, animation or gameplay resource is touched.
"""
from pathlib import Path
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[2]
OUT=ROOT/'src/main/resources/assets/adventure_long/textures/item'
ART=Path(__file__).resolve().parent
INK='#20251e'; EDGE='#353829'; DARK='#29472b'; GREEN='#4d7538'; LIGHT='#8da74d'
GOLD='#ba923c'; BRIGHT='#ead071'; SHADE='#70562c'; STONE='#676d5c'; ROCKLIGHT='#a4aa87'

def icon(kind):
    im=Image.new('RGBA',(128,128));d=ImageDraw.Draw(im)
    if kind=='po_kong_mountain_shard':
        # Broken green mountain stone, opaque bevels and a golden mineral seam.
        d.polygon([(56,7),(78,13),(99,40),(101,72),(82,106),(57,120),(27,98),(17,64),(29,32)],fill=INK)
        d.polygon([(56,12),(76,18),(94,42),(94,69),(77,102),(57,113),(32,94),(23,63),(35,33)],fill=DARK)
        d.polygon([(56,12),(76,18),(67,53),(45,70),(35,33)],fill=LIGHT)
        d.polygon([(76,18),(94,42),(94,69),(67,53)],fill=GREEN)
        d.polygon([(45,70),(67,53),(94,69),(77,102),(57,113)],fill='#3d622e')
        d.polygon([(23,63),(35,33),(45,70),(57,113),(32,94)],fill='#354d2d')
        d.polygon([(37,34),(56,16),(66,27),(58,51),(45,59),(48,42)],fill=GOLD)
        d.polygon([(41,34),(55,21),(60,27),(54,46),(48,50),(51,36)],fill=BRIGHT)
        d.line([(77,29),(74,45),(80,56),(71,67),(76,80)],fill=EDGE,width=3)
        d.line([(39,76),(48,83),(46,93),(58,100)],fill='#172c22',width=3)
        d.line([(36,36),(29,62),(34,74)],fill='#71894a',width=2)
        d.line([(64,58),(85,69),(78,83)],fill='#67883e',width=2)
        d.line([(36,86),(41,92),(48,95)],fill='#5b713b',width=2)
        d.rectangle((73,88,76,90),fill='#729246')
        for x,y in [(51,27),(46,35),(43,44),(52,20)]:d.rectangle((x,y,x+2,y+2),fill='#f1d882')
    elif kind=='po_kong_core':
        # Irregular stony shell, a recessed warm core and layered mineral facets.
        d.polygon([(59,5),(84,16),(109,46),(115,76),(94,106),(64,121),(32,109),(12,81),(16,45),(37,19)],fill=INK)
        d.polygon([(59,12),(81,22),(102,49),(107,75),(88,101),(63,114),(37,103),(20,79),(23,48),(42,25)],fill=STONE)
        d.polygon([(59,12),(81,22),(73,39),(45,44),(23,48),(42,25)],fill=ROCKLIGHT)
        d.polygon([(102,49),(107,75),(88,101),(82,83),(88,56)],fill='#444d3f')
        d.polygon([(37,103),(63,114),(88,101),(80,89),(48,91)],fill='#555b46')
        d.polygon([(47,33),(73,31),(91,53),(91,79),(70,99),(43,91),(28,70),(34,47)],fill=SHADE)
        d.polygon([(47,38),(71,37),(85,56),(84,77),(67,92),(46,85),(35,68),(39,49)],fill=GOLD)
        d.polygon([(51,43),(69,43),(79,58),(77,74),(64,84),(48,77),(42,63)],fill=BRIGHT)
        d.polygon([(54,47),(68,49),(73,60),(67,73),(54,72),(48,62)],fill=GREEN)
        d.polygon([(55,49),(67,51),(64,60),(51,63)],fill='#b9c662')
        d.line([(52,19),(50,28),(42,31)],fill=EDGE,width=3)
        d.line([(96,79),(93,89),(87,93)],fill=EDGE,width=3)
        d.line([(23,67),(30,77),(30,86)],fill=EDGE,width=3)
        d.line([(47,39),(59,37),(68,39)],fill='#f1d882',width=2)
        d.line([(48,88),(64,95),(73,90)],fill='#977037',width=2)
        d.line([(41,53),(42,47),(48,42),(55,40)],fill='#f1d882',width=2)
        d.rectangle((86,42,89,45),fill='#b6b996')
    else:
        # Gen stone tablet with one solid upper line and two broken lower lines.
        d.polygon([(55,6),(82,19),(107,49),(101,85),(75,113),(46,121),(20,96),(15,55),(32,24)],fill=INK)
        d.polygon([(55,13),(78,25),(98,51),(94,82),(71,107),(47,114),(27,93),(22,57),(37,29)],fill=STONE)
        d.polygon([(55,13),(78,25),(65,39),(39,46),(22,57),(37,29)],fill=ROCKLIGHT)
        d.polygon([(98,51),(94,82),(71,107),(66,89),(78,53)],fill='#464d42')
        d.polygon([(39,46),(65,39),(78,53),(75,84),(60,103),(39,91),(29,65)],fill='#7c836d')
        for y in (52,69,86):
            segments=[(36,78)] if y==52 else [(36,51),(63,78)]
            for x0,x1 in segments:
                d.rectangle((x0-2,y-2,x1+2,y+7),fill='#42442e')
                d.rectangle((x0,y,x1,y+4),fill=GOLD)
                d.line((x0,y,x1,y),fill=BRIGHT,width=1)
                d.line((x0,y+5,x1,y+5),fill=SHADE,width=1)
        d.line([(83,29),(78,37),(80,43)],fill=EDGE,width=3)
        d.line([(28,83),(33,89),(31,94)],fill=EDGE,width=3)
        d.line([(47,24),(38,32),(34,41)],fill='#bbc19b',width=2)
        d.line([(82,93),(77,99),(72,101)],fill='#858e75',width=2)
        d.line([(52,102),(57,106),(62,103)],fill='#4e5748',width=2)
    return im

def main():
    names=['po_kong_mountain_shard','po_kong_core','gen_stone_shard']
    sheet=Image.new('RGBA',(384,128),(33,36,30,255))
    for i,name in enumerate(names):
        im=icon(name);assert im.size==(128,128)
        assert all(a in (0,255) for a in im.getchannel('A').getdata())
        im.save(OUT/(name+'.png'));im.save(ART/(name+'.png'))
        sheet.alpha_composite(im,(128*i,0))
        print(name,len(im.getcolors(16384)),'colors, 128x128')
    sheet.resize((768,256),Image.Resampling.NEAREST).save(ART/'preview.png')

if __name__=='__main__':main()
