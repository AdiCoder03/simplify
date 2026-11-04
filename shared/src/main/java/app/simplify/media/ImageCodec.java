package app.simplify.media;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import java.io.*;
/** Decode from a temporary content grant, resize in memory, re-encode without EXIF/location metadata. */
public final class ImageCodec{
 public static byte[] read(Context context,Uri uri)throws Exception{if(uri==null||!"content".equals(uri.getScheme()))throw new IllegalArgumentException("Choose an image through Android's picker or share sheet.");ByteArrayOutputStream raw=new ByteArrayOutputStream();try(InputStream input=context.getContentResolver().openInputStream(uri)){if(input==null)throw new IOException("Could not read the image");byte[] buffer=new byte[65536];int n;while((n=input.read(buffer))>0){if(raw.size()+n>25*1024*1024)throw new IOException("Choose an image smaller than 25 MB");raw.write(buffer,0,n);}}byte[] bytes=raw.toByteArray();BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);if(bounds.outWidth<1||bounds.outHeight<1||(long)bounds.outWidth*bounds.outHeight>100_000_000L)throw new IOException("Unsupported or oversized image");ImageDecoder.Source source=ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes));Bitmap bitmap=ImageDecoder.decodeBitmap(source,(decoder,info,src)->{int w=info.getSize().getWidth(),h=info.getSize().getHeight();float scale=Math.min(1,2048f/Math.max(w,h));decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});ByteArrayOutputStream out=new ByteArrayOutputStream();bitmap.compress(Bitmap.CompressFormat.JPEG,88,out);bitmap.recycle();if(out.size()>5*1024*1024)throw new IOException("The normalized image is too large");return out.toByteArray();}
 private ImageCodec(){}
}
