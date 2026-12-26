package org.retrohub.gens;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.util.AttributeSet;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class GensGLSurfaceView extends GLSurfaceView {
	public GensGLSurfaceView(Context context) {
		super(context);
		init();
	}

	public GensGLSurfaceView(Context context, AttributeSet attrs) {
		super(context, attrs);
		init();
	}

	private void init() {
		setEGLContextClientVersion(2);
		setPreserveEGLContextOnPause(true);
		setRenderer(new Renderer() {
			@Override
			public void onSurfaceCreated(GL10 gl, EGLConfig config) {
				GensNative.nativeGlInit();
			}

			@Override
			public void onSurfaceChanged(GL10 gl, int width, int height) {
				GensNative.nativeGlResize(width, height);
			}

			@Override
			public void onDrawFrame(GL10 gl) {
				GensNative.nativeGlRender();
			}
		});
		setRenderMode(RENDERMODE_WHEN_DIRTY);
	}
}
