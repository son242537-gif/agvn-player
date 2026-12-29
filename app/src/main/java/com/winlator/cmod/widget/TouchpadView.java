package com.winlator.cmod.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.Log;
import android.os.Handler;
import android.view.HapticFeedbackConstants;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.PointerIcon;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;
import com.winlator.cmod.agvn.AgvnPictureShift;
import com.winlator.cmod.agvn.AgvnSoftStretch;
import com.winlator.cmod.agvn.AgvnTouchDrag;
import com.winlator.cmod.agvn.AgvnTouchMode;
import com.winlator.cmod.agvn.AgvnTouchPress;
import com.winlator.cmod.core.AppUtils;
import com.winlator.cmod.math.Mathf;
import com.winlator.cmod.math.XForm;
import com.winlator.cmod.renderer.ViewTransformation;
import com.winlator.cmod.winhandler.MouseEventFlags;
import com.winlator.cmod.winhandler.WinHandler;
import com.winlator.cmod.xserver.Pointer;
import com.winlator.cmod.xserver.XServer;

public class TouchpadView extends View {
    private static final byte MAX_FINGERS = 4;
    private static final short MAX_TWO_FINGERS_SCROLL_DISTANCE = 350;
    public static final byte MAX_TAP_TRAVEL_DISTANCE = 10;
    public static final short MAX_TAP_MILLISECONDS = 200;
    public static final float CURSOR_ACCELERATION = 1.25f;
    public static final byte CURSOR_ACCELERATION_THRESHOLD = 6;
    private final Finger[] fingers = new Finger[MAX_FINGERS];
    private byte numFingers = 0;
    private float sensitivity = 1.0f;
    private boolean pointerButtonLeftEnabled = true;
    private boolean pointerButtonRightEnabled = true;
    private Finger fingerPointerButtonLeft;
    private Finger fingerPointerButtonRight;
    private float scrollAccumY = 0;
    private boolean scrolling = false;
    private final AgvnTouchDrag agvnDrag = new AgvnTouchDrag(); // AGVN
    private final XServer xServer;
    private Runnable fourFingersTapCallback;
    private final float[] xform = XForm.getInstance();
    private boolean simTouchScreen = false;
    private int lastTouchedPosX;
    private int lastTouchedPosY;
    private static final Byte EFFECTIVE_TOUCH_DISTANCE = 20;
    private float resolutionScale;
    private static final int UPDATE_FORM_DELAYED_TIME = 50;
    private boolean mouseEnabled = true;

    private Handler timeoutHandler; // Reference to the activity's timeout handler
    private Runnable hideControlsRunnable; // Runnable to hide the controls

    private SharedPreferences preferences;


    // Flag to control touchpad vs touchscreen mode

    @SuppressLint("ResourceType")
    public TouchpadView(Context context, XServer xServer, Handler timeoutHandler, Runnable hideControlsRunnable) {
        super(context);
        this.xServer = xServer;

        this.timeoutHandler = timeoutHandler; // Store the reference to timeout handler
        this.hideControlsRunnable = hideControlsRunnable; // Store the reference to the hide controls runnable

        setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setBackground(createTransparentBg());
        setClickable(true);
        setFocusable(true);
        setFocusableInTouchMode(false);
        setPointerIcon(PointerIcon.load(getResources(), R.drawable.hidden_pointer_arrow));
        updateXform(AppUtils.getScreenWidth(), AppUtils.getScreenHeight(), xServer.screenInfo.width, xServer.screenInfo.height);
        // Initialize SharedPreferences here
        this.preferences = PreferenceManager.getDefaultSharedPreferences(context);

        this.timeoutHandler = timeoutHandler; // Store the reference to timeout handler
        this.hideControlsRunnable = hideControlsRunnable; // Store the reference to the hide controls runnable

        // Set up the generic motion listener for hover events
        setOnGenericMotionListener(new OnGenericMotionListener() {
            @Override
            public boolean onGenericMotion(View v, MotionEvent event) {
                if (event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS) {
                    return handleStylusHoverEvent(event);
                }
                return false;
            }
        });
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateXform(w, h, xServer.screenInfo.width, xServer.screenInfo.height);
        resolutionScale = 1000.0f / Math.min(xServer.screenInfo.width, xServer.screenInfo.height);
    }

    /** AGVN: touches land on this part of the screen (a game's own window), as the renderer draws it (agvn/AgvnScreenFit). */
    private float[] agvnFitRect;

    public void setAgvnFitRect(float[] rect) {
        agvnFitRect = rect;
        if (getWidth() > 0 && getHeight() > 0) updateXform(getWidth(), getHeight(), xServer.screenInfo.width, xServer.screenInfo.height);
    }

    private void updateXform(int outerWidth, int outerHeight, int innerWidth, int innerHeight) {
        if (agvnFitRect != null && outerWidth > 0 && outerHeight > 0) {
            com.winlator.cmod.agvn.AgvnFitMath.touch(xform, agvnFitRect, outerWidth, outerHeight, xServer.getXServerView().isFullscreen());
            return;
        }
        ViewTransformation viewTransformation = new ViewTransformation();
        viewTransformation.update(outerWidth, outerHeight, innerWidth, innerHeight);

        float invAspect = 1.0f / viewTransformation.aspect;
        if (!xServer.getXServerView().isFullscreen()) {
            XForm.makeTranslation(xform, -viewTransformation.viewOffsetX, -viewTransformation.viewOffsetY);
            XForm.scale(xform, invAspect, invAspect);
        } else
            XForm.makeScale(xform, (float) innerWidth / outerWidth, (float) innerHeight / outerHeight);
    }

