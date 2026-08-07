/*
 * Copyright (C) 2014 The Android Open Source Project
 * modified
 * SPDX-License-Identifier: Apache-2.0 AND GPL-3.0-only
 */

package helium314.keyboard.keyboard.internal;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

import helium314.keyboard.keyboard.Key;
import helium314.keyboard.keyboard.KeyboardTypeface;
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode;
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.T9Mapping;
import helium314.keyboard.latin.R;
import helium314.keyboard.latin.common.StringUtilsKt;
import helium314.keyboard.latin.settings.Settings;

import java.util.HashSet;

/** The pop up key preview view. */
// Android Studio complains about TextView, but we're not using tint or auto-size that should be the relevant differences
public class KeyPreviewView extends TextView {
    public static final int POSITION_MIDDLE = 0;
    public static final int POSITION_LEFT = 1;
    public static final int POSITION_RIGHT = 2;

    private final Rect mBackgroundPadding = new Rect();
    private static final HashSet<String> sNoScaleXTextSet = new HashSet<>();

    // T9 cross-layout preview: each of the 5 positions is drawn individually, anchored with an
    // offset from the circle's center, instead of relying on TextView's multi-line text flow.
    // All 5 use the exact same paint - no distinction in color/size between the digit and letters.
    private boolean mIsT9Cross = false;
    private char mT9Up, mT9Left, mT9Center, mT9Right;
    private String mT9Digit = "";
    private final Paint mT9Paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public KeyPreviewView(final Context context, final AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public KeyPreviewView(final Context context, final AttributeSet attrs, final int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setGravity(Gravity.CENTER);
        mT9Paint.setTextAlign(Paint.Align.CENTER);
    }

    public void setPreviewVisual(final Key key, final KeyboardIconsSet iconsSet, final KeyDrawParams drawParams) {
        if (key.isT9Prototyped()) {
            setT9CrossPreview(key, drawParams);
            return;
        }
        mIsT9Cross = false;

        // What we show as preview should match what we show on a key top in onDraw().
        if (key.getIconName() != null) {
            setCompoundDrawables(key.getPreviewIcon(iconsSet), null, null, null);
            setText(null);
            return;
        }

        setCompoundDrawables(null, null, null, null);
        setTextColor(drawParams.mPreviewTextColor);
        setTextSize(TypedValue.COMPLEX_UNIT_PX, key.selectPreviewTextSize(drawParams)
                * Settings.getValues().mFontSizeMultiplier);
        KeyboardTypeface.applyToTextView(this, key.getPreviewLabel(), key.selectPreviewTypeface(drawParams));
        // TODO Should take care of temporaryShiftLabel here.
        setTextAndScaleX(key.getPreviewLabel());
    }

    /** Sets up the T9 preview: the full cross layout while centered/undecided, or - once the
     *  user has dragged into a direction (same state that drives the live swipe-direction
     *  triangle on the key itself) - just the single character that direction would actually
     *  commit, shown big in the (already-larger) center slot with the other 4 positions blank.
     *  Actual drawing happens in {@link #onDraw}, since each position needs its own anchor
     *  point on the circle rather than flowing as text. */
    private void setT9CrossPreview(final Key key, final KeyDrawParams drawParams) {
        mIsT9Cross = true;
        setCompoundDrawables(null, null, null, null);
        setText(null); // nothing for the normal TextView draw path to show

        final String label = key.getLabel();
        final int[] dirs = key.getT9DirectionalCodes(); // [up, down, left, right]
        final int activeDirection = key.getActiveT9SwipeDirection();
        if (activeDirection == Key.T9_SWIPE_DIRECTION_NONE) {
            // centered/undecided: show the full cross. centerCode is always meaningful here
            // (setT9CrossPreview only runs for prototyped keys, which by definition have a
            // center override). Case is whatever T9Mapping assigned for the current shift
            // state - not forced here.
            mT9Center = toDisplayChar(key.getT9CenterCode());
            mT9Up = toDisplayChar(dirs[0]);
            mT9Left = toDisplayChar(dirs[2]);
            mT9Right = toDisplayChar(dirs[3]);
            mT9Digit = label;
        } else {
            // a direction is locked in: show only what would actually be committed if released
            // right now, same convention as key.getT9DirectionalCodes()' [up, down, left, right].
            final int committedCode = activeDirection == 1 /* down */
                    ? label.charAt(0) : dirs[activeDirection];
            mT9Center = toDisplayChar(committedCode);
            mT9Up = mT9Left = mT9Right = ' ';
            mT9Digit = "";
        }

        final float fontMultiplier = Settings.getValues().mFontSizeMultiplier;
        mT9Paint.setTypeface(key.selectPreviewTypeface(drawParams));
        mT9Paint.setColor(drawParams.mPreviewTextColor);
        mT9Paint.setTextSize(key.selectTextSize(drawParams) * fontMultiplier * 0.55f);
    }

    /** A not-yet-assigned direction (NOT_SPECIFIED) shows as blank rather than a garbage glyph;
     *  everything else is shown as T9Mapping.toDisplayChar decides (case included, and a
     *  standalone glyph substituted for bare combining accent marks). */
    private static char toDisplayChar(final int code) {
        return code == KeyCode.NOT_SPECIFIED ? ' ' : T9Mapping.INSTANCE.toDisplayChar(code);
    }

    @Override
    protected void onDraw(final Canvas canvas) {
        super.onDraw(canvas);
        if (!mIsT9Cross) return;

        final float cx = getWidth() / 2f;
        final float cy = getHeight() / 2f;
        final float radius = Math.min(getWidth(), getHeight()) / 2f;
        // push close to the circle's edge, just enough margin for the glyph itself to clear it
        final float sideOffset = radius * 0.68f;
        final float upOffset = radius * 0.68f;
        final float digitOffset = radius * 0.68f;

        final float halfHeight = -(mT9Paint.ascent() + mT9Paint.descent()) / 2f;
        canvas.drawText(String.valueOf(mT9Up), cx, cy - upOffset + halfHeight, mT9Paint);
        canvas.drawText(String.valueOf(mT9Left), cx - sideOffset, cy + halfHeight, mT9Paint);
        canvas.drawText(String.valueOf(mT9Right), cx + sideOffset, cy + halfHeight, mT9Paint);
        canvas.drawText(mT9Digit, cx, cy + digitOffset + halfHeight, mT9Paint);

        // center is the tap action - make it stand out from the 4 swipe positions
        final float baseSize = mT9Paint.getTextSize();
        mT9Paint.setTextSize(baseSize * 1.35f);
        final float centerHalfHeight = -(mT9Paint.ascent() + mT9Paint.descent()) / 2f;
        canvas.drawText(String.valueOf(mT9Center), cx, cy + centerHalfHeight, mT9Paint);
        mT9Paint.setTextSize(baseSize);
    }

    private void setTextAndScaleX(final String text) {
        setTextScaleX(1.0f);
        setText(text);
        if (sNoScaleXTextSet.contains(text)) {
            return;
        }
        if (StringUtilsKt.isEmoji(text)) {
            sNoScaleXTextSet.add(text);
            return;
        }
        if (text != null && text.contains("\n")) {
            // multi-line content (e.g. T9 cross-layout preview): the width measurement below
            // assumes a single line and would squish this incorrectly, so skip it.
            sNoScaleXTextSet.add(text);
            return;
        }
        // TODO: Override {@link #setBackground(Drawable)} that is supported from API 16 and
        // calculate maximum text width.
        final Drawable background = getBackground();
        if (background == null) {
            return;
        }
        background.getPadding(mBackgroundPadding);
        final int maxWidth = background.getIntrinsicWidth() - mBackgroundPadding.left
                - mBackgroundPadding.right;
        final float width = getTextWidth(text, getPaint());
        if (width <= maxWidth) {
            sNoScaleXTextSet.add(text);
            return;
        }
        setTextScaleX(maxWidth / width);
    }

    public static void clearTextCache() {
        sNoScaleXTextSet.clear();
    }

    private static float getTextWidth(final String text, final TextPaint paint) {
        if (TextUtils.isEmpty(text)) {
            return 0.0f;
        }
        final int len = text.length();
        final float[] widths = new float[len];
        final int count = paint.getTextWidths(text, 0, len, widths);
        float width = 0;
        for (int i = 0; i < count; i++) {
            width += widths[i];
        }
        return width;
    }

    // Background state set
    private static final int[][][] KEY_PREVIEW_BACKGROUND_STATE_TABLE = {
        { // POSITION_MIDDLE
            {},
            { R.attr.state_has_popup_keys}
        },
        { // POSITION_LEFT
            { R.attr.state_left_edge },
            { R.attr.state_left_edge, R.attr.state_has_popup_keys}
        },
        { // POSITION_RIGHT
            { R.attr.state_right_edge },
            { R.attr.state_right_edge, R.attr.state_has_popup_keys}
        }
    };
    private static final int STATE_NORMAL = 0;
    private static final int STATE_HAS_POPUPKEYS = 1;

    public void setPreviewBackground(final boolean hasPopupKeys, final int position) {
        final Drawable background = getBackground();
        if (background == null) {
            return;
        }
        final int hasPopupKeysState = hasPopupKeys ? STATE_HAS_POPUPKEYS : STATE_NORMAL;
        background.setState(KEY_PREVIEW_BACKGROUND_STATE_TABLE[position][hasPopupKeysState]);
    }
}
