package com.winlator.cmod.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.PointF;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.os.Handler;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.PointerIcon;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;
import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ControlElement;
import com.winlator.cmod.inputcontrols.ControlsProfile;
import com.winlator.cmod.inputcontrols.ExternalController;
import com.winlator.cmod.inputcontrols.ExternalControllerBinding;
import com.winlator.cmod.inputcontrols.GamepadState;
import com.winlator.cmod.math.Mathf;
import com.winlator.cmod.winhandler.MouseEventFlags;
import com.winlator.cmod.winhandler.WinHandler;
import com.winlator.cmod.xserver.Pointer;
import com.winlator.cmod.xserver.XServer;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Timer;
import java.util.TimerTask;

public class InputControlsView extends View {
    public static final float DEFAULT_OVERLAY_OPACITY = 0.85f;
    private static final byte MOUSE_WHEEL_DELTA = 120;
    private static final boolean AUTO_HIDE_CONTROLS = false;
    private boolean editMode = false;
    public Runnable agvnMoved; // AGVN: the finger that moved a control in edit mode lifted
    private boolean overlayEditStyle = false; // AGVN: in-game editor keeps the game visible under a light grid
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final Rect drawClip = new Rect();
    private final ColorFilter colorFilter = new PorterDuffColorFilter(0xff2184ff, PorterDuff.Mode.SRC_IN);
    private final Point cursor = new Point();
    private boolean readyToDraw = false;
    private boolean moveCursor = false;
    private int snappingSize;
    private float offsetX;
    private float offsetY;
    private ControlElement selectedElement;
    private ControlsProfile profile;
    private float overlayOpacity = DEFAULT_OVERLAY_OPACITY;
    private TouchpadView touchpadView;
    // AGVN: "Trái đi, phải xoay": the walking stick that grows under a finger on the left half (agvn/AgvnWalkPad)
    private final com.winlator.cmod.agvn.AgvnWalkTouch agvnWalk = new com.winlator.cmod.agvn.AgvnWalkTouch(this);
    private XServer xServer;
    private final android.util.SparseArray<Bitmap> icons = new android.util.SparseArray<>();
    private Timer mouseMoveTimer;
    private final PointF mouseMoveOffset = new PointF();
    private boolean showTouchscreenControls = true;
    // AGVN: takes the keys off the screen while a gamepad plays (agvn/AgvnPadPlay); null where no game runs
    public com.winlator.cmod.agvn.AgvnPadPlay agvnPad;
    public com.winlator.cmod.agvn.AgvnKeysFade agvnFade; // AGVN: "Tự ẩn phím ảo khi không chạm"; null where no game runs
    private int activeTouchPointerCount = 0;

    private Handler timeoutHandler; // Reference to the activity's timeout handler
    private Runnable hideControlsRunnable; // Runnable to hide the controls

    private SharedPreferences preferences;

    private ControlElement stickElement;

    private boolean focusOnStick = false; // A flag to determine if we are focusing on the stick

    public boolean isFocusedOnStick() {
        return focusOnStick;
    }

    public void setFocusOnStick(boolean focus) {
        this.focusOnStick = focus;
        invalidate(); // Redraw the view with the new focus setting
    }



    @SuppressLint("ResourceType")
    public InputControlsView(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
        setFocusableInTouchMode(true);
        requestFocus(); // Add this line to request focus
        setBackgroundColor(0x00000000);
        setPointerIcon(PointerIcon.load(getResources(), R.drawable.hidden_pointer_arrow));
        setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        preferences = PreferenceManager.getDefaultSharedPreferences(this.getContext());
    }

    @SuppressLint("ResourceType")
    public InputControlsView(Context context, Handler timeoutHandler, Runnable hideControlsRunnable) {
        super(context);
        this.timeoutHandler = timeoutHandler; // Store the reference to timeout handler
        this.hideControlsRunnable = hideControlsRunnable; // Store the reference to the hide controls runnable
        setClickable(true);
        setFocusable(true);
        setFocusableInTouchMode(true);
        requestFocus(); // Add this line to request focus
        setBackgroundColor(0x00000000);
        setPointerIcon(PointerIcon.load(getResources(), R.drawable.hidden_pointer_arrow));
        setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        preferences = PreferenceManager.getDefaultSharedPreferences(this.getContext());
    }

