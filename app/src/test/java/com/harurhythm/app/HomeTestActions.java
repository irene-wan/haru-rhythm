package com.harurhythm.app;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;
/** Follow the same fieldbook navigation a person uses; do not call activity or model internals. */
final class HomeTestActions {
    static View text(View v,String label){
        if(v==null||v.getVisibility()!=View.VISIBLE)return null;
        if(v instanceof TextView&&label.contentEquals(((TextView)v).getText()))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            View hit=text(g.getChildAt(i),label);if(hit!=null)return hit;}}return null;
    }
    static View target(View label){
        assertNotNull("visible action label",label);View v=label;
        while(!v.isClickable()&&v.getParent() instanceof View)v=(View)v.getParent();
        assertTrue("visible actionable parent",v.isClickable());return v;
    }
    static Dialog guide(View root){
        View button=text(root,"마을 수첩");assertNotNull(button);assertTrue(target(button).performClick());
        Dialog dlg=ShadowDialog.getLatestDialog();assertNotNull(dlg);assertTrue(dlg.isShowing());return dlg;
    }
    static View row(Dialog guide,String label){
        return target(text(guide.getWindow().getDecorView(),label));
    }
    static void select(View root,String label){
        Dialog g=guide(root);assertTrue(row(g,label).performClick());assertFalse(g.isShowing());
    }
}
