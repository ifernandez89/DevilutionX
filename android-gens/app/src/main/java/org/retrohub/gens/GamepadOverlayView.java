package org.retrohub.gens;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/**
 * Custom multi-touch Sega Genesis 6-button / 3-button gamepad overlay.
 * Supports smooth 8-way D-Pad sliding, simultaneous multi-button chords (e.g. Run + Jump),
 * and subtle haptic feedback on button press.
 */
public class GamepadOverlayView extends View {
	public interface InputListener {
		void onTouchMaskChanged(int mask);
	}

	private static final class CircleButton {
		final int bit;
		final String label;
		final int accentColor;
		float cx, cy, r;

		CircleButton(int bit, String label, int accentColor) {
			this.bit = bit;
			this.label = label;
			this.accentColor = accentColor;
		}
	}

	private static final class PillButton {
		final int bit;
		final String label;
		final RectF rect = new RectF();

		PillButton(int bit, String label) {
			this.bit = bit;
			this.label = label;
		}
	}

	private final CircleButton btnA = new CircleButton(GensNative.BTN_A, "A", Color.parseColor("#FF38BDF8"));
	private final CircleButton btnB = new CircleButton(GensNative.BTN_B, "B", Color.parseColor("#FF6366F1"));
	private final CircleButton btnC = new CircleButton(GensNative.BTN_C, "C", Color.parseColor("#FFA855F7"));
	private final CircleButton btnX = new CircleButton(GensNative.BTN_X, "X", Color.parseColor("#FF94A3B8"));
	private final CircleButton btnY = new CircleButton(GensNative.BTN_Y, "Y", Color.parseColor("#FF94A3B8"));
	private final CircleButton btnZ = new CircleButton(GensNative.BTN_Z, "Z", Color.parseColor("#FF94A3B8"));

	private final CircleButton[] allFaceButtons = new CircleButton[]{ btnA, btnB, btnC, btnX, btnY, btnZ };
	private final PillButton btnMode = new PillButton(GensNative.BTN_MODE, "MODE");
	private final PillButton btnStart = new PillButton(GensNative.BTN_START, "START");

	private float dpadCx, dpadCy, dpadR;
	private boolean sixButtonMode = true;
	private int currentMask = 0;
	private InputListener listener;

	private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF tempRect = new RectF();

	public GamepadOverlayView(Context context) {
		super(context);
		init();
	}

	public GamepadOverlayView(Context context, AttributeSet attrs) {
		super(context, attrs);
		init();
	}

	private void init() {
		setFocusable(false);
		setClickable(true);
		strokePaint.setStyle(Paint.Style.STROKE);
		textPaint.setTextAlign(Paint.Align.CENTER);
		textPaint.setFakeBoldText(true);
	}

	public void setInputListener(InputListener listener) {
		this.listener = listener;
	}

	public void setSixButtonMode(boolean sixButton) {
		this.sixButtonMode = sixButton;
		if (!sixButton) {
			currentMask &= ~(GensNative.BTN_X | GensNative.BTN_Y | GensNative.BTN_Z | GensNative.BTN_MODE);
			if (listener != null) listener.onTouchMaskChanged(currentMask);
		}
		invalidate();
	}

	public boolean isSixButtonMode() {
		return sixButtonMode;
	}