    /** AGVN: "Phóng to bằng hai ngón" while it is on: which fingers play, and what shows at a point (agvn/AgvnZoomView). */
    public com.winlator.cmod.agvn.AgvnZoomView agvnZoom;

    /** AGVN: the X screen's point that shows at (x, y) of this view, with "Kéo giãn mềm" too (agvn/AgvnSoftStretch). */
    private float[] agvnPoint(float x, float y) {
        if (agvnZoom != null) {
            x = agvnZoom.x(x);
            y = agvnZoom.y(y);
        }
        if (xServer.getXServerView().agvnSoftStretched()) x = com.winlator.cmod.agvn.AgvnSoftStretch.flat(x, getWidth());
        return XForm.transformPoint(xform, x, y);
    }

    /**
     * AGVN: {@link #agvnPoint} for a finger or a pen, also while the keyboard or the magnifier has the picture elsewhere: it
     * keeps still under them (agvn/AgvnPictureShift). A mouse takes that picture along, and is read as on the usual one.
     */
    private float[] agvnTouchPoint(float x, float y) {
        XServerRendererView view = xServer.getXServerView();
        float zx = agvnZoom != null ? agvnZoom.x(x) : x, zy = agvnZoom != null ? agvnZoom.y(y) : y;
        float flat = view.agvnSoftStretched() ? AgvnSoftStretch.flat(zx, getWidth()) : zx;
        float[] shown = view.agvnShift.shown(flat / getWidth() * xServer.screenInfo.width, zy / getHeight() * xServer.screenInfo.height);
        if (shown == null) return agvnPoint(x, y);
        view.agvnShift.touched();
        removeCallbacks(agvnSettle);
        postDelayed(agvnSettle, AgvnPictureShift.SETTLE);
        return shown;
    }

    private boolean agvnPen;
    private final Runnable agvnSettle = new Runnable() {
        @Override
        public void run() {
            if (numFingers > 0 || agvnPen) postDelayed(this, AgvnPictureShift.SETTLE); // it lies there still
            else {
                XServerRendererView view = xServer.getXServerView();
                view.agvnShift.settled(xServer.pointer.getX(), xServer.pointer.getY());
                view.agvnPlacePicture();
            }
        }
    };

    private class Finger {
        private int x;
        private int y;
        // AGVN: where the finger is on the screen, now and at the last move, for the camera (agvn/AgvnLook)
        private float screenX, screenY, screenLastX, screenLastY;
        private final int startX;
        private final int startY;
        private int lastX;
        private int lastY;
        private final long touchTime;
        private boolean dragging; // AGVN: it drags something in the game (agvn/AgvnTouchDrag)
        private boolean besideResting; // AGVN: it moved while another finger, landed with it, lay still far from it
        private boolean clicked; // AGVN: the finger beside it lifted, and the two made their right click

        public Finger(float x, float y) {
            float[] transformedPoint = simTouchScreen ? agvnTouchPoint(x, y) : XForm.transformPoint(xform, x, y); // AGVN
            this.x = this.startX = this.lastX = (int)transformedPoint[0];
            this.y = this.startY = this.lastY = (int)transformedPoint[1];
            touchTime = System.currentTimeMillis();
            screenX = screenLastX = x; // AGVN
            screenY = screenLastY = y;
        }

        public void update(float x, float y) {
            lastX = this.x;
            lastY = this.y;
            screenLastX = screenX; // AGVN
            screenLastY = screenY;
            screenX = x;
            screenY = y;
            float[] transformedPoint = simTouchScreen ? agvnTouchPoint(x, y) : XForm.transformPoint(xform, x, y); // AGVN
            this.x = (int)transformedPoint[0];
            this.y = (int)transformedPoint[1];
        }

        private int deltaX() {
            float dx = (x - lastX) * sensitivity;
            if (Math.abs(dx) > CURSOR_ACCELERATION_THRESHOLD) dx *= CURSOR_ACCELERATION;
            return Mathf.roundPoint(dx);
        }

        private int deltaY() {
            float dy = (y - lastY) * sensitivity;
            if (Math.abs(dy) > CURSOR_ACCELERATION_THRESHOLD) dy *= CURSOR_ACCELERATION;
            return Mathf.roundPoint(dy);
        }

        private boolean isTap() {
            return !clicked && (System.currentTimeMillis() - touchTime) < MAX_TAP_MILLISECONDS && travelDistance() < MAX_TAP_TRAVEL_DISTANCE;
        }

