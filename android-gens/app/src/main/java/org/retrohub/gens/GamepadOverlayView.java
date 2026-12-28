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
 * Dual-console multi-touch virtual gamepad overlay:
 * - Sega Genesis: 8-way D-Pad + curved 6-button (A/B/C + X/Y/Z) or 3-button (A/B/C) + MODE / START.
 * - Nintendo NES: 8-way D-Pad + large ergonomic crimson B & A + upper Turbo TB & TA + SELECT / START.
 */
public class GamepadOverlayView extends View {
	public interface InputListener {
		void onTouchMaskChanged(int mask);
	}

	private static final class CircleButton {
		int bit;
		String label;
		int accentColor;
		float cx, cy, r;

		CircleButton(int bit, String label, int accentColor) {
			this.bit = bit;
			this.label = label;
			this.accentColor = accentColor;
		}
	}

	private static final class PillButton {
		final int bit;
		String label;
		final RectF rect = new RectF();

		PillButton(int bit, String label) {
			this.bit = bit;
			this.label = label;
		}
	}

	// Sega Genesis face buttons
	private final CircleButton genA = new CircleButton(GensNative.BTN_A, "A", Color.parseColor("#FF38BDF8"));
	private final CircleButton genB = new CircleButton(GensNative.BTN_B, "B", Color.parseColor("#FF6366F1"));
	private final CircleButton genC = new CircleButton(GensNative.BTN_C, "C", Color.parseColor("#FFA855F7"));
	private final CircleButton genX = new CircleButton(GensNative.BTN_X, "X", Color.parseColor("#FF94A3B8"));
	private final CircleButton genY = new CircleButton(GensNative.BTN_Y, "Y", Color.parseColor("#FF94A3B8"));
	private final CircleButton genZ = new CircleButton(GensNative.BTN_Z, "Z", Color.parseColor("#FF94A3B8"));
	private final CircleButton[] genesisButtons = new CircleButton[]{ genA, genB, genC, genX, genY, genZ };

	private final CircleButton[] psButtons = {
		new CircleButton(GensNative.BTN_A, "□", 0xffff90cb),
		new CircleButton(GensNative.BTN_B, "×", 0xff60a5fa),
		new CircleButton(GensNative.BTN_C, "○", 0xfffb7185),
		new CircleButton(GensNative.BTN_Y, "△", 0xff34d399),
		new CircleButton(GensNative.BTN_X, "L1", 0xff94a3b8),
		new CircleButton(GensNative.BTN_L2, "L2", 0xff94a3b8),
		new CircleButton(GensNative.BTN_Z, "R1", 0xff94a3b8),
		new CircleButton(GensNative.BTN_R2, "R2", 0xff94a3b8)
	};

	private CircleButton[] buttons() {
		if (consoleType == GensNative.CONSOLE_PS1) return psButtons;
		return consoleType == GensNative.CONSOLE_NES ? nesButtons : genesisButtons;
	}

	// Nintendo NES face buttons (B, A + optional Turbo TB, TA)
	private final CircleButton nesB  = new CircleButton(GensNative.NES_B,  "B",  Color.parseColor("#FFEF4444"));
	private final CircleButton nesA  = new CircleButton(GensNative.NES_A,  "A",  Color.parseColor("#FFDC2626"));
	private final CircleButton nesTB = new CircleButton(GensNative.NES_TB, "TB", Color.parseColor("#FFF97316"));
	private final CircleButton nesTA = new CircleButton(GensNative.NES_TA, "TA", Color.parseColor("#FFF97316"));
	private final CircleButton[] nesButtons = new CircleButton[]{ nesB, nesA, nesTB, nesTA };

	private final PillButton btnLeftPill  = new PillButton(GensNative.BTN_MODE, "MODE");
	private final PillButton btnRightPill = new PillButton(GensNative.BTN_START, "START");

	private float dpadCx, dpadCy, dpadR;
	private int consoleType = GensNative.CONSOLE_GENESIS;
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

	public void setConsoleType(int consoleType) {
		this.consoleType = consoleType;
		boolean snes = consoleType == GensNative.CONSOLE_SNES;
		genA.label = snes ? "Y" : "A";
		genC.label = snes ? "A" : "C";
		genX.label = snes ? "L" : "X";
		genY.label = snes ? "X" : "Y";
		genZ.label = snes ? "R" : "Z";
		btnLeftPill.label = (consoleType != GensNative.CONSOLE_GENESIS) ? "SELECT" : "MODE";
		currentMask = 0;
		if (listener != null) listener.onTouchMaskChanged(0);
		layoutControls(getWidth(), getHeight());
		invalidate();
	}

	public void setSixButtonMode(boolean sixButton) {
		this.sixButtonMode = sixButton;
		if (!sixButton && consoleType == GensNative.CONSOLE_GENESIS) {
			currentMask &= ~(GensNative.BTN_X | GensNative.BTN_Y | GensNative.BTN_Z | GensNative.BTN_MODE);
			if (listener != null) listener.onTouchMaskChanged(currentMask);
		}
		invalidate();
	}

