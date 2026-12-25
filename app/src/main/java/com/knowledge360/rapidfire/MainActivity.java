package com.knowledge360.rapidfire;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.media.SoundPool;
import java.util.*;
import org.json.JSONArray;
import android.speech.tts.UtteranceProgressListener;
import android.view.View;
import android.view.WindowManager;
import android.webkit.*;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.*;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech tts;
    private volatile boolean ready;
    private SoundPool bells;
    private int tickId, revealId;
    private final Set<Integer> loadedBells = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<String, CompletableFuture<Boolean>> synth = new ConcurrentHashMap<>();
    private ValueCallback<Uri[]> fileCallback;
    private String pendingExport;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
        bells=new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).build();
        bells.setOnLoadCompleteListener((pool,id,status)->{if(status==0)loadedBells.add(id);});
        tickId=bells.load(this,R.raw.countdown_ting,1); revealId=bells.load(this,R.raw.answer_chime,1);
        getWindow().setStatusBarColor(0xff080d2b); getWindow().setNavigationBarColor(0xff080d2b);
        web = new WebView(this); web.setBackgroundColor(0xff080d2b);
        if (android.os.Build.VERSION.SDK_INT >= 35) web.setOnApplyWindowInsetsListener((v, insets) -> { android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.systemBars()); v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return insets; });
        setContentView(web);
        WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(true); s.setAllowContentAccess(true); s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false); s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient(){ @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){return !r.getUrl().toString().equals("https://appassets.androidplatform.net/index.html");} @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){Uri u=r.getUrl();if("appassets.androidplatform.net".equals(u.getHost())&&"/index.html".equals(u.getPath())){try{return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));}catch(IOException e){return null;}}return null;}});
        web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p){if(fileCallback!=null)fileCallback.onReceiveValue(null);fileCallback=cb;try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"text/plain","text/csv","application/csv","application/octet-stream"});startActivityForResult(i,100);return true;}catch(Exception e){fileCallback=null;cb.onReceiveValue(null);return true;}}});
        web.addJavascriptInterface(new Bridge(),"K360Android");
        tts=new TextToSpeech(this,status->{ready=status==TextToSpeech.SUCCESS;if(ready){tts.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){public void onStart(String id){} public void onDone(String id){finish(id,true);} public void onError(String id){finish(id,false);} public void onStop(String id,boolean interrupted){finish(id,false);}});js("window.k360VoicesReady && window.k360VoicesReady()");}});
        web.loadUrl("https://appassets.androidplatform.net/index.html");
    }
    private void finish(String id, boolean ok){if(id.startsWith("s")){CompletableFuture<Boolean> f=synth.remove(id);if(f!=null)f.complete(ok);}else if(id.startsWith("p")){js("window.k360SpeechDone("+id.substring(1)+","+ok+")");}}
    private void js(String code){runOnUiThread(()->{if(web!=null)web.evaluateJavascript(code,null);});}
    void exportStatus(String msg,boolean done,boolean error){js("window.k360ExportStatus("+JSONObject.quote(msg)+","+done+","+error+")");}
    private int voiceRank(Voice v, Locale locale){String n=v.getName().toLowerCase(Locale.ROOT);return v.getQuality()*3-v.getLatency()/5+(v.getLocale().equals(locale)?150:0)+(v.isNetworkConnectionRequired()?60:0)+(n.matches(".*(neural|natural|premium|enhanced|wavenet|studio).*" )?400:0);}
    private List<Voice> matchingVoices(String language){Locale locale=Locale.forLanguageTag(language);List<Voice> out=new ArrayList<>();if(!ready||tts==null)return out;Set<Voice> voices=tts.getVoices();if(voices!=null)for(Voice v:voices){if(v.getLocale().getLanguage().equals(locale.getLanguage())&&(v.getFeatures()==null||!v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)))out.add(v);}out.sort((x,y)->Integer.compare(voiceRank(y,locale),voiceRank(x,locale)));return out;}
    private boolean configure(String language,float speed,String voice){if(!ready||tts==null)return false;int r=tts.setLanguage(Locale.forLanguageTag(language));if(r==TextToSpeech.LANG_MISSING_DATA||r==TextToSpeech.LANG_NOT_SUPPORTED)return false;List<Voice> candidates=matchingVoices(language);if(!"auto".equals(voice))for(Voice v:candidates)if(v.getName().equals(voice)){if(tts.setVoice(v)==TextToSpeech.SUCCESS){tts.setSpeechRate(speed);tts.setPitch(1f);return true;}break;}for(Voice v:candidates){if(tts.setVoice(v)==TextToSpeech.SUCCESS)break;}tts.setSpeechRate(speed);tts.setPitch(1f);return true;}
    boolean synthesize(String text,String language,float speed,String voice,File dest) throws Exception {String id="s"+System.nanoTime();CompletableFuture<Boolean> f=new CompletableFuture<>();synth.put(id,f);runOnUiThread(()->{if(!configure(language,speed,voice)||tts.synthesizeToFile(text,new Bundle(),dest,id)==TextToSpeech.ERROR){synth.remove(id);f.complete(false);}});try{return f.get(45,TimeUnit.SECONDS);}finally{synth.remove(id);}}
    class Bridge {
        @JavascriptInterface public void speak(String text,String language,float speed,String voice,int id){runOnUiThread(()->{if(!configure(language,speed,voice)||tts.speak(text,TextToSpeech.QUEUE_FLUSH,new Bundle(),"p"+id)==TextToSpeech.ERROR)finish("p"+id,false);});}
        @JavascriptInterface public void stopSpeech(){runOnUiThread(()->{if(ready)tts.stop();});}
        @JavascriptInterface public void keepAwake(boolean on){runOnUiThread(()->{if(on)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);});}
        @JavascriptInterface public String listVoices(String language){JSONArray arr=new JSONArray();try{for(Voice v:matchingVoices(language)){JSONObject item=new JSONObject();item.put("id",v.getName());item.put("name",v.getName()+ (v.isNetworkConnectionRequired()?" • Online":" • Offline")+ (v.getQuality()>=Voice.QUALITY_HIGH?" • High quality":""));arr.put(item);}}catch(Exception ignored){}return arr.toString();}
        @JavascriptInterface public boolean playBell(boolean reveal){int id=reveal?revealId:tickId;SoundPool pool=bells;if(pool==null||!loadedBells.contains(id))return false;return pool.play(id,1f,1f,1,0,1f)!=0;}
        @JavascriptInterface public void exportVideo(String config){runOnUiThread(()->{if(pendingExport!=null){exportStatus("An export is already pending.",true,true);return;}pendingExport=config;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("video/mp4");i.putExtra(Intent.EXTRA_TITLE,"Knowledge360-RapidFire.mp4");try{startActivityForResult(i,101);}catch(Exception e){pendingExport=null;exportStatus("Cannot open file picker.",true,true);}});}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==100&&fileCallback!=null){fileCallback.onReceiveValue(result==RESULT_OK?WebChromeClient.FileChooserParams.parseResult(result,data):null);fileCallback=null;}if(request==101){String config=pendingExport;pendingExport=null;if(result!=RESULT_OK||data==null||data.getData()==null){exportStatus("Export cancelled.",true,false);return;}Uri uri=data.getData();worker.submit(()->{File out=null;try{runOnUiThread(()->getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));out=VideoExporter.create(this,new JSONObject(config));try(InputStream in=new FileInputStream(out);OutputStream os=getContentResolver().openOutputStream(uri,"w")){if(os==null)throw new IOException("Cannot write destination");byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)os.write(b,0,n);}exportStatus("MP4 saved with verified AAC audio track.",true,false);}catch(Exception e){exportStatus("Export failed: "+e.getMessage(),true,true);}finally{if(out!=null)out.delete();runOnUiThread(()->getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));}});}}
    @Override public void onBackPressed(){web.evaluateJavascript("window.k360Back()",v->{if(!"true".equals(v))super.onBackPressed();});}
    @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}if(bells!=null){bells.release();bells=null;}worker.shutdownNow();if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
