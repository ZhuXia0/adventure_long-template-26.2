"""Read and write Minecraft gzip-compressed NBT structure templates."""

import gzip
import io
import struct


def read_nbt(path):
    stream=io.BytesIO(gzip.decompress(path.read_bytes()))
    def read(fmt):return struct.unpack('>'+fmt,stream.read(struct.calcsize('>'+fmt)))[0]
    def string():return stream.read(read('H')).decode('utf-8')
    def payload(kind):
        if kind in range(1,7):return read({1:'b',2:'h',3:'i',4:'q',5:'f',6:'d'}[kind])
        if kind==8:return string()
        if kind==9:
            subtype=read('B');return subtype,[payload(subtype) for _ in range(read('i'))]
        if kind==10:
            result={}
            while True:
                t=read('B')
                if t==0:return result
                name=string();result[name]=(t,payload(t))
        if kind in [7,11,12]:return [read({7:'b',11:'i',12:'q'}[kind]) for _ in range(read('i'))]
        raise ValueError(kind)
    kind=read('B');name=string();return name,payload(kind)

def write_nbt(path,name,root):
    def string(value):
        raw=value.encode();return struct.pack('>H',len(raw))+raw
    def payload(kind,value):
        if kind in range(1,7):return struct.pack('>'+{1:'b',2:'h',3:'i',4:'q',5:'f',6:'d'}[kind],value)
        if kind==8:return string(value)
        if kind==9:
            subtype,rows=value
            return bytes([subtype])+struct.pack('>i',len(rows))+b''.join(payload(subtype,row) for row in rows)
        if kind==10:return b''.join(bytes([t])+string(key)+payload(t,v) for key,(t,v) in value.items())+b'\0'
        if kind in [7,11,12]:return struct.pack('>i',len(value))+b''.join(struct.pack('>'+{7:'b',11:'i',12:'q'}[kind],v) for v in value)
        raise ValueError(kind)
    path.write_bytes(gzip.compress(b'\x0a'+string(name)+payload(10,root),mtime=0))

def blocks(root):
    palette=root['palette'][1][1]
    return {tuple(row['pos'][1][1]):palette[row['state'][1]]['Name'][1] for row in root['blocks'][1][1]}
