package com.lizard.hsknowledge;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/** 把 filesDir 下的 update.apk 与 diag/*.txt 以 content URI 暴露给系统（安装器 / 分享）。 */
public class ApkFileProvider extends ContentProvider {
    private static final String AUTHORITY = "com.lizard.hsknowledge.fileprovider";

    @Override
    public boolean onCreate() { return true; }

    private File resolve(Uri uri) {
        String p = uri.getPath();
        File base = getContext().getFilesDir();
        if ("/update.apk".equals(p)) return new File(base, "update.apk");
        if (p != null && p.startsWith("/diag/")) {
            String name = p.substring("/diag/".length());
            if (name.length() > 0 && name.indexOf('/') < 0 && !name.contains(".."))
                return new File(new File(base, "diag"), name);
        }
        return null;
    }

    @Override
    /** 安装器有时会先查文件名和大小：给一份真实元信息，别返回 null，
     *  否则个别系统会认为这个 content URI 无效、直接不弹安装界面。 */
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        File f = resolve(uri);
        MatrixCursor c = new MatrixCursor(new String[]{"_display_name", "_size"});
        if (f != null && f.exists()) c.addRow(new Object[]{f.getName(), f.length()});
        return c;
    }

    @Override
    public String getType(Uri uri) {
        File f = resolve(uri);
        return (f != null && f.getName().endsWith(".txt"))
                ? "text/plain" : "application/vnd.android.package-archive";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) { return null; }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File f = resolve(uri);
        if (f == null) throw new FileNotFoundException(uri.toString());
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }
}
