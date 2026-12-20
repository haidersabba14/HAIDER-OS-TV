package com.haider.receiver;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Bundle;

public class HaiderAccessibilityService extends AccessibilityService {
    private static HaiderAccessibilityService instance;
    @Override protected void onServiceConnected(){instance=this;}
    @Override public void onAccessibilityEvent(AccessibilityEvent e){}
    @Override public void onInterrupt(){}
    @Override public void onDestroy(){if(instance==this)instance=null;super.onDestroy();}
    public static boolean action(int a){return instance!=null&&instance.performGlobalAction(a==1?GLOBAL_ACTION_HOME:GLOBAL_ACTION_BACK);}\n    public static boolean clickFocused(){\n        if(instance==null)return false; AccessibilityNodeInfo root=instance.getRootInActiveWindow(); if(root==null)return false;\n        AccessibilityNodeInfo node=root.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY);\n        if(node==null)node=root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);\n        if(node==null)return false; return node.performAction(AccessibilityNodeInfo.ACTION_CLICK);\n    }
    public static boolean swipe(String cmd){
        if(instance==null)return false;
        android.graphics.Rect r=new android.graphics.Rect();instance.getWindowManager().getDefaultDisplay();
        int w=instance.getResources().getDisplayMetrics().widthPixels,h=instance.getResources().getDisplayMetrics().heightPixels;
        float x=w/2f,y=h/2f,dx=x,dy=y;
        if(cmd.equals("SWIPE_UP"))dy=y-h*.22f;else if(cmd.equals("SWIPE_DOWN"))dy=y+h*.22f;else if(cmd.equals("SWIPE_LEFT"))dx=x-w*.22f;else if(cmd.equals("SWIPE_RIGHT"))dx=x+w*.22f;else return false;
        Path p=new Path();p.moveTo(x,y);p.lineTo(dx,dy);
        GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,280)).build();
        return instance.dispatchGesture(g,null,null);
    }
    public static boolean typeText(String text){
        if(instance==null)return false;
        AccessibilityNodeInfo root=instance.getRootInActiveWindow();if(root==null)return false;
        AccessibilityNodeInfo node=root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);if(node==null)return false;
        Bundle b=new Bundle();b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text);
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,b);
    }
}