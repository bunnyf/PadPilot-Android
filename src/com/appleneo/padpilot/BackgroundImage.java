package com.appleneo.padpilot;

import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.graphics.*;
import android.net.Uri;
import android.os.CancellationSignal;
import java.io.*;

/** Streams cloud-backed documents into a bounded, seekable file before decoding. */
final class BackgroundImage {
    static final int LIMIT=20*1024*1024;
    static final class TooLarge extends IOException {}
    static final class InvalidImage extends IOException {}
    private BackgroundImage(){}

    static Intent picker(boolean drive){
        // Request a copy directly from Drive. OPEN_DOCUMENT goes through the
        // system's DocumentsUI, even when Drive is the selected storage root.
        Intent pick=new Intent(drive?Intent.ACTION_GET_CONTENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if(drive)pick.setPackage("com.google.android.apps.docs");
        return pick;
    }

    static Uri selected(Intent intent){
        if(intent==null)return null;
        Uri uri=intent.getData();
        if(uri!=null&&ContentResolver.SCHEME_CONTENT.equals(uri.getScheme()))return uri;
        ClipData items=intent.getClipData();
        if(items!=null&&items.getItemCount()==1){
            uri=items.getItemAt(0).getUri();
            if(uri!=null&&ContentResolver.SCHEME_CONTENT.equals(uri.getScheme()))return uri;
        }
        android.os.Parcelable stream=intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if(stream instanceof Uri && ContentResolver.SCHEME_CONTENT.equals(((Uri)stream).getScheme()))
            return (Uri)stream;
        return null;
    }
    static Bitmap decode(File file)throws IOException{
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file),(decoder,info,source)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight(),longest=Math.max(w,h);
            if(w<1 || h<1 || longest>16384 || (long)w*h>120000000L)
                throw new IllegalArgumentException("Invalid dimensions");
            if(longest>2048)decoder.setTargetSize(Math.max(1,w*2048/longest),Math.max(1,h*2048/longest));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
        });
    }
    private static void copy(AssetFileDescriptor source,File temp,CancellationSignal cancel)throws IOException{
        if(source==null)throw new FileNotFoundException();
        long length=source.getLength();
        if(length>LIMIT)throw new TooLarge();
        try(InputStream in=source.createInputStream();OutputStream out=new FileOutputStream(temp)){
            byte[] buf=new byte[32768];
            int total=0,n;
            while((n=in.read(buf))!=-1){
                cancel.throwIfCanceled();
                if(n==0)throw new IOException("Empty read");
                if((total+=n)>LIMIT)throw new TooLarge();
                out.write(buf,0,n);
            }
            if(total==0||length>0&&total<length)throw new IOException("Incomplete image");
        }
    }
    static Bitmap read(ContentResolver resolver,Uri uri,File cache,CancellationSignal cancel)throws IOException{
        File temp=File.createTempFile("photo-",".tmp",cache);
        try{
            // Some document providers only supply an image rendition. Others
            // only implement a normal open. Neither stream has to be seekable.
            for(int attempt=0;attempt<2;attempt++){
                cancel.throwIfCanceled();
                try(AssetFileDescriptor source=attempt==0?
                        resolver.openTypedAssetFileDescriptor(uri,"image/*",null,cancel):
                        resolver.openAssetFileDescriptor(uri,"r",cancel)){
                    copy(source,temp,cancel);
                }catch(TooLarge e){throw e;}
                catch(IOException|RuntimeException e){
                    if(attempt==0)continue;
                    throw e;
                }
                cancel.throwIfCanceled();
                try{return decode(temp);}
                catch(IOException|IllegalArgumentException e){
                    if(attempt==1)throw new InvalidImage();
                }
            }
            throw new InvalidImage();
        }finally{temp.delete();}
    }
    // Stage the processed copy next to the destination for an atomic rename.
    static File stage(Bitmap decoded,File destination)throws IOException{
        File next=File.createTempFile("background-",".tmp",destination.getParentFile());
        try(FileOutputStream out=new FileOutputStream(next)){
            if(!decoded.compress(Bitmap.CompressFormat.JPEG,92,out))throw new IOException();
            return next;
        }catch(IOException|RuntimeException|OutOfMemoryError e){
            next.delete();
            throw e;
        }
    }
}
