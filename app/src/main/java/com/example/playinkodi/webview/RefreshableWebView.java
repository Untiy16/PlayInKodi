package com.example.playinkodi.webview;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.webkit.WebView;

/** Tells whether the current touch is pulling the page past its top edge. */
public class RefreshableWebView extends WebView {

    private boolean pulledPastTop = false;

    public RefreshableWebView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public boolean isPulledPastTop() {
        return pulledPastTop;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            pulledPastTop = false;
        }
        return super.onTouchEvent(event);
    }

    // Not called while a list, map or player inside the page handles the touch itself
    @Override
    protected void onOverScrolled(int scrollX, int scrollY, boolean clampedX, boolean clampedY) {
        super.onOverScrolled(scrollX, scrollY, clampedX, clampedY);
        if (clampedY && scrollY <= 0) {
            pulledPastTop = true;
        }
    }
}
