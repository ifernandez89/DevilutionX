package org.retrohub.gens;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;

/** Serve the selected cartridge and bundled engine on a private HTTPS origin. */
public final class N64Activity extends Activity {
	private static final String ORIGIN = "https://appassets.androidplatform.net";
	private WebView web;

	@Override protected void onCreate(Bundle state) {
		super.onCreate(state);
		File rom = new File(getIntent().getStringExtra(GensGameActivity.EXTRA_ROM_PATH));
		String game = "/game/" + Uri.encode(rom.getName());
		web = new WebView(this);
		setContentView(web);
		web.setKeepScreenOn(true);
		web.getSettings().setJavaScriptEnabled(true);
		web.getSettings().setDomStorageEnabled(true);
		web.getSettings().setAllowFileAccess(false);
		web.getSettings().setAllowContentAccess(false);
		web.getSettings().setMediaPlaybackRequiresUserGesture(false);
		web.setWebViewClient(new WebViewClient() {
			@Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
				return true;
			}

			@Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
				Uri uri = request.getUrl();
				String path = uri.getEncodedPath();
				if (!uri.toString().startsWith(ORIGIN + "/") || path.contains(".."))
					return new WebResourceResponse("text/plain", null, null);
				try {
					boolean cartridge = game.equals(path);
					InputStream in = cartridge ? new FileInputStream(rom) : getAssets().open("n64" + path);
					String type = path.endsWith(".js") ? "application/javascript"
						: path.endsWith(".html") ? "text/html" : path.endsWith(".css") ? "text/css"
						: path.endsWith(".json") ? "application/json" : "application/octet-stream";
					return new WebResourceResponse(type, null, 200, "OK",
						Collections.singletonMap("Content-Length", String.valueOf(in.available())), in);
				} catch (IOException e) {
					return new WebResourceResponse("text/plain", null, null);
				}
			}
		});
		web.loadUrl(ORIGIN + "/index.html#" + game);
	}

	@Override protected void onPause() {
		web.onPause();
		super.onPause();
	}

	@Override protected void onResume() {
		super.onResume();
		web.onResume();
	}

	@Override protected void onDestroy() {
		((android.view.ViewGroup) web.getParent()).removeView(web);
		web.destroy();
		super.onDestroy();
	}
}
