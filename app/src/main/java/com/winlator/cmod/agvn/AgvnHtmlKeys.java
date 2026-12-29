/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * JavaScript that gives an HTML game the on-screen keys ({@link AgvnLightActions}) and typed letters
 * ({@link AgvnHtmlTyping}): KeyboardEvents with keyCode forced (the constructor leaves it 0, and RPG Maker MV/MZ and
 * Tyrano read it), mouse clicks and the wheel where the player last touched, the HUD's frame counter and the shape of the
 * game's picture. Pure Java.
 */
final class AgvnHtmlKeys {
    /**
     * Frames per second the page drew since the last call: the frames requestAnimationFrame called it for (RPG Maker
     * MV/MZ and Tyrano draw on it), counted by html-frame.js; -1 at the first call or before that script runs. It
     * kept a loop of its own going, which made WebView work at every refresh of the screen even for a still page.
     */
    static final String FPS = "(function(){var f=window.__agvnFrame;if(!f)return -1;var o=window.__agvnFps,"
            + "now=performance.now();window.__agvnFps={n:f.frames,t:now};if(!o)return -1;"
            + "return Math.round((f.frames-o.n)*1000/Math.max(1,now-o.t));})()";

    /**
     * Where the player last touched or moved the mouse on the page (window.__agvnPointer), for the mouse buttons and
     * the wheel ({@link #at}); the events of their keys do not count. Run once the page has loaded.
     */
    static final String TRACK = "(function(){if(window.__agvnTrack)return;window.__agvnTrack=1;"
            + "function at(x,y){window.__agvnPointer={x:x,y:y};}"
            + "function touch(e){var t=e.changedTouches&&e.changedTouches[0];if(t)at(t.clientX,t.clientY);}"
            + "function mouse(e){if(e.isTrusted)at(e.clientX,e.clientY);}var o={capture:true,passive:true};"
            + "document.addEventListener('touchstart',touch,o);document.addEventListener('touchmove',touch,o);"
            + "document.addEventListener('mousemove',mouse,o);document.addEventListener('mousedown',mouse,o);})();";

    /**
     * Width by height of the game's picture, for "Xoay dọc" ({@link AgvnUpright}): RPG Maker's and Tyrano's own size, else
     * the page's largest canvas; 0 without one, for one shaped as the window is, which would take any other shape too, and
     * for a strip, which is an ornament.
     */
    static final String PICTURE = "(function(){var g=window.Graphics,k=window.TYRANO&&TYRANO.kag&&TYRANO.kag.config,w=0,h=0;"
            + "if(g&&g.width>0&&g.height>0)return g.width/g.height;"
            + "if(k&&k.scWidth>0&&k.scHeight>0)return k.scWidth/k.scHeight;"
            + "[].forEach.call(document.getElementsByTagName('canvas'),function(c){"
            + "if(c.width*c.height>w*h){w=c.width;h=c.height;}});var s=w/h;"
            + "return w*h<320*240||Math.abs(s-innerWidth/innerHeight)<0.02||s<0.5||s>2.4?0:s;})()";

    /** The marks of a PC's keyboard, those typed with Shift, and each pair's key: its number, and its name but for digits. */
    private static final String MARKS = "0123456789;=,-./`[\\]'", SHIFTED = ")!@#$%^&*(:+<_>?~{|}\"";
    private static final int[] MARK_KEYS = {186, 187, 188, 189, 190, 191, 192, 219, 220, 221, 222};
    private static final String[] MARK_CODES = {"Semicolon", "Equal", "Comma", "Minus", "Period", "Slash", "Backquote",
            "BracketLeft", "Backslash", "BracketRight", "Quote"};

    private AgvnHtmlKeys() {}

    /** The next mouse action is at {@code across} and {@code down} of the page as it shows, 0 to 1 ({@link #TRACK}). */
    static String point(float across, float down) {
        return "window.__agvnPointer={x:innerWidth*" + across + ",y:innerHeight*" + down + "};";
    }

    /** The number a page answered; 0 for anything else. */
    static float number(String answer) {
        try {
            return Float.parseFloat(answer);
        } catch (NumberFormatException | NullPointerException e) {
            return 0;
        }
    }

    /** keydown or keyup of {key, code, keyCode} ({@link AgvnLightActions#dom}) on the focused element; it bubbles up. */
    static String press(String[] dom, boolean down) {
        return event(down ? "keydown" : "keyup", dom[0], dom[1], dom[2], false);
    }

