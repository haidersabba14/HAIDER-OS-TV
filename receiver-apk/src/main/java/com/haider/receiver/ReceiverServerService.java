package com.haider.receiver;

import android.app.*;
import android.content.*;
import android.net.wifi.WifiManager;
import android.os.*;
import android.net.nsd.*;
import android.media.AudioManager;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;

public class ReceiverServerService extends Service {
    public static final int PORT=8765;
    private ServerSocket server;
    private Thread worker;
    private NsdManager nsd;
    private NsdManager.RegistrationListener registration;
    private volatile boolean running=false;

    @Override public void onCreate(){ super.onCreate(); startForegroundCompat(); registerService(); startServer(); }
    private void startForegroundCompat(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("haider_remote","HAIDER Remote",NotificationManager.IMPORTANCE_LOW));
        }
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"haider_remote"):new Notification.Builder(this);
        b.setContentTitle("HAIDER Remote Receiver").setContentText("جاهز لاستقبال أوامر الريموت").setSmallIcon(android.R.drawable.ic_media_play);
        startForeground(77,b.build());
    }
    private void registerService(){
        nsd=(NsdManager)getSystemService(NSD_SERVICE);
        registration=new NsdManager.RegistrationListener(){
            public void onServiceRegistered(NsdServiceInfo i){}
            public void onRegistrationFailed(NsdServiceInfo i,int e){}
            public void onServiceUnregistered(NsdServiceInfo i){}
            public void onUnregistrationFailed(NsdServiceInfo i,int e){}
        };
        NsdServiceInfo info=new NsdServiceInfo();
        info.setServiceName("HAIDER-REMOTE-RECEIVER");
        info.setServiceType("_haiderremote._tcp.");
        info.setPort(PORT);
        nsd.registerService(info,NsdManager.PROTOCOL_DNS_SD,registration);
    }
    private void startServer(){
        running=true;
        worker=new Thread(()->{
            try{
                server=new ServerSocket(PORT);
                while(running){ Socket s=server.accept(); new Thread(()->handle(s)).start(); }
            }catch(Exception ignored){}
        },"HaiderRemoteHTTP");
        worker.start();
    }
    private void handle(Socket socket){
        try(Socket s=socket){
            s.setSoTimeout(4000);
            InputStream in=s.getInputStream(); ByteArrayOutputStream head=new ByteArrayOutputStream();
            int prev=0,cur; while((cur=in.read())!=-1){head.write(cur); if(prev==13&&cur==10){byte[] a=head.toByteArray();int n=a.length;if(n>=4&&a[n-4]==13&&a[n-3]==10)break;} prev=cur;}
            String headers=new String(head.toByteArray(),"UTF-8");
            String first=headers.split("\\r?\\n")[0];
            int length=0; Matcher lm=Pattern.compile("(?i)Content-Length: *(\\d+)").matcher(headers);if(lm.find())length=Integer.parseInt(lm.group(1));
            ByteArrayOutputStream body=new ByteArrayOutputStream();for(int i=0;i<length;i++){int x=in.read();if(x<0)break;body.write(x);}
            String path=first.split(" ")[1];String method=first.split(" ")[0];
            String token=header(headers,"X-Haider-Token");
            String expected=getSharedPreferences("receiver",0).getString("pin","");
            int status=200;String response;
            if(path.equals("/info")&&method.equals("GET")){
                response="{\"name\":\"HAIDER Remote Receiver\",\"protocol\":1,\"paired\":true}";
            }else if(!expected.equals(token)){status=401;response="{\"error\":\"unauthorized\"}";}
            else if(path.equals("/info")&&method.equals("GET")){response=deviceInfo();}\n            else if(path.equals("/apps")&&method.equals("GET")){response=listApps();}
            else if(path.equals("/command")&&method.equals("POST")){String json=new String(body.toByteArray(),"UTF-8");String cmd=value(json,"key");String result=command(cmd,json);if(result.startsWith("ERROR")){status=400;response="{\"error\":\""+result+"\"}";}else response="{\"ok\":true,\"result\":\""+result+"\"}";}
            else {status=404;response="{\"error\":\"not_found\"}";}
            byte[] data=response.getBytes("UTF-8");
            OutputStream out=s.getOutputStream();out.write(("HTTP/1.1 "+status+" "+(status==200?"OK":status==401?"Unauthorized":status==404?"Not Found":"Bad Request")+"\r\nContent-Type: application/json; charset=utf-8\r\nAccess-Control-Allow-Origin: *\r\nContent-Length: "+data.length+"\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));out.write(data);out.flush();
        }catch(Exception ignored){}
    }
    private String header(String h,String name){Matcher m=Pattern.compile("(?im)^"+Pattern.quote(name)+": *([^\\r\\n]+)").matcher(h);return m.find()?m.group(1).trim():"";}
    private String value(String j,String key){Matcher m=Pattern.compile("\""+key+"\"\\s*:\\s*\"([^\"]*)\"").matcher(j);return m.find()?m.group(1):"";}
    private String command(String cmd,String json){
        AudioManager audio=(AudioManager)getSystemService(AUDIO_SERVICE);
        if("VOLUME_UP".equals(cmd)){audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,AudioManager.ADJUST_RAISE,0);return "volume_up";}
        if("VOLUME_DOWN".equals(cmd)){audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,AudioManager.ADJUST_LOWER,0);return "volume_down";}
        if("MUTE".equals(cmd)){audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,AudioManager.ADJUST_TOGGLE_MUTE,0);return "mute";}
        if("HOME".equals(cmd))return HaiderAccessibilityService.action(1)?"home":"ERROR_accessibility_service_required";\n        if("UP".equals(cmd))cmd="SWIPE_UP"; if("DOWN".equals(cmd))cmd="SWIPE_DOWN"; if("LEFT".equals(cmd))cmd="SWIPE_LEFT"; if("RIGHT".equals(cmd))cmd="SWIPE_RIGHT";\n        if("OK".equals(cmd)||"CLICK".equals(cmd))return HaiderAccessibilityService.clickFocused()?"click":"ERROR_accessibility_service_required";
        if("BACK".equals(cmd))return HaiderAccessibilityService.action(2)?"back":"ERROR_accessibility_service_required";
        if(cmd.startsWith("SWIPE_")){return HaiderAccessibilityService.swipe(cmd)?"swipe":"ERROR_accessibility_service_required";}
        if("TEXT".equals(cmd)){String text=value(json,"text");return HaiderAccessibilityService.typeText(text)?"text":"ERROR_accessibility_service_required";}
        if("LAUNCH".equals(cmd)){String pkg=value(json,"package");Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i==null)return "ERROR_app_not_found";i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);return "launched";}
        return "ERROR_unsupported_command";
    }
    private String deviceInfo(){\n        android.app.ActivityManager.MemoryInfo mi=new android.app.ActivityManager.MemoryInfo();\n        ((android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);\n        WifiManager wm=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);\n        String ip=""; if(wm!=null&&wm.isWifiEnabled())ip=android.text.format.Formatter.formatIpAddress(wm.getConnectionInfo().getIpAddress());\n        String model=android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL;\n        return "{\\\"name\\\":\\\"HAIDER Remote Receiver\\\",\\\"model\\\":\\\""+model.replace("\\","").replace("\\\"","")+"\\\",\\\"android\\\":\\\""+Build.VERSION.RELEASE+"\\\",\\\"sdk\\\":"+Build.VERSION.SDK_INT+",\\\"ip\\\":\\\""+ip+"\\\",\\\"ram_total_mb\\\":"+((mi.totalMem/1024/1024))+",\\\"ram_free_mb\\\":"+((mi.availMem/1024/1024))+",\\\"uptime_seconds\\\":"+ (SystemClock.elapsedRealtime()/1000)+"}";\n    }\n    private String listApps(){
        ArrayList<String> items=new ArrayList<>();
        for(android.content.pm.ApplicationInfo a:getPackageManager().getInstalledApplications(0)){
            if(getPackageManager().getLaunchIntentForPackage(a.packageName)!=null){
                String label=getPackageManager().getApplicationLabel(a).toString().replace("\\","\\\\").replace("\"","\\\"");
                items.add("{\"name\":\""+label+"\",\"package\":\""+a.packageName+"\"}");
            }
        }
        return "{\"apps\":["+android.text.TextUtils.join(",",items)+"]}";
    }
    @Override public int onStartCommand(Intent i,int f,int id){return START_STICKY;}
    @Override public void onDestroy(){running=false;try{if(server!=null)server.close();}catch(Exception e){}try{if(nsd!=null&&registration!=null)nsd.unregisterService(registration);}catch(Exception e){}super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}