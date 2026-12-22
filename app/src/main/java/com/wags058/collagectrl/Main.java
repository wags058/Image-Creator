package com.wags058.collagectrl;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.*;
import android.os.Build;
import android.os.ext.SdkExtensions;
import android.provider.Settings;
import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.util.ArrayList;

public class Main extends Activity {
    private ValueCallback<Uri[]> pending;
    private WebView web;
    private static final int PHOTO_PICKER=10, APK_PICKER=201, INSTALL_SETTINGS=202;
    private static final int MAX_PHOTOS=9;
    private static final long MAX_APK_BYTES=64L*1024*1024;
    private static final String APK_MIME="application/vnd.android.package-archive", APK_URI_PREF="apk-update-uri";
    private SharedPreferences prefs;
    private boolean importing;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private void setImporting(boolean active){importing=active;}
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
    private boolean hasReadGrant(Uri uri){
        if(uri==null)return false;
        for(UriPermission permission:getContentResolver().getPersistedUriPermissions())
            if(permission.isReadPermission()&&uri.equals(permission.getUri()))return true;
        return false;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("image-creator",MODE_PRIVATE);
        web=new WebView(this);
        web.setBackgroundColor(0xff17171d);
        setContentView(web);
        web.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                         insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){return true;}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(pending!=null){
                    cb.onReceiveValue(null);
                    return true;
                }
                pending=cb;
                if(!openPhotoPicker()){
                    pending=null;
                    cb.onReceiveValue(null);
                    toast("Could not open the photo picker.");
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Export(),"Gallery");
        web.loadUrl("file:///android_asset/index.html");
    }
    private boolean openPhotoPicker(){
        if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.TIRAMISU||
            (Build.VERSION.SDK_INT>=Build.VERSION_CODES.R&&
                SdkExtensions.getExtensionVersion(Build.VERSION_CODES.R)>=2)){
            Intent photos=new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*")
                .putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX,
                    Math.min(MAX_PHOTOS,MediaStore.getPickImagesMaxLimit()));
            try{
                startActivityForResult(photos,PHOTO_PICKER);
                return true;
            }catch(ActivityNotFoundException ignored){}
        }

        Intent files=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
        try{
            startActivityForResult(files,PHOTO_PICKER);
            return true;
        }catch(ActivityNotFoundException ignored){
            return false;
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==APK_PICKER){
            if(result==RESULT_OK&&data!=null&&data.getData()!=null)connectApkSource(data.getData());
            return;
        }
        if(request==INSTALL_SETTINGS){resumePendingInstall();return;}
        if(request!=PHOTO_PICKER||pending==null)return;
        ArrayList<Uri> files=new ArrayList<>();
        if(result==RESULT_OK&&data!=null){
            ClipData clip=data.getClipData();
            int n=clip==null?1:clip.getItemCount();
            for(int i=0;i<n&&files.size()<MAX_PHOTOS;i++){
                Uri u=clip==null?data.getData():clip.getItemAt(i).getUri();
                if(u!=null&&"content".equals(u.getScheme()))files.add(u);
            }
        }
        ValueCallback<Uri[]> cb=pending;
        pending=null;
        cb.onReceiveValue(files.isEmpty()?null:files.toArray(new Uri[0]));
    }
    public class Export {
        @JavascriptInterface public void update(){runOnUiThread(()->checkAppUpdate());}
        @JavascriptInterface public void save(String encoded,boolean share){
            ContentResolver resolver=getContentResolver();
            Uri file=null;
            try {
                byte[] jpg=android.util.Base64.decode(encoded,0);
                if(jpg.length<4||jpg[0]!=-1||jpg[1]!=-40)throw new IOException();
                ContentValues values=new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME,"Image Creator-"+System.currentTimeMillis()+".jpg");
                values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
                values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Image Creator");
                values.put(MediaStore.Images.Media.IS_PENDING,1);
                file=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
                if(file==null)throw new IOException();
                try(OutputStream out=resolver.openOutputStream(file)){out.write(jpg);}
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING,0);
                if(resolver.update(file,values,null,null)!=1)throw new IOException();
                final Uri saved=file;
                runOnUiThread(()->finishSave(saved,share));
            }catch(Exception ex){
                if(file!=null)try{resolver.delete(file,null,null);}catch(Exception ignored){}
                runOnUiThread(()->finishSave(null,false));
            }
        }
    }
    private void finishSave(Uri uri,boolean share){
        if(isDestroyed())return;
        web.evaluateJavascript("doneSaving()",null);
        Toast.makeText(this,uri==null?"Could not save. Check available storage.":"Saved to Pictures/Image Creator",Toast.LENGTH_SHORT).show();
        if(share)startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("image/jpeg")
            .putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"Share image"));
    }
    private void checkAppUpdate() {
        if (importing) return;
        String saved = prefs.getString(APK_URI_PREF, null);
        Uri uri = saved == null ? null : Uri.parse(saved);
        if (hasReadGrant(uri)) {
            inspectApk(uri, false);
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Connect app updates")
                    .setMessage("Select Image Creator.apk in Google Drive or Downloads once. Future taps of Update will also check that same file for a newer app version.")
                    .setPositiveButton("Choose APK", (dialog, which) -> chooseApk())
                    .setNegativeButton("Later", null)
                    .show();
        }
    }

    private void chooseApk() {
        if (importing) return;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        // Some cloud providers report APK files as generic binary documents.
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, APK_PICKER);
        } catch (Exception error) {
            toast("No file picker is available.");
        }
    }

    private void connectApkSource(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {}
        // The file is remembered only after its app identity and signature are verified.
        boolean persistent = hasReadGrant(uri);
        if (!persistent) {
            new AlertDialog.Builder(this)
                    .setTitle("APK access could not be saved")
                    .setMessage("Android did not grant ongoing access to this APK. You can check it now, but the app may ask you to select it again next time.")
                    .setPositiveButton("Check now", (dialog, which) -> inspectApk(uri, false))
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            inspectApk(uri, true);
        }
    }

    private void inspectApk(Uri uri, boolean remember) {
        if (importing) return;
        setImporting(true);
        io.execute(() -> {
            File temp = null;
            try {
                temp = File.createTempFile("apk-check-", ".apk", getCacheDir());
                try (InputStream input = getContentResolver().openInputStream(uri);
                     FileOutputStream output = new FileOutputStream(temp)) {
                    if (input == null) throw new Exception("APK file unavailable.");
                    byte[] buffer = new byte[8192];
                    long total = 0;
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        total += count;
                        if (total > MAX_APK_BYTES) throw new Exception("APK exceeds the update size limit.");
                        output.write(buffer, 0, count);
                    }
                }

                PackageInfo installed = getInstalledPackage();
                PackageInfo candidate = requireMatchingApk(temp, installed);
                long installedCode = versionCode(installed);
                long candidateCode = versionCode(candidate);

                if (remember) {
                    String previous = prefs.getString(APK_URI_PREF, null);
                    if (!prefs.edit().putString(APK_URI_PREF, uri.toString()).commit()) {
                        throw new Exception("Could not save the update source.");
                    }
                    if (previous != null && !previous.equals(uri.toString())) {
                        try {
                            getContentResolver().releasePersistableUriPermission(
                                    Uri.parse(previous), Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (SecurityException ignored) {}
                    }
                }

                if (candidateCode <= installedCode) {
                    runOnUiThread(() -> {
                        if (isDestroyed()) return;
                        setImporting(false);
                        toast(remember ? "App update source connected • up to date" : "App is up to date.");
                    });
                    return;
                }

                File verified = UpdateFileProvider.updateFile(this);
                if (verified.exists() && !verified.delete()) throw new Exception("Could not replace the cached APK.");
                if (!temp.renameTo(verified)) throw new Exception("Could not save the verified APK.");
                String version = candidate.versionName == null ? Long.toString(candidateCode) : candidate.versionName;
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    setImporting(false);
                    new AlertDialog.Builder(this)
                            .setTitle("Image Creator " + version + " available")
                            .setMessage("Install the verified app update? Saved JPGs will be retained. Save your current draft before installing.")
                            .setPositiveButton("Install update", (dialog, which) -> beginInstall())
                            .setNegativeButton("Later", null)
                            .show();
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    setImporting(false);
                    new AlertDialog.Builder(this)
                            .setTitle("App update check failed")
                            .setMessage(String.valueOf(error.getMessage()))
                            .setPositiveButton("Choose APK again", (dialog, which) -> chooseApk())
                            .setNegativeButton("Close", null)
                            .show();
                });
            } finally {
                if (temp != null && temp.exists()) temp.delete();
            }
        });
    }

    private PackageInfo getInstalledPackage() throws PackageManager.NameNotFoundException {
        int flags = Build.VERSION.SDK_INT >= 28
                ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        return getPackageManager().getPackageInfo(getPackageName(), flags);
    }

    private PackageInfo requireMatchingApk(File file, PackageInfo installed) throws Exception {
        int flags = Build.VERSION.SDK_INT >= 28
                ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo candidate = getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(), flags);
        if (candidate == null || !getPackageName().equals(candidate.packageName)) {
            throw new Exception("The selected APK belongs to a different app.");
        }
        Signature[] expected = signatures(installed);
        Signature[] actual = signatures(candidate);
        if (expected == null || actual == null || expected.length == 0
                || !new HashSet<>(Arrays.asList(expected)).equals(new HashSet<>(Arrays.asList(actual)))) {
            throw new Exception("The selected APK does not have this app's signing certificate.");
        }
        return candidate;
    }

    private static Signature[] signatures(PackageInfo info) {
        if (Build.VERSION.SDK_INT >= 28) {
            return info.signingInfo == null ? null : info.signingInfo.getApkContentsSigners();
        }
        return info.signatures;
    }

    private static long versionCode(PackageInfo info) {
        return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
    }

    private void beginInstall() {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(this)
                    .setTitle("Allow app updates")
                    .setMessage("Android needs your permission to install a verified update from Image Creator. Enable Allow from this source, then return to continue.")
                    .setPositiveButton("Open settings", (dialog, which) -> {
                        Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + getPackageName()));
                        try {
                            startActivityForResult(settings, INSTALL_SETTINGS);
                        } catch (Exception error) {
                            toast("Android installation settings are unavailable.");
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }
        resumePendingInstall();
    }

    private void resumePendingInstall() {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            toast("App installation permission was not enabled.");
            return;
        }
        if (importing) return;
        setImporting(true);
        io.execute(() -> {
            try {
                File file = UpdateFileProvider.updateFile(this);
                PackageInfo installed = getInstalledPackage();
                PackageInfo candidate = requireMatchingApk(file, installed);
                if (versionCode(candidate) <= versionCode(installed)) {
                    throw new Exception("There is no newer verified update to install.");
                }
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    setImporting(false);
                    Uri content = Uri.parse("content://" + getPackageName() + ".updates/update.apk");
                    Intent install = new Intent(Intent.ACTION_INSTALL_PACKAGE);
                    install.setDataAndType(content, APK_MIME);
                    install.setClipData(ClipData.newRawUri("Verified update", content));
                    install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        startActivity(install);
                    } catch (Exception error) {
                        toast("Android's package installer could not be opened.");
                    }
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    setImporting(false);
                    toast(String.valueOf(error.getMessage()));
                });
            }
        });
    }


    @Override protected void onDestroy(){io.shutdownNow();super.onDestroy();}
}
