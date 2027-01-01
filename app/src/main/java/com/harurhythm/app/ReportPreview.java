package com.harurhythm.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;
import static com.harurhythm.app.ReportActivity.*;

/** A private local proof of the exact PDF the chooser will receive. Never launches a recipient automatically. */
final class ReportPreview extends Dialog {
    private final Activity activity;
    private final ReportData data;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private LinearLayout body,pageControls;
    private ScrollView scroll;
    private TextView status,position;
    private Button previous,next,share;
    private CheckBox memo;
    private ImageView pageImage;
    private Uri owned;
    private int page,count,serial;
    private boolean sent,closed,loading;
    ReportPreview(Activity a,ReportData data){super(a);activity=a;this.data=data;}
    private int dp(float v){return Math.round(v*activity.getResources().getDisplayMetrics().density);}
    private LinearLayout layout(int orientation){LinearLayout l=new LinearLayout(activity);l.setOrientation(orientation);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView text(String label,int size,boolean headline){
        TextView t=new TextView(activity);t.setText(label);t.setTextSize(size);t.setTextColor(headline?INK:QUIET);
        t.setTypeface(Typeface.create(headline?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        t.setTextLocale(java.util.Locale.KOREAN);return t;
    }
    private Button action(String label,boolean primary,Runnable run){
        Button b=new Button(activity);b.setAllCaps(false);b.setText(label);b.setTextSize(15);b.setTextColor(primary?Color.WHITE:FOREST);
        b.setGravity(Gravity.CENTER);b.setLetterSpacing(0);b.setStateListAnimator(null);b.setMinimumWidth(dp(48));b.setMinWidth(dp(48));b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));
        b.setPadding(dp(10),dp(4),dp(10),dp(4));GradientDrawable shape=new GradientDrawable();shape.setColor(primary?FOREST:SAGE);shape.setCornerRadius(dp(9));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x30395446),shape,null));b.setOnClickListener(v->run.run());return b;
    }
    private void space(LinearLayout host,int n){host.addView(new Space(activity),1,dp(n));}
    private void divider(LinearLayout host){View v=new View(activity);v.setBackgroundColor(RULE);host.addView(v,-1,dp(1));}
    private void weight(LinearLayout row,View child){row.addView(child,new LinearLayout.LayoutParams(0,-2,1));}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);requestWindowFeature(Window.FEATURE_NO_TITLE);Window w=getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);w.setStatusBarColor(CREAM);w.setNavigationBarColor(CREAM);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        LinearLayout root=layout(LinearLayout.VERTICAL);root.setGravity(Gravity.TOP);root.setBackgroundColor(CREAM);setContentView(root);
        w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);
        LinearLayout top=layout(LinearLayout.HORIZONTAL);top.setPadding(dp(16),dp(6),dp(12),dp(6));
        TextView title=text("PDF 미리보기",21,true);
        if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);weight(top,title);
        top.addView(action("닫기",false,this::dismiss));root.addView(top);divider(root);
        scroll=new ScrollView(activity);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=layout(LinearLayout.VERTICAL);body.setGravity(Gravity.TOP);body.setPadding(dp(16),dp(14),dp(16),dp(14));scroll.addView(body);
        body.addView(text(ReportData.period(data.start,data.end),17,true));
        if(data.noteDays>0){
            memo=new CheckBox(activity);memo.setText("개인 메모도 PDF에 포함");memo.setTextColor(INK);memo.setTextSize(15);
            memo.setButtonTintList(ColorStateList.valueOf(FOREST));memo.setMinHeight(dp(48));memo.setChecked(false);
            memo.setOnCheckedChangeListener((b,on)->regenerate());body.addView(memo);
        }else space(body,5);
        status=text("",14,false);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);body.addView(status);space(body,12);
        pageImage=new ImageView(activity);pageImage.setScaleType(ImageView.ScaleType.FIT_CENTER);pageImage.setAdjustViewBounds(true);
        pageImage.setBackgroundColor(Color.WHITE);pageImage.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);body.addView(pageImage,-1,-2);
        pageControls=layout(LinearLayout.HORIZONTAL);previous=action("이전",false,()->turn(page-1));next=action("다음",false,()->turn(page+1));
        position=text("",15,true);position.setGravity(Gravity.CENTER);pageControls.addView(previous);weight(pageControls,position);pageControls.addView(next);
        space(body,10);body.addView(pageControls);space(body,8);
        body.addView(text("선택한 앱으로만 사본이 전달돼요. 전달한 사본은 받은 앱에 남을 수 있어요.",14,false));divider(root);
        LinearLayout footer=layout(LinearLayout.VERTICAL);footer.setPadding(dp(16),dp(8),dp(16),dp(8));share=action("이 PDF 공유하기",true,this::send);footer.addView(share,-1,-2);root.addView(footer);
        regenerate();
    }
    private boolean notes(){return memo!=null&&memo.isChecked();}
    private void state(boolean busy){
        loading=busy;share.setEnabled(!busy&&owned!=null);share.setAlpha(share.isEnabled()?1f:.48f);
        previous.setEnabled(!busy&&owned!=null&&page>0);previous.setAlpha(previous.isEnabled()?1f:.48f);
        next.setEnabled(!busy&&owned!=null&&page+1<count);next.setAlpha(next.isEnabled()?1f:.48f);
        pageControls.setVisibility(count>1?View.VISIBLE:View.GONE);
        position.setText(count>0?(page+1)+" / "+count+"쪽":"");
    }
    private void regenerate(){
        int ticket=++serial;releaseOwned();pageImage.setImageDrawable(null);pageImage.setVisibility(View.GONE);page=count=0;
        final boolean include=notes();final ReportData snapshot=data.forExport(include);
        if(snapshot.rows.isEmpty()){status.setText("메모만 있는 기간이에요. 메모를 포함하면 미리볼 수 있어요.");state(false);return;}
        status.setText("기기 안에서 PDF를 만드는 중이에요.");state(true);
        io.execute(()->{
            Uri uri=null;
            try{
                uri=ReportPdf.build(activity.getApplicationContext(),snapshot,include);
                Render first=render(uri,0);final Uri file=uri;
                main.post(()->{
                    if(!active(ticket)){first.image.recycle();discard(file);return;}
                    owned=file;sent=false;count=first.count;page=0;display(first.image,include);
                });
            }catch(Exception e){if(uri!=null)discard(uri);main.post(()->{if(active(ticket))fail();});}
        });
    }
    private boolean active(int ticket){return !closed&&!activity.isFinishing()&&!activity.isDestroyed()&&ticket==serial;}
    private static final class Render{final int count;final Bitmap image;Render(int n,Bitmap b){count=n;image=b;}}
    private Render render(Uri uri,int n)throws IOException{
        // Same provider file and exact bytes we grant to the chooser after an explicit share.
        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(local(uri),ParcelFileDescriptor.MODE_READ_ONLY);
            PdfRenderer renderer=new PdfRenderer(fd);PdfRenderer.Page sheet=renderer.openPage(n)){
            int w=Math.max(600,Math.min(1140,activity.getResources().getDisplayMetrics().widthPixels));
            int h=Math.round((float)w*sheet.getHeight()/sheet.getWidth());
            Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);bitmap.eraseColor(Color.WHITE);
            try{sheet.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);return new Render(renderer.getPageCount(),bitmap);}
            catch(RuntimeException e){bitmap.recycle();throw e;}
        }
    }
    private void display(Bitmap bitmap,boolean include){
        pageImage.setImageBitmap(bitmap);pageImage.setVisibility(View.VISIBLE);
        pageImage.setContentDescription((page+1)+"쪽, "+(page==0?"기간 요약과 지표별 기록":"기간별 그래프 또는 날짜별 상세 기록")+". 같은 수치는 보고서 화면에서도 읽을 수 있어요.");
        status.setText("기록 "+(include?data.rows.size():data.measuredDays)+"일 · 개인 메모 "+(include?"포함":"제외")+" · "+count+"쪽");state(false);
    }
    private void turn(int to){
        if(loading||owned==null||to<0||to>=count)return;final int ticket=++serial;final Uri file=owned;state(true);
        io.execute(()->{try{Render rendered=render(file,to);main.post(()->{
            if(!active(ticket)){rendered.image.recycle();return;}page=to;display(rendered.image,notes());scroll.smoothScrollTo(0,0);});}
            catch(Exception ex){main.post(()->{if(active(ticket))fail();});}});
    }
    private void fail(){releaseOwned();page=count=0;pageImage.setImageDrawable(null);pageImage.setVisibility(View.GONE);state(false);
        status.setText("미리보기를 만들지 못했어요. 기기 저장 공간을 확인한 뒤 닫고 다시 열어 주세요.");}
    private File local(Uri u){return new File(ReportProvider.directory(activity.getApplicationContext()),u.getLastPathSegment());}
    private void discard(Uri u){if(u!=null)local(u).delete();}
    private void releaseOwned(){if(!sent)discard(owned);owned=null;sent=false;}
    private void send(){
        if(loading||owned==null)return;Intent send=new Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM,owned).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri("진료용 기록",owned));
        try{activity.startActivity(Intent.createChooser(send,"보고서를 받을 앱"));sent=true;}
        catch(ActivityNotFoundException ex){Toast.makeText(activity,"PDF를 받을 수 있는 앱이 없어요.",Toast.LENGTH_LONG).show();}
    }
    @Override public void dismiss(){
        closed=true;++serial;releaseOwned();if(pageImage!=null)pageImage.setImageDrawable(null);io.shutdown();super.dismiss();
    }
}
