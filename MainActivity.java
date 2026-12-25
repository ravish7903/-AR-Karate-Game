package com.ravish.khushi;
import android.app.*; import android.content.*; import android.content.pm.ResolveInfo;
import android.graphics.Color; import android.hardware.camera2.*; import android.media.MediaPlayer;
import android.os.*; import android.speech.RecognizerIntent; import android.speech.tts.TextToSpeech;
import android.widget.*; import android.view.*;
import java.io.*; import java.net.*; import java.util.*; import org.json.*;

public class MainActivity extends Activity {
  static final String MODEL="openai/gpt-oss-120b";
  static final String[] LANGS={"hi","en","bn","ta","te","mr","gu","kn","ml","pa","ur","ja","zh","de","fr","ko","pt","it","es","id","nl","tr","fil","pl","sv","bg","ro","ar","cs","el","fi","hr","ms","sk","da","uk","ru","hu","no","vi"};
  SharedPreferences p; TextView log; ScrollView scroll; EditText input; Spinner lang;
  TextToSpeech tts; MediaPlayer player; JSONArray history=new JSONArray();

  final BroadcastReceiver power=new BroadcastReceiver(){ public void onReceive(Context c, Intent i){
    Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    int pc=b.getIntExtra("level",0)*100/b.getIntExtra("scale",100);
    String a=i.getAction();
    if(a.equals(Intent.ACTION_POWER_CONNECTED)) say("बाबू, चार्ज लग गया। अभी "+pc+" प्रतिशत है।");
    else if(a.equals(Intent.ACTION_POWER_DISCONNECTED)) say("चार्जर निकल गया। "+pc+" प्रतिशत चार्ज है।");
    else say("जानू, चार्ज कम है, चार्जर लगा लो।");
  }};