	@Override
	protected void onSizeChanged(int w, int h, int oldw, int oldh) {
		super.onSizeChanged(w, h, oldw, oldh);
		if (w <= 0 || h <= 0) return;

		float unit = Math.min(h, w * 0.56f);
		float edgeX = Math.max(w * 0.032f, 24f);
		float bottomMargin = Math.max(h * 0.08f, 26f);

		// Left 8-way D-Pad
		dpadR = unit * 0.195f;
		dpadCx = edgeX + dpadR * 1.15f;
		dpadCy = h - bottomMargin - dpadR * 1.12f;

		// Right curved Sega Genesis 6-button cluster
		float bigR = unit * 0.082f;
		float smallR = unit * 0.066f;
		float spacingX = bigR * 2.18f;
		float rightAnchor = w - edgeX - bigR * 1.15f;
		float baseBottomY = h - bottomMargin - bigR * 1.15f;

		// Authentic upward diagonal curve: A (lower-left), B (mid), C (higher-right)
		btnC.cx = rightAnchor;
		btnC.cy = baseBottomY - bigR * 0.85f;
		btnC.r = bigR;

		btnB.cx = rightAnchor - spacingX;
		btnB.cy = baseBottomY - bigR * 0.35f;
		btnB.r = bigR;

		btnA.cx = rightAnchor - spacingX * 2.0f;
		btnA.cy = baseBottomY + bigR * 0.15f;
		btnA.r = bigR;

		// Upper row X, Y, Z slightly above A, B, C
		float rowLift = bigR * 2.15f;
		btnZ.cx = btnC.cx - bigR * 0.12f;
		btnZ.cy = btnC.cy - rowLift;
		btnZ.r = smallR;

		btnY.cx = btnB.cx - bigR * 0.12f;
		btnY.cy = btnB.cy - rowLift;
		btnY.r = smallR;

		btnX.cx = btnA.cx - bigR * 0.12f;
		btnX.cy = btnA.cy - rowLift;
		btnX.r = smallR;

		// Top-left & top-right pills (MODE left, START right) safely out of gameplay center
		float pillW = unit * 0.18f;
		float pillH = unit * 0.072f;
		float pillTop = Math.max(h * 0.055f, 18f);

		btnMode.rect.set(edgeX, pillTop, edgeX + pillW, pillTop + pillH);
		btnStart.rect.set(w - edgeX - pillW, pillTop, w - edgeX, pillTop + pillH);
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		int action = event.getActionMasked();
		int liftedIdx = (action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_UP)
			? event.getActionIndex()
			: -1;

		int newMask = 0;
		if (action != MotionEvent.ACTION_CANCEL) {
			int count = event.getPointerCount();
			for (int i = 0; i < count; i++) {
				if (i == liftedIdx) continue;
				float x = event.getX(i);
				float y = event.getY(i);
				newMask |= hitTestPoint(x, y);
			}
		}

		if (newMask != currentMask) {
			int newlyPressed = newMask & ~currentMask;
			currentMask = newMask;
			if (newlyPressed != 0) {
				performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY,
					HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
			}
			if (listener != null) {
				listener.onTouchMaskChanged(currentMask);
			}
			invalidate();
		}
		return true;
	}

	private int hitTestPoint(float x, float y) {
		int mask = 0;

		// 1. D-Pad (generous outer radius so fast thumb slides never drop out)
		float dx = x - dpadCx;
		float dy = y - dpadCy;
		float dist = (float) Math.hypot(dx, dy);
		if (dist <= dpadR * 1.48f) {
			if (dist >= dpadR * 0.18f) {
				double deg = Math.toDegrees(Math.atan2(dy, dx));
				if (deg < 0) deg += 360.0;
				// 8-way sectors (45 deg each, +/-22.5 deg cardinal + 45 deg diagonals)
				if (deg >= 337.5 || deg < 22.5) {
					mask |= GensNative.BTN_RIGHT;
				} else if (deg < 67.5) {
					mask |= GensNative.BTN_RIGHT | GensNative.BTN_DOWN;
				} else if (deg < 112.5) {
					mask |= GensNative.BTN_DOWN;
				} else if (deg < 157.5) {
					mask |= GensNative.BTN_DOWN | GensNative.BTN_LEFT;
				} else if (deg < 202.5) {
					mask |= GensNative.BTN_LEFT;
				} else if (deg < 247.5) {
					mask |= GensNative.BTN_LEFT | GensNative.BTN_UP;
				} else if (deg < 292.5) {
					mask |= GensNative.BTN_UP;
				} else {
					mask |= GensNative.BTN_UP | GensNative.BTN_RIGHT;
				}
			}
			return mask;
		}

		// 2. Face buttons (supports pressing 2 adjacent buttons at once with thumb)
		for (CircleButton b : allFaceButtons) {
			if (!sixButtonMode && (b == btnX || b == btnY || b == btnZ)) {
				continue;
			}
			float bdx = x - b.cx;
			float bdy = y - b.cy;
			float hitR = b.r * 1.24f;
			if (bdx * bdx + bdy * bdy <= hitR * hitR) {
				mask |= b.bit;
			}
		}

		// 3. START & MODE pills
		float pad = 12f;
		if (x >= btnStart.rect.left - pad && x <= btnStart.rect.right + pad
			&& y >= btnStart.rect.top - pad && y <= btnStart.rect.bottom + pad) {
			mask |= btnStart.bit;
		}
		if (sixButtonMode
			&& x >= btnMode.rect.left - pad && x <= btnMode.rect.right + pad
			&& y >= btnMode.rect.top - pad && y <= btnMode.rect.bottom + pad) {
			mask |= btnMode.bit;
		}

		return mask;
	}

	@Override
	protected void onDraw(Canvas canvas) {
		super.onDraw(canvas);
		if (dpadR <= 0f) return;

		drawDpad(canvas);

		for (CircleButton b : allFaceButtons) {
			if (!sixButtonMode && (b == btnX || b == btnY || b == btnZ)) {
				continue;
			}
			drawCircleButton(canvas, b, (currentMask & b.bit) != 0);
		}

		drawPillButton(canvas, btnStart, (currentMask & btnStart.bit) != 0);
		if (sixButtonMode) {
			drawPillButton(canvas, btnMode, (currentMask & btnMode.bit) != 0);
		}
	}

