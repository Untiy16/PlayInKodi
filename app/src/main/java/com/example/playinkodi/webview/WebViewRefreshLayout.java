package com.example.playinkodi.webview;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import androidx.annotation.NonNull;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.example.playinkodi.R;

/**
 * Pull-to-refresh that starts only when the page itself is pulled past its top.
 * The plain SwipeRefreshLayout also reloads when scrolling up a list inside the page.
 */
public class WebViewRefreshLayout extends SwipeRefreshLayout {

    private RefreshableWebView webView;
    private float startX;
    private float startY;

    public WebViewRefreshLayout(@NonNull Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        webView = findViewById(R.id.web_view);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            startX = event.getX();
            startY = event.getY();
        } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
            boolean isVertical = Math.abs(event.getY() - startY) > Math.abs(event.getX() - startX);
            if (event.getPointerCount() > 1 || !isVertical || !webView.isPulledPastTop()) {
                return false;
            }
        }
        return super.onInterceptTouchEvent(event);
    }
}
