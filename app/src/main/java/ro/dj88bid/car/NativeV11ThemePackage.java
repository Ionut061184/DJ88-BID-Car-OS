package ro.dj88bid.car;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** Portable theme only: original referenced images, no local URI grants or widget IDs. */
final class NativeV11ThemePackage {
    static final int JSON_LIMIT=4*1024*1024,MAX_IMAGES=100;
    static final long IMAGE_LIMIT=20_000_000L,TOTAL_LIMIT=100_000_000L;
    static JSONObject portable(String json)throws Exception{
        if(json.getBytes(StandardCharsets.UTF_8).length>JSON_LIMIT)throw new IOException("Temă prea mare");
        JSONObject root=new JSONObject(json);if(!NativeV11Canvas.valid(root))throw new IOException("Structură temă invalidă");
        visit(root,new TreeSet<>(),true,0);return root;
    }
    static SortedSet<String> references(JSONObject root)throws Exception{
        SortedSet<String> keys=new TreeSet<>();visit(root,keys,false,0);if(keys.size()>MAX_IMAGES)throw new IOException("Prea multe imagini");return keys;
    }
    private static void visit(Object node,Set<String> keys,boolean sanitize,int depth)throws Exception{
        if(depth>32)throw new IOException("Structură prea adâncă");
        if(node instanceof JSONObject){JSONObject j=(JSONObject)node;
            String k=j.optString("kind");
            if(sanitize&&(k.equals("localVideo")||k.equals("androidWidget"))){j.put("target","");j.put("interactive",false);j.put("label",k.equals("localVideo")?"Video · reasociază":"Widget · reautorizează");}
            if(j.has("imageKey")&&!j.optString("imageKey").isEmpty())key(keys,j.optString("imageKey"));
            String wall=j.optString("wallpaper");if(wall.startsWith("import:"))key(keys,wall.substring(7));
            Iterator<String> fields=j.keys();while(fields.hasNext())visit(j.opt(fields.next()),keys,sanitize,depth+1);
        }else if(node instanceof JSONArray){JSONArray a=(JSONArray)node;for(int n=0;n<a.length();n++)visit(a.opt(n),keys,sanitize,depth+1);}
    }
    private static void key(Set<String> keys,String k)throws IOException{if(!k.matches("[a-f0-9]{64}"))throw new IOException("Referință imagine invalidă");keys.add(k);if(keys.size()>MAX_IMAGES)throw new IOException("Prea multe imagini");}
    static byte[] read(InputStream in,long max)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();copy(in,out,max);return out.toByteArray();}
    static void copy(InputStream in,OutputStream out,long max)throws IOException{
        byte[] buf=new byte[16384];int n;long size=0;
        while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Transfer întrerupt");size+=n;if(size>max)throw new IOException("Limită dimensiune depășită");out.write(buf,0,n);}
    }
    static void exportJson(OutputStream out,String raw)throws Exception{JSONObject theme=portable(raw);out.write(theme.toString().getBytes(StandardCharsets.UTF_8));}
    static JSONObject importJson(InputStream in,NativeV11Images store)throws Exception{JSONObject theme=portable(new String(read(in,JSON_LIMIT),StandardCharsets.UTF_8));for(String k:references(theme))store.verifiedFile(k);return theme;}
    static void exportZip(OutputStream out,String raw,NativeV11Images store)throws Exception{
        JSONObject theme=portable(raw);SortedSet<String> keys=references(theme);List<File> files=new ArrayList<>();long total=0;
        for(String key:keys){File f=store.verifiedFile(key);total+=f.length();if(total>TOTAL_LIMIT)throw new IOException("Pachet peste 100 MB");files.add(f);}
        try(ZipOutputStream zip=new ZipOutputStream(out)){
            zip.putNextEntry(new ZipEntry("theme.json"));zip.write(theme.toString().getBytes(StandardCharsets.UTF_8));zip.closeEntry();
            for(File f:files){zip.putNextEntry(new ZipEntry("images/"+f.getName()));try(InputStream in=new FileInputStream(f)){copy(in,zip,IMAGE_LIMIT);}zip.closeEntry();}
        }
    }
    static JSONObject importZip(InputStream in,NativeV11Images store)throws Exception{
        try(ZipInputStream zip=new ZipInputStream(in)){
            ZipEntry entry=zip.getNextEntry();if(entry==null||!"theme.json".equals(entry.getName()))throw new IOException("Pachet necunoscut: theme.json trebuie să fie primul");
            JSONObject theme=portable(new String(read(zip,JSON_LIMIT),StandardCharsets.UTF_8));zip.closeEntry();
            SortedSet<String> needed=references(theme);Set<String> seen=new HashSet<>();long total=0;
            while((entry=zip.getNextEntry())!=null){
                String name=entry.getName();if(!name.matches("images/[a-f0-9]{64}")||entry.isDirectory())throw new IOException("Intrare neacceptată");
                String key=name.substring(7);if(!needed.contains(key)||!seen.add(key))throw new IOException("Imagine duplicată sau nereferențiată");
                final long remaining=Math.min(IMAGE_LIMIT,TOTAL_LIMIT-total);
                class Bounded extends FilterInputStream{
                    long count;Bounded(){super(zip);}
                    @Override public int read(byte[] b,int off,int len)throws IOException{int n=super.read(b,off,len);if(n>0){count+=n;if(count>remaining)throw new IOException("Limită pachet depășită");}return n;}
                    @Override public int read()throws IOException{int v=super.read();if(v>=0&&++count>remaining)throw new IOException("Limită pachet depășită");return v;}
                    @Override public void close(){}
                }
                Bounded limited=new Bounded();store.importStream(limited,key);total+=limited.count;zip.closeEntry();
            }
            if(!seen.equals(needed))throw new IOException("Pachet incomplet");return theme;
        }
    }
    private NativeV11ThemePackage(){}
}
