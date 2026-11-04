package com.cobbleserverutils.banner;
import java.io.*;
import java.util.*;

/** Strictly ordered, bounded chunks; no paths are accepted over the network. */
public final class BackgroundTransfer39 {
    public static final class Message {
        public String op="", id="", name="", data="", error="";
        public int offset, total;
        public List<Backgrounds39.Image> catalog;
    }
    public static final class Incoming {
        public final String id,name;
        public final int total;
        public final long started=System.currentTimeMillis();
        private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        public Incoming(Message message) throws IOException {
            if (!BackgroundStore39.validId(message.id) || message.total<1 || message.total>Backgrounds39.MAX_BYTES)
                throw new IOException("Invalid image transfer.");
            id=message.id;name=message.name;total=message.total;
        }
        public void append(Message message) throws IOException {
            if (!id.equals(message.id) || total!=message.total || message.offset!=bytes.size()
                    || System.currentTimeMillis()-started>60000) throw new IOException("Image transfer expired or arrived out of order.");
            byte[] part;
            try { part=Base64.getDecoder().decode(message.data); } catch(RuntimeException e) { throw new IOException("Invalid image chunk."); }
            if(part.length<1 || part.length>Backgrounds39.CHUNK_BYTES || bytes.size()+part.length>total) throw new IOException("Image chunk exceeds transfer limits.");
            bytes.write(part);
        }
        public boolean complete() { return bytes.size()==total; }
        public byte[] finish() throws IOException {
            byte[] result=bytes.toByteArray();
            if(!complete() || !BackgroundStore39.digest(result).equals(id)) throw new IOException("Image transfer failed its integrity check.");
            return result;
        }
    }
    public static List<Message> chunks(String op,String id,String name,byte[] bytes) {
        List<Message> result=new ArrayList<>();
        for(int offset=0;offset<bytes.length;offset+=Backgrounds39.CHUNK_BYTES) {
            Message message=new Message();message.op=op;message.id=id;message.name=name;message.offset=offset;message.total=bytes.length;
            message.data=Base64.getEncoder().encodeToString(Arrays.copyOfRange(bytes,offset,Math.min(bytes.length,offset+Backgrounds39.CHUNK_BYTES)));result.add(message);
        }
        return result;
    }
    public static List<Message> catalog(List<Backgrounds39.Image> images){
        List<Message> result=new ArrayList<>();Message begin=new Message();begin.op="CATALOG_BEGIN";result.add(begin);
        for(int start=0;start<images.size();start+=16){Message part=new Message();part.op="CATALOG";part.catalog=List.copyOf(images.subList(start,Math.min(images.size(),start+16)));result.add(part);}
        Message end=new Message();end.op="CATALOG_END";result.add(end);return result;
    }
}
