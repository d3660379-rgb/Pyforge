package com.pyforge.app.ui;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.pyforge.app.App;
import com.pyforge.app.R;
import com.pyforge.app.billing.FeatureFlags;

/** Preview of a local server; the WebView is only a viewer for the user's own site. */
final class PreviewSheet {
    private PreviewSheet() { }

    @SuppressLint("SetJavaScriptEnabled")
    static void show(Fragment host, String url) {
        Context context = host.requireContext();
        if (!App.get(context).features().isEnabled(FeatureFlags.Feature.WEB_PREVIEW)) return;
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View view = host.getLayoutInflater().inflate(R.layout.sheet_preview, null);
        ((TextView) view.findViewById(R.id.url)).setText(url);
        WebView web = view.findViewById(R.id.web);
        ViewGroup.LayoutParams params = web.getLayoutParams();
        params.height = (int) (context.getResources().getDisplayMetrics().heightPixels * 0.75f);
        web.setLayoutParams(params);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                String hostName = request.getUrl().getHost();
                if ("localhost".equals(hostName) || "127.0.0.1".equals(hostName)) return false;
                external(context, request.getUrl());
                return true;
            }
        });
        view.findViewById(R.id.reload).setOnClickListener(v -> web.reload());
        view.findViewById(R.id.browser).setOnClickListener(v -> external(context, Uri.parse(url)));
        dialog.setContentView(view);
        // Dragging would fight with page scrolling; close with Back or by tapping outside.
        dialog.getBehavior().setDraggable(false);
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.setOnDismissListener(d -> web.destroy());
        dialog.show();
        web.loadUrl(url);
    }

    private static void external(Context context, Uri uri) {
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, uri.toString(), Toast.LENGTH_LONG).show();
        }
    }
}
