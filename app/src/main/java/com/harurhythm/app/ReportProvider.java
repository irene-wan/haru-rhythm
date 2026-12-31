package com.harurhythm.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.List;

/** Only opaque, per-export PDF URIs, app-private directory, read only on share. */
public final class ReportProvider extends ContentProvider {
    @Override public boolean onCreate(){return true;}
    static File directory(android.content.Context c){return new File(c.getCacheDir(),"visit-reports");}
    private File resolve(Uri uri) throws FileNotFoundException {
        List<String> s=uri==null?java.util.Collections.emptyList():uri.getPathSegments();
        if(uri==null||!(getContext().getPackageName()+".reports").equals(uri.getAuthority())||s.size()!=2||!"pdf".equals(s.get(0))
                ||!s.get(1).matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.pdf"))throw new FileNotFoundException("공유할 보고서가 없습니다.");
        File f=new File(directory(getContext()),s.get(1)); if(!f.isFile()||System.currentTimeMillis()-f.lastModified()>24L*3600*1000)
            throw new FileNotFoundException("공유 기간이 지났습니다. 새 보고서를 만들어 주세요.");
        return f;
    }
    @Override public String getType(Uri uri){try{resolve(uri);return "application/pdf";}catch(FileNotFoundException e){return null;}}
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException("읽기 전용입니다.");return ParcelFileDescriptor.open(resolve(uri),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
        ArrayList<String> cols=new ArrayList<>();
        if(projection==null){cols.add(OpenableColumns.DISPLAY_NAME);cols.add(OpenableColumns.SIZE);}
        else for(String k:projection)if(OpenableColumns.DISPLAY_NAME.equals(k)||OpenableColumns.SIZE.equals(k))cols.add(k);
        MatrixCursor cursor=new MatrixCursor(cols.toArray(new String[0]));
        try{File f=resolve(uri);Object[] vals=new Object[cols.size()];for(int i=0;i<vals.length;i++)vals[i]=OpenableColumns.SIZE.equals(cols.get(i))?f.length():"하루리듬_진료용기록.pdf";cursor.addRow(vals);}catch(FileNotFoundException ignored){}
        return cursor;
    }
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