  protected void onCreate(Bundle s){
    super.onCreate(s);
    p=getSharedPreferences("k",0);
    LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(32,32,32,32);
    root.setBackgroundColor(Color.parseColor("#111A30")); root.setFitsSystemWindows(true);
    ImageView icon=new ImageView(this); icon.setImageResource(R.drawable.icon); root.addView(icon,-1,300);
    lang=new Spinner(this); List<String> names=new ArrayList<>();
    for(String l:LANGS){ Locale x=Locale.forLanguageTag(l); names.add(x.getDisplayLanguage(x)); }
    lang.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));
    lang.setSelection(p.getInt("lang",0)); root.addView(lang);
    button(root,"⚙ चाबियाँ डालें",v->settings());
    scroll=new ScrollView(this); log=new TextView(this); log.setTextColor(Color.WHITE); log.setTextSize(17);
    scroll.addView(log); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    input=new EditText(this); input.setHint("यहाँ लिखें…"); input.setTextColor(Color.WHITE); input.setHintTextColor(Color.GRAY); root.addView(input);
    button(root,"भेजें",v->{ String t=input.getText().toString().trim(); input.setText(""); if(!t.isEmpty()) handle(t); });
    button(root,"🎤 बोलिए",v->listen());
    setContentView(root);
    tts=new TextToSpeech(this,st->{});
    IntentFilter f=new IntentFilter(Intent.ACTION_POWER_CONNECTED);
    f.addAction(Intent.ACTION_POWER_DISCONNECTED); f.addAction(Intent.ACTION_BATTERY_LOW);
    registerReceiver(power,f);
  }
  protected void onDestroy(){ unregisterReceiver(power); tts.shutdown(); super.onDestroy(); }

  void button(LinearLayout r,String t,View.OnClickListener l){
    Button b=new Button(this); b.setText(t); b.setOnClickListener(l);
    b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#5B6FD6"))); r.addView(b);
  }
  String code(){ int i=lang.getSelectedItemPosition(); p.edit().putInt("lang",i).apply(); return LANGS[i]; }

  void settings(){
    LinearLayout l=new LinearLayout(this); l.setOrientation(1);
    String[] keys={"groq","eleven","voice"}, hints={"Groq API Key","ElevenLabs API Key","Voice ID"};
    EditText[] e=new EditText[3];
    for(int i=0;i<3;i++){ e[i]=new EditText(this); e[i].setHint(hints[i]); e[i].setSingleLine(); e[i].setText(p.getString(keys[i],"")); l.addView(e[i]); }
    new AlertDialog.Builder(this).setTitle("चाबियाँ").setView(l).setPositiveButton("सेव",(d,w)->{
      for(int i=0;i<3;i++) p.edit().putString(keys[i],e[i].getText().toString().trim()).apply(); }).show();
  }
  void listen(){
    if(player!=null){ player.release(); player=null; }
    tts.stop();
    try{ startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
      .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      .putExtra(RecognizerIntent.EXTRA_LANGUAGE,code()),1); }
    catch(Exception x){ show("फ़ोन में Google voice typing चालू करें।"); }
  }
  protected void onActivityResult(int q,int r,Intent d){
    if(q==1&&r==RESULT_OK&&d!=null) handle(d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).get(0));
  }
  void show(String s){ log.append(s+"\n\n"); scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN)); }
  void handle(String t){ show("आप: "+t); if(!command(t.toLowerCase())) ask(t); }

  static boolean has(String t,String... w){ for(String x:w) if(t.contains(x)) return true; return false; }
  boolean command(String t){
    if(has(t,"flash","torch","फ्लैश","फ़्लैश","टॉर्च")){
      boolean off=has(t,"off","ऑफ","बंद","बुझा");
      try{ CameraManager c=(CameraManager)getSystemService(CAMERA_SERVICE);
        for(String id:c.getCameraIdList()) if(Boolean.TRUE.equals(c.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))){
          c.setTorchMode(id,!off); say(off?"फ्लैश बंद कर दिया, सोना।":"फ्लैश जला दिया, बाबू।"); break; }
      }catch(Exception x){ say("फ्लैश नहीं चल पाया।"); }
      return true;
    }
    if(!has(t,"open","ओपन","खोलो","खोल दो")) return false;
    String[][] alias={{"यूट्यूब","youtube"},{"व्हाट्सएप","whatsapp"},{"व्हाट्सऐप","whatsapp"},{"व्हाट्सअप","whatsapp"},{"इंस्टाग्राम","instagram"},{"फेसबुक","facebook"},{"कैमरा","camera"},{"क्रोम","chrome"}};
    for(String[] a:alias) t=t.replace(a[0],a[1]);
    Intent m=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
    ResolveInfo best=null; String name="";
    for(ResolveInfo r:getPackageManager().queryIntentActivities(m,0)){
      String n=r.loadLabel(getPackageManager()).toString().toLowerCase();
      if(t.contains(n)&&n.length()>name.length()){ best=r; name=n; }
    }
    if(best==null) return false;
    show("खुशी: "+name+" खोल रही हूँ, जानू।");
    startActivity(getPackageManager().getLaunchIntentForPackage(best.activityInfo.packageName));
    return true;
  }

  HttpURLConnection post(String url,String header,String value,JSONObject body) throws Exception{
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
    c.setConnectTimeout(20000); c.setReadTimeout(30000); c.setDoOutput(true);
    c.setRequestProperty(header,value); c.setRequestProperty("Content-Type","application/json");
    try(OutputStream o=c.getOutputStream()){ o.write(body.toString().getBytes("UTF-8")); }
    if(c.getResponseCode()!=200) throw new IOException("कोड "+c.getResponseCode());
    return c;
  }
  static byte[] read(InputStream in) throws IOException{
    ByteArrayOutputStream o=new ByteArrayOutputStream(); byte[] b=new byte[8192]; int n;
    while((n=in.read(b))>0) o.write(b,0,n); return o.toByteArray();
  }
  void ask(String text){
    String language=Locale.forLanguageTag(code()).getDisplayLanguage(Locale.ENGLISH);
    new Thread(()->{ try{
      JSONObject user=new JSONObject().put("role","user").put("content",text);
      JSONArray msgs=new JSONArray().put(new JSONObject().put("role","system").put("content",
        "You are Khushi, a sweet, affectionate female AI assistant. Reply only in "+language+", in 1-3 short spoken sentences without emojis. Begin with a warm pet name such as babu, sona, jaanu or darling in that language. Be honest that you are an AI if asked. Never guilt-trip, act jealous or discourage time with other people."));
      for(int i=Math.max(0,history.length()-10);i<history.length();i++) msgs.put(history.get(i));
      msgs.put(user);
      HttpURLConnection c=post("https://api.groq.com/openai/v1/chat/completions","Authorization","Bearer "+p.getString("groq",""),
        new JSONObject().put("model",MODEL).put("reasoning_effort","low").put("messages",msgs));
      String a=new JSONObject(new String(read(c.getInputStream()),"UTF-8")).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
      history.put(user).put(new JSONObject().put("role","assistant").put("content",a));
      runOnUiThread(()->say(a));
    }catch(Exception x){ runOnUiThread(()->show("Groq में दिक्कत: "+x.getMessage())); } }).start();
  }

  void say(String text){
    show("खुशी: "+text);
    String key=p.getString("eleven",""), voice=p.getString("voice",""), l=code();
    new Thread(()->{ try{
      JSONObject body=new JSONObject().put("text",text).put("model_id","eleven_flash_v2_5");
      HttpURLConnection c=post("https://api.elevenlabs.io/v1/text-to-speech/"+voice,"xi-api-key",key,body);
      File f=new File(getCacheDir(),"v.mp3");
      byte[] audio=read(c.getInputStream());
      try(FileOutputStream o=new FileOutputStream(f)){ o.write(audio); }
      runOnUiThread(()->{ try{ if(player!=null) player.release(); player=new MediaPlayer();
        player.setDataSource(f.getPath()); player.prepare(); player.start(); }catch(Exception x){ show("आवाज़ नहीं चली।"); } });
    }catch(Exception x){ runOnUiThread(()->{ show("ElevenLabs: "+x.getMessage()+" (फ़ोन की आवाज़ इस्तेमाल हो रही है)");
      tts.setLanguage(Locale.forLanguageTag(l)); tts.speak(text,0,null,"k"); }); } }).start();
  }
}