    public InputControlsView(Context context, boolean focusOnStick) {
        super(context);
        setClickable(true);
        setFocusable(true);
        setFocusableInTouchMode(true);
        requestFocus(); // Add this line to request focus
        setBackgroundColor(0x00000000);
        setPointerIcon(PointerIcon.load(getResources(), R.drawable.hidden_pointer_arrow));

        // If focusOnStick is true, adjust the layout params to match the stick element size
        if (focusOnStick) {
            setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        preferences = PreferenceManager.getDefaultSharedPreferences(this.getContext());
    }


    public void setEditMode(boolean editMode) {
        this.editMode = editMode;
    }

    public boolean isEditMode() {
        return editMode;
    }

    public void setOverlayOpacity(float overlayOpacity) {
        this.overlayOpacity = overlayOpacity;
    }

    public float getOverlayOpacity() {
        return overlayOpacity;
    }

    public void invalidateElement(Rect rect) {
        if (rect == null) {
            invalidate();
            return;
        }
        invalidate(rect.left, rect.top, rect.right, rect.bottom);
    }

    public int getSnappingSize() {
        return snappingSize;
    }

    @Override
    protected synchronized void onDraw(Canvas canvas) {
        int width, height;

        if (stickElement != null && isFocusedOnStick()) {
            // If focusing on the stick, set width and height to the stick's bounding box size
            Rect boundingBox = stickElement.getBoundingBox();
            width = boundingBox.width();
            height = boundingBox.height();
        } else {
            // Default behavior for full screen
            width = getWidth();
            height = getHeight();
        }

        if (width == 0 || height == 0) {
            readyToDraw = false;
            return;
        }

        snappingSize = width / 100;
        readyToDraw = true;

        if (editMode && snappingSize > 0) { // AGVN: snappingSize 0 (view under 100 px) would never end the grid loops
            if (overlayEditStyle) drawOverlayGrid(canvas); // AGVN
            else {
                drawGrid(canvas);
                drawCursor(canvas);
            }
        }

        if (stickElement != null) {
            // Draw only the stick element if focus mode is active
            stickElement.draw(canvas);
        }

        if (profile != null && showTouchscreenControls && !agvnPadPlays() && !isFocusedOnStick()) {
            if (!profile.isElementsLoaded()) profile.loadElements(this);
            canvas.getClipBounds(drawClip);
            for (ControlElement element : profile.getElements()) {
                Rect bounds = element.getBoundingBox();
                // A moving stick invalidates a small part of the overlay. Avoid
                // rebuilding the paint and geometry of every other control.
                if (element.getType() == ControlElement.Type.STICK) {
                    int thumbOverhang = bounds.width() / 4;
                    if (drawClip.right <= bounds.left - thumbOverhang ||
                        drawClip.left >= bounds.right + thumbOverhang ||
                        drawClip.bottom <= bounds.top - thumbOverhang ||
                        drawClip.top >= bounds.bottom + thumbOverhang) continue;
                }
                else if (!Rect.intersects(drawClip, bounds)) continue;
                element.draw(canvas);
            }
        }

        if (!editMode) agvnWalk.draw(canvas); // AGVN
        super.onDraw(canvas);
    }


    public void resetStickPosition() {
        if (stickElement != null) {
            Rect boundingBox = stickElement.getBoundingBox();
            float centerX = boundingBox.centerX();
            float centerY = boundingBox.centerY();

            stickElement.setCurrentPosition(centerX, centerY); // Reset to the center of the bounding box
            invalidate(); // Redraw the stick in the centered position
        }
    }



    public void initializeStickElement(float x, float y, float scale) {
        stickElement = new ControlElement(this);
        stickElement.setType(ControlElement.Type.STICK); // Set type to STICK
        stickElement.setX((int) x);
        stickElement.setY((int) y);
        stickElement.setScale(scale);
        invalidate(); // Force the view to redraw with the stick
    }


    public void updateStickPosition(float x, float y) {
        if (stickElement != null) {
            stickElement.getCurrentPosition().x = x;  // Update the thumbstick's position
            stickElement.getCurrentPosition().y = y;  // Update the thumbstick's position
            invalidate(); // Redraw the view
        }
    }


    public ControlElement getStickElement() {
        return stickElement;
    }

    private void drawGrid(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeWidth(snappingSize * 0.0625f);
        paint.setColor(0xff000000);
        canvas.drawColor(Color.BLACK);

        paint.setAntiAlias(false);
        paint.setColor(0xff303030);

        int width = getMaxWidth();
        int height = getMaxHeight();

        for (int i = 0; i < width; i += snappingSize) {
            canvas.drawLine(i, 0, i, height, paint);
            canvas.drawLine(0, i, width, i, paint);
        }

        float cx = Mathf.roundTo(width * 0.5f, snappingSize);
        float cy = Mathf.roundTo(height * 0.5f, snappingSize);
        paint.setColor(0xff424242);

        for (int i = 0; i < width; i += snappingSize * 2) {
            canvas.drawLine(cx, i, cx, i + snappingSize, paint);
            canvas.drawLine(i, cy, i + snappingSize, cy, paint);
        }

        paint.setAntiAlias(true);
    }

    private void drawCursor(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeWidth(snappingSize * 0.0625f);
        paint.setColor(0xffc62828);

        paint.setAntiAlias(false);
        canvas.drawLine(0, cursor.y, getMaxWidth(), cursor.y, paint);
        canvas.drawLine(cursor.x, 0, cursor.x, getMaxHeight(), paint);

        paint.setAntiAlias(true);
    }

    public synchronized boolean addElement() {
        if (editMode && profile != null) {
            ControlElement element = new ControlElement(this);
            element.setX(cursor.x);
            element.setY(cursor.y);
            profile.addElement(element);
            profile.save();
            selectElement(element);
            return true;
        }
        else return false;
    }

    public synchronized boolean removeElement() {
        if (editMode && selectedElement != null && profile != null) {
            profile.removeElement(selectedElement);
            selectedElement = null;
            profile.save();
            invalidate();
            return true;
        }
        else return false;
    }

    public ControlElement getSelectedElement() {
        return selectedElement;
    }

    // AGVN: in-game controls editor (agvn/AgvnControlsEditor). Call on the UI thread.
    public void setOverlayEditStyle(boolean overlayEditStyle) {
        this.overlayEditStyle = overlayEditStyle;
        invalidate();
    }

    // AGVN: dim the game a little and draw a light grid instead of the editor's black background and red cursor
    private void drawOverlayGrid(Canvas canvas) {
        canvas.drawColor(0x55000000);
        int width = getMaxWidth();
        int height = getMaxHeight();
        int step = snappingSize * 5;
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeWidth(Math.max(1f, snappingSize * 0.0625f));
        paint.setAntiAlias(false);
        paint.setColor(0x33ffffff);
        for (int i = step; i < width; i += step) canvas.drawLine(i, 0, i, height, paint);
        for (int i = step; i < height; i += step) canvas.drawLine(0, i, width, i, paint);
        paint.setAntiAlias(true);
    }

    // AGVN: true once the view knows its size (getMaxWidth() is 0 before the first draw, and saving then corrupts the profile)
    public synchronized boolean isLayoutReady() {
        if (snappingSize <= 0) snappingSize = getWidth() / 100;
        return snappingSize > 0 && getHeight() > 0;
    }

    // AGVN: adds an element centred on (x, y) with the given bindings, selects it and saves; edit mode only
    public synchronized boolean addElementAt(int x, int y, ControlElement.Type type, Binding[] bindings, String text) {
        if (!editMode || profile == null || !isLayoutReady()) return false;
        if (!profile.isElementsLoaded()) profile.loadElements(this);
        ControlElement element = new ControlElement(this);
        element.setType(type);
        if (bindings != null) for (int i = 0; i < bindings.length; i++) element.setBindingAt(i, bindings[i]);
        element.setText(text);
        element.setX((int)Mathf.roundTo(x, snappingSize));
        element.setY((int)Mathf.roundTo(y, snappingSize));
        profile.addElement(element);
        profile.save();
        selectElement(element);
        return true;
    }

    // AGVN: deselects every element (a button's selected flag is also its toggle state, so clear it after editing)
    public synchronized void clearSelection() {
        deselectAllElements();
        invalidate();
    }

    // AGVN: lets go of held and latched controls, so no key stays pressed when the editor takes the touches or the controls hide
    public synchronized void releaseAll() {
        cancelTouchpadGesture();
        releaseElements();
        invalidate();
    }

    // AGVN: a finger on the game forwarded to the touchpad never gets its UP there once the editor or [hide] takes the
    // touches; cancel it (resets its finger count) and let go of the left/right press a simulated-touch tap may hold
    private void cancelTouchpadGesture() {
        if (touchpadView != null) {
            long now = SystemClock.uptimeMillis();
            MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0, 0, 0);
            touchpadView.onTouchEvent(cancel);
            cancel.recycle();
        }
        if (xServer != null) {
            if (xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_LEFT)) xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
            if (xServer.pointer.isButtonPressed(Pointer.Button.BUTTON_RIGHT)) xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_RIGHT);
        }
    }

    // AGVN: releases the current profile's held keys and latched toggles (not in edit mode: there "selected" means picked)
    private synchronized void releaseElements() {
        agvnWalk.release(); // AGVN: the walking stick's keys too
        if (profile == null || editMode) return;
        for (ControlElement element : profile.getElements()) element.releaseTouch();
    }

    private synchronized void deselectAllElements() {
        selectedElement = null;
        if (profile != null) {
            for (ControlElement element : profile.getElements()) element.setSelected(false);
        }
    }

    private void selectElement(ControlElement element) {
        deselectAllElements();
        if (element != null) {
            selectedElement = element;
            selectedElement.setSelected(true);
        }
        invalidate();
    }

    public synchronized ControlsProfile getProfile() {
        return profile;
    }

    public synchronized void setProfile(ControlsProfile profile) {
        releaseElements(); // AGVN: a latched toggle ("Tua" = Ctrl) or held key must not stay pressed when the profile changes or hides
        if (agvnPad != null) agvnPad.over(); // AGVN
        if (profile != null) {
            this.profile = profile;
            deselectAllElements();
        }
        else this.profile = null;
    }

    // AGVN: away for a gamepad: the keys are not drawn and a finger goes to the game. The view stays, with its focus,
    // because the sticks of a gamepad bound to keys come in through it
    public boolean agvnPadPlays() {
        return agvnPad != null && agvnPad.away();
    }

    public boolean isShowTouchscreenControls() {
        return showTouchscreenControls;
    }

    public void setShowTouchscreenControls(boolean showTouchscreenControls) {
        this.showTouchscreenControls = showTouchscreenControls;
    }

    public int getPrimaryColor() {
        // Kept for compatibility with ControlElement; visual style now derives from secondary blue.
        return Color.argb((int)(overlayOpacity * 255), 255, 255, 255);
    }

    public int getSecondaryColor() {
        // Winlator-like electric blue used by the app UI. Alpha is handled per primitive.
        return Color.argb(255, 33, 132, 255);
    }

    private synchronized ControlElement intersectElement(float x, float y) {
        if (profile != null) {
            for (ControlElement element : profile.getElements()) {
                if (element.containsPoint(x, y)) return element;
            }
        }
        return null;
    }

    public Paint getPaint() {
        return paint;
    }

    public Path getPath() {
        return path;
    }

    public ColorFilter getColorFilter() {
        return colorFilter;
    }

    public TouchpadView getTouchpadView() {
        return touchpadView;
    }

    public void setTouchpadView(TouchpadView touchpadView) {
        this.touchpadView = touchpadView;
    }

    public XServer getXServer() {
        return xServer;
    }

    public void setXServer(XServer xServer) {
        if (mouseMoveTimer != null) {
            mouseMoveTimer.cancel();
            mouseMoveTimer = null;
        }
        this.xServer = xServer;
        updateMouseMoveTimer();
    }

    public int getMaxWidth() {
        return (int)Mathf.roundTo(getWidth(), snappingSize);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mouseMoveTimer != null) {
            mouseMoveTimer.cancel();
            mouseMoveTimer = null;
        }
        super.onDetachedFromWindow();
    }

    public int getMaxHeight() {
        return (int)Mathf.roundTo(getHeight(), snappingSize);
    }

    private synchronized void updateMouseMoveTimer() {
        if (mouseMoveOffset.x == 0 && mouseMoveOffset.y == 0) {
            if (mouseMoveTimer != null) {
                mouseMoveTimer.cancel();
                mouseMoveTimer = null;
            }
            return;
        }
        if (xServer == null || mouseMoveTimer != null) return;
        {
            final float cursorSpeed = profile != null ? profile.getCursorSpeed() : 1; // AGVN: a gamepad may move it with no keys on the screen
            mouseMoveTimer = new Timer();
            mouseMoveTimer.schedule(new TimerTask() {
                @Override
                public void run() {
                    if (mouseMoveOffset.x != 0 || mouseMoveOffset.y != 0) {// Only move if there's an offset
                        // AGVN: while the game holds the cursor the camera turns slowly near the stick's centre and
                        // fast at its rim, at the player's speed; the cursor moves as it did, no part of a step lost
                        xServer.agvnLook.stick(mouseMoveOffset.x, mouseMoveOffset.y, cursorSpeed, 1f / 60);
                    }
                }
            }, 0, 1000 / 60); // 60 FPS
        }
    }



    private void processJoystickInput(ExternalController controller) {
        final int[] axes = {
                MotionEvent.AXIS_X, MotionEvent.AXIS_Y,
                MotionEvent.AXIS_Z, MotionEvent.AXIS_RZ,
                MotionEvent.AXIS_HAT_X, MotionEvent.AXIS_HAT_Y
        };
        final float[] values = {
                controller.state.thumbLX, controller.state.thumbLY,
                controller.state.thumbRX, controller.state.thumbRY,
                controller.state.getDPadX(), controller.state.getDPadY()
        };

        for (int i = 0; i < axes.length; i++) {
            float value = values[i];
            if (Math.abs(value) > ControlElement.STICK_DEAD_ZONE) {
                byte sign = Mathf.sign(value);
                int keyCode = ExternalControllerBinding.getKeyCodeForAxis(axes[i], sign);
                ExternalControllerBinding controllerBinding = controller.getControllerBinding(keyCode);
                if (controllerBinding != null) {
                    handleInputEvent(controller, controllerBinding.getBinding(), true, value, false);
                }
            } else {
                // Handle releasing the bindings when the axis returns to deadzone
                for (byte sign = -1; sign <= 1; sign += 2) {
                    int keyCode = ExternalControllerBinding.getKeyCodeForAxis(axes[i], sign);
                    ExternalControllerBinding controllerBinding = controller.getControllerBinding(keyCode);
                    if (controllerBinding != null) {
                        handleInputEvent(controller, controllerBinding.getBinding(), false, value, false);
                    }
                }
            }
        }

        // Handle Analog Triggers (L2/R2)
        // We use the binding for the digital button (e.g. KEYCODE_BUTTON_L2) to determing where to map the analog value
        processTriggerInput(controller, controller.state.triggerL, KeyEvent.KEYCODE_BUTTON_L2, false);
        processTriggerInput(controller, controller.state.triggerR, KeyEvent.KEYCODE_BUTTON_R2, false);

        // Send the updated state once after processing all axes
        WinHandler winHandler = xServer != null ? xServer.getWinHandler() : null;
        if (winHandler != null) {
            winHandler.sendGamepadState(controller);
        }
    }

    private void processTriggerInput(ExternalController controller, float value, int keyCode, boolean sendUpdate) {
        ExternalControllerBinding binding = controller.getControllerBinding(keyCode);
        if (binding != null) {
            boolean isPressed = value > ControlElement.STICK_DEAD_ZONE; // Use deadzone or simple > 0
            if (isPressed) {
                handleInputEvent(controller, binding.getBinding(), true, value, sendUpdate);
            } else {
                handleInputEvent(controller, binding.getBinding(), false, 0, sendUpdate);
            }
        }
    }




    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (!editMode && profile != null) {
            // Retrieve the associated controller for this event
            ExternalController controller = profile.getController(event.getDeviceId());

            if (controller != null && controller.updateStateFromMotionEvent(event)) {
                // Process L2 and R2 button bindings
                ExternalControllerBinding controllerBinding;

                // L2 button
                controllerBinding = controller.getControllerBinding(KeyEvent.KEYCODE_BUTTON_L2);
                if (controllerBinding != null) {
                    handleInputEvent(controller, controllerBinding.getBinding(), controller.state.isPressed(ExternalController.IDX_BUTTON_L2));
                }

                // R2 button
                controllerBinding = controller.getControllerBinding(KeyEvent.KEYCODE_BUTTON_R2);
                if (controllerBinding != null) {
                    handleInputEvent(controller, controllerBinding.getBinding(), controller.state.isPressed(ExternalController.IDX_BUTTON_R2));
                }

                // Process joystick inputs for mouse movement and other bindings
                processJoystickInput(controller);

                // Return true to indicate the motion event was handled
                return true;
            }
        }

        // Pass the event to the super method if not handled
        return super.onGenericMotionEvent(event);
    }


    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (agvnPadPlays()) return false; // AGVN
        if (agvnFade != null && agvnFade.takes(event, this)) return true; // AGVN: it landed on a button nobody saw

        boolean hapticsEnabled = preferences.getBoolean("touchscreen_haptics_enabled", true);

        // Do not let the auto-hide runnable hide controls while a finger is still down.
        // This fixes controls disappearing under load or while holding a stick/button.
        updateTouchscreenTimeout(event);

        if (editMode && readyToDraw) {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN: {
                    float x = event.getX();
                    float y = event.getY();

                    ControlElement element = intersectElement(x, y);
                    moveCursor = true;
                    if (element != null) {
                        offsetX = x - element.getX();
                        offsetY = y - element.getY();
                        moveCursor = false;
                    }

                    selectElement(element);
                    break;
                }
                case MotionEvent.ACTION_MOVE: {
                    if (selectedElement != null) {
                        selectedElement.setX((int)Mathf.roundTo(event.getX() - offsetX, snappingSize));
                        selectedElement.setY((int)Mathf.roundTo(event.getY() - offsetY, snappingSize));
                        if (selectedElement.getType() == ControlElement.Type.STICK) selectedElement.setCurrentPosition(selectedElement.getX(), selectedElement.getY()); // AGVN: thumb follows the stick
                        invalidate();
                    }
                    break;
                }
                case MotionEvent.ACTION_UP: {
                    if (selectedElement != null && profile != null) profile.save();
                    if (agvnMoved != null) agvnMoved.run(); // AGVN
                    if (moveCursor) cursor.set((int)Mathf.roundTo(event.getX(), snappingSize), (int)Mathf.roundTo(event.getY(), snappingSize));
                    invalidate();
                    break;
                }
            }
        }

        if (!editMode && profile != null) {
            int actionIndex = event.getActionIndex();
            int pointerId = event.getPointerId(actionIndex);
            int actionMasked = event.getActionMasked();
            boolean handled = false;

            switch (actionMasked) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN: {
                    float x = event.getX(actionIndex);
                    float y = event.getY(actionIndex);

                    touchpadView.setPointerButtonLeftEnabled(true);
                    // AGVN: the controls under the finger, or the nearest one it lands just beside
                    java.util.List<ControlElement> under = com.winlator.cmod.agvn.AgvnKeyTouch.under(profile.getElements(), x, y);
                    for (ControlElement element : profile.getElements()) {
                        if (under.contains(element) && element.handleTouchDown(pointerId, x, y)) {
                            handled = true;

                            // Trigger haptic feedback for input controls
                            if (hapticsEnabled) com.winlator.cmod.agvn.AgvnKeyTouch.tick(getContext()); // AGVN
                        }
                        if (element.getBindingAt(0) == Binding.MOUSE_LEFT_BUTTON) {
                            touchpadView.setPointerButtonLeftEnabled(false);
                        }
                    }
                    if (!handled && agvnWalk.down(pointerId, x, y)) handled = true; // AGVN: the left half walks
                    if (!handled) touchpadView.onTouchEvent(event);
                    break;
                }
                case MotionEvent.ACTION_MOVE: {
                    for (byte i = 0, count = (byte)event.getPointerCount(); i < count; i++) {
                        float x = event.getX(i);
                        float y = event.getY(i);
                        int pid = event.getPointerId(i);

                        handled = agvnWalk.move(pid, x, y); // AGVN
                        for (ControlElement element : profile.getElements()) {
                            if (element.handleTouchMove(pid, x, y)) handled = true;
                        }
                        if (com.winlator.cmod.agvn.AgvnKeyTouch.slide(profile.getElements(), pid, x, y)) { // AGVN: on to the next key
                            handled = true;
                            if (hapticsEnabled) com.winlator.cmod.agvn.AgvnKeyTouch.tick(getContext());
                        }
                        if (!handled) touchpadView.onTouchEvent(event);
                    }
                    break;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (actionMasked == MotionEvent.ACTION_CANCEL) agvnWalk.release(); // AGVN: no key stays held
                    else if (agvnWalk.up(pointerId)) handled = true;
                    for (ControlElement element : profile.getElements()) if (element.handleTouchUp(pointerId)) handled = true;
                    if (!handled) touchpadView.onTouchEvent(event);
                    break;
            }
        }
        return true;
    }





    private void updateTouchscreenTimeout(MotionEvent event) {
        if (!AUTO_HIDE_CONTROLS || timeoutHandler == null || hideControlsRunnable == null) return;

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activeTouchPointerCount = 1;
                timeoutHandler.removeCallbacks(hideControlsRunnable);
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                activeTouchPointerCount = event.getPointerCount();
                timeoutHandler.removeCallbacks(hideControlsRunnable);
                break;
            case MotionEvent.ACTION_MOVE:
                if (activeTouchPointerCount > 0) {
                    timeoutHandler.removeCallbacks(hideControlsRunnable);
                }
                break;
            case MotionEvent.ACTION_POINTER_UP:
                activeTouchPointerCount = Math.max(0, event.getPointerCount() - 1);
                if (activeTouchPointerCount > 0) {
                    timeoutHandler.removeCallbacks(hideControlsRunnable);
                }
                else {
                    scheduleTouchscreenTimeout();
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activeTouchPointerCount = 0;
                scheduleTouchscreenTimeout();
                break;
        }
    }

    private void scheduleTouchscreenTimeout() {
        if (!AUTO_HIDE_CONTROLS) {
            if (timeoutHandler != null && hideControlsRunnable != null) {
                timeoutHandler.removeCallbacks(hideControlsRunnable);
            }
            return;
        }
        if (timeoutHandler == null || hideControlsRunnable == null) return;
        timeoutHandler.removeCallbacks(hideControlsRunnable);
        timeoutHandler.postDelayed(hideControlsRunnable, 5000);
    }

    public boolean onKeyEvent(KeyEvent event) {
        if (agvnPad != null) agvnPad.on(event, getContext()); // AGVN
        if (profile != null && event.getRepeatCount() == 0) {
            ExternalController controller = profile.getController(event.getDeviceId());
            
            if (controller != null) {
                ExternalControllerBinding controllerBinding = controller.getControllerBinding(event.getKeyCode());
                
                if (controllerBinding != null) {
                    controller.updateStateFromKeyEvent(event); // AGVN: or the next move of a stick lets go an L2 or R2 sent as a key
                    int action = event.getAction();

                    if (action == KeyEvent.ACTION_DOWN) {
                        handleInputEvent(controller, controllerBinding.getBinding(), true);
                    }
                    else if (action == KeyEvent.ACTION_UP) {
                        handleInputEvent(controller, controllerBinding.getBinding(), false);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    public void handleInputEvent(Binding binding, boolean isActionDown) {
        handleInputEvent(null, binding, isActionDown, 0);
    }

    public void handleInputEvent(ExternalController controller, Binding binding, boolean isActionDown) {
        handleInputEvent(controller, binding, isActionDown, 0);
    }

    /**
     * Handle stick input with proper 2D axis management.
     * Use this for analog sticks to avoid per-direction axis conflicts.
     */
    public void handleStickInput(Binding firstBinding, float deltaX, float deltaY) {
        if (!firstBinding.isGamepad() || profile == null) return;

        GamepadState state = profile.getGamepadState();
        WinHandler winHandler = xServer != null ? xServer.getWinHandler() : null;

        boolean isLeftStick = firstBinding == Binding.GAMEPAD_LEFT_THUMB_UP ||
                              firstBinding == Binding.GAMEPAD_LEFT_THUMB_DOWN ||
                              firstBinding == Binding.GAMEPAD_LEFT_THUMB_LEFT ||
                              firstBinding == Binding.GAMEPAD_LEFT_THUMB_RIGHT;

        boolean changed;
        if (isLeftStick) {
            changed = Float.compare(state.thumbLX, deltaX) != 0 ||
                      Float.compare(state.thumbLY, deltaY) != 0;
            state.thumbLX = deltaX;
            state.thumbLY = deltaY;
        } else {
            changed = Float.compare(state.thumbRX, deltaX) != 0 ||
                      Float.compare(state.thumbRY, deltaY) != 0;
            state.thumbRX = deltaX;
            state.thumbRY = deltaY;
        }

        if (changed && winHandler != null) {
            winHandler.sendGamepadState();
        }
    }

    public void handleDPadInput(boolean up, boolean right, boolean down, boolean left) {
        if (profile == null) return;

        GamepadState state = profile.getGamepadState();
        boolean changed = state.dpad[0] != up ||
                          state.dpad[1] != right ||
                          state.dpad[2] != down ||
                          state.dpad[3] != left;
        if (!changed) return;

        state.dpad[0] = up;
        state.dpad[1] = right;
        state.dpad[2] = down;
        state.dpad[3] = left;

        WinHandler winHandler = xServer != null ? xServer.getWinHandler() : null;
        if (winHandler != null) {
            winHandler.sendGamepadState();
        }
    }

    public void handleInputEvent(Binding binding, boolean isActionDown, float offset) {
        handleInputEvent(null, binding, isActionDown, offset);
    }

    public void handleInputEvent(ExternalController controller, Binding binding, boolean isActionDown, float offset) {
        handleInputEvent(controller, binding, isActionDown, offset, true);
    }

    public void handleInputEvent(ExternalController controller, Binding binding, boolean isActionDown, float offset, boolean sendUpdate) {
        if (binding == Binding.NONE) return;

        WinHandler winHandler = xServer != null ? xServer.getWinHandler() : null;
        if (binding.isGamepad()) {
            if (profile == null && controller == null) return;

            GamepadState state = (controller != null) ? controller.remappedState : profile.getGamepadState();
            boolean stateChanged = false;

            int buttonIdx = binding.ordinal() - Binding.GAMEPAD_BUTTON_A.ordinal();
            if (buttonIdx <= ExternalController.IDX_BUTTON_R2) {
                if (buttonIdx == ExternalController.IDX_BUTTON_L2) {
                    float value = isActionDown ? (offset != 0 ? offset : 1.0f) : 0f;
                    stateChanged = Float.compare(state.triggerL, value) != 0;
                    state.triggerL = value;
                }
                else if (buttonIdx == ExternalController.IDX_BUTTON_R2) {
                    float value = isActionDown ? (offset != 0 ? offset : 1.0f) : 0f;
                    stateChanged = Float.compare(state.triggerR, value) != 0;
                    state.triggerR = value;
                }
                else {
                    stateChanged = state.isPressed(buttonIdx) != isActionDown;
                    if (stateChanged) state.setPressed(buttonIdx, isActionDown);
                }
            }
            else if (binding == Binding.GAMEPAD_LEFT_THUMB_UP || binding == Binding.GAMEPAD_LEFT_THUMB_DOWN) {
                float val = (isActionDown && offset == 0) ? 1.0f : Math.abs(offset);
                float value = isActionDown ? (binding == Binding.GAMEPAD_LEFT_THUMB_UP ? -val : val) : 0;
                stateChanged = Float.compare(state.thumbLY, value) != 0;
                state.thumbLY = value;
            }
            else if (binding == Binding.GAMEPAD_LEFT_THUMB_LEFT || binding == Binding.GAMEPAD_LEFT_THUMB_RIGHT) {
                float val = (isActionDown && offset == 0) ? 1.0f : Math.abs(offset);
                float value = isActionDown ? (binding == Binding.GAMEPAD_LEFT_THUMB_LEFT ? -val : val) : 0;
                stateChanged = Float.compare(state.thumbLX, value) != 0;
                state.thumbLX = value;
            }
            else if (binding == Binding.GAMEPAD_RIGHT_THUMB_UP || binding == Binding.GAMEPAD_RIGHT_THUMB_DOWN) {
                float val = (isActionDown && offset == 0) ? 1.0f : Math.abs(offset);
                float value = isActionDown ? (binding == Binding.GAMEPAD_RIGHT_THUMB_UP ? -val : val) : 0;
                stateChanged = Float.compare(state.thumbRY, value) != 0;
                state.thumbRY = value;
            }
            else if (binding == Binding.GAMEPAD_RIGHT_THUMB_LEFT || binding == Binding.GAMEPAD_RIGHT_THUMB_RIGHT) {
                float val = (isActionDown && offset == 0) ? 1.0f : Math.abs(offset);
                float value = isActionDown ? (binding == Binding.GAMEPAD_RIGHT_THUMB_LEFT ? -val : val) : 0;
                stateChanged = Float.compare(state.thumbRX, value) != 0;
                state.thumbRX = value;
            }
            else if (binding == Binding.GAMEPAD_DPAD_UP || binding == Binding.GAMEPAD_DPAD_RIGHT ||
                     binding == Binding.GAMEPAD_DPAD_DOWN || binding == Binding.GAMEPAD_DPAD_LEFT) {
                int dpadIndex = binding.ordinal() - Binding.GAMEPAD_DPAD_UP.ordinal();
                stateChanged = state.dpad[dpadIndex] != isActionDown;
                state.dpad[dpadIndex] = isActionDown;
            }

            if (winHandler != null && sendUpdate && stateChanged) {
                if (controller != null)
                    winHandler.sendGamepadState(controller);
                else
                    winHandler.sendGamepadState();
            }
        }
        else {
            if (binding == Binding.MOUSE_MOVE_LEFT || binding == Binding.MOUSE_MOVE_RIGHT) {
                mouseMoveOffset.x = isActionDown ? (offset != 0 ? offset : (binding == Binding.MOUSE_MOVE_LEFT ? -1 : 1)) : 0;
                updateMouseMoveTimer();
            }
            else if (binding == Binding.MOUSE_MOVE_DOWN || binding == Binding.MOUSE_MOVE_UP) {
                mouseMoveOffset.y = isActionDown ? (offset != 0 ? offset : (binding == Binding.MOUSE_MOVE_UP ? -1 : 1)) : 0;
                updateMouseMoveTimer();
            }
            else {
                Pointer.Button pointerButton = binding.getPointerButton();
                if (isActionDown) {
                    if (pointerButton != null) {
                        if (xServer.isRelativeMouseMovement()) {
                            int wheelDelta = pointerButton == Pointer.Button.BUTTON_SCROLL_UP ? MOUSE_WHEEL_DELTA : (pointerButton == Pointer.Button.BUTTON_SCROLL_DOWN ? -MOUSE_WHEEL_DELTA : 0);
                            winHandler.mouseEvent(MouseEventFlags.getFlagFor(pointerButton, true), 0, 0, wheelDelta);
                        } else {
                            xServer.injectPointerButtonPress(pointerButton);
                        }
                    }
                    else xServer.injectKeyPress(binding.keycode);
                }
                else {
                    if (pointerButton != null) {
                        if (xServer.isRelativeMouseMovement()) {
                            winHandler.mouseEvent(MouseEventFlags.getFlagFor(pointerButton, false), 0, 0, 0);
                        } else {
                            xServer.injectPointerButtonRelease(pointerButton);
                        }
                    }
                    else xServer.injectKeyRelease(binding.keycode);
                }
            }
        }
    }

    public void invalidateIconCache() {
        icons.clear();
    }

    public Bitmap getIcon(byte id) {
        if (id < 0) return null;
        Bitmap cached = icons.get(id);
        if (cached == null) {
            File overrideFile = new File(
                android.os.Environment.getExternalStorageDirectory(),
                "winlator/custom_icons/override_" + id + ".png"
            );
            if (overrideFile.exists()) {
                cached = BitmapFactory.decodeFile(overrideFile.getAbsolutePath());
                if (cached != null) {
                    android.util.Log.i("Icons", "Using custom override for built-in icon " + id);
                    icons.put(id, cached);
                    return cached;
                }
            }
            Context context = getContext();
            try (InputStream is = context.getAssets().open("inputcontrols/icons/"+id+".png")) {
                cached = BitmapFactory.decodeStream(is);
                if (cached != null) icons.put(id, cached);
                else android.util.Log.w("Icons", "Built-in icon " + id + " decoded as null");
            }
            catch (IOException e) {
                android.util.Log.w("Icons", "Built-in icon " + id + " not in assets: " + e.getMessage());
            }
        }
        return cached;
    }
}
