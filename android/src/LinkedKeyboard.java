package org.zamcan.zamlink;

import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.graphics.Color;
import android.app.KeyguardManager;

/** Optional, system-selected text keyboard. Never reads field content or automates permission dialogs. */
public final class LinkedKeyboard extends InputMethodService {
    static volatile LinkedKeyboard active;
    private boolean permitted;
    public View onCreateInputView(){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setBackgroundColor(Color.rgb(16,23,34));
        TextView label=new TextView(this);label.setText("ZamLink   /   Keyboard input from your active pair only");label.setPadding(30,30,30,24);label.setTextColor(Color.WHITE);
        panel.addView(label);
        Button switcher=new Button(this);switcher.setText("Switch keyboard");
        switcher.setOnClickListener(v->getSystemService(InputMethodManager.class).showInputMethodPicker());
        panel.addView(switcher);
        Button end=new Button(this);end.setText("End ZamLink session");end.setOnClickListener(v->{Link l=Home.current;if(l!=null)l.stop("Disconnected.");});panel.addView(end);
        return panel;
    }
    public void onStartInputView(EditorInfo info,boolean restart){
        super.onStartInputView(info,restart);active=this;
        int type=info.inputType&InputType.TYPE_MASK_CLASS, variation=info.inputType&InputType.TYPE_MASK_VARIATION;
        permitted=type==InputType.TYPE_CLASS_TEXT && variation!=InputType.TYPE_TEXT_VARIATION_PASSWORD &&
            variation!=InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD && variation!=InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD &&
            (info.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)==0 &&
            info.packageName!=null && !info.packageName.equals(getPackageName());
    }
    public void onFinishInputView(boolean finishing){permitted=false;active=null;super.onFinishInputView(finishing);}
    public void onDestroy(){if(active==this)active=null;super.onDestroy();}
    void deliver(String event){
        if(!permitted || !isInputViewShown() || getSystemService(KeyguardManager.class).isKeyguardLocked())return;
        InputConnection input=getCurrentInputConnection();if(input==null)return;
        if(event.startsWith("type "))input.commitText(event.substring(5),1);
        if(!event.startsWith("tap "))return;
        String key=event.substring(4);
        switch(key){
            case "SPACE":input.commitText(" ",1);break;
            case "BACKSPACE":input.deleteSurroundingText(1,0);break;
            case "ENTER":input.commitText("\n",1);break;
            case "LEFT":sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT);break;
            case "RIGHT":sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT);break;
            case "UP":sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_UP);break;
            case "DOWN":sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_DOWN);break;
            default:if(key.matches("[A-Z0-9]"))input.commitText(key.toLowerCase(java.util.Locale.ROOT),1);
        }
    }
}
