package ro.dj88bid.car;
import android.content.Context;
import android.net.Uri;
import android.graphics.*;
import android.util.LruCache;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

/** Private, content-addressed image store. Imports preserve the original bytes. */
final class NativeV11Images {
    private static final long MAX_BYTES=20000000L, MAX_PIXELS=8000000L;
    private final Context context;
    private final File dir;
    private final NativeV11TextureCache cache;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    NativeV11Images(Context c,NativeV11TextureCache cache){context=c;this.cache=cache;dir=new File(c.getFilesDir(),"v11-images");}
    String importImage(Uri uri)throws Exception{try(InputStream in=context.getContentResolver().openInputStream(uri)){return importStream(in,null);}}
    synchronized String importStream(InputStream source,String expected)throws Exception{
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Stocare indisponibilă");
        File tmp=File.createTempFile("import-",".tmp",dir);
        try{
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            try(OutputStream out=new FileOutputStream(tmp)){InputStream in=source;
                if(in==null)throw new IOException("Imagine indisponibilă");
                byte[] buffer=new byte[16384];int n;long size=0;
                while((n=in.read(buffer))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Import întrerupt");size+=n;if(size>MAX_BYTES)throw new IOException("Limită 20 MB");digest.update(buffer,0,n);out.write(buffer,0,n);}
            }
            BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeFile(tmp.getPath(),bounds);
            if(bounds.outWidth<=0||bounds.outHeight<=0||(long)bounds.outWidth*bounds.outHeight>MAX_PIXELS)throw new IOException("Imagine invalidă sau peste 8 megapixeli");
            if(!Arrays.asList("image/png","image/jpeg","image/gif","image/webp","image/bmp","image/x-ms-bmp").contains(bounds.outMimeType))throw new IOException("Format imagine neacceptat");
            StringBuilder id=new StringBuilder();for(byte b:digest.digest())id.append(String.format(Locale.ROOT,"%02x",b&255));
            String key=id.toString();if(expected!=null&&!expected.equals(key))throw new IOException("Hash imagine diferit");File target=new File(dir,key);
            if(target.exists()){if(!verifiedFile(key).isFile())throw new IOException("Imagine existentă invalidă");return key;}
            if(!tmp.renameTo(target))throw new IOException("Nu pot salva imaginea");
            return key;
        }finally{if(tmp.exists())tmp.delete();}
    }
    File verifiedFile(String key)throws Exception{
        if(key==null||!key.matches("[a-f0-9]{64}"))throw new IOException("Identificator imagine invalid");File f=new File(dir,key);if(!f.isFile()||f.length()>MAX_BYTES)throw new IOException("Imagine lipsă sau prea mare: "+key);
        MessageDigest hash=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Verificare întreruptă");hash.update(buf,0,n);}}StringBuilder hex=new StringBuilder();for(byte v:hash.digest())hex.append(String.format(Locale.ROOT,"%02x",v&255));if(!key.equals(hex.toString()))throw new IOException("Imagine coruptă");return f;
    }
    Bitmap load(String key){
        if(!key.matches("[a-f0-9]{64}"))return null;
        File file=new File(dir,key);return file.isFile()?cache.imported(file,key):null;
    }
    static RectF fit(RectF r,int w,int h,String mode){
        if(w<=0||h<=0||"fill".equals(mode))return new RectF(r);
        float sx=r.width()/w,sy=r.height()/h,s="cover".equals(mode)?Math.max(sx,sy):Math.min(sx,sy);
        return new RectF(r.centerX()-w*s/2,r.centerY()-h*s/2,r.centerX()+w*s/2,r.centerY()+h*s/2);
    }
    boolean draw(Canvas c,RectF r,String key,String mode,int alpha){
        Bitmap b=load(key);if(b==null)return false;
        Paint p=paint;p.setAlpha(Math.max(0,Math.min(255,alpha)));c.save();c.clipRect(r);c.drawBitmap(b,null,fit(r,b.getWidth(),b.getHeight(),mode),p);c.restore();return true;
    }
}