	private void drawDpad(Canvas canvas) {
		// Outer translucent ring
		fillPaint.setColor(Color.argb(82, 12, 16, 32));
		canvas.drawCircle(dpadCx, dpadCy, dpadR, fillPaint);

		strokePaint.setStrokeWidth(Math.max(2f, dpadR * 0.03f));
		strokePaint.setColor(Color.argb(120, 148, 163, 184));
		canvas.drawCircle(dpadCx, dpadCy, dpadR, strokePaint);

		// Cross arms with per-direction active highlight
		float armW = dpadR * 0.56f;
		float armL = dpadR * 0.86f;
		float r = armW * 0.22f;

		// Base cross
		fillPaint.setColor(Color.argb(115, 30, 41, 59));
		tempRect.set(dpadCx - armW * 0.5f, dpadCy - armL, dpadCx + armW * 0.5f, dpadCy + armL);
		canvas.drawRoundRect(tempRect, r, r, fillPaint);
		tempRect.set(dpadCx - armL, dpadCy - armW * 0.5f, dpadCx + armL, dpadCy + armW * 0.5f);
		canvas.drawRoundRect(tempRect, r, r, fillPaint);

		// Active cardinal glows
		fillPaint.setColor(Color.argb(185, 59, 130, 246));
		if ((currentMask & GensNative.BTN_UP) != 0) {
			tempRect.set(dpadCx - armW * 0.48f, dpadCy - armL, dpadCx + armW * 0.48f, dpadCy - armW * 0.25f);
			canvas.drawRoundRect(tempRect, r, r, fillPaint);
		}
		if ((currentMask & GensNative.BTN_DOWN) != 0) {
			tempRect.set(dpadCx - armW * 0.48f, dpadCy + armW * 0.25f, dpadCx + armW * 0.48f, dpadCy + armL);
			canvas.drawRoundRect(tempRect, r, r, fillPaint);
		}
		if ((currentMask & GensNative.BTN_LEFT) != 0) {
			tempRect.set(dpadCx - armL, dpadCy - armW * 0.48f, dpadCx - armW * 0.25f, dpadCy + armW * 0.48f);
			canvas.drawRoundRect(tempRect, r, r, fillPaint);
		}
		if ((currentMask & GensNative.BTN_RIGHT) != 0) {
			tempRect.set(dpadCx + armW * 0.25f, dpadCy - armW * 0.48f, dpadCx + armL, dpadCy + armW * 0.48f);
			canvas.drawRoundRect(tempRect, r, r, fillPaint);
		}

		// Center pivot dimple
		fillPaint.setColor(Color.argb(130, 15, 23, 42));
		canvas.drawCircle(dpadCx, dpadCy, armW * 0.28f, fillPaint);
	}

	private void drawCircleButton(Canvas canvas, CircleButton b, boolean pressed) {
		int rCol = Color.red(b.accentColor);
		int gCol = Color.green(b.accentColor);
		int bCol = Color.blue(b.accentColor);

		fillPaint.setColor(pressed
			? Color.argb(200, rCol, gCol, bCol)
			: Color.argb(95, 15, 20, 40));
		canvas.drawCircle(b.cx, b.cy, b.r, fillPaint);

		strokePaint.setStrokeWidth(Math.max(2.5f, b.r * 0.08f));
		strokePaint.setColor(pressed
			? Color.argb(240, 255, 255, 255)
			: Color.argb(175, rCol, gCol, bCol));
		canvas.drawCircle(b.cx, b.cy, b.r, strokePaint);

		textPaint.setTextSize(b.r * 0.85f);
		textPaint.setColor(pressed ? Color.WHITE : Color.argb(225, 241, 245, 249));
		float baseline = b.cy - (textPaint.descent() + textPaint.ascent()) * 0.5f;
		canvas.drawText(b.label, b.cx, baseline, textPaint);
	}

	private void drawPillButton(Canvas canvas, PillButton p, boolean pressed) {
		float radius = p.rect.height() * 0.5f;
		fillPaint.setColor(pressed
			? Color.argb(205, 79, 70, 229)
			: Color.argb(96, 15, 20, 40));
		canvas.drawRoundRect(p.rect, radius, radius, fillPaint);

		strokePaint.setStrokeWidth(2.2f);
		strokePaint.setColor(pressed
			? Color.argb(235, 255, 255, 255)
			: Color.argb(145, 148, 163, 184));
		canvas.drawRoundRect(p.rect, radius, radius, strokePaint);

		textPaint.setTextSize(p.rect.height() * 0.44f);
		textPaint.setColor(Color.argb(225, 248, 250, 252));
		float baseline = p.rect.centerY() - (textPaint.descent() + textPaint.ascent()) * 0.5f;
		canvas.drawText(p.label, p.rect.centerX(), baseline, textPaint);
	}
}
