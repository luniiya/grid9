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
    // Set instead of the corresponding mT9Up/Left/Right/Center char (which stays ' ', so the
    // text draw is a no-op there) for positions whose code is an action rather than a real
    // character - e.g. the bottom-left "modes" key's emoji/clipboard/layout-cycle actions read
    // much better as real icons than as a stand-in glyph. See T9Mapping.getActionIconName.
    private Drawable mT9UpIcon, mT9LeftIcon, mT9RightIcon, mT9CenterIcon, mT9DigitIcon;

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
            setT9CrossPreview(key, iconsSet, drawParams);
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
    private void setT9CrossPreview(final Key key, final KeyboardIconsSet iconsSet, final KeyDrawParams drawParams) {
        mIsT9Cross = true;
        setCompoundDrawables(null, null, null, null);
        setText(null); // nothing for the normal TextView draw path to show

        final int[] dirs = key.getT9DirectionalCodes(); // [up, down, left, right]
        final int activeDirection = key.getActiveT9SwipeDirection();
        mT9UpIcon = mT9LeftIcon = mT9RightIcon = mT9CenterIcon = mT9DigitIcon = null;
        if (activeDirection == Key.T9_SWIPE_DIRECTION_NONE) {
            // centered/undecided: show the full cross. centerCode is always meaningful here
            // (setT9CrossPreview only runs for prototyped keys, which by definition have a
            // center override). Case is whatever T9Mapping assigned for the current shift
            // state - not forced here.
            mT9Center = resolveIconOrChar(key.getT9CenterCode(), iconsSet, drawParams, icon -> mT9CenterIcon = icon);
            mT9Up = resolveIconOrChar(dirs[0], iconsSet, drawParams, icon -> mT9UpIcon = icon);
            mT9Left = resolveIconOrChar(dirs[2], iconsSet, drawParams, icon -> mT9LeftIcon = icon);
            mT9Right = resolveIconOrChar(dirs[3], iconsSet, drawParams, icon -> mT9RightIcon = icon);
            // Bottom "digit" slot: what swiping down actually commits, i.e. dirs[1] - for the 7
            // letter keys that's always their own digit (see T9Mapping.MAPPING), so this reads
            // the same as before for them, but it's also correct for keys where down is a real
            // action rather than the digit (e.g. the bottom-left "modes" key).
            mT9Digit = "";
            final char digitChar = resolveIconOrChar(dirs[1], iconsSet, drawParams, icon -> mT9DigitIcon = icon);
            if (mT9DigitIcon == null && digitChar != ' ') mT9Digit = String.valueOf(digitChar);
        } else {
            // a direction is locked in: show only what would actually be committed if released
            // right now, same convention as key.getT9DirectionalCodes()' [up, down, left, right].
            mT9Center = resolveIconOrChar(dirs[activeDirection], iconsSet, drawParams, icon -> mT9CenterIcon = icon);
            mT9Up = mT9Left = mT9Right = ' ';
            mT9Digit = "";
        }

        final float fontMultiplier = Settings.getValues().mFontSizeMultiplier;
        mT9Paint.setTypeface(key.selectPreviewTypeface(drawParams));
        mT9Paint.setColor(drawParams.mPreviewTextColor);
        mT9Paint.setTextSize(key.selectTextSize(drawParams) * fontMultiplier * 0.55f);
    }

    /** Resolves [code] to an icon via [iconSetter] (leaving the returned char blank) when
     *  T9Mapping knows an icon for it, otherwise returns the normal display character. */
    private char resolveIconOrChar(final int code, final KeyboardIconsSet iconsSet, final KeyDrawParams drawParams, final java.util.function.Consumer<Drawable> iconSetter) {
        if (code == KeyCode.NOT_SPECIFIED) return toDisplayChar(code);
        final Integer directResId = T9Mapping.INSTANCE.getActionIconResId(code);
        final String iconName = T9Mapping.INSTANCE.getActionIconName(code);
        Drawable icon = null;
        if (directResId != null) {
            final Drawable src = androidx.core.content.ContextCompat.getDrawable(getContext(), directResId);
            icon = src == null ? null : src.mutate();
        } else if (iconName != null) {
            icon = iconsSet.getNewDrawable(iconName, getContext()); // already mutated, see KeyboardIconsSet.getNewDrawable
        }
        if (icon != null) {
            icon.setColorFilter(drawParams.mPreviewTextColor, android.graphics.PorterDuff.Mode.SRC_IN);
            iconSetter.accept(icon);
            return ' ';
        }
        return toDisplayChar(code);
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
        final float iconSize = radius * 0.5f;

        final float halfHeight = -(mT9Paint.ascent() + mT9Paint.descent()) / 2f;
        if (mT9UpIcon != null) drawCenteredIcon(canvas, mT9UpIcon, cx, cy - upOffset, iconSize);
        else canvas.drawText(String.valueOf(mT9Up), cx, cy - upOffset + halfHeight, mT9Paint);
        if (mT9LeftIcon != null) drawCenteredIcon(canvas, mT9LeftIcon, cx - sideOffset, cy, iconSize);
        else canvas.drawText(String.valueOf(mT9Left), cx - sideOffset, cy + halfHeight, mT9Paint);
        if (mT9RightIcon != null) drawCenteredIcon(canvas, mT9RightIcon, cx + sideOffset, cy, iconSize);
        else canvas.drawText(String.valueOf(mT9Right), cx + sideOffset, cy + halfHeight, mT9Paint);
        if (mT9DigitIcon != null) drawCenteredIcon(canvas, mT9DigitIcon, cx, cy + digitOffset, iconSize);
        else canvas.drawText(mT9Digit, cx, cy + digitOffset + halfHeight, mT9Paint);

        // center is the tap action - make it stand out from the 4 swipe positions
        if (mT9CenterIcon != null) {
            drawCenteredIcon(canvas, mT9CenterIcon, cx, cy, iconSize * 1.35f);
        } else {
            final float baseSize = mT9Paint.getTextSize();
            mT9Paint.setTextSize(baseSize * 1.35f);
            final float centerHalfHeight = -(mT9Paint.ascent() + mT9Paint.descent()) / 2f;
            canvas.drawText(String.valueOf(mT9Center), cx, cy + centerHalfHeight, mT9Paint);
            mT9Paint.setTextSize(baseSize);
        }
    }

    private static void drawCenteredIcon(final Canvas canvas, final Drawable icon, final float cx, final float cy, final float size) {
        final int half = (int) (size / 2f);
        icon.setBounds((int) (cx - half), (int) (cy - half), (int) (cx + half), (int) (cy + half));
        icon.draw(canvas);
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