    /**
     * A typed character: keydown, keypress (keyCode = its char code) and keyup, with the key a PC's keyboard has it on. A
     * game that tells keys by their number read 0 for every mark, as if none was pressed. 0 is left for a letter no such
     * keyboard has ("ế").
     */
    static String typed(char c) {
        String ch = String.valueOf(c), code = c == ' ' ? "Space" : "";
        int keyCode = c == ' ' ? 32 : 0, mark = Math.max(MARKS.indexOf(c), SHIFTED.indexOf(c));
        boolean shift = c >= 'A' && c <= 'Z' || SHIFTED.indexOf(c) >= 0;
        if (shift && mark < 0 || c >= 'a' && c <= 'z') {
            keyCode = Character.toUpperCase(c);
            code = "Key" + (char) keyCode;
        } else if (mark >= 0) {
            keyCode = mark < 10 ? '0' + mark : MARK_KEYS[mark - 10];
            code = mark < 10 ? "Digit" + mark : MARK_CODES[mark - 10];
        }
        return event("keydown", ch, code, String.valueOf(keyCode), shift) + event("keypress", ch, code, String.valueOf((int) c), shift)
                + event("keyup", ch, code, String.valueOf(keyCode), shift);
    }

    private static String event(String type, String key, String code, String keyCode, boolean shift) {
        return "(function(){var e=new KeyboardEvent('" + type + "',{key:" + js(key) + ",code:" + js(code)
                + (shift ? ",shiftKey:true" : "") + ",bubbles:true,cancelable:true}),n=" + Integer.parseInt(keyCode) + ";"
                + "Object.defineProperty(e,'keyCode',{get:function(){return n}});"
                + "Object.defineProperty(e,'which',{get:function(){return n}});"
                + "Object.defineProperty(e,'charCode',{get:function(){return e.type==='keypress'?n:0}});"
                + "(document.activeElement||document.body||document).dispatchEvent(e);})();";
    }

    /**
     * The right mouse button pressed ({@code down}) or let go, held as long as its key is ({@link AgvnHtmlRightButton}).
     * The reading keys' "Menu" ({@code menu}) asks for a game's menu, not for a place: it stays at the centre, but on
     * an RPG Maker page (TouchInput), whose games aim with this button. contextmenu on release.
     */
    static String rightButton(boolean down, boolean menu) {
        return at(menu ? "window.TouchInput&&window.__agvnPointer" : "window.__agvnPointer",
                down ? "m('mousedown',2,2);" : "m('mouseup',2,0);m('contextmenu',2,0);");
    }

    /** A mouse action of {@link AgvnLightActions}, click or wheel, where the player last touched; "" for anything else. */
    static String mouse(int action) {
        String body;
        switch (action) {
            case AgvnLightActions.LEFT_CLICK: body = "m('mousedown',0,1);m('mouseup',0,0);m('click',0,0);"; break;
            case AgvnLightActions.MIDDLE_CLICK: body = "m('mousedown',1,4);m('mouseup',1,0);"; break;
            case AgvnLightActions.RIGHT_CLICK: body = "m('mousedown',2,2);m('mouseup',2,0);m('contextmenu',2,0);"; break;
            case AgvnLightActions.SCROLL_UP: body = wheel(-120); break;
            case AgvnLightActions.SCROLL_DOWN: body = wheel(120); break;
            default: return "";
        }
        return at("window.__agvnPointer", body);
    }

    /**
     * Mouse {@code events} at {@code place} ({@link #TRACK}), or at the centre of the page when there is none yet or no
     * part of the game is there (the page's own background). They have x, y, the element t there, and m(type, button,
     * buttons), which sends it one.
     */
    private static String at(String place, String events) {
        return "(function(){var p=" + place + ",x=innerWidth/2,y=innerHeight/2,"
                + "t=p&&document.elementFromPoint(p.x,p.y);"
                + "if(t&&t!==document.body&&t!==document.documentElement){x=p.x;y=p.y;}"
                + "else t=document.elementFromPoint(x,y);t=t||document.body;"
                + "function m(n,b,bs){t.dispatchEvent(new MouseEvent(n,{bubbles:true,cancelable:true,view:window,"
                + "clientX:x,clientY:y,button:b,buttons:bs}));}" + events + "})();";
    }

    private static String wheel(int deltaY) {
        return "t.dispatchEvent(new WheelEvent('wheel',{bubbles:true,cancelable:true,view:window,clientX:x,clientY:y,"
                + "deltaY:" + deltaY + ",deltaMode:0}));";
    }

    /** A JavaScript string literal of {@code s}. */
    static String js(String s) {
        StringBuilder sb = new StringBuilder("'");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\'' || c == '\\') sb.append('\\').append(c);
            else if (c < 0x20 || c == '<' || c == 0x2028 || c == 0x2029) sb.append(String.format("\\u%04x", (int) c));
            else sb.append(c);
        }
        return sb.append('\'').toString();
    }
}
