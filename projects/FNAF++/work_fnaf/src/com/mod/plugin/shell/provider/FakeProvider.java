package com.mod.plugin.shell.provider;

import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

import com.fj.menu.MenuHook;

/**
 * Entry point kept from the original third-party plugin shell (declared in AndroidManifest.xml
 * with authority com.lostpawplay.fnafplusfanmade.ghprovider). Providers are created before
 * Application.onCreate, which gives us the earliest possible hook into the process.
 */
public class FakeProvider extends ContentProvider {

    private static final String TAG = "FJMOD";

    @Override
    public boolean onCreate() {
        try {
            Context ctx = getContext();
            Context appCtx = ctx == null ? null : ctx.getApplicationContext();
            Log.i(TAG, "FakeProvider.onCreate ctx=" + ctx + " app=" + appCtx);
            if (appCtx instanceof Application) {
                MenuHook.install((Application) appCtx);
            } else if (ctx instanceof Application) {
                MenuHook.install((Application) ctx);
            }
        } catch (Throwable t) {
            Log.e(TAG, "provider init failed", t);
        }
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
