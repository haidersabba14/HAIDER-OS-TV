package com.haider.receiver;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.net.wifi.WifiManager;
import android.text.format.Formatter;
import android.view.*;
import android.widget.*;
import android.provider.Settings;
import java.util.*;

public class ReceiverActivity extends Activity {
    TextView info,pinView;
    int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onCreate(Bundle b){super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);root.setPadding(dp(26),dp(24),dp(26),dp(24));root.setBackgroundColor(Color.rgb(5,15,34));setContentView(root);
        TextView title=new TextView(this);title.setText("HAIDER REMOTE");title.setTextColor(Color.WHITE);title.setTextSize(28);title.setGravity(Gravity.CENTER);root.addView(title);
        TextView sub=new TextView(this);sub.setText("ANDROID RECEIVER • Wi-Fi CONTROL");sub.setTextColor(Color.rgb(56,205,235));sub.setGravity(Gravity.CENTER);sub.setPadding(0,dp(8),0,dp(24));root.addView(sub);
        info=new TextView(this);info.setTextColor(Color.WHITE);info.setTextSize(18);info.setGravity(Gravity.CENTER);root.addView(info);
        pinView=new TextView(this);pinView.setTextColor(Color.rgb(56,205,235));pinView.setTextSize(34);pinView.setGravity(Gravity.CENTER);pinView.setPadding(0,dp(22),0,dp(22));root.addView(pinView);
        TextView hint=new TextView(this);hint.setText("Connect your iPhone to the same Wi-Fi network. Enter the IP and PIN in HAIDER Remote.");hint.setTextColor(Color.LTGRAY);hint.setGravity(Gravity.CENTER);root.addView(hint);
        Button accessibility=new Button(this);accessibility.setText("ENABLE NAVIGATION ACCESS");root.addView(accessibility);accessibility.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button start=new Button(this);start.setText("START RECEIVER");root.addView(start);start.setOnClickListener(v->startReceiver());
        ensurePin();showConnection();startReceiver();
    }
    void ensurePin(){android.content.SharedPreferences p=getSharedPreferences("receiver",0);if(!p.contains("pin")){String pin=String.format(Locale.US,"%06d",new Random().nextInt(1000000));p.edit().putString("pin",pin).apply();}}
    void showConnection(){
        WifiManager wm=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
        String ip="Wi-Fi unavailable";
        if(wm!=null&&wm.isWifiEnabled()){int n=wm.getConnectionInfo().getIpAddress();ip=Formatter.formatIpAddress(n);}
        String pin=getSharedPreferences("receiver",0).getString("pin","------");
        info.setText("IP ADDRESS\n"+ip+"\n\nPORT  "+ReceiverServerService.PORT);
        pinView.setText("PAIRING PIN\n"+pin);
    }
    void startReceiver(){try{Intent i=new Intent(this,ReceiverServerService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}catch(Exception e){Toast.makeText(this,"Unable to start receiver: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
    @Override protected void onResume(){super.onResume();if(info!=null)showConnection();}
}