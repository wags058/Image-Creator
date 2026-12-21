package com.wags058.collagectrl;
import android.app.Activity;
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
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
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
                if(pending!=null) pending.onReceiveValue(null);
                pending=cb;
                Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
                try {startActivityForResult(pick,10);}
                catch(ActivityNotFoundException ex){pending=null;cb.onReceiveValue(null);}
                return true;
            }
        });
        web.addJavascriptInterface(new Export(),"Gallery");
        web.loadUrl("file:///android_asset/index.html");
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=10||pending==null)return;
        ArrayList<Uri> files=new ArrayList<>();
        if(result==RESULT_OK&&data!=null){
            ClipData clip=data.getClipData();
            int n=clip==null?1:clip.getItemCount();
            for(int i=0;i<n;i++){
                Uri u=clip==null?data.getData():clip.getItemAt(i).getUri();
                if(u!=null&&"content".equals(u.getScheme()))files.add(u);
            }
        }
        ValueCallback<Uri[]> cb=pending;
        pending=null;
        cb.onReceiveValue(files.isEmpty()?null:files.toArray(new Uri[0]));
    }
    public class Export {
        @JavascriptInterface public void save(String encoded,boolean share){
            ContentResolver resolver=getContentResolver();
            Uri file=null;
            try {
                byte[] jpg=android.util.Base64.decode(encoded,0);
                if(jpg.length<4||jpg[0]!=-1||jpg[1]!=-40)throw new IOException();
                ContentValues values=new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME,"Collage Creator-"+System.currentTimeMillis()+".jpg");
                values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
                values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Collage Creator");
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
        Toast.makeText(this,uri==null?"Could not save. Check available storage.":"Saved to Pictures/Collage Creator",Toast.LENGTH_SHORT).show();
        if(share)startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("image/jpeg")
            .putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"Share collage"));
    }
}