	@Override
	protected void onSizeChanged(int w, int h, int oldw, int oldh) {
		super.onSizeChanged(w, h, oldw, oldh);
		layoutControls(w, h);
	}

	private void layoutControls(int w, int h) {
		if (w <= 0 || h <= 0) return;

		float unit = Math.min(h, w * 0.56f);
		float edgeX = Math.max(w * 0.032f, 24f);
		float bottomMargin = Math.max(h * 0.08f, 26f);

		// Left 8-way D-Pad (shared by both consoles)
		dpadR = unit * 0.195f;
		dpadCx = edgeX + dpadR * 1.15f;
		dpadCy = h - bottomMargin - dpadR * 1.12f;

		// Top corner pills (MODE/SELECT left, START right)
		float pillW = unit * 0.19f;
		float pillH = unit * 0.072f;
		float pillTop = Math.max(h * 0.055f, 18f);
		btnLeftPill.rect.set(edgeX, pillTop, edgeX + pillW, pillTop + pillH);
		btnRightPill.rect.set(w - edgeX - pillW, pillTop, w - edgeX, pillTop + pillH);

		if (consoleType == GensNative.CONSOLE_PS1) {
			float center = w - edgeX - unit * 0.23f;
			float[] dx = {-0.15f, 0, 0.15f, 0};
			float[] dy = {0, 0.15f, 0, -0.15f};
			for (int i = 0; i < psButtons.length; i++) {
				CircleButton b = psButtons[i];
				b.r = unit * (i < 4 ? 0.081f : 0.065f);
				b.cx = i < 4 ? center + dx[i] * unit
					: i < 6 ? edgeX + unit * (0.09f + (i - 4) * 0.18f)
					: w - edgeX - unit * (0.09f + (i - 6) * 0.18f);
				b.cy = i < 4 ? h - bottomMargin - unit * 0.24f + dy[i] * unit : h * 0.29f;
			}
			return;
		}

		// Genesis curved 6-button layout
		float bigR = unit * 0.082f;
		float smallR = unit * 0.066f;
		float spacingX = bigR * 2.18f;
		float rightAnchor = w - edgeX - bigR * 1.15f;
		float baseBottomY = h - bottomMargin - bigR * 1.15f;

		genC.cx = rightAnchor;
		genC.cy = baseBottomY - bigR * 0.85f;
		genC.r = bigR;

		genB.cx = rightAnchor - spacingX;
		genB.cy = baseBottomY - bigR * 0.35f;
		genB.r = bigR;

		genA.cx = rightAnchor - spacingX * 2.0f;
		genA.cy = baseBottomY + bigR * 0.15f;
		genA.r = bigR;

		float rowLift = bigR * 2.15f;
		genZ.cx = genC.cx - bigR * 0.12f;
		genZ.cy = genC.cy - rowLift;
		genZ.r = smallR;

		genY.cx = genB.cx - bigR * 0.12f;
		genY.cy = genB.cy - rowLift;
		genY.r = smallR;

		genX.cx = genA.cx - bigR * 0.12f;
		genX.cy = genA.cy - rowLift;
		genX.r = smallR;

		// NES classic ergonomic layout: large B (left-low), large A (right-high), smaller Turbo TB/TA above
		float nesBigR = unit * 0.105f;
		float nesSmallR = unit * 0.068f;
		float nesRight = w - edgeX - nesBigR * 1.18f;
		float nesBaseY = h - bottomMargin - nesBigR * 1.15f;

		nesA.cx = nesRight;
		nesA.cy = nesBaseY - nesBigR * 0.45f;
		nesA.r = nesBigR;

		nesB.cx = nesRight - nesBigR * 2.35f;
		nesB.cy = nesBaseY + nesBigR * 0.15f;
		nesB.r = nesBigR;

		nesTA.cx = nesA.cx - nesBigR * 0.10f;
		nesTA.cy = nesA.cy - nesBigR * 2.15f;
		nesTA.r = nesSmallR;

		nesTB.cx = nesB.cx - nesBigR * 0.10f;
		nesTB.cy = nesB.cy - nesBigR * 2.15f;
		nesTB.r = nesSmallR;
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
				newMask |= hitTestPoint(event.getX(i), event.getY(i));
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

		// 1. D-Pad
		float dx = x - dpadCx;
		float dy = y - dpadCy;
		float dist = (float) Math.hypot(dx, dy);
		if (dist <= dpadR * 1.48f) {
			if (dist >= dpadR * 0.18f) {
				double deg = Math.toDegrees(Math.atan2(dy, dx));
				if (deg < 0) deg += 360.0;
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

		// 2. Console-specific face buttons
		CircleButton[] activeButtons = buttons();
		for (CircleButton b : activeButtons) {
			if (consoleType == GensNative.CONSOLE_GENESIS && !sixButtonMode
				&& (b == genX || b == genY || b == genZ)) {
				continue;
			}
			float bdx = x - b.cx;
			float bdy = y - b.cy;
			float hitR = b.r * 1.24f;
			if (bdx * bdx + bdy * bdy <= hitR * hitR) {
				mask |= b.bit;
			}
		}

		// 3. START & SELECT/MODE pills
		float pad = 12f;
		if (x >= btnRightPill.rect.left - pad && x <= btnRightPill.rect.right + pad
			&& y >= btnRightPill.rect.top - pad && y <= btnRightPill.rect.bottom + pad) {
			mask |= btnRightPill.bit;
		}
		boolean showLeftPill = (consoleType != GensNative.CONSOLE_GENESIS) || sixButtonMode;
		if (showLeftPill
			&& x >= btnLeftPill.rect.left - pad && x <= btnLeftPill.rect.right + pad
			&& y >= btnLeftPill.rect.top - pad && y <= btnLeftPill.rect.bottom + pad) {
			mask |= btnLeftPill.bit;
		}

		return mask;
	}

	@Override
	protected void onDraw(Canvas canvas) {
		super.onDraw(canvas);
		if (dpadR <= 0f) return;

		drawDpad(canvas);

		CircleButton[] activeButtons = buttons();
		for (CircleButton b : activeButtons) {
			if (consoleType == GensNative.CONSOLE_GENESIS && !sixButtonMode
				&& (b == genX || b == genY || b == genZ)) {
				continue;
			}
			drawCircleButton(canvas, b, (currentMask & b.bit) != 0);
		}

		drawPillButton(canvas, btnRightPill, (currentMask & btnRightPill.bit) != 0);
		if (consoleType != GensNative.CONSOLE_GENESIS || sixButtonMode) {
			drawPillButton(canvas, btnLeftPill, (currentMask & btnLeftPill.bit) != 0);
		}
	}

	private void drawDpad(Canvas canvas) {
		fillPaint.setColor(Color.argb(82, 12, 16, 32));
		canvas.drawCircle(dpadCx, dpadCy, dpadR, fillPaint);

		strokePaint.setStrokeWidth(Math.max(2f, dpadR * 0.03f));
		strokePaint.setColor(Color.argb(120, 148, 163, 184));
		canvas.drawCircle(dpadCx, dpadCy, dpadR, strokePaint);

		float armW = dpadR * 0.56f;
		float armL = dpadR * 0.86f;
		float r = armW * 0.22f;

		fillPaint.setColor(Color.argb(115, 30, 41, 59));
		tempRect.set(dpadCx - armW * 0.5f, dpadCy - armL, dpadCx + armW * 0.5f, dpadCy + armL);
		canvas.drawRoundRect(tempRect, r, r, fillPaint);
		tempRect.set(dpadCx - armL, dpadCy - armW * 0.5f, dpadCx + armL, dpadCy + armW * 0.5f);
		canvas.drawRoundRect(tempRect, r, r, fillPaint);

		fillPaint.setColor(consoleType == GensNative.CONSOLE_NES
			? Color.argb(190, 239, 68, 68)
			: Color.argb(185, 59, 130, 246));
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

		fillPaint.setColor(Color.argb(130, 15, 23, 42));
		canvas.drawCircle(dpadCx, dpadCy, armW * 0.28f, fillPaint);
	}

	private void drawCircleButton(Canvas canvas, CircleButton b, boolean pressed) {
		int rCol = Color.red(b.accentColor);
		int gCol = Color.green(b.accentColor);
		int bCol = Color.blue(b.accentColor);

		fillPaint.setColor(pressed
			? Color.argb(205, rCol, gCol, bCol)
			: Color.argb(95, 15, 20, 40));
		canvas.drawCircle(b.cx, b.cy, b.r, fillPaint);

		strokePaint.setStrokeWidth(Math.max(2.5f, b.r * 0.08f));
		strokePaint.setColor(pressed
			? Color.argb(240, 255, 255, 255)
			: Color.argb(180, rCol, gCol, bCol));
		canvas.drawCircle(b.cx, b.cy, b.r, strokePaint);

		textPaint.setTextSize(b.label.length() > 1 ? b.r * 0.68f : b.r * 0.85f);
		textPaint.setColor(pressed ? Color.WHITE : Color.argb(225, 241, 245, 249));
		float baseline = b.cy - (textPaint.descent() + textPaint.ascent()) * 0.5f;
		canvas.drawText(b.label, b.cx, baseline, textPaint);
	}

	private void drawPillButton(Canvas canvas, PillButton p, boolean pressed) {
		float radius = p.rect.height() * 0.5f;
		fillPaint.setColor(pressed
			? (consoleType == GensNative.CONSOLE_NES ? Color.argb(205, 220, 38, 38) : Color.argb(205, 79, 70, 229))
			: Color.argb(96, 15, 20, 40));
		canvas.drawRoundRect(p.rect, radius, radius, fillPaint);

		strokePaint.setStrokeWidth(2.2f);
		strokePaint.setColor(pressed
			? Color.argb(235, 255, 255, 255)
			: Color.argb(145, 148, 163, 184));
		canvas.drawRoundRect(p.rect, radius, radius, strokePaint);

		textPaint.setTextSize(p.rect.height() * 0.42f);
		textPaint.setColor(Color.argb(225, 248, 250, 252));
		float baseline = p.rect.centerY() - (textPaint.descent() + textPaint.ascent()) * 0.5f;
		canvas.drawText(p.label, p.rect.centerX(), baseline, textPaint);
	}
}