        private float travelDistance() {
            return (float)Math.hypot(x - startX, y - startY);
        }
    }

//    public void setTouchscreenMode(boolean isTouchscreenMode) {
//        this.isTouchscreenMode = isTouchscreenMode;
//    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return agvnZoom != null ? agvnZoom.dispatch(event, this::agvnPlay) : agvnPlay(event); // AGVN
    }

    private boolean agvnPlay(MotionEvent event) {
        // If mouse is disabled, ignore all input
        if (!mouseEnabled) return true;
        
        boolean isTouchscreenMode = preferences.getBoolean("touchscreen_toggle", false);

        // Reset the timeout timer to keep controls visible
        resetTouchscreenTimeout();  // <-- Ensure the controls stay visible

        // Continue handling touch events as usual
        int toolType = event.getToolType(0);

        try {
            if (toolType == MotionEvent.TOOL_TYPE_STYLUS) {
                return handleStylusEvent(event);
            } else if (isTouchscreenMode) {
                return handleTouchscreenEvent(event);
            } else {
                return handleTouchpadEvent(event);
            }
        } catch (RuntimeException e) {
            // AGVN: a touch this code did not expect must never close the app and the game in it: forget the fingers
            Log.w("AGVN", "touch not handled", e);
            if (!agvnTouchFailed) com.winlator.cmod.agvn.AgvnSessionLog.event("Lỗi xử lý chạm, đã bỏ qua: " + e);
            agvnTouchFailed = true;
            for (int i = 0; i < MAX_FINGERS; i++) dropFinger(i);
            numFingers = 0;
            scrolling = false;
            return true;
        }
    }

    /** AGVN: a touch failed in this game screen (logged once in su-kien.txt). */
    private boolean agvnTouchFailed;

    /**
     * AGVN: forgets finger {@code id}, whose UP never came here (the controls took it, or the game was paused), and lets go
     * of the mouse button it held; with the last one, of the simulated touchscreen's.
     */
    private void dropFinger(int id) {
        Finger stale = fingers[id];
        if (stale == null) return;
        if (stale == fingerPointerButtonLeft) {
            if (xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_LEFT)) xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
            fingerPointerButtonLeft = null;
        }
        if (stale == fingerPointerButtonRight) {
            if (xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_RIGHT)) xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_RIGHT);
            fingerPointerButtonRight = null;
        }
        fingers[id] = null;
        if (countFingers() == 0) agvnTouch.cancel();
    }

    /** AGVN: the fingers down on the touchpad, counted from {@link #fingers} so the count cannot drift from it. */
    private byte countFingers() {
        byte count = 0;
        for (Finger finger : fingers) if (finger != null) count++;
        return count;
    }

    /** AGVN: a finger down here drags something in the game, the button still held (agvn/AgvnTouchDrag). */
    private boolean agvnDragging() {
        for (Finger finger : fingers) {
            if (finger != null && finger.dragging) return agvnTouch.holds(finger) || xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_LEFT);
        }
        return false;
    }

    private void resetTouchscreenTimeout() {
        //Log.d("TouchpadView", "Touch detected, resetting timeout.");
        if (timeoutHandler != null && hideControlsRunnable != null) {
            // Cancel any pending hide requests
            timeoutHandler.removeCallbacks(hideControlsRunnable);
            // Post a new request to hide the controls after 5 seconds
            timeoutHandler.postDelayed(hideControlsRunnable, 5000); // Adjust timeout as necessary
        }
    }
    private boolean handleStylusHoverEvent(MotionEvent event) {
        int action = event.getActionMasked();

        switch (action) {
            case MotionEvent.ACTION_HOVER_ENTER:
                Log.d("StylusEvent", "Hover Enter");
                break;
            case MotionEvent.ACTION_HOVER_MOVE:
                Log.d("StylusEvent", "Hover Move: (" + event.getX() + ", " + event.getY() + ")");
                float[] transformedPoint = agvnTouchPoint(event.getX(), event.getY());
                xServer.injectPointerMove((int) transformedPoint[0], (int) transformedPoint[1]);
                break;
            case MotionEvent.ACTION_HOVER_EXIT:
                Log.d("StylusEvent", "Hover Exit");
                break;
            default:
                return false;
        }
        return true;
    }

    private boolean handleStylusEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int buttonState = event.getButtonState();
        agvnPen = action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL; // AGVN

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                if ((buttonState & MotionEvent.BUTTON_SECONDARY) != 0) {
                    handleStylusRightClick(event);
                } else {
                    handleStylusLeftClick(event);
                }
                break;
            case MotionEvent.ACTION_MOVE:
                handleStylusMove(event);
                break;
            case MotionEvent.ACTION_UP:
                handleStylusUp(event);
                break;
        }

        return true;
    }

    private void handleStylusLeftClick(MotionEvent event) {
        float[] transformedPoint = agvnTouchPoint(event.getX(), event.getY());
        xServer.injectPointerMove((int) transformedPoint[0], (int) transformedPoint[1]);
        xServer.injectPointerButtonPress(Pointer.Button.BUTTON_LEFT);
    }

    private void handleStylusRightClick(MotionEvent event) {
        float[] transformedPoint = agvnTouchPoint(event.getX(), event.getY());
        xServer.injectPointerMove((int) transformedPoint[0], (int) transformedPoint[1]);
        xServer.injectPointerButtonPress(Pointer.Button.BUTTON_RIGHT);
    }

    private void handleStylusMove(MotionEvent event) {
        float[] transformedPoint = agvnTouchPoint(event.getX(), event.getY());
        xServer.injectPointerMove((int) transformedPoint[0], (int) transformedPoint[1]);
    }

    private void handleStylusUp(MotionEvent event) {
        xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
        xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_RIGHT);
    }



    private boolean handleTouchpadEvent(MotionEvent event) {
        int actionIndex = event.getActionIndex();
        int pointerId = event.getPointerId(actionIndex);
        int actionMasked = event.getActionMasked();
        if (pointerId >= MAX_FINGERS) return true;

        switch (actionMasked) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                if (event.isFromSource(InputDevice.SOURCE_MOUSE)) return true;
                scrollAccumY = 0;
                scrolling = false;
                // AGVN: a finger kept here but not down any more (its UP went elsewhere) is forgotten, and the count is
                // that of the fingers kept: numFingers had drifted up, and two fingers with finger 0 missing closed the
                // app at a tap (NullPointerException below, POCO F8 Pro, 16/10/2026)
                for (int i = 0; i < MAX_FINGERS; i++) {
                    if (i == pointerId || event.findPointerIndex(i) < 0) dropFinger(i);
                }
                if (agvnDragging()) return true; // AGVN: one landing beside a finger that drags waits until it lifts
                fingers[pointerId] = new Finger(event.getX(actionIndex), event.getY(actionIndex));
                numFingers = countFingers();
                agvnDrag.landed(findSecondFinger(fingers[pointerId]), numFingers); // AGVN
                xServer.agvnLook.fingerDown(); // AGVN
                if (simTouchScreen) {
                    // AGVN: a finger that is alone here presses, whatever its number: the others may be on the controls
                    Finger finger = fingers[pointerId];
                    if (numFingers > 1) agvnTouch.joined();
                    else {
                        if (Math.hypot(finger.x - lastTouchedPosX, finger.y - lastTouchedPosY) * resolutionScale > EFFECTIVE_TOUCH_DISTANCE) {
                            lastTouchedPosX = finger.x;
                            lastTouchedPosY = finger.y;
                        }
                        if (agvnPoints() || agvnHoldRight)
                            agvnTouch.waits(finger, lastTouchedPosX, lastTouchedPosY, agvnPoints(), agvnHoldRight);
                        else agvnTouch.landed(finger, lastTouchedPosX, lastTouchedPosY);
                    }
                }
                else if (numFingers > 1) agvnTouch.cancel(); // AGVN: a touchpad: only its long press is made there
                else if (agvnHoldRight) agvnTouch.waits(fingers[pointerId], 0, 0, true, true);
                break;
            case MotionEvent.ACTION_MOVE:
                if (event.isFromSource(InputDevice.SOURCE_MOUSE)) {
                    float[] transformedPoint = agvnPoint(event.getX(), event.getY());
                    if (xServer.isRelativeMouseMovement())
                        xServer.getWinHandler().mouseEvent(MouseEventFlags.MOVE, (int)transformedPoint[0], (int)transformedPoint[1], 0);
                    else
                        xServer.injectPointerMove((int)transformedPoint[0], (int)transformedPoint[1]);
                } else {
                    for (byte i = 0; i < MAX_FINGERS; i++) {
                        if (fingers[i] != null) {
                            int pointerIndex = event.findPointerIndex(i);
                            if (pointerIndex >= 0) {
                                fingers[i].update(event.getX(pointerIndex), event.getY(pointerIndex));
                                handleFingerMove(fingers[i]);
                            } else {
                                handleFingerUp(fingers[i]);
                                fingers[i] = null;
                                numFingers = countFingers();
                            }
                        }
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                // AGVN: as at a down: counted as a finger still there, one whose UP went elsewhere kept the button down
                for (int i = 0; i < MAX_FINGERS; i++) if (event.findPointerIndex(i) < 0) dropFinger(i);
                numFingers = countFingers();
                if (fingers[pointerId] != null) {
                    fingers[pointerId].update(event.getX(actionIndex), event.getY(actionIndex));
                    handleFingerUp(fingers[pointerId]);
                    fingers[pointerId] = null;
                    numFingers = countFingers();
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                // AGVN: as Android takes the touch (a system gesture), a button a finger held is let go, not left down
                for (byte i = 0; i < MAX_FINGERS; i++) dropFinger(i);
                numFingers = 0;
                xServer.agvnLook.fingerUp(); // AGVN
                break;
        }

        return true;
    }

    private boolean handleTouchscreenEvent(MotionEvent event) {
        int action = event.getActionMasked();

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                handleTouchDown(event);
                break;
            case MotionEvent.ACTION_MOVE:
                if (event.getPointerCount() == 2) {
                    handleTwoFingerScroll(event);
                } else {
                    handleTouchMove(event);
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerCount() == 2) {
                    handleTwoFingerTap(event);
                } else {
                    handleTouchUp(event);
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                if (xServer.isRelativeMouseMovement()) {
                    xServer.getWinHandler().mouseEvent(MouseEventFlags.LEFTUP, 0, 0, 0);
                    xServer.getWinHandler().mouseEvent(MouseEventFlags.RIGHTUP, 0, 0, 0);
                }
                else {
                    xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
                    xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_RIGHT);
                }
                break;
        }
        return true;
    }

    private void handleTouchDown(MotionEvent event) {
        float[] transformedPoint = agvnPoint(event.getX(), event.getY());
        if (xServer.isRelativeMouseMovement())
            xServer.getWinHandler().mouseEvent(MouseEventFlags.MOVE, (int)transformedPoint[0], (int)transformedPoint[1], 0);
        else
            xServer.injectPointerMove((int) transformedPoint[0], (int) transformedPoint[1]);

        // Handle long press for right click (or use a dedicated method to detect long press)
        if (event.getPointerCount() == 1) {
            if (xServer.isRelativeMouseMovement())
                xServer.getWinHandler().mouseEvent(MouseEventFlags.LEFTDOWN, 0, 0, 0);
            else
                agvnPress(Pointer.Button.BUTTON_LEFT);
        }
    }

    private void handleTouchMove(MotionEvent event) {
        float[] transformedPoint = agvnPoint(event.getX(), event.getY());
        if (xServer.isRelativeMouseMovement())
            xServer.getWinHandler().mouseEvent(MouseEventFlags.MOVE, (int)transformedPoint[0], (int)transformedPoint[1], 0);
        else
            xServer.injectPointerMove((int) transformedPoint[0], (int) transformedPoint[1]);
    }

    private void handleTouchUp(MotionEvent event) {
        if (xServer.isRelativeMouseMovement())
            xServer.getWinHandler().mouseEvent(MouseEventFlags.LEFTUP, 0, 0, 0);
        else {
            agvnTapPress();
            xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
        }
    }

    /** AGVN: the presses of the simulated touchscreen (agvn/AgvnTouchPress). */
    private final AgvnTouchPress agvnTouch = new AgvnTouchPress(new AgvnTouchPress.Game() {
        @Override
        public void press(Object finger, int x, int y) {
            // while the game holds the cursor the finger turns the camera: the pointer stays, and a finger that already
            // swept it (a flick quicker than the press) clicks nothing (agvn/AgvnLook)
            boolean held = xServer.agvnMouseLook.locked();
            if (!held) xServer.injectPointerMove(x, y);
            // "Kéo để xoay": the cursor is at the finger, no button yet (agvn/AgvnOrbitDrag)
            if (xServer.agvnLook.orbitArm()) xServer.agvnMouseLook.holdPress(Pointer.Button.BUTTON_LEFT);
            else if (!held || ((Finger) finger).travelDistance() <= agvnTapSlop()) agvnPress(Pointer.Button.BUTTON_LEFT);
        }

        @Override
        public void point(Object finger, int x, int y) {
            if (simTouchScreen && !xServer.agvnMouseLook.locked()) xServer.injectPointerMove(x, y);
        }

        @Override
        public void right(boolean down) {
            if (!down) xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_RIGHT);
            else {
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                xServer.injectPointerButtonPress(Pointer.Button.BUTTON_RIGHT);
            }
        }

        @Override
        public void follow(Object finger) {
            xServer.injectPointerMove(((Finger) finger).x, ((Finger) finger).y);
        }

        @Override
        public void release(boolean lifted) {
            if (lifted) agvnTapPress();
            else xServer.agvnMouseLook.takePress(); // its press waited for the finger to lift: it does not click
            xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
        }

        @Override
        public void later(Runnable action, long ms) {
            postDelayed(action, ms);
        }
    });

    /**
     * AGVN: a finger's press. While the game holds the cursor (a camera that turns with the mouse) it waits for the
     * finger to lift: a drag turns the camera and clicks nothing, a tap clicks (agvn/AgvnMouseLook).
     */
    private void agvnPress(Pointer.Button button) {
        if (!xServer.agvnMouseLook.pressLater(button)) xServer.injectPointerButtonPress(button);
    }

    /** AGVN: the farthest a tap moves in the X screen's pixels, as agvn/AgvnMouseLook's: a 40th of its short side. */
    private int agvnTapSlop() {
        return Math.max(8, Math.min(xServer.screenInfo.width, xServer.screenInfo.height) / 40);
    }

    /** AGVN: the finger lifted: the press it held back, if it was a tap. */
    private void agvnTapPress() {
        Pointer.Button button = xServer.agvnMouseLook.takePress();
        if (button != null) xServer.injectPointerButtonPress(button);
    }

    private void handleTwoFingerScroll(MotionEvent event) {
        float scrollDistance = event.getY(0) - event.getY(1);
        if (Math.abs(scrollDistance) > 10) {
            if (scrollDistance > 0) {
                xServer.injectPointerButtonPress(Pointer.Button.BUTTON_SCROLL_UP);
                xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_SCROLL_UP);
            } else {
                xServer.injectPointerButtonPress(Pointer.Button.BUTTON_SCROLL_DOWN);
                xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_SCROLL_DOWN);
            }
        }
    }

    private void handleTwoFingerTap(MotionEvent event) {
        if (event.getPointerCount() == 2) {
            if (xServer.isRelativeMouseMovement()) {
                xServer.getWinHandler().mouseEvent(MouseEventFlags.RIGHTDOWN, 0, 0, 0);
                xServer.getWinHandler().mouseEvent(MouseEventFlags.RIGHTUP, 0, 0, 0);
            }
            else {
                xServer.injectPointerButtonPress(Pointer.Button.BUTTON_RIGHT);
                xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_RIGHT);
            }
        }
    }



    private void handleFingerUp(Finger finger1) {
        if (numFingers <= 1) xServer.agvnLook.fingerUp(); // AGVN: the button "Kéo để xoay" held comes up
        switch (numFingers) {
            case 1:
                if (!simTouchScreen) agvnTouch.joined(); // AGVN: no click of it on a touchpad, whose taps are its own
                agvnTouch.lifted(); // AGVN
                if (!simTouchScreen && finger1.isTap() && agvnDrag.clicks()) pressPointerButtonLeft(finger1); // AGVN: clicks()
                break;
            case 2:
                Finger finger2 = findSecondFinger(finger1);
                if (finger2 != null && finger1.isTap() && agvnDrag.clicks()) { // AGVN: not the last two of a tap of four
                    // AGVN: with the simulated touchscreen the cursor is not under the fingers, so right-click between them
                    if (simTouchScreen && !xServer.agvnMouseLook.locked()) xServer.injectPointerMove((finger1.x + finger2.x) / 2, (finger1.y + finger2.y) / 2);
                    pressPointerButtonRight(finger1);
                    finger2.clicked = true; // AGVN: on a touchpad it made a left click right after, as it lifted
                }
                break;
            case 4:
                if (fourFingersTapCallback != null) {
                    for (byte i = 0; i < 4; i++) {
                        if (fingers[i] != null && !fingers[i].isTap()) return;
                    }
                    fourFingersTapCallback.run();
                }
                break;
        }

        releasePointerButtonLeft(finger1);
        releasePointerButtonRight(finger1);
    }

    private void handleFingerMove(Finger finger1) {
        // AGVN: "Cách chạm": past a tap's reach the finger is there to drag or to move the pointer (agvn/AgvnTouchPress)
        if (finger1.travelDistance() > (simTouchScreen ? agvnTapSlop() : MAX_TAP_TRAVEL_DISTANCE)) agvnTouch.slides(finger1);
        // AGVN: while the game holds the cursor every finger turns the camera, at once and at the player's speed, and
        // a second finger is no scroll or click that stops it (agvn/AgvnLook)
        if (xServer.agvnLook.finger(finger1.screenX - finger1.screenLastX, finger1.screenY - finger1.screenLastY, getWidth(), getHeight())) return;
        boolean skipPointerMove = false;

        Finger finger2 = numFingers == 2 ? findSecondFinger(finger1) : null;
        if (finger2 != null) {
            final float resolutionScale = 1000.0f / Math.min(xServer.screenInfo.width, xServer.screenInfo.height);
            float currDistance = (float)Math.hypot(finger1.x - finger2.x, finger1.y - finger2.y) * resolutionScale;

            if (currDistance < MAX_TWO_FINGERS_SCROLL_DISTANCE) {
                scrollAccumY += ((finger1.y + finger2.y) * 0.5f) - (finger1.lastY + finger2.lastY) * 0.5f;

                if (Math.abs(scrollAccumY) > 100) agvnDrag.scrolled(); // AGVN
                if (scrollAccumY < -100) {
                    xServer.injectPointerButtonPress(Pointer.Button.BUTTON_SCROLL_DOWN);
                    xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_SCROLL_DOWN);
                    scrollAccumY = 0;
                }
                else if (scrollAccumY > 100) {
                    xServer.injectPointerButtonPress(Pointer.Button.BUTTON_SCROLL_UP);
                    xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_SCROLL_UP);
                    scrollAccumY = 0;
                }
                scrolling = true;
            }
            else if (currDistance >= MAX_TWO_FINGERS_SCROLL_DISTANCE && !xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_LEFT) &&
                     finger2.travelDistance() < MAX_TAP_TRAVEL_DISTANCE) {
                // AGVN: the simulated touchscreen: it presses where it landed once it drags, not where the pointer was
                if (simTouchScreen) finger1.besideResting = true;
                else {
                    pressPointerButtonLeft(finger1);
                    skipPointerMove = true;
                }
            }
        }

        // AGVN: a finger that begins to drag (agvn/AgvnTouchDrag) ends a "scroll" that was only another one's touch near it
        boolean agvnDrags = !finger1.dragging && AgvnTouchDrag.begins(
                finger1.besideResting || xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_LEFT)
                        || simTouchScreen && agvnTouch.moves(finger1), finger1.travelDistance(),
                agvnTapSlop(), System.currentTimeMillis() - finger1.touchTime);
        if (agvnDrags && agvnDrag.goesOn(finger1, numFingers)) scrolling = false;

        if (!scrolling && numFingers <= 2 && !skipPointerMove) {
            // AGVN: from here on the finger drags, alone (agvn/AgvnTouchDrag). With the simulated touchscreen the other one
            // would pull the pointer to itself: it is forgotten, and this one lets the button go. On a touchpad that other
            // finger, lying there, is what makes the drag
            if (agvnDrags) {
                finger1.dragging = true;
                if (simTouchScreen) {
                    agvnTouch.drags(finger1, finger1.startX, finger1.startY, agvnPoints());
                    for (byte i = 0; i < MAX_FINGERS; i++) if (fingers[i] == finger2) fingers[i] = null;
                    numFingers = countFingers();
                }
            }
            int dx = finger1.deltaX();
            int dy = finger1.deltaY();

            if (simTouchScreen) {
                if (agvnTouch.leads(finger1)) xServer.injectPointerMove(finger1.x, finger1.y); // AGVN
            }
            else if (xServer.isRelativeMouseMovement()) {
                WinHandler winHandler = xServer.getWinHandler();
                winHandler.mouseEvent(MouseEventFlags.MOVE, dx, dy, 0);
            }
            else xServer.injectPointerMoveDelta(dx, dy);
        }
    }

    /**
     * AGVN: a tap at (x, y) of the screen on a camera zone (agvn/AgvnLookControl): a click there, as a tap off the
     * controls makes.
     */
    public void agvnTapAt(float x, float y) {
        float[] point = agvnTouchPoint(x, y);
        if (!xServer.agvnMouseLook.locked()) xServer.injectPointerMove((int)point[0], (int)point[1]);
        xServer.injectPointerButtonPress(Pointer.Button.BUTTON_LEFT);
        postDelayed(() -> xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT), 30);
    }

    private Finger findSecondFinger(Finger finger) {
        for (byte i = 0; i < MAX_FINGERS; i++) {
            if (fingers[i] != null && fingers[i] != finger) return fingers[i];
        }
        return null;
    }

    private void pressPointerButtonLeft(Finger finger) {
        if (pointerButtonLeftEnabled && (!xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_LEFT)
                || xServer.isReleaseWaiting(Pointer.Button.BUTTON_LEFT))) { // AGVN: a quick second tap still clicks
            xServer.injectPointerButtonPress(Pointer.Button.BUTTON_LEFT);
            fingerPointerButtonLeft = finger;
        }
    }

    private void pressPointerButtonRight(Finger finger) {
        if (pointerButtonRightEnabled && (!xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_RIGHT)
                || xServer.isReleaseWaiting(Pointer.Button.BUTTON_RIGHT))) { // AGVN
            xServer.injectPointerButtonPress(Pointer.Button.BUTTON_RIGHT);
            fingerPointerButtonRight = finger;
        }
    }

    private void releasePointerButtonLeft(final Finger finger) {
        if (pointerButtonLeftEnabled && finger == fingerPointerButtonLeft && xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_LEFT)) {
            postDelayed(() -> {
                xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
                fingerPointerButtonLeft = null;
            }, 30);
        }
    }

    private void releasePointerButtonRight(final Finger finger) {
        if (pointerButtonRightEnabled && finger == fingerPointerButtonRight && xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_RIGHT)) {
            postDelayed(() -> {
                xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_RIGHT);
                fingerPointerButtonRight = null;
            }, 30);
        }
    }

    public void setSensitivity(float sensitivity) {
        this.sensitivity = sensitivity;
    }

    private int lastMouseMoveX;
    private int lastMouseMoveY;

    public void mouseMove(float x, float y, int action) {
        float[] transformedPoint = XForm.transformPoint(xform, x, y);
        int tx = (int)transformedPoint[0];
        int ty = (int)transformedPoint[1];

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                lastMouseMoveX = tx;
                lastMouseMoveY = ty;
                break;
            case MotionEvent.ACTION_MOVE: {
                float dxF = (tx - lastMouseMoveX) * sensitivity;
                if (Math.abs(dxF) > CURSOR_ACCELERATION_THRESHOLD) dxF *= CURSOR_ACCELERATION;
                float dyF = (ty - lastMouseMoveY) * sensitivity;
                if (Math.abs(dyF) > CURSOR_ACCELERATION_THRESHOLD) dyF *= CURSOR_ACCELERATION;
                int dx = Mathf.roundPoint(dxF);
                int dy = Mathf.roundPoint(dyF);
                lastMouseMoveX = tx;
                lastMouseMoveY = ty;

                if (dx != 0 || dy != 0) {
                    if (xServer.isRelativeMouseMovement())
                        xServer.getWinHandler().mouseEvent(MouseEventFlags.MOVE, dx, dy, 0);
                    else
                        xServer.injectPointerMoveDelta(dx, dy);
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
            default:
                break;
        }
    }

    public boolean isPointerButtonLeftEnabled() {
        return pointerButtonLeftEnabled;
    }

    public void setPointerButtonLeftEnabled(boolean pointerButtonLeftEnabled) {
        this.pointerButtonLeftEnabled = pointerButtonLeftEnabled;
    }

    public boolean isPointerButtonRightEnabled() {
        return pointerButtonRightEnabled;
    }

    public void setPointerButtonRightEnabled(boolean pointerButtonRightEnabled) {
        this.pointerButtonRightEnabled = pointerButtonRightEnabled;
    }

    public void setFourFingersTapCallback(Runnable fourFingersTapCallback) {
        this.fourFingersTapCallback = fourFingersTapCallback;
    }

    public boolean onExternalMouseEvent(MotionEvent event) {
        boolean handled = false;
        if (event.isFromSource(InputDevice.SOURCE_MOUSE)) {
            int actionButton = event.getActionButton();
            switch (event.getAction()) {
                case MotionEvent.ACTION_BUTTON_PRESS:
                    if (actionButton == MotionEvent.BUTTON_PRIMARY) {
                        if (xServer.isRelativeMouseMovement())
                            xServer.getWinHandler().mouseEvent(MouseEventFlags.LEFTDOWN, 0, 0, 0);
                        else
                            xServer.injectPointerButtonPress(Pointer.Button.BUTTON_LEFT);
                    } else if (actionButton == MotionEvent.BUTTON_SECONDARY) {
                        if (xServer.isRelativeMouseMovement())
                            xServer.getWinHandler().mouseEvent(MouseEventFlags.RIGHTDOWN, 0, 0, 0);
                        else
                            xServer.injectPointerButtonPress(Pointer.Button.BUTTON_RIGHT);
                    } else if (actionButton == MotionEvent.BUTTON_TERTIARY) {
                        if (xServer.isRelativeMouseMovement())
                            xServer.getWinHandler().mouseEvent(MouseEventFlags.MIDDLEDOWN, 0, 0, 0);
                        else
                            xServer.injectPointerButtonPress(Pointer.Button.BUTTON_MIDDLE);
                    }
                    handled = true;
                    break;
                case MotionEvent.ACTION_BUTTON_RELEASE:
                    if (actionButton == MotionEvent.BUTTON_PRIMARY) {
                        if (xServer.isRelativeMouseMovement())
                            xServer.getWinHandler().mouseEvent(MouseEventFlags.LEFTUP, 0, 0, 0);
                        else
                            xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
                    } else if (actionButton == MotionEvent.BUTTON_SECONDARY) {
                        if (xServer.isRelativeMouseMovement())
                            xServer.getWinHandler().mouseEvent(MouseEventFlags.RIGHTUP, 0, 0, 0);
                        else
                            xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_RIGHT);
                    } else if (actionButton == MotionEvent.BUTTON_TERTIARY) {
                        if (xServer.isRelativeMouseMovement())
                            xServer.getWinHandler().mouseEvent(MouseEventFlags.MIDDLEUP, 0, 0, 0);
                        else
                            xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_MIDDLE);
                    }
                    handled = true;
                    break;
                case MotionEvent.ACTION_MOVE:
                case MotionEvent.ACTION_HOVER_MOVE:
                    float[] transformedPoint = agvnPoint(event.getX(), event.getY());
                    if (xServer.isRelativeMouseMovement())
                        xServer.getWinHandler().mouseEvent(MouseEventFlags.MOVE, (int)transformedPoint[0], (int)transformedPoint[1], 0);
                    else
                        xServer.injectPointerMove((int)transformedPoint[0], (int)transformedPoint[1]);
                    handled = true;
                    break;
                case MotionEvent.ACTION_SCROLL:
                    float scrollY = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
                    if (scrollY <= -1.0f) {
                        if (xServer.isRelativeMouseMovement())
                            xServer.getWinHandler().mouseEvent(MouseEventFlags.WHEEL, 0, 0, (int)scrollY);
                        else {
                            xServer.injectPointerButtonPress(Pointer.Button.BUTTON_SCROLL_DOWN);
                            xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_SCROLL_DOWN);
                        }
                    } else if (scrollY >= 1.0f) {
                        if (xServer.isRelativeMouseMovement())
                            xServer.getWinHandler().mouseEvent(MouseEventFlags.WHEEL, 0, 0,(int)scrollY);
                        else {
                            xServer.injectPointerButtonPress(Pointer.Button.BUTTON_SCROLL_UP);
                            xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_SCROLL_UP);
                        }
                    }
                    handled = true;
                    break;
            }
        }
        return handled;
    }


    public float[] computeDeltaPoint(float lastX, float lastY, float x, float y) {
        final float[] result = {0, 0};

        XForm.transformPoint(xform, lastX, lastY, result);
        lastX = result[0];
        lastY = result[1];

        XForm.transformPoint(xform, x, y, result);
        x = result[0];
        y = result[1];

        result[0] = x - lastX;
        result[1] = y - lastY;
        return result;
    }

    private StateListDrawable createTransparentBg() {
        StateListDrawable stateListDrawable = new StateListDrawable();

        ColorDrawable focusedDrawable = new ColorDrawable(Color.TRANSPARENT);
        ColorDrawable defaultDrawable = new ColorDrawable(Color.TRANSPARENT);

        stateListDrawable.addState(new int[]{android.R.attr.state_focused}, focusedDrawable);
        stateListDrawable.addState(new int[]{}, defaultDrawable);

        return stateListDrawable;
    }

    public void setSimTouchScreen(boolean simTouchScreen) {
        this.simTouchScreen = simTouchScreen;
        xServer.setSimulateTouchScreen(this.simTouchScreen);
    }

    public boolean isSimTouchScreen() {
        return simTouchScreen;
    }

    /** AGVN: "Rê chuột" (agvn/AgvnTouchMode): the finger takes the pointer along and presses nothing. */
    private boolean agvnPointing;
    /** AGVN: "Nhấn giữ là chuột phải". */
    private boolean agvnHoldRight;

    /** AGVN: "Cách chạm", also as it changes during the game: a touch under way ends as one that Android takes away. */
    public void setAgvnTouchMode(AgvnTouchMode mode, boolean holdRight) {
        for (int i = 0; i < MAX_FINGERS; i++) dropFinger(i);
        numFingers = 0;
        xServer.agvnLook.fingerUp();
        setSimTouchScreen(mode != AgvnTouchMode.PAD);
        agvnPointing = mode == AgvnTouchMode.POINT;
        agvnHoldRight = holdRight;
    }

    /** AGVN: a sliding finger only takes the pointer along; with "Kéo để xoay" it turns the camera (agvn/AgvnLook). */
    private boolean agvnPoints() {
        return agvnPointing && xServer.agvnLook.settings().drag == 0;
    }

    public void toggleFullscreen() {
        new Handler().postDelayed(() -> updateXform(getWidth(), getHeight(), xServer.screenInfo.width, xServer.screenInfo.height),
                UPDATE_FORM_DELAYED_TIME);
    }
    
    public void setMouseEnabled(boolean enabled) {
        this.mouseEnabled = enabled;
    }
}
