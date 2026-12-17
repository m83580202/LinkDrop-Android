package com.linkdrop.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.ffmpeg.FFmpeg;
import kotlin.Unit;
import java.io.*;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
    private static final int BG=0xff101722, PANEL=0xff1b2636, INK=0xffedf3ff, MUTED=0xffa6b5ca, BLUE=0xff78a6ff;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final AtomicBoolean cancelled=new AtomicBoolean();
    private EditText link,proxy;
    private Spinner quality;
    private TextView status, details;
    private ProgressBar progress;
    private Button download, cancel, open;
    private volatile boolean busy=false, exporting=false;
    private volatile String processId;
    private Uri lastVideo;
    private boolean initialized;
    private final int[] heights={1080,720,480,0};
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(22),dp(28),dp(22),dp(28));
        scroll.addView(root); setContentView(scroll);
        root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(dp(22),dp(28)+insets.getSystemWindowInsetTop(),dp(22),dp(28)+insets.getSystemWindowInsetBottom());return insets;});
        root.addView(text("LINKDROP   /   MOBILE",12,BLUE,true));
        root.addView(text("Скачать видео",32,INK,true));
        root.addView(text("YouTube · Instagram · VK Видео\nRutube · Кинопоиск",15,MUTED,false));
        LinearLayout panel=new LinearLayout(this); panel.setOrientation(1); panel.setPadding(dp(16),dp(18),dp(16),dp(18)); panel.setBackground(bg(PANEL,18)); add(root,panel,22);
        panel.addView(text("ССЫЛКА НА ВИДЕО",12,MUTED,true));
        link=new EditText(this); link.setTextColor(INK); link.setHintTextColor(MUTED); link.setTextSize(16); link.setHint("https://..."); link.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI); link.setSingleLine(true); add(panel,link,6);
        Button paste=button("Вставить из буфера",false); add(panel,paste,8); paste.setOnClickListener(v->{ ClipboardManager c=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE); if(c.hasPrimaryClip()){ ClipData d=c.getPrimaryClip(); if(d!=null && d.getItemCount()>0)link.setText(d.getItemAt(0).coerceToText(this)); } });
        add(panel,text("КАЧЕСТВО MP4",12,MUTED,true),16);
        quality=new Spinner(this); ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new String[]{"До 1080p","До 720p","До 480p","Максимальное"}); a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); quality.setAdapter(a); add(panel,quality,4);
        download=button("Скачать MP4",true); add(panel,download,16); download.setOnClickListener(v->start());
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal); progress.setMax(100); progress.setProgressTintList(ColorStateList.valueOf(BLUE)); add(panel,progress,18);
        status=text("Готов к загрузке",15,INK,true); add(panel,status,8);
        details=text("Файлы: Downloads / LinkDrop",13,MUTED,false); details.setTextIsSelectable(true); add(panel,details,4);
        cancel=button("Отменить",false); cancel.setEnabled(false); add(panel,cancel,10); cancel.setOnClickListener(v->stop());
        open=button("Открыть последнее видео",false); open.setEnabled(false); add(root,open,16); open.setOnClickListener(v->viewVideo());
        Button settings=button("Настройки подключения",false); add(root,settings,8);
        LinearLayout options=new LinearLayout(this); options.setOrientation(1); options.setVisibility(View.GONE); add(root,options,10);
        options.addView(text("Прокси (необязательно). Без прокси используется обычное соединение.",14,MUTED,false));
        proxy=new EditText(this); proxy.setSingleLine(true); proxy.setTextColor(INK); proxy.setHintTextColor(MUTED); proxy.setHint("socks5://host:port"); proxy.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI); add(options,proxy,4);
        settings.setOnClickListener(v->options.setVisibility(options.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
        add(root,text("Скачивай только видео, на сохранение которых у тебя есть право. DRM-контент не поддерживается. Во время загрузки не закрывай приложение.",13,MUTED,false),18);
        acceptShare(getIntent());
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);acceptShare(i);}
    private void acceptShare(Intent i){if(Intent.ACTION_SEND.equals(i.getAction())){if(busy){Toast.makeText(this,"Сначала заверши текущую загрузку",Toast.LENGTH_SHORT).show();return;} String u=DownloadSpec.extract(i.getStringExtra(Intent.EXTRA_TEXT));if(u!=null)link.setText(u);else Toast.makeText(this,"Поддерживаемая ссылка не найдена",Toast.LENGTH_SHORT).show();}}
    private void start(){
        if(busy)return;
        String url=DownloadSpec.extract(link.getText().toString());
        if(url==null){link.setError("Вставь ссылку на поддерживаемую площадку");return;}
        String p=proxy.getText().toString().trim(); if(!DownloadSpec.validProxy(p)){proxy.setError("Укажи http(s)://host:port или socks5://host:port");status.setText("Проверь настройки прокси");return;}
        if("Кинопоиск".equals(DownloadSpec.platform(url))){new AlertDialog.Builder(this).setTitle("Кинопоиск").setMessage("Доступны только видео, которые поддерживает yt-dlp и которые не защищены DRM. Фильмы по подписке могут быть недоступны.").setNegativeButton("Назад",null).setPositiveButton("Продолжить",(d,w)->runDownload(url,p,heights[quality.getSelectedItemPosition()])).show();} else runDownload(url,p,heights[quality.getSelectedItemPosition()]);
    }
    private void runDownload(String url,String p,int height){
        busy=true; exporting=false; cancelled.set(false); processId=UUID.randomUUID().toString(); String id=processId;
        download.setEnabled(false); cancel.setEnabled(true); progress.setProgress(0); progress.setIndeterminate(true); status.setText("Подготовка · "+DownloadSpec.platform(url)); details.setText("Инициализация движка…"); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        worker.execute(()->{
            File dir=new File(getCacheDir(),"download-"+id);
            try{
                if(!dir.mkdirs())throw new IOException("Не удалось создать временную папку");
                if(!initialized){YoutubeDL.getInstance().init(getApplicationContext()); FFmpeg.getInstance().init(getApplicationContext()); initialized=true;}
                if(cancelled.get())throw new InterruptedIOException("Отменено");
                YoutubeDLRequest req=new YoutubeDLRequest(url);
                req.addOption("--no-playlist"); req.addOption("--no-mtime"); req.addOption("--newline"); req.addOption("--retries","3"); req.addOption("--socket-timeout","30"); req.addOption("-f",DownloadSpec.format(height)); req.addOption("--merge-output-format","mp4"); req.addOption("-o",new File(dir,"%(title).100B [%(id)s].%(ext)s").getAbsolutePath());
                if(!p.isEmpty())req.addOption("--proxy",p);
                YoutubeDL.getInstance().execute(req,id,(pct,eta,line)->{
                    if(cancelled.get())return Unit.INSTANCE;
                    runOnUiThread(()->{if(!busy || cancelled.get() || exporting)return; if(pct!=null && pct>=0){progress.setIndeterminate(false);progress.setProgress(Math.max(0,Math.min(99,pct.intValue())));status.setText("Загрузка · "+Math.max(0,Math.min(99,pct.intValue()))+"%");} details.setText(redact(line,p));});return Unit.INSTANCE;
                });
                if(cancelled.get())throw new InterruptedIOException("Отменено");
                File[] files=dir.listFiles((f,n)->n.toLowerCase(java.util.Locale.ROOT).endsWith(".mp4"));
                if(files==null||files.length!=1)throw new IOException("Не найден один готовый MP4-файл. Попробуй другое качество.");
                exporting=true; runOnUiThread(()->{cancel.setEnabled(false);progress.setIndeterminate(true);status.setText("Сохранение файла…");});
                if(cancelled.get())throw new InterruptedIOException("Отменено");
                Uri saved=publish(files[0]); String name=files[0].getName();
                runOnUiThread(()->{lastVideo=saved;open.setEnabled(true);progress.setIndeterminate(false);progress.setProgress(100);status.setText("Видео скачано");details.setText("Downloads/LinkDrop/"+name);});
            }catch(Exception e){String message=redact(e.getMessage()==null?e.toString():e.getMessage(),p);runOnUiThread(()->{progress.setIndeterminate(false);progress.setProgress(0);status.setText(cancelled.get()?"Загрузка отменена":"Не удалось скачать");details.setText(cancelled.get()?"Можно попробовать снова":message);});}
            finally {deleteTree(dir);runOnUiThread(()->{busy=false;exporting=false;processId=null;download.setEnabled(true);cancel.setEnabled(false);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);});}
        });
    }
    private Uri publish(File f)throws IOException{
        ContentValues values=new ContentValues(); values.put(MediaStore.Downloads.DISPLAY_NAME,f.getName()); values.put(MediaStore.Downloads.MIME_TYPE,"video/mp4"); values.put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/LinkDrop"); values.put(MediaStore.Downloads.IS_PENDING,1);
        Uri u=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values); if(u==null)throw new IOException("Не удалось создать файл в Downloads");
        try{try(InputStream in=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(u)){if(out==null)throw new IOException("Не удалось открыть файл");byte[] b=new byte[128*1024];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}ContentValues done=new ContentValues();done.put(MediaStore.Downloads.IS_PENDING,0);if(getContentResolver().update(u,done,null,null)<1)throw new IOException("Не удалось завершить сохранение");return u;}catch(Exception e){getContentResolver().delete(u,null,null);throw new IOException(e);}
    }
    private void stop(){if(!busy||exporting)return;cancelled.set(true);cancel.setEnabled(false);status.setText("Отмена…");String id=processId;new Thread(()->{while(busy&&id!=null&&id.equals(processId)&&!exporting){try{YoutubeDL.getInstance().destroyProcessById(id);Thread.sleep(200);}catch(Exception ignored){try{Thread.sleep(200);}catch(InterruptedException x){return;}}}}).start();}
    private void viewVideo(){if(lastVideo==null)return;try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(lastVideo,"video/mp4");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(i);}catch(Exception e){Toast.makeText(this,"Открой видео через приложение Файлы",Toast.LENGTH_LONG).show();}}
    private static String redact(String s,String p){if(s==null)return "";if(!p.isEmpty())s=s.replace(p,"[proxy]");s=s.replaceAll("(?i)(https?|socks5h?)://[^\\s/@]+:[^\\s/@]+@","$1://[credentials]@");return s.length()>2500?s.substring(s.length()-2500):s;}
    private static void deleteTree(File f){if(f.isDirectory()){File[] fs=f.listFiles();if(fs!=null)for(File child:fs)deleteTree(child);}f.delete();}
    @Override public void onBackPressed(){if(busy){new AlertDialog.Builder(this).setMessage("Идёт загрузка. Остаться в приложении?").setPositiveButton("Остаться",null).setNegativeButton("Отменить загрузку",(d,w)->stop()).show();}else super.onBackPressed();}
    @Override protected void onDestroy(){if(busy&&!exporting)stop();worker.shutdown();super.onDestroy();}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(2),1);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private Button button(String s,boolean primary){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(16);b.setTextColor(primary?BG:INK);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(48));b.setBackgroundTintList(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{0xff485364,primary?BLUE:0xff344357}));return b;}
    private void add(LinearLayout l,View v,int margin){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);l.addView(v,p);}
}
