package com.example.drugscan;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends AppCompatActivity {
    private final int ink = Color.rgb(24, 43, 42), muted = Color.rgb(104, 123, 119), green = Color.rgb(18,124,114), pale = Color.rgb(240,247,245);
    private EditText query;
    private LinearLayout results;
    private ProgressBar progress;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private AlertDialog cameraDialog;
    private final ActivityResultLauncher<String> cameraPermission = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { if (granted) openCamera(); else Toast.makeText(this, "Camera permission is needed to scan a label.", Toast.LENGTH_LONG).show(); });

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(245,248,247)); getWindow().setNavigationBarColor(Color.rgb(245,248,247)); getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setBackgroundColor(Color.rgb(245,248,247));
        TextView top = new TextView(this); top.setText("DrugScan"); top.setTextColor(ink); top.setTextSize(21); top.setTypeface(null, 1); top.setPadding(dp(22), dp(18), dp(20), dp(18)); page.addView(top);
        ScrollView scroll = new ScrollView(this); LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(20), dp(8), dp(20), dp(28)); scroll.addView(content); page.addView(scroll, new LinearLayout.LayoutParams(-1,0,1)); setContentView(page);
        TextView title = text("Know what’s in your medicine", 27, ink, true); content.addView(title);
        TextView sub = text("Scan a medicine label or search by its name.", 15, muted, false); sub.setPadding(0,dp(7),0,dp(20)); content.addView(sub);
        query = new EditText(this); query.setSingleLine(true); query.setHint("Medicine or active ingredient"); query.setTextSize(16); query.setPadding(dp(15),0,dp(15),0); query.setBackground(round(Color.WHITE, 14)); content.addView(query, new LinearLayout.LayoutParams(-1,dp(54)));
        LinearLayout buttons = new LinearLayout(this); buttons.setOrientation(LinearLayout.HORIZONTAL); buttons.setPadding(0,dp(12),0,dp(20)); content.addView(buttons);
        Button scan = button("Scan label", green); Button search = button("Search", ink);
        buttons.addView(scan, new LinearLayout.LayoutParams(0,dp(50),1)); LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0,dp(50),1); right.leftMargin=dp(10); buttons.addView(search,right);
        scan.setOnClickListener(v -> { if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) openCamera(); else cameraPermission.launch(Manifest.permission.CAMERA); });
        search.setOnClickListener(v -> findDrug());
        progress = new ProgressBar(this); progress.setVisibility(View.GONE); content.addView(progress);
        results = new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL); content.addView(results);
        cardNote("Drug information is provided from FDA drug labeling. Check the package and ask a pharmacist or clinician if you’re unsure.");
    }

    private void findDrug() {
        String name=query.getText().toString().trim(); if(name.isEmpty()){query.setError("Enter a medicine name"); return;}
        results.removeAllViews(); progress.setVisibility(View.VISIBLE); io.execute(() -> {
            try {
                String term=URLEncoder.encode("openfda.brand_name:"+quote(name)+" OR openfda.generic_name:"+quote(name)+" OR openfda.substance_name:"+quote(name), "UTF-8");
                URL url=new URL("https://api.fda.gov/drug/label.json?search="+term+"&limit=4"); HttpURLConnection c=(HttpURLConnection)url.openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(15000); c.setRequestProperty("Accept","application/json");
                int code=c.getResponseCode(); java.io.InputStream stream=code<400?c.getInputStream():c.getErrorStream(); java.util.Scanner s=new java.util.Scanner(stream,"UTF-8").useDelimiter("\\A"); String body=s.hasNext()?s.next():"{}"; c.disconnect(); JSONObject json=new JSONObject(body); JSONArray entries=json.optJSONArray("results");
                runOnUiThread(() -> { progress.setVisibility(View.GONE); results.removeAllViews(); if(entries==null||entries.length()==0){cardNote("No matching FDA drug label was found. Try the active ingredient or a shorter name.");return;} for(int i=0;i<entries.length();i++) try{showEntry(entries.getJSONObject(i));}catch(Exception ignored){} });
            } catch(Exception e){runOnUiThread(() -> {progress.setVisibility(View.GONE); cardNote("Couldn’t load drug information. Check your internet connection and try again.");});}
        });
    }
    private String quote(String x){return "\\\""+x.replace("\\"," ").replace("\""," ")+"\\\"";}
    private void showEntry(JSONObject o) {
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(16),dp(16),dp(16),dp(16)); card.setBackground(round(Color.WHITE,16)); LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.bottomMargin=dp(12); results.addView(card,cp);
        String brand=first(o,"openfda","brand_name"), generic=first(o,"openfda","generic_name"); String title=brand.isEmpty()?generic:brand;
        add(card,title.isEmpty()?"Drug label":title,22,ink,true); if(!generic.isEmpty()&&!generic.equalsIgnoreCase(title)) add(card,"Active ingredient: "+generic,14,muted,false);
        String maker=first(o,"openfda","manufacturer_name"); if(!maker.isEmpty())add(card,"Manufacturer: "+maker,13,muted,false);
        section(card,"What it is used for",field(o,"indications_and_usage","purpose")); section(card,"Active ingredients",field(o,"active_ingredient")); section(card,"Directions",field(o,"dosage_and_administration")); section(card,"Warnings",field(o,"warnings","warnings_and_cautions","boxed_warning")); section(card,"Possible side effects",field(o,"adverse_reactions")); section(card,"Do not use if",field(o,"contraindications"));
        String updated=o.optString("effective_time", ""); if(!updated.isEmpty()) add(card,"Label updated: "+updated,12,muted,false);
    }
    private String field(JSONObject o,String...keys){for(String k:keys){JSONArray a=o.optJSONArray(k);if(a!=null&&a.length()>0){String x=a.optString(0,"").trim();if(!x.isEmpty())return x;}}return "";}
    private String first(JSONObject o,String object,String key){JSONObject f=o.optJSONObject(object);if(f==null)return "";JSONArray a=f.optJSONArray(key);return a==null||a.length()==0?"":a.optString(0,"");}
    private void section(LinearLayout parent,String label,String value){if(value==null||value.isEmpty())return;add(parent,label,15,green,true);add(parent,trim(value),14,ink,false);}
    private String trim(String s){s=s.replaceAll("\\s+"," ").trim();return s.length()>1500?s.substring(0,1500)+"…":s;}
    private void cardNote(String message){LinearLayout c=new LinearLayout(this);c.setPadding(dp(16),dp(16),dp(16),dp(16));c.setBackground(round(Color.WHITE,16));TextView t=text(message,14,muted,false);c.addView(t);results.addView(c);}
    private void add(LinearLayout p,String value,int size,int color,boolean bold){TextView t=text(value,size,color,bold);t.setPadding(0,dp(3),0,dp(7));p.addView(t);}
    private TextView text(String v,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(v);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,1);return t;}
    private Button button(String label,int color){Button b=new Button(this);b.setText(label);b.setTextColor(Color.WHITE);b.setTextSize(14);b.setAllCaps(false);b.setBackground(round(color,12));return b;}
    private android.graphics.drawable.GradientDrawable round(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}

    private void openCamera(){
        PreviewView preview=new PreviewView(this); LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(12),dp(12),dp(12),dp(12)); TextView hint=text("Point at the medicine name on the label",15,ink,true);box.addView(hint);box.addView(preview,new LinearLayout.LayoutParams(-1,0,1)); TextView status=text("Keep the label steady. Text will be detected automatically.",13,muted,false);box.addView(status);
        cameraDialog=new AlertDialog.Builder(this).setView(box).setNegativeButton("Close",(d,w)->{}).create();cameraDialog.show();WindowManager.LayoutParams lp=cameraDialog.getWindow().getAttributes();lp.width=getResources().getDisplayMetrics().widthPixels-dp(28);lp.height=(int)(getResources().getDisplayMetrics().heightPixels*.78);cameraDialog.getWindow().setAttributes(lp);
        ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this); future.addListener(()->{try{ProcessCameraProvider provider=future.get();Preview p=new Preview.Builder().build();p.setSurfaceProvider(preview.getSurfaceProvider()); AtomicBoolean done=new AtomicBoolean(false);ImageAnalysis analysis=new ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();com.google.mlkit.vision.text.TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);analysis.setAnalyzer(Executors.newSingleThreadExecutor(), image->{analyze(image,recognizer,done,status);});provider.unbindAll();provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,p,analysis);}catch(Exception e){Toast.makeText(this,"Could not start camera.",Toast.LENGTH_SHORT).show();}},ContextCompat.getMainExecutor(this));
    }
    private void analyze(ImageProxy proxy,com.google.mlkit.vision.text.TextRecognizer recognizer,AtomicBoolean done,TextView status){
        if(done.get()){proxy.close();return;} if(proxy.getImage()==null){proxy.close();return;} InputImage img=InputImage.fromMediaImage(proxy.getImage(),proxy.getImageInfo().getRotationDegrees()); recognizer.process(img).addOnSuccessListener(result->{if(done.get())return;List<String> lines=new ArrayList<>();for(com.google.mlkit.vision.text.Text.TextBlock block:result.getTextBlocks())for(com.google.mlkit.vision.text.Text.Line line:block.getLines()){String x=line.getText().trim();if(x.length()>2&&x.length()<80)lines.add(x);}if(lines.size()>=1&&done.compareAndSet(false,true)){runOnUiThread(()->{if(cameraDialog!=null&&cameraDialog.isShowing())cameraDialog.dismiss();chooseLine(lines);});}}).addOnCompleteListener(t->proxy.close());
    }
    private void chooseLine(List<String> lines){String[] options=lines.toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Choose the medicine name").setItems(options,(d,i)->{query.setText(options[i]);findDrug();}).setNegativeButton("Cancel",null).show();}
    @Override protected void onDestroy(){super.onDestroy();io.shutdown();}
}

